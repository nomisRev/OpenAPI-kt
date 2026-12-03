# `type`, `format`, constraints and `default` next to `allOf` are dropped without a diagnostic

**Status:** fixed in `03b7a078` (`default`, also next to a bare `$ref`) and `52b93b25` (`type`, `format`, constraints, and members that only constrain or require next to a `type`), decided on 2026-12-03. Left open: constraints next to an `allOf` of a single `$ref` (`{"allOf": [{"$ref": X}], "minLength": 1}`) are still not in the model, because the schema stays the reference to X and a reference has no constraints (no generated code reads them); a `default` for a component no default is generated for (an object, a map, a class that wraps a value) is reported, not generated; the nullability question below was decided and fixed in `4cb1b791`. Found on 2026-12-03 while comparing the `allOf` merge with oasdiff (`flatten/allof`, commit `079357ff`).
**Confirmed:** typed probes at `1b800531` (models printed from `toModel`, quoted below); corpus counted by a script over the raw documents of `exploration/build/census-2026-11-25`, not by running the generator.
**Stage:** typed (`valueShape`, `resolveAllOf`)
**Impact:** of 1,547 documents: `default` next to `allOf` in 198 schemas of 10 documents (the FastAPI spelling `{"allOf": [{"$ref": Sort}], "default": "asc"}`, mostly on parameters: openaq.local and others); `format` in 4 schemas of 2 documents (cpy.re:peertube `markdown`, shipengine.com `date-time` next to a `$ref` that already says so); `maxLength`, `minLength` or `pattern` in 4 schemas of 3 documents (cpy.re:peertube, shipengine.com, linqr.app). `type` next to `allOf` is in 2,088 schemas of 43 documents and in every one of them it only repeats what the members say: no document has a `type` that contradicts or narrows its members.
**Source spec valid:** yes. Keywords next to `allOf` apply to the same instance as the members (JSON Schema 2020-12 Core §10.2.1.1, from memory, not re-read).

## Symptom

Of the keywords next to `allOf`, `valueShape` (`registry/ReferenceSiblings.kt`) reads `required`, `properties`,
`items`, `additionalProperties` and `enum`; `nullable`, `description` and `title` are read elsewhere. The others are
not read, and nothing is reported. Each line is the property `v` of an object, OpenAPI 3.0.3:

| Schema of `v` | Model today | Correct |
| --- | --- | --- |
| `{"allOf": [{"type": "string"}, {"maxLength": 9}], "default": "own"}` | `String(default = null)` | `default = "own"` |
| `{"allOf": [{"type": "string", "enum": ["asc", "desc"]}], "default": "asc"}` | `Enum(default = null)` | `default = asc` |
| `{"allOf": [{"type": "string", "default": "m"}, {"maxLength": 9}], "default": "own"}` | `default = "m"` | `default = "own"`: the schema's own annotation, not a member's |
| `{"type": "integer", "allOf": [{"type": "number", "minimum": 1}]}` | `Double` | `Long`: only integers are both |
| `{"type": "string", "allOf": [{"type": "integer"}]}` | `Long`, no warning | `Long` with a warning that `type` next to `allOf` is ignored (as `type` next to a `$ref` is, `Registry.useOf`) |
| `{"type": "string", "allOf": [{"type": "object", "properties": {…}}]}` | the object, no warning | the object, with that warning |
| `{"format": "date-time", "allOf": [{"type": "string"}, {"maxLength": 40}]}` | `String` | `DateTime` |
| `{"maxLength": 3, "allOf": [{"type": "string", "maxLength": 40}, {"minLength": 1}]}` | `maxLength = 40` | `maxLength = 3` |
| `{"type": "string", "allOf": [{"maxLength": 5}]}` | `String`, no constraint | `maxLength = 5`: here the member's constraint is lost, the `allOf` is not merged at all |
| `{"type": "object", "allOf": [{"$ref": NullableObject}]}` | nullable | see "Nullability" |

One more row was found while fixing: `{"type": "object", "properties": {"a": …, "b": …}, "allOf": [{"required":
["a"]}]}` left `a` optional. With a `type` next to it, an `allOf` whose members only constrain or require was not
read at all (`compositeTakesPrecedence`).

A `default` next to `allOf: [{"$ref": X}]`, or next to `$ref: X`, is the default of that use of X: the property or
parameter is modelled as X with that default (`ResolvedSchema.Reference.ownDefault`), typed as X, so
`{"allOf": [{"$ref": Sort}], "default": "desc"}` on a required property is `val sorted: Sort = Sort.Desc`
(`ReferenceDefaultSpec` in the renderer). Where it lands follows the two open questions on defaults: an optional
property and an optional query parameter still get `null`.

## Nullability

Read literally, `{"type": "object", "allOf": [{"$ref": NullableObject}]}` does not accept `null`: the schema's own
`type` rejects it. Until `4cb1b791` it was nullable, because only the members were asked. No corpus document has a non-null
`type` next to members that all accept `null`. The 7 schemas where a `type` and nullability meet (plaid.com
`RecurringTransferNullable`, `SimulatedTransferSweep`, `Cause`, `IncomeVerificationPrecheckEmployerAddress`,
`NumbersIBANNullable`; docker.com:engine `Swarm`; rebilly.com `KycDocument.reviewerId`) are decided by their
members or by `nullable: true` next to `allOf`, which is unchanged by this report. For `nullable: true` next to a
`$ref` the generator already reads the intent over the letter (`ReferenceSiblings.nullable`).

oasdiff decides it by the letter (`flatten/allof` `setNullable`, `internal/nullability`): the merged schema accepts
`null` when the holder says `nullable: true`, or when the holder has no `type` and every member accepts `null` with at
least one saying so; "a holder with a type and no nullable rejects null whatever its members say". Without a `type`
next to `allOf` the two agree (probed on 2026-12-03: one nullable `$ref` is nullable, a nullable `$ref` and a
non-nullable object is not, two nullable members are). With a `type` they differed: the generator said nullable,
oasdiff does not. Decided on 2026-12-03 and fixed in `4cb1b791`: the letter. A `type` next to `allOf` that does not
name `null` rejects it, for an inline schema and for a component where it is used (`AllOfTypeNullabilitySpec`);
`nullable: true` or a `type` list with `"null"` next to `allOf` still makes it nullable. Regenerating the 1,548
documents of the census after the fix changed no model file.

Where the generator is knowingly more lenient than oasdiff's reading, and stays so: a `oneOf` with two branches that
accept `null` is nullable (strictly `null` matches two branches, so none); `nullable: true` next to an `enum` without
`null` is nullable (strictly the `enum` excludes it). Both are how documents write "or null".

## Correct final API

The keywords next to `allOf` are one more member of it, the last one:

- `type`, `format` and the constraints merge like a member's. A `type` no member's type has anything in common with
  is ignored with a warning, which keeps such documents generating as they do now.
- `default` is the schema's own and is generated over a member's, without a warning (it overrides, as `description`
  and `title` already do in `resolveMerged`).
- Whether a non-null `type` next to members that all accept `null` makes the schema non-null: undecided. Literal says
  yes; no document depends on it.

## Fix slice

- `valueShape()` is shared with the keywords next to a `$ref` and with `restatesRef`/`onlyRestates`, which decide
  whether an `allOf` stays an alias of its `$ref`. 2,088 corpus schemas write `type` next to `allOf` only to repeat
  it: they have to stay aliases, so a `type` (and `format`, constraints) equal to or wider than the target's has to
  count as restating.
- `default` on a reference needs a place in the model (`Model.Reference` has none). It meets the two open questions
  on defaults: [optional-property-default-dropped](optional-property-default-dropped.md) and
  [parameter-default-sent-on-every-request](parameter-default-sent-on-every-request.md).

## Proof

Typed tests for each row of the table, first failing; a full census before and after, expecting no change in the
generated files of the 43 documents with a `type` next to `allOf` other than the 10 with a `default`.
