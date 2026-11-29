# Contributing to java-modular-monolith-template

Thanks for your interest in contributing. This project is a template, so
contributions should keep its core goal in mind: **simplicity over
complexity**. See `specs/future/spec_initial.md` for the design rationale
before proposing architectural changes.

## Code of Conduct

This project follows the [Code of Conduct](CODE_OF_CONDUCT.md). By
participating, you agree to uphold it.

## How to Contribute

### Reporting Bugs

Open an issue with:

- A clear, descriptive title
- Steps to reproduce
- Expected vs. actual behavior
- Environment details (Java version, build profile used — `h2`/`mysql`/`postgres`)

### Suggesting Enhancements

Open an issue describing the use case and why it fits this template's
"PoC → PMF" positioning (see section 1 of the spec). Proposals that add
significant architectural weight (e.g. reintroducing Clean Architecture
layers) are likely out of scope — that's what the Hexagonal/Onion template
siblings are for.

### Pull Requests

1. Fork the repository and create a branch from `main`.
2. Keep each feature package (`modules/<name>`) self-contained: Controller →
   Facade (optional) → Service → Repository → Entity, with no `domain`/
   `infrastructure` sub-packages.
3. Add or update tests:
   - Unit tests with Mockito for `*Service` classes
   - A smoke test if you add a new top-level endpoint
   - If you touch `config/database`, add/update the relevant Testcontainers
     integration test
4. Make sure the build passes:
   ```bash
   mvn verify
   ```
   (Testcontainers-based tests require a local Docker daemon.)
5. Open a PR describing what changed and why. Link any related issue.

### Commit Messages

Use clear, imperative commit messages (e.g. `Add product stock validation`,
not `fixed stuff`).

## Development Setup

```bash
mvn spring-boot:run                      # runs with the h2 profile (default)
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

See `README.md` for full setup instructions, including Docker Compose usage.

## Questions

Reach out to the maintainer, Ta-Wei Lin, via
[LinkedIn](https://www.linkedin.com/in/da-wei-lin-689a35107/).
