# `properties` next to `oneOf` / `anyOf` are dropped when the branches are real schemas

**Status:** open, not yet decided; belongs with the union work (`design-deterministic-union-deserializers`)
**Confirmed:** 2026-11-17, code trace and the generated wealthreader.com client (branch openapi-3.2-streaming); found
with `allof-sibling-properties-dropped`
**Stage:** typed (silent wrong output)
**Impact:** 148 schemas have `properties` next to `oneOf` (28) or `anyOf` (120). 99 have only `required` /
`minProperties` branches and are handled (`hasOnlyConstraintBranches`: the object is generated, with a warning that
"at least one of" is not enforced). 49 have real branches; most are GitHub request bodies (`check-runs`, 40 in 20 documents), which are
generated as the object of the properties with a warning since `16e9a9d7`
(`inline-request-body-composite-members-dropped`): fixing this issue lets them be the union. Confirmed on a component: wealthreader.com
`entity-data` [499e4994bdbdf52b6994]; snyk.io `results/items` has the shape but was not generated.
**Source spec valid:** yes: a value validates against the keywords next to `oneOf` and against one branch.

## Symptom

```yaml
entity-data:
  required: [success, user_information, statistics]
  properties: { payload: {}, statistics: {}, success: {} }
  anyOf:
    - properties: { portfolios: {} }
    - properties: { accounts: {} }
    - properties: { cards: {} }
    - properties: { properties: {} }
```

is generated as a sealed interface of `One(portfolios)`, `Two(accounts)`, `Three(cards)`, `Four(properties)`.
`payload`, `statistics` and `success` are in no case.

## Root cause

`OneOfPlugin` / `AnyOfPlugin` pass only the branches to `buildOneOf` / `buildAnyOf` (`transformers/Union.kt:34-72`),
which read the branches, the discriminator, the description and the title.

## To decide

The keywords next to the union apply to every branch: each case is `allOf: [siblings, branch]`, and the shared
properties can be members of the sealed interface, as for a discriminated base.
