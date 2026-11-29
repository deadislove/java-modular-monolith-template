# Scaffolding a New Project From This Template

There are two ways to turn this template into a new, real project. Both
produce a working Spring Boot app with the same `common/`/`config/`/`modules/`
structure — they differ in *how* you invoke them and in a couple of details
around renaming. Use the comparison in §3 to pick one.

## 1. `scripts/new-project.sh` (shell script)

### Prerequisites

- `bash`, `rsync`, `perl` — all preinstalled on macOS and most Linux
  distributions. No Maven build step needed to use the script itself (it
  only copies/renames files; it doesn't invoke Maven).

### Usage

```bash
scripts/new-project.sh <target-dir> <new-package> <new-artifact-id> [--dry-run]
```

| Argument | Format | Example |
| --- | --- | --- |
| `target-dir` | Any path, must **not** already exist | `../inventory-service` |
| `new-package` | Dotted lowercase Java package, 2+ segments | `com.acme.inventory` |
| `new-artifact-id` | kebab-case | `inventory-service` |

```bash
# Preview what would happen, without creating anything
scripts/new-project.sh ../inventory-service com.acme.inventory inventory-service --dry-run

# Actually create it
scripts/new-project.sh ../inventory-service com.acme.inventory inventory-service
cd ../inventory-service
mvn verify
```

The script validates both the package and artifact-id format and refuses to
run if `target-dir` already exists (it never overwrites).

### What It Does, Step by Step

1. `rsync`-copies this repo into `target-dir`, excluding `.git`, `target`,
   `logs`, `specs`, `.claude`, `.DS_Store`, `scripts`, and `archetype` (the
   last two are template-authoring tools, not something a generated project
   needs).
2. Moves `src/main/java/com/davidskyspace/modularmonolith` (and the matching
   `src/test/java` path) to the new package path.
3. Renames `ModularMonolithApplication.java` → `<Prefix>Application.java`
   and `ModularMonolithApplicationTests.java` → `<Prefix>ApplicationTests.java`,
   where `<Prefix>` is the PascalCase form of your artifact id (e.g.
   `inventory-service` → `InventoryService`, so you get
   `InventoryServiceApplication`).
4. Rewrites every remaining text file in the copied tree, in this order:
   - the dotted package `com.davidskyspace.modularmonolith` → your new package
   - the bare groupId `com.davidskyspace` → your new package (this is what
     fixes `pom.xml`'s `<groupId>`, which doesn't contain the `.modularmonolith`
     suffix)
   - the artifact id `java-modular-monolith-template` → your new artifact id
     (this also fixes the Swagger title in `OpenApiConfig.java`, since it
     contains that exact string)
   - the class name `ModularMonolithApplication` → `<Prefix>Application`
     (a plain substring replace — it also correctly turns
     `ModularMonolithApplicationTests` into `<Prefix>ApplicationTests`,
     since the latter is the former plus a `Tests` suffix)
   - the standalone word `modularmonolith` (lowercase, used as the default
     DB/schema name in `application-h2.yml`, `application-mysql.yml`,
     `application-postgres.yml`, and both `docker-compose.mysql.yml`/
     `docker-compose.postgresql.yml`) → a sanitized version of your artifact
     id with dashes stripped, e.g. `inventory-service` → `inventoryservice`

### Troubleshooting

- **"target directory already exists"** — the script refuses to overwrite.
  Pick a different path or remove the existing one yourself first.
- **"new-package must be a dotted lowercase package"** — needs at least two
  lowercase dot-separated segments (`a.b`), no uppercase, no leading digits.
- **"new-artifact-id must be kebab-case"** — lowercase letters, digits, and
  hyphens only, must start with a letter.
- If you ever see a leftover `com.davidskyspace` or `modularmonolith` string
  after running the script, check whether it's inside a *binary* file or a
  path the script doesn't scan (it scans every file under `target-dir`
  except `.git`) — open an issue/PR against the template if you find one.

## 2. Maven Archetype (`archetype/`)

This is the Maven-native equivalent: instead of a shell script, you run the
standard `mvn archetype:generate` command that any Java developer already
knows. It lives in `archetype/` as a **separate, standalone Maven project**
(packaging `maven-archetype`) — it is not a module of the root `pom.xml`,
so it has to be built once before you can use it.

### Prerequisites

- Maven 3.9+, a JDK (same as the main project)
- The archetype must be installed to your local repository first (it isn't
  published anywhere) — this is a one-time step per machine:

  ```bash
  cd archetype
  mvn install
  cd ..
  ```

### Usage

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

Omit `-DinteractiveMode=false` (and the `-D` properties besides the
archetype coordinates) to get Maven's interactive prompts instead. This
generates a new directory named after `-DartifactId` in your current
working directory — run it from wherever you want the new project's parent
folder to be.

### What It Does Differently From the Shell Script

The archetype's `archetype-resources/` are generated from the exact same
source tree as the shell script copies from (kept in sync by regenerating
them from `src/` — see "Keeping the Archetype in Sync" below), so the
*code* is identical. Where they differ:

| | `scripts/new-project.sh` | Maven archetype |
| --- | --- | --- |
| Invocation | custom shell script | standard `mvn archetype:generate` |
| Main class name | `<Prefix>Application` (PascalCase from artifact id) | always `Application` (Maven archetypes can't safely derive a PascalCase identifier from an arbitrary artifactId — see note below) |
| Default DB name | artifact id with dashes stripped (`inventory-service` → `inventoryservice`) | artifact id used as-is (`inventory-service`) in `application-h2/mysql/postgres.yml`'s default value — **not** re-templated in `docker-compose.mysql.yml`/`docker-compose.postgresql.yml`, which keep the literal `modularmonolith` default |
| `.github/`, `docs/` | copied, unmodified | copied, unmodified |
| `specs/` | excluded | excluded (never part of `archetype-resources/`) |

The main-class naming difference is a deliberate Maven Archetype convention,
not an oversight: archetype file *names* can be templated with literal
placeholders like `__rootArtifactId__`, but that performs a raw string
substitution into the filename — an artifactId with a hyphen in it
(`inventory-service`) would produce an invalid Java identifier
(`inventory-serviceApplication`), so this archetype (like most real-world
Spring Boot archetypes) keeps the class name fixed as `Application`/
`ApplicationTests` instead.

### Keeping the Archetype in Sync

`archetype/src/main/resources/archetype-resources/src/{main,test}/java/`
is generated from this repo's real `src/{main,test}/java/com/davidskyspace/modularmonolith/`
tree by stripping the base package and swapping in Velocity's `${package}`
token (and renaming the `ModularMonolithApplication`/`...Tests` classes to
`Application`/`ApplicationTests`). If you change anything under `modules/`,
`common/`, or `config/` in the real source tree, regenerate the archetype's
copy the same way rather than hand-editing it out of sync — see the git
history of `archetype/` for the exact commands used to build it the first
time.

### A Note on Velocity and `${...}` Syntax

The archetype's filtered templates (`pom.xml`, `README.md`,
`src/main/java/**`, `src/test/java/**`, `src/main/resources/**/*.yml`,
`src/main/resources/**/*.xml`) are rendered through Apache Velocity, which
also uses `${...}` syntax. Two things to know if you ever edit these
templates:

1. `${NAME:default}` — the colon-default syntax used by Spring property
   placeholders (e.g. `${DB_HOST:localhost}` in `application-mysql.yml`) is
   **not valid Velocity syntax** and will fail the whole generation with a
   parse error. Every such placeholder in this archetype is escaped as
   `${symbol_dollar}{DB_HOST:localhost}` (with `#set( $symbol_dollar = '$' )`
   at the top of the file) so Velocity emits a literal `$` instead of trying
   to parse what follows.
2. A literal `##` anywhere in a filtered template (e.g. a Markdown `##
   Heading`) is a Velocity **line comment** and gets silently stripped. This
   template's `README.md` escapes every Markdown heading as
   `${symbol_pound}${symbol_pound} Heading` (with `#set( $symbol_pound = '#' )`
   at the top) for the same reason.

Both of these are standard, well-known pitfalls when writing Maven
archetypes for Spring Boot projects — not something specific to this repo.

## 3. Which One Should I Use?

- **Just want a new project fast, don't care about Maven archetype
  mechanics** → `scripts/new-project.sh`. More thorough renaming (PascalCase
  class name, DB name in Docker Compose too).
- **Want the standard Maven workflow, or you're scripting project creation
  from a CI/tooling pipeline that already expects `archetype:generate`** →
  the Maven archetype.

Either way, re-read [`README.md`](../../README.md) in the generated project
and [`technical/README.md`](README.md) §6 ("Known Trade-offs") before
treating the result as more than a starting point.
