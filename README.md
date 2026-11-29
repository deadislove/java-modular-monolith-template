# java-modular-monolith-template

A pragmatic Spring Boot starting point for new projects: **Modular Monolith**
with feature packages, deliberately *without* Clean Architecture or full DDD
layering. It is the Java counterpart to a NestJS modular-monolith template —
see `specs/future/spec_initial.md` for the full design rationale.

Good fit for: new project kickoffs, PoC/demo apps, teams that want some
structure without paying for Clean/Hexagonal/Onion architecture up front.

## Design Principles

- **Simplicity over complexity** — each feature package is a flat
  `Controller → Facade (optional) → Service → Repository → Entity` chain, no
  `domain`/`infrastructure` sub-packages.
- **Modular without microservices** — logical isolation per package, single
  deployable Spring Boot jar.
- **Repository has no port/adapter abstraction** — `UserRepository` /
  `ProductRepository` extend `JpaRepository` directly.

## Project Structure

```
com.davidskyspace.modularmonolith/
├── ModularMonolithApplication.java
├── common/
│   ├── exception/   (GlobalExceptionHandler, ResourceNotFoundException)
│   ├── response/    (ApiResponse, ResponseWrappingAdvice)
│   └── logger/      (LoggerService)
├── config/
│   ├── OpenApiConfig.java
│   └── database/    (DatabaseConfig + per-profile DataSource factories)
└── modules/
    ├── user/        (Controller, Facade, Service, Repository, Entity, dto/)
    └── product/     (Controller, Service, Repository, Entity, dto/ — no Facade)
```

## Creating a New Project From This Template

Two ways to do this — a shell script, or a standard Maven archetype. Full
details, internals, and troubleshooting for both:
[`docs/technical/scaffolding.md`](docs/technical/scaffolding.md).

**Shell script** (more thorough renaming — PascalCase class name, DB name in
Docker Compose too):

```bash
scripts/new-project.sh <target-dir> <new-package> <new-artifact-id>

# example
scripts/new-project.sh ../inventory-service com.acme.inventory inventory-service
```

Pass `--dry-run` to preview the changes first. The generated project drops
`specs/`, `scripts/`, and `archetype/` (template-authoring-only) but keeps
`.github/` (CI, CodeQL, Dependabot) and `docs/`.

**Maven archetype** (standard `mvn archetype:generate` workflow — install it
locally once, then generate):

```bash
cd archetype && mvn install && cd ..

mvn archetype:generate \
  -DarchetypeGroupId=com.davidskyspace \
  -DarchetypeArtifactId=java-modular-monolith-archetype \
  -DarchetypeVersion=0.0.1-SNAPSHOT \
  -DgroupId=com.acme.inventory \
  -DartifactId=inventory-service \
  -Dversion=0.0.1-SNAPSHOT \
  -Dpackage=com.acme.inventory \
  -DinteractiveMode=false
```

## Documentation

See [`docs/`](docs/) for business domain know-how, technical decisions, and
operational runbooks as the project grows.

## Requirements

- Java 21
- Maven 3.9+
- Docker (only needed for the MySQL/PostgreSQL profiles and their
  Testcontainers-based integration tests)

## Running the App

Default profile is `h2` (in-memory, zero setup):

```bash
mvn spring-boot:run
```

Other profiles:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

For `mysql`/`postgres`, provide connection details via env vars
(`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`) or just use
the matching Docker Compose file below, which wires a local database for you.

Once running:

- Swagger UI: http://localhost:8080/swagger-ui.html
- Health check: http://localhost:8080/actuator/health
- H2 console (h2 profile only): http://localhost:8080/h2-console

## Running with Docker Compose

```bash
docker compose -f docker-compose.h2.yml up           # app only, embedded H2
docker compose -f docker-compose.mysql.yml up         # app + MySQL
docker compose -f docker-compose.postgresql.yml up    # app + PostgreSQL
```

## API Overview

Every response is wrapped as `{ success, message, data, timestamp }` by
`ResponseWrappingAdvice`.

| Method | Path              | Description      |
| ------ | ----------------- | ----------------- |
| GET    | /api/users         | List users        |
| GET    | /api/users/{id}    | Get a user         |
| POST   | /api/users         | Create a user      |
| PUT    | /api/users/{id}    | Update a user      |
| DELETE | /api/users/{id}    | Delete a user      |
| GET    | /api/products      | List products      |
| GET    | /api/products/{id} | Get a product      |
| POST   | /api/products      | Create a product   |
| PUT    | /api/products/{id} | Update a product   |
| DELETE | /api/products/{id} | Delete a product   |

## Testing

```bash
mvn test       # unit tests + smoke test (h2 profile)
mvn verify     # also runs Testcontainers integration tests for mysql/postgres (needs Docker)
```

- `ModularMonolithApplicationTests` — smoke test hitting `/actuator/health`
- `UserServiceTest` / `ProductServiceTest` — Mockito unit tests against the
  `*Repository` interfaces
- `MysqlDataSourceIntegrationTest` / `PostgresDataSourceIntegrationTest` —
  spin up real MySQL/PostgreSQL containers via Testcontainers and verify the
  matching `*DataSourceConfig` factory actually connects and persists data

## License

[MIT](LICENSE) © 2026 Ta-Wei Lin

See [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md), [CONTRIBUTING.md](CONTRIBUTING.md),
and [SECURITY.md](SECURITY.md) for community and security policies.

Contact: [Ta-Wei Lin — LinkedIn](https://www.linkedin.com/in/da-wei-lin-689a35107/)
