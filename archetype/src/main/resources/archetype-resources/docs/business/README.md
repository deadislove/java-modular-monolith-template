# Business Domain Know-How

This is where the *why* lives — the knowledge a new engineer needs before
they can reason about what `modules/user` or `modules/product` are actually
for. If it's about how the code is structured, it belongs in
[`technical/`](../technical/) instead. If it's about running/deploying, see
[`operation/`](../operation/).

The rule of thumb: if you'd explain it to a new PM the same way you'd
explain it to a new engineer, it's a business doc. If you'd only explain it
to the engineer, it's technical.

## Suggested Structure

### Glossary

Domain terms and how they map to code, so "what does X mean here" has one
answer instead of five tribal ones. Worked example from what's actually in
this template today:

| Term      | Meaning in this system                                   | Maps to            |
| --------- | ---------------------------------------------------------- | ------------------ |
| User      | An account identified by a unique `username` and `email`.    | `UserEntity`       |
| Product   | A sellable item with a `price` and a `stock` count.           | `ProductEntity`    |

As real domain concepts get added (e.g. `Order`, `Customer`,
`Subscription`), add a row per concept — especially when the plain-English
meaning and the code's modeling of it could plausibly diverge (e.g. does
"stock" mean "currently available" or "total ever produced"?).

### Business Rules

Invariants and policies that aren't obvious from skimming the code, or that
explain *why* a validation exists. Worked example, sourced from the actual
constraints in `modules/`:

- A product's `price` must be positive and `stock` cannot be negative
  (`CreateProductRequest`/`UpdateProductRequest` — `@Positive`,
  `@PositiveOrZero`). Record here *why*, once there is a why beyond "it's a
  sane default" — e.g. if stock is later allowed to go negative for
  backorder support, that's a business decision worth a dated entry, not a
  silent validation change.
- A user's `email` must be syntactically valid and both `username`/`email`
  are required on create and update (`@NotBlank`, `@Email`). There's no
  uniqueness-conflict business rule documented yet (the DB enforces
  `unique = true` on both columns, but there's no defined product behavior
  for "what should the user see when they collide" — that's a real gap to
  fill in before this goes further than a demo).

### Actors & Stakeholders

Who uses the system, and who owns which decision. This template ships with
no authentication (see `docs/technical/README.md` §6), so today there is
exactly one implicit actor: an unauthenticated API caller with full access
to every endpoint. Replace this section as soon as real actors exist — e.g.:

- Who can create/delete a `Product`? (today: anyone who can reach the API)
- Who owns pricing decisions? Inventory decisions?

### Use Cases / User Flows

The scenarios each feature package exists to serve — written as flows, not
endpoint lists (the endpoint list already lives in the root `README.md`).
Example shape for a future `order` module:

> **Place an order**: customer selects a product → system checks `stock` →
> on success, decrements stock and creates an order record → on failure
> (insufficient stock), customer sees an error and the order is not created.

## How to Use This Folder

- Keep entries short and **dated** (`2026-11-29: ...`) — business rules
  change, and knowing *when* a rule was true matters as much as the rule
  itself.
- Link to the relevant `modules/<name>` package and, where useful, to the
  specific DTO/validation annotation that encodes the rule.
- When a business rule and the code visibly disagree, that's a bug report,
  not a docs problem — fix the code or fix the doc, don't let them drift.
