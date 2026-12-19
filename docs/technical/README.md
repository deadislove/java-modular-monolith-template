# Technical Documentation

Architecture and implementation decisions that aren't obvious from reading
the code. For domain knowledge (what a Product means to the business), see
[`business/`](../business/). For deploy/monitor/on-call, see
[`operation/`](../operation/).

## 1. Architecture Philosophy

The goal is a codebase that's easy to pick up and extend without dragging
in Clean Architecture / DDD-style layering. Every feature package is a flat
chain: `Controller → Facade (optional) → Service → Repository → Entity`.
No `domain` or `infrastructure` sub-package, no port/adapter interface in
front of the repository, no mandatory mapper layer. Full rationale in
`specs/future/spec_initial.md` sections 1–3.

Two things that come with that trade-off, worth keeping in mind:

- **Modules stay isolated at the package level only by convention.**
  `modules/user` and `modules/product` could be pulled out into separate
  services later, but nothing enforces that at build time — see §4 for the
  one rule that keeps that option open.
- **This is a PoC/early-stage template, not a scale template.** It optimizes
  for shipping a first version fast, not for 40 modules and strict ownership
  boundaries. See §7 for signs you've outgrown it.

## 2. System Architecture (deployment view)

One Spring Boot jar, one process, talking to exactly one of three
interchangeable databases depending on `spring.profiles.active`.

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

The arrows are a dependency rule, not just a request path: modules depend
on `common/` and `config/`, never the other way around, and modules
shouldn't depend on each other's internals either — see §4.

## 3. Request Lifecycle (per-feature-package view)

What happens to one HTTP request inside a single module (`modules/user`):

```
HTTP request
     │
     ▼
┌──────────────────────────────────────────────────────────────┐
│ UserController                                               │
│  - @Valid on the request DTO (jakarta.validation)            │
│  - maps HTTP verb + path to one use case                     │
└───────────────────────┬──────────────────────────────────────┘
                        │ optional — see §5 "Deciding on a Facade"
                        ▼
┌──────────────────────────────────────────────────────────────┐
│ UserFacade  (present for user, skipped for product's         │
│              plain CRUD — both are fine)                     │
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
│ UserEntity  (@Entity — this is the persistence model, not a   │
│              separately-maintained DTO shaped like one)       │
└───────────────────────┬───────────────────────────────────────┘
                        │
                        ▼
                 active DataSource (h2 / mysql / postgres)
```

On the way back out, two pieces in `common/` intercept every module's
response, not just `user`'s:

- **`ResponseWrappingAdvice`** wraps whatever the controller returned into
  `{ success, message, data, timestamp }`, unless the path is
  `/actuator/**`, `/v3/api-docs/**`, `/swagger-ui/**`, or `/h2-console/**`.
- **`GlobalExceptionHandler`** turns `ResourceNotFoundException` into a 404,
  `MethodArgumentNotValidException` (failed `@Valid`) into a 400 with a
  field-level message, and anything else into a 500 — same envelope shape
  either way, so callers never have to special-case the error format.

## 4. Module Coupling Rule

**A module may call another module's `*Service` or `*Facade`. It must not
import another module's `*Repository` or `*Entity` directly.**

Everything runs in one jar today, but the point of keeping modules isolated
at the package level is that a module can be pulled out into its own
service later. That only works if nothing outside the module ever touched
its persistence layer directly. If `ProductService` needs something about a
`User`, inject `UserService` and call it — don't autowire `UserRepository`
into `modules/product`.

Nothing enforces this at build time (no ArchUnit rule, no module boundaries
via Java modules or Maven multi-module) — it's a code-review convention. If
the project grows past a couple of modules and this keeps slipping through
review, add an ArchUnit test that fails the build on cross-module
repository/entity imports.

## 5. Adding a New Feature Package: Checklist

To add e.g. `modules/order`:

1. Create `modules/order/` with, at minimum:
   - `OrderEntity.java` (`@Entity`) — the persistence model, directly. Skip
     `domain/OrderEntity.java` + `infrastructure/OrderEntity.java`.
   - `OrderRepository.java` — `extends JpaRepository<OrderEntity, Long>`,
     nothing else in front of it.
   - `OrderService.java` — business logic + manual Entity↔DTO mapping
     (the `toResponse` pattern used by `UserService`/`ProductService`).
   - `OrderController.java` — thin, maps HTTP to `OrderService` (or
     `OrderFacade`, see below).
   - `dto/request/CreateOrderRequest.java`, `dto/request/UpdateOrderRequest.java`,
     `dto/response/OrderResponse.java` — records with `jakarta.validation`
     annotations on the request types. Don't return the `@Entity` directly
     from a controller — a field added to it later (password hash, internal
     flag) would leak straight into the API response.
2. **Decide if `order` needs a Facade.** Default to no. Add one only when
   there's real value in it — logging, or composing 2+ service calls into
   one use case (see `UserFacade.findUserById`). If `OrderController` would
   just forward 1:1 to `OrderService`, skip the Facade, same as
   `ProductController`.
3. **Don't reach into another module's Repository/Entity** — see §4. If an
   order needs user data, call `UserService`, not `UserRepository`.
4. Add tests:
   - A Mockito unit test for `OrderService` mocking `OrderRepository`
     (same pattern as `UserServiceTest`/`ProductServiceTest`).
   - If the module adds a new validation rule or endpoint behavior worth a
     smoke check, extend `ModularMonolithApplicationTests` or add a focused
     `@SpringBootTest`.
   - No need for a new Testcontainers integration test per module —
     `MysqlDataSourceIntegrationTest`/`PostgresDataSourceIntegrationTest`
     already cover the shared `DataSourceConfig` factories; that's about
     the database profile, not any one module's schema.
5. Update `docs/business/` with the new domain concept if it introduces new
   vocabulary or rules (what does `order status` mean, what transitions are
   legal).

## 6. Known Trade-offs

Consequences of the simplifications in §1 — not bugs, but worth knowing
about before they surprise you:

- **`spring.jpa.hibernate.ddl-auto: update` is dev-only.** All three
  profiles (`application-h2.yml`, `-mysql.yml`, `-postgres.yml`) use
  Hibernate's auto-schema-update. Fine for a template/PoC; switch to Flyway
  or Liquibase before this touches production data — `ddl-auto: update`
  never drops columns and its behavior on type changes isn't guaranteed
  across Hibernate versions.
- **No Spring Security is wired up.** That's intentional for now (spec
  section 8 lists it as a future addition), but every endpoint here is
  unauthenticated. Don't point this template at real user data without
  adding an auth layer first — see `SECURITY.md`.
- **Entity-as-response risk.** The DTO layer exists so entities never go
  over the wire directly. The spec allows skipping the DTO for a simple
  endpoint as a team trade-off (section 4), but if you do, make sure you're
  not exposing a field you'll regret later (a future `passwordHash` on
  `UserEntity`, for instance).
- **Only one database profile is active at a time.** `DatabaseConfig`
  `@Import`s all three `*DataSourceConfig` classes, but each is gated by
  `@Profile`, so exactly one `DataSource` bean exists at runtime. No
  multi-tenant / multi-database-at-once support here.
- **`ResponseWrappingAdvice` has a String-return special case.** A
  controller method returning `String` goes through
  `StringHttpMessageConverter`, not Jackson, so wrapping it in `ApiResponse`
  without special-casing it throws a `ClassCastException` at runtime. The
  advice already handles this with manual `ObjectMapper` serialization. If
  you add another non-JSON return type later (`byte[]` for a file
  download), it'll need the same kind of exclusion as the
  `/actuator`/`/v3/api-docs`/`/swagger-ui`/`/h2-console` paths already have.
- **Testcontainers needs a working local Docker daemon.**
  `MysqlDataSourceIntegrationTest`/`PostgresDataSourceIntegrationTest` fail
  with "Could not find a valid Docker environment" if Docker isn't running,
  and have failed against some newer Docker Desktop releases due to a
  client/server API version mismatch in the bundled `docker-java` library —
  an environment issue, not a test bug. They run cleanly on GitHub Actions'
  `ubuntu-latest` runners (`.github/workflows/ci.yml`).
- **H2 console is enabled in the `h2` profile.** Fine for local dev
  (`/h2-console`), but make sure that profile never ends up wired to a
  publicly reachable deployment.

## 7. When to Move On From This Template

This is the simplest of a family of templates (spec section 7). Consider a
Hexagonal/Onion-DDD sibling when you see:

- A module's business rules are complex enough that mixing persistence
  (`UserRepository`) and business logic (`UserService`) in the same class
  makes tests awkward or the class hard to read.
- You need to swap the storage implementation for a module (moving `order`
  history to an event store, say) — not having a port/adapter interface
  (§1) turns into a real cost at that point.
- Cross-module coupling violations (§4) keep slipping through review
  because the team has grown past the point where convention alone holds.
- A module is genuinely becoming its own service (separate ownership,
  different scaling needs) — the boundary you kept clean in §4 is what
  makes that extraction tractable.

Until you hit one of these, don't add layers "just in case" — that's the
complexity this template exists to avoid.

## See Also

- `specs/future/spec_initial.md` — the design spec this template
  implements (kept local, not committed — see `.gitignore`)
- [`scaffolding.md`](scaffolding.md) — generating a new project from this
  template, via the shell script or the Maven archetype
- [`../../README.md`](../../README.md) — setup, running, testing
- [`../business/`](../business/) — domain glossary and business rules
- [`../operation/`](../operation/) — deployment, profiles, monitoring
