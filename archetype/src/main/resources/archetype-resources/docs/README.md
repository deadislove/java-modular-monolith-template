# Documentation

Living documentation for projects built from this template, split into three
areas so domain knowledge, technical decisions, and operational procedures
don't get tangled together.

| Folder | Answers | Start here for |
| --- | --- | --- |
| [`business/`](business/) | *What does this mean to the business, and why does this rule exist?* | Domain glossary, business rules, actors, use cases |
| [`technical/`](technical/) | *Why is the code structured this way, and what do I need to know before changing it?* | Architecture philosophy, ASCII diagrams, module-coupling rules, a checklist for adding a new feature package, known trade-offs |
| [`operation/`](operation/) | *How do I run, deploy, and support this?* | Profiles/environments, CI, logging, what's real vs. still a placeholder |

New to this codebase: read `technical/README.md` sections 1–3 first. The
architecture philosophy and the two diagrams explain why `modules/user` and
`modules/product` are structured the way they are.

Adding a new feature package: `technical/README.md` §5 is a step-by-step
checklist; §4 covers the one coupling rule that keeps modules independently
extractable later.

Update each subfolder's `README.md` as the project's actual domain,
architecture, and operational reality diverge from what's written here.
This `docs/` tree is copied as-is whether you scaffold a new project via
`scripts/new-project.sh` or the Maven archetype in `archetype/` — see
[`technical/scaffolding.md`](technical/scaffolding.md) for how either one
works.
