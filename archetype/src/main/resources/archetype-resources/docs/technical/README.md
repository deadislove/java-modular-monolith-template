# Technical Documentation

Architecture and implementation decisions that aren't obvious from reading
the code — the "how" and "why we built it this way". For domain knowledge
("what a Product *means* to the business"), go to
[`business/`](../business/) instead. For deploy/monitor/on-call, go to
[`operation/`](../operation/).

## 1. Architecture Philosophy

This template answers one question: *"we need to ship something now, but we
don't want the codebase to become unmaintainable spaghetti either."* It
intentionally sits between "one giant Controller file" and "full Clean
Architecture / DDD with `domain`/`application`/`infrastructure` layers."

Three rules drive every structural decision here:

1. **Simplicity over complexity.** Every feature is a flat
   `Controller → Facade (optional) → Service → Repository → Entity` chain.
   There is no `domain` or `infrastructure` sub-package, no port/adapter
   interface in front of the repository, no mandatory mapper layer. This is
   a deliberate simplification, not an oversight — see
   `specs/future/spec_initial.md` section 1–3 for the full rationale.
2. **Modular without microservices.** `modules/user` and `modules/product`
   are isolated at the *package* level so they could later be extracted into
   separate services, but today they deploy as one Spring Boot jar. The
   isolation only pays off if modules don't quietly couple to each other
   (see §4 below) — that discipline is the main thing this template asks you
   to maintain by hand, since there's no build-time enforcement for it.
3. **PoC → PMF, not PMF → scale.** This template optimizes for getting a
   first version shipped and iterated on quickly. It is not optimized for
   "100 engineers, 40 modules, strict ownership boundaries." If you outgrow
   it, see §6 ("When to graduate").

## 2. System Architecture (deployment view)

Single deployable: one Spring Boot jar, one process, talking to exactly one
of three interchangeable databases depending on `spring.profiles.active`.

```
                        ┌──────────────────────────────────┐
                        │   ModularMonolithApplication     │
                        │      (single Spring Boot jar)    │
                        └──────────────────────────────────┘
                                          │
            ┌──────────────────────┬──────┴────────────┬─────────────────┐
            │                      │                   │                 │
            ▼                      ▼                   ▼                 ▼
    ┌──────────────────┐   ┌──────────────────┐  ┌───────────┐   ┌──────────────────┐
    │ modules/user     │   │ modules/product  │  │  ...new   │   │  modules/<n>     │
    │ (feature package)│   │ (feature package)│  │  module   │   │ (feature package)│
    └───────┬──────────┘   └───────┬──────────┘  └────┬──────┘   └───────┬──────────┘
            │                      │                  │                  │
            └────────────┬─────────┴──────────────────┴──────────────────┘
                         │   every module may depend on these,
                         │   never the reverse
                         ▼
            ┌───────────────────────────────────────────────┐
            │  common/   response wrapping · exceptions ·   │
            │            logger                             │
            │  config/   OpenAPI · per-profile DataSource   │
            │            factories (h2 / mysql / postgres)  │
            └───────────────────────────────────────────────┘
                                        │
                                        ▼
                        ┌───────────────────────────────────┐
                        │   H2 (dev)  /  MySQL  /  Postgres │
                        │   — exactly one active at a time  │
                        └───────────────────────────────────┘
```

**Read the arrows as a dependency rule, not just a request path:** modules
depend on `common/` and `config/`; `common/` and `config/` know nothing about
any specific module; and (critically) **modules should not depend on each
other's internals** — see §4.

## 3. Request Lifecycle (per-feature-package view)

What happens to one HTTP request inside a single module (e.g. `modules/user`):

```
HTTP request
     │
     ▼
┌──────────────────────────────────────────────────────────────┐
│ UserController                                               │
│  - @Valid on the request DTO (jakarta.validation)            │
│  - maps HTTP verb + path to one use case                     │
└───────────────────────┬──────────────────────────────────────┘
                        │ optional — see §5 "When to add a Facade"
                        ▼
┌──────────────────────────────────────────────────────────────┐
│ UserFacade  (present for user, intentionally absent for      │
│              product's plain CRUD — both are valid)          │
│  - cross-cutting glue: logging, composing >1 service call    │
└───────────────────────┬──────────────────────────────────────┘
                        │
                        ▼
┌───────────────────────────────────────────────────────────────┐
│ UserService                                                   │
│  - business rules / orchestration                             │
│  - Entity <-> DTO mapping (toResponse)                        │
│  - throws ResourceNotFoundException, never a raw 404/500      │
└───────────────────────┬───────────────────────────────────────┘
                        │
                        ▼
┌───────────────────────────────────────────────────────────────┐
│ UserRepository  extends JpaRepository<UserEntity, Long>       │
│  - no port/adapter interface in front of it — see §1          │
└───────────────────────┬───────────────────────────────────────┘
                         │
                         ▼
┌───────────────────────────────────────────────────────────────┐
│ UserEntity  (@Entity — IS the persistence model, not just a   │
│              DTO coincidentally shaped like one)              │
└───────────────────────┬───────────────────────────────────────┘
                        │
                        ▼
                 active DataSource (h2 / mysql / postgres)
```

On the way back out, two cross-cutting pieces in `common/` intercept *every*
module's response, not just `user`'s:

- **`ResponseWrappingAdvice`** wraps whatever the controller returned into
  `{ success, message, data, timestamp }`, unless the path is
  `/actuator/**`, `/v3/api-docs/**`, `/swagger-ui/**`, or `/h2-console/**`.
- **`GlobalExceptionHandler`** turns `ResourceNotFoundException` into a 404,
  `MethodArgumentNotValidException` (failed `@Valid`) into a 400 with a
  field-level message, and anything else into a 500 — all in the same
  envelope shape, so callers never have to special-case the error format.

## 4. Module Coupling Rule (read this before adding a second feature that needs another's data)

**A module may call another module's `*Service` or `*Facade`. It must not
import another module's `*Repository` or `*Entity` directly.**

Why this matters even though everything runs in one jar today: the whole
point of package-level isolation (§1, rule 2) is that a module can later be
pulled out into its own service. That's only possible if nothing outside the
module ever touched its persistence layer directly. If `ProductService`
needs to check something about a `User`, inject `UserService` and call a
method on it — don't autowire `UserRepository` into `modules/product`.

There's no build-time enforcement of this (no ArchUnit rule, no module
boundaries via Java modules/Maven multi-module) — it's a convention you
enforce in code review. If the project grows past a couple of modules and
reviewers keep missing violations, consider adding an ArchUnit test that
fails the build on cross-module repository/entity imports.

## 5. Adding a New Feature Package: Checklist

To add e.g. `modules/order`:

1. Create `modules/order/` with, at minimum:
   - `OrderEntity.java` (`@Entity`) — the persistence model, directly. Don't
     create `domain/OrderEntity.java` + `infrastructure/OrderEntity.java`.
   - `OrderRepository.java` — `extends JpaRepository<OrderEntity, Long>`,
     nothing else in front of it.
   - `OrderService.java` — business logic + manual Entity↔DTO mapping
     (`toResponse` pattern used by `UserService`/`ProductService`).
   - `OrderController.java` — thin, maps HTTP to `OrderService` (or
     `OrderFacade`, see below).
   - `dto/request/CreateOrderRequest.java`, `dto/request/UpdateOrderRequest.java`,
     `dto/response/OrderResponse.java` — records with `jakarta.validation`
     annotations on the request types. **Never return the `@Entity` directly
     from a controller** — it risks leaking fields (password hashes,
     internal flags) that happen to live on the entity later.
2. **Decide if `order` needs a Facade.** Default to no. Add one only when
   there's real added value to put in it — logging, or composing 2+ service
   calls into one use case (see `UserFacade.findUserById` for the pattern).
   If `OrderController` would just forward 1:1 to `OrderService`, skip the
   Facade, the way `ProductController` does.
3. **Don't reach into another module's Repository/Entity** — see §4. If an
   order needs user data, call `UserService`, not `UserRepository`.
4. Add tests:
   - A Mockito unit test for `OrderService` mocking `OrderRepository`
     (pattern: `UserServiceTest`/`ProductServiceTest`).
   - If the module introduces a new validation rule or endpoint behavior
     worth a smoke check, extend `ModularMonolithApplicationTests` or add a
     focused `@SpringBootTest`.
   - You do **not** need a new Testcontainers integration test per module —
     `MysqlDataSourceIntegrationTest`/`PostgresDataSourceIntegrationTest`
     already verify the shared `DataSourceConfig` factories work; those are
     about the database profile, not about any one module's schema.
5. Update `docs/business/` with the new domain concept if it introduces new
   vocabulary or rules (e.g. "what does `order status` mean, what
   transitions are legal").

## 6. Known Trade-offs / Things to Watch For

These are consequences of the deliberate simplifications in §1 — not bugs,
but sharp edges worth knowing about before they surprise you:

- **`spring.jpa.hibernate.ddl-auto: update` is dev-only.** All three
  profiles (`application-h2.yml`, `-mysql.yml`, `-postgres.yml`) use
  Hibernate's auto-schema-update. That's fine for a template/PoC; before
  this goes anywhere near production data, switch to Flyway or Liquibase
  migrations — `ddl-auto: update` can silently do the wrong thing on schema
  changes (it never drops columns, and its "right" behavior on type changes
  is not guaranteed across Hibernate versions).
- **No Spring Security is wired up, on purpose** (see spec section 8 — it's
  an explicit future TODO, not an oversight). Every endpoint here is
  unauthenticated. Do not point this template at real user data without
  adding an auth layer first — see `SECURITY.md`.
- **Entity-as-response risk.** The DTO layer exists specifically so entities
  never go over the wire directly. If you're tempted to skip the DTO for a
  "simple" new endpoint (the spec explicitly allows it as a team trade-off —
  section 4 of the spec), make sure you're not accidentally exposing a field
  you'll regret later (e.g. a future `passwordHash` on `UserEntity`).
- **Only one database profile is active at a time.** `DatabaseConfig`
  `@Import`s all three `*DataSourceConfig` classes, but each is gated by
  `@Profile`, so exactly one `DataSource` bean exists at runtime based on
  `spring.profiles.active`. There's no multi-tenant / multi-database-at-once
  support here.
- **`ResponseWrappingAdvice` has a String-return special case.** A
  controller method returning `String` goes through
  `StringHttpMessageConverter`, not Jackson — wrapping it in `ApiResponse`
  without special-casing it would throw a `ClassCastException` at runtime.
  The advice already handles this (manual `ObjectMapper` serialization for
  `String`-typed return values); keep that in mind if you add a new
  non-JSON return type later (e.g. `byte[]` for a file download) — it will
  need the same kind of exclusion, similar to how `/actuator`, `/v3/api-docs`,
  `/swagger-ui`, and `/h2-console` paths are already excluded.
- **Testcontainers needs a working local Docker daemon.**
  `MysqlDataSourceIntegrationTest`/`PostgresDataSourceIntegrationTest` will
  fail with "Could not find a valid Docker environment" if Docker isn't
  running, and have been observed to fail against some very new Docker
  Desktop releases due to a client/server API version mismatch in the
  bundled `docker-java` library — that's an environment issue, not a test
  bug. These tests are expected to run cleanly on GitHub Actions'
  `ubuntu-latest` runners (see `.github/workflows/ci.yml`).
- **H2 console is enabled in the `h2` profile.** Fine for local dev
  (`/h2-console`), but double-check this profile is never the one wired to a
  publicly reachable deployment.

## 7. When to Graduate to a Different Template

This template is the simplest of a family (see spec section 7). Consider
moving to a Hexagonal/Onion-DDD sibling template when you start seeing any
of these:

- A module's business rules are complex enough that mixing persistence
  concerns (`UserRepository`) into the same class as business logic
  (`UserService`) makes tests awkward or the class hard to read.
- You actually need to swap the storage implementation for a module (e.g.
  move `order` history to an event store) — the lack of a
  port/adapter interface (§1) becomes a real cost, not a theoretical one.
- Cross-module coupling violations (§4) keep slipping through review because
  the team has grown past the point where convention alone holds.
- A module is genuinely becoming its own service (team ownership, different
  scaling needs) — at that point the "modular" boundary you kept clean in
  §4 is what makes extraction tractable.

Until you hit one of these, resist the urge to add layers "just in case" —
that's the complexity this template exists to avoid.

## See Also

- `specs/future/spec_initial.md` — the original design spec this template
  implements (kept local, not committed — see `.gitignore`)
- [`scaffolding.md`](scaffolding.md) — how to generate a new project from
  this template, via the shell script or the Maven archetype
- [`../../README.md`](../../README.md) — setup, running, testing
- [`../business/`](../business/) — domain glossary and business rules
- [`../operation/`](../operation/) — deployment, profiles, monitoring
