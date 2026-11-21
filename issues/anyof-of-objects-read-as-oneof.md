# `anyOf` of objects is read as `oneOf`

**Status:** fixed in `a7f18113` (decided 2026-11-21). Found in `review-allof-oneof-anyof-2026-11-21.md`.
**Stage:** typed (wrong output, no warning)
**Impact:** 244 schemas in 39 of 1,548 documents are generated differently (github.com, stripe.com, telegram.org,
adyen.com, mist.com, ...). They generated and compiled before.
**Source spec valid:** yes

## Symptom

A value validates against `anyOf` when it validates against one branch or more:

```json
"Source": { "anyOf": [
  { "type": "object", "required": ["number"], "properties": { "number": { "type": "string" } } },
  { "type": "object", "required": ["iban"],   "properties": { "iban":   { "type": "string" } } }
] }
```

admits `{"number": "4242", "iban": "BE68"}`, which a `oneOf` of the same branches does not. It was generated as the
sealed union of a `oneOf`. Such a value selected the first case whose key it has, and that case does not know the
properties of the other: the unknown key is refused (by the default `Json`, and by Ktor's `json()`), and a `Json`
that ignores unknown keys drops the property.

## Decided

Staying with what the specification says comes first (decided by the user, 2026-11-21): object branches that can
both hold for one value are one type with the properties of each.

```kotlin
public data class Source(
  public val number: String? = null,
  public val iban: String? = null,
)
```

- A property is required when every one of the branches requires it.
- A property the branches declare differently is what either declares (`value: String` and `value: Double` is a
  union of the two); enums that differ only in their values are one enum of them all.
- A warning names the branches, with the category `anyof-combined`, and says to declare `oneOf` where a value is
  only ever one of them.

Branches stay the cases of a union, as for a `oneOf`:

- where no value is both: a required property with other `enum` / `const` values, or of another type;
- where the `anyOf` has a `discriminator`, which says that one branch holds;
- where a branch is closed (`additionalProperties: false`): a value that is also another branch has only the
  properties it declares, so either case reads it whole (github.com's protection rules as a component);
- where a branch is no object with properties of its own: a primitive, an array, a free-form object (the
  `{$ref: X} | {type: object}` of microsoft.com:graph), a union.

`anyOf: [string, A, B]` is the union of the string and the one object of `A` and `B`.

## What it costs

A document that writes `anyOf` where it means `oneOf` loses its cases. github.com's `issue-event-for-issue` and
`timeline-issue-events` list 15 to 20 event schemas, open objects whose `event` is a plain string: each is one class
now (`TimelineIssueEvents` has 43 properties), and the classes of the single events are no longer generated. A
setting or an overlay that reads such an `anyOf` as `oneOf` is for later.

## Proof

- Typed: `AnyOfCombinedSpec` (13 tests), and the `anyOf` tests of `UnionSiblingPropertiesSpec` and
  `UnionDecisionSpec`.
- Renderer: the golden `client/anyof-combined` with `AnyOfCombinedRuntimeTest`, which reads a value of both branches
  whole and writes it back; `EntityData` of `client/union-sibling-properties`.
- Census 2026-11-21: no document changes outcome (8 compile timeouts under load pass when run again). 244 warnings
  of the category in 39 documents. The warnings for cases that admit the same values go from 384 to 172: more than
  half of them were such `anyOf`s.
- Integration clients: 9 files change (github.com 7, openai 1, and the example round-trip baseline of github.com:
  16 findings more for the event schemas without a class, 1 less).
