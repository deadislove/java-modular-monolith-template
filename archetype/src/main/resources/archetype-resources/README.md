#set( $symbol_pound = '#' )
# ${artifactId}

A Modular Monolith service generated from `java-modular-monolith-template`:
feature packages, deliberately *without* Clean Architecture or full DDD
layering. See [`docs/technical/`](docs/technical/) for the architecture
philosophy, diagrams, and the checklist for adding a new feature package.

${symbol_pound}${symbol_pound} Project Structure

```
${package}/
├── Application.java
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

${symbol_pound}${symbol_pound} Documentation

See [`docs/`](docs/) for business domain know-how, technical decisions, and
operational runbooks as this project grows.

${symbol_pound}${symbol_pound} Requirements

- Java 21
- Maven 3.9+
- Docker (only needed for the MySQL/PostgreSQL profiles and their
  Testcontainers-based integration tests)

${symbol_pound}${symbol_pound} Running the App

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

${symbol_pound}${symbol_pound} Running with Docker Compose

```bash
docker compose -f docker-compose.h2.yml up           # app only, embedded H2
docker compose -f docker-compose.mysql.yml up         # app + MySQL
docker compose -f docker-compose.postgresql.yml up    # app + PostgreSQL
```

${symbol_pound}${symbol_pound} API Overview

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

${symbol_pound}${symbol_pound} Testing

```bash
mvn test       # unit tests + smoke test (h2 profile)
mvn verify     # also runs Testcontainers integration tests for mysql/postgres (needs Docker)
```

- `ApplicationTests` — smoke test hitting `/actuator/health`
- `UserServiceTest` / `ProductServiceTest` — Mockito unit tests against the
  `*Repository` interfaces
- `MysqlDataSourceIntegrationTest` / `PostgresDataSourceIntegrationTest` —
  spin up real MySQL/PostgreSQL containers via Testcontainers and verify the
  matching `*DataSourceConfig` factory actually connects and persists data

${symbol_pound}${symbol_pound} License

See [LICENSE](LICENSE), [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md),
[CONTRIBUTING.md](CONTRIBUTING.md), and [SECURITY.md](SECURITY.md) —
carried over from the template and worth reviewing/updating (author,
contact, license choice) for this project specifically.
