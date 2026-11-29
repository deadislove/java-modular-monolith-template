# Operation

Procedures for running and supporting the service once it's deployed. For
*why* the system behaves a certain way, see [`technical/`](../technical/).
For vulnerability reporting, see [`SECURITY.md`](../../SECURITY.md) at the
repo root, not here.

This template doesn't ship a real deployment target (no Kubernetes
manifests, no cloud infra) — the sections below separate what actually
exists in this repo today from what you still need to define once this
runs somewhere real.

## What Exists Today

- **CI**: `.github/workflows/ci.yml` runs `mvn verify` (unit tests + the
  Testcontainers-backed MySQL/PostgreSQL integration tests) on every push
  and PR to `main`. `codeql.yml` runs a weekly + per-PR SAST scan.
  `dependabot.yml` opens weekly PRs for outdated Maven/Action dependencies.
- **Environments / profiles** — `spring.profiles.active` selects the
  database, and each has a matching Compose file:

  | Profile    | Config file                  | Compose file                      | Notes                         |
  | ---------- | ----------------------------- | ---------------------------------- | ------------------------------ |
  | `h2`       | `application-h2.yml`           | `docker-compose.h2.yml`             | Default. In-memory, no external DB, data lost on restart. |
  | `mysql`    | `application-mysql.yml`        | `docker-compose.mysql.yml`          | Reads `DB_HOST`/`DB_PORT`/`DB_NAME`/`DB_USERNAME`/`DB_PASSWORD` env vars. |
  | `postgres` | `application-postgres.yml`     | `docker-compose.postgresql.yml`     | Same env var contract as mysql. |

- **Health check**: `/actuator/health` is exposed (see `application.yml`'s
  `management.endpoints.web.exposure.include`). It reflects whether the app
  started and the `DataSource` is reachable — it does **not** check anything
  business-specific (no custom `HealthIndicator` exists yet).
- **Logs**: `logback-spring.xml` writes to console and to
  `logs/application.log`, rolling daily to `logs/application-YYYY-MM-DD.log`
  with 30 days of history (`TimeBasedRollingPolicy`, `maxHistory: 30`). This
  directory is gitignored — it's local/container filesystem state, not
  something to commit or expect to persist across container restarts unless
  you mount a volume for it.
- **Docker**: `Dockerfile` is a two-stage build (Maven build → JRE runtime).
  Each `docker-compose.*.yml` builds that image and wires it to the matching
  database, with a healthcheck gating app startup on the DB being ready.
- **Project scaffolding**: `scripts/new-project.sh` and the `archetype/`
  folder both generate a new, independent project from this template — see
  below for how to run each.

## Scaffolding a New Project (`scripts/new-project.sh` and `archetype/`)

Full internals and troubleshooting live in
[`../technical/scaffolding.md`](../technical/scaffolding.md) — this section
is the quick "how do I actually run it" version.

### Option A: `scripts/new-project.sh` (shell script, no setup required)

```bash
scripts/new-project.sh <target-dir> <new-package> <new-artifact-id>

# example
scripts/new-project.sh ../inventory-service com.acme.inventory inventory-service
```

Copies this repo into `<target-dir>` and renames the Java package, the
Spring Boot application class, the Maven `groupId`/`artifactId`, and the
default database name to match. Add `--dry-run` to preview first. Nothing
to install — just run it from the repo root.

### Option B: the `archetype/` folder (Maven-native, one-time setup)

`archetype/` is **not** part of this app — it's a separate, standalone
Maven project (packaging `maven-archetype`) that packages this template as
a reusable generator. It only has to be installed to your local Maven
repository once per machine:

```bash
cd archetype
mvn install
cd ..
```

After that one-time install, generate a new project from *anywhere* with:

```bash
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

This creates a new `inventory-service/` directory (named after
`-DartifactId`) in whichever directory you ran the command from. Drop
`-DinteractiveMode=false` and the other `-D` properties (besides the three
`Darchetype*` coordinates) to get Maven's interactive prompts instead.

Re-run `mvn install` inside `archetype/` any time the template's own source
changes and you want the archetype to pick up those changes before
generating again — it does **not** auto-update.

### Which one to run

Default to **Option A** unless you specifically want the standard Maven
workflow (e.g. scripting generation from a CI pipeline that already expects
`archetype:generate`). Option A does more thorough renaming (see
`../technical/scaffolding.md` §3 for the exact differences).

## What's Still a Placeholder (fill in before real traffic)

- **Deployment target & rollback.** There is no CD step — CI builds and
  tests, nothing deploys automatically. Decide and document: where does the
  jar/image actually run, how does a release get promoted, how do you roll
  back a bad deploy.
- **Monitoring & alerting.** `/actuator/health` is a liveness signal, not an
  SLO. There are no dashboards, no alert thresholds, no latency/error-rate
  tracking configured. If you add `spring-boot-starter-actuator`'s metrics
  export (e.g. to Prometheus) or a APM agent, document the dashboard links
  and alert thresholds here once they exist — don't invent numbers before
  there's real traffic to base them on.
- **Runbooks.** Write these as failures actually happen, not speculatively.
  A reasonable starting shape per failure mode:
  > **Symptom** → **Likely cause** → **Check this first** → **Fix / mitigate** → **Who to loop in**
- **Incident response.** No on-call rotation or escalation path is defined
  by this template — there's no team yet to define one for. Once there is,
  record: who gets paged, the escalation path, and where postmortems get
  written up.
- **Secrets management.** The `mysql`/`postgres` profiles currently take
  credentials from plain environment variables (see `DB_USERNAME`/
  `DB_PASSWORD` defaults in `application-mysql.yml`/`application-postgres.yml`
  and in the Compose files). That's fine for local dev; replace with a real
  secrets manager before any non-local deployment — don't commit real
  credentials into `docker-compose.*.yml` or any `application-*.yml`.

## Quick Reference

```bash
# Run locally against the default (h2) profile
mvn spring-boot:run

# Run locally against MySQL/Postgres via Docker Compose
docker compose -f docker-compose.mysql.yml up
docker compose -f docker-compose.postgresql.yml up

# Full verification before shipping a change
mvn verify   # needs a local Docker daemon for the DB integration tests
```
