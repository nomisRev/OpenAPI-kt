# A `default` or `enum` value that does not match the declared `type` aborts generation

**Status:** partly addressed in `f39eb298`: a string that reads as the declared type (`"7"`, `"true"`) is accepted with a warning (510 such values in the census), and rejections now name the schema location. Still open: values that cannot be read as the declared type (`inf`, `BASIC`, `current`) abort the whole document — 12 documents in the 2026-11-14 re-run.
**Confirmed:** census 2026-11-14 (branch openapi-3.2-streaming)
**Stage:** typed
**Impact:** 11 of 1,547 documents — 8 by `default` (openai 1.2.0, graphhopper, motaword, gov.bc.ca news, botify, paypi, vtex x2), 3 by `enum` (googleapis cloudidentity, visualstudio, probely)
**Source spec valid:** no — all 11 are OAS 3.0.x and each offending value contradicts its schema's `type`

## Status on 2026-11-22

Still reproduces for the open rest: every reduced spec with a value that cannot be read as the declared type fails at typed (run on 2026-11-22); the control `{type: integer, default: "7"}` passes with the warning of `f39eb298` and compiles. In the census of 2026-11-22 (`exploration/build/census-2026-11-22-exact`, commit `5e51e36d`) 13 documents stop on it: 10 by `default`, 3 by `enum`.

What the earlier fix missed: `f39eb298` reads a string that parses as the declared type and warns. A value that does not parse still goes to `requireNotNull` in the same function (`Primitive.kt:127-129`) and to `mismatch` (`Enum.kt:168-169`), and the exception leaves `toApiTree`. The messages name the location now (`Default value "inf" at POST /posts.RouteBody.value is not a Integer.`); the document still stops.

Documents that fail on it now:

- by `default` (10): openai.com [9c5067bebc6dd5736296], graphhopper.com [f099a6c66320e9be8695], motaword.com [7ab666d20e8d3f3df9ea], ritekit.com [2e1feb4899db4391da92] (new), stoplight.io [a34485b0e3aee8e63040] (new), gov.bc.ca:news [604ac133531b6f2d6348], vtex.local:Price-Simulations [bfd09d72d08e3acf1da1], vtex.local:Customer-Credit-API [e2ab914b8f4db862046f], botify.com [bfe154ad4acd41bea54b], paypi.dev [dae0e5926d82a364d7cd]. All OpenAPI 3.0.x, all wrong, all readable: the property or parameter can be generated without a default.
- by `enum` (3): googleapis.com:cloudidentity [5fbb1d65026411989b34], visualstudio.com [b4364fa718a3655c5950], probely.com [e4fd363fe7102f41fa87]. One more contains the construct and stops earlier on something else: gov.bc.ca:jobposting [9f0fc369baad2493ee6a] (inferred to stop here next, not run).

New since the first report:

- Two shapes of a wrong `default`: an empty string on a boolean (stoplight.io) and the string `"1"` on a boolean (ritekit.com).
- The three `enum` documents want three different readings, so the recommendation under "Correct final API" ("trust the `enum`") is right for one of them only. See "The three enum documents" below. This needs a decision.
- A correction: in googleapis.com:cloudidentity the declaration `{type: integer, enum: ["BASIC","FULL"]}` is on the query parameter `pageSize` of `GET /v1beta1/{parent}/memberships`, not on `view` as the table below says. The enum belongs to another parameter (`view`); a page size is an integer, so there the `type` is right and the `enum` is the mistake.
- A related message this report does not cover: an array as the `default` of an integer (`Multiple default values not supported for Integer at …`, `Primitive.kt:146`), 1 document, gov.bc.ca:jobposting: `issues/default-array-on-scalar.md`.

The line references under "Root cause" and "Fix slice" are the current ones. The subsection on the parser storing strings describes the state before `issues/enum-and-default-values-stored-as-strings.md` was fixed: typed now sees `JsonElement` values (`schema.default` is matched as `JsonNull` / `JsonPrimitive` / `JsonArray`, `Primitive.kt:110-118`).

## Symptom

```
IllegalArgumentException: Default value inf is not a Integer.
IllegalArgumentException: Default value  is not a Integer.
IllegalArgumentException: Default value 1 is not a Boolean.
IllegalArgumentException: Enum value BASIC is not a Integer.
```

No operation, schema name or JSON pointer. The whole document fails on one annotation.

## Minimal reproducer

`<scratchpad>/repro/default-not-of-type-inf.json`

```json
{
  "openapi": "3.0.3",
  "info": { "title": "Repro", "version": "1" },
  "paths": { "/posts": { "post": {
    "parameters": [{ "name": "count", "in": "query", "schema": { "type": "integer" } }],
    "requestBody": { "content": { "application/json": { "schema": { "type": "object",
      "properties": { "max_tokens": { "type": "integer", "default": "inf" } } } } } },
    "responses": { "204": { "description": "ok" } }
  } } }
}
```

Observed: `worker exit=1 ... typed fail ... java.lang.IllegalArgumentException: Default value inf is not a Integer.`

Same skeleton, other values (files in `<scratchpad>/repro/`):

| File | Schema | Result |
| --- | --- | --- |
| `default-not-of-type-empty.json` | `{type: integer, format: int32, default: ""}` | `Default value  is not a Integer.` |
| `default-not-of-type-boolean.json` | `{type: boolean, default: 1}` | `Default value 1 is not a Boolean.` |
| `default-not-of-type-int64-overflow.json` | `{type: integer, format: int64, default: 9223372036854776000}` | `Default value 9223372036854776000 is not a Integer.` |
| `enum-not-of-type.json` | `{type: integer, enum: ["BASIC", "FULL"]}` | `Enum value BASIC is not a Integer.` |
| `default-wrong-json-type-accepted.json` | `{type: integer, default: "7"}` and `{type: string, default: 5}` | **passes**: generates `count: Long? = 7L` |
| `default-valid.json` | `{type: integer, format: int32, default: 10}` | passes: `count: Int? = 10` |

Run on 2026-11-22, `<scratchpad>/repro/typed/` (same skeleton; all but the control: `worker exit 1`, typed fails with `IllegalArgumentException`):

| File | Schema | Message |
| --- | --- | --- |
| `default-not-of-type-inf.json` | `{type: integer, default: "inf"}` | `Default value "inf" at POST /posts.RouteBody.value is not a Integer.` |
| `default-not-of-type-empty-string.json` | `{type: integer, format: int32, default: ""}` | `Default value "" at POST /posts.RouteBody.value is not a Integer.` |
| `default-not-of-type-empty-string-boolean.json` (new shape) | `{type: boolean, default: ""}` | `Default value "" at POST /posts.RouteBody.value is not a Boolean.` |
| `default-not-of-type-boolean-number.json` | `{type: boolean, default: 1}` | `Default value 1 at POST /posts.RouteBody.value is not a Boolean.` |
| `default-not-of-type-boolean-string-1.json` (new shape) | `{type: boolean, default: "1"}` | `Default value "1" at POST /posts.RouteBody.value is not a Boolean.` |
| `default-not-of-type-integer-decimal-string.json` | `{type: integer, default: "100.0"}` | `Default value "100.0" at POST /posts.RouteBody.value is not a Integer.` |
| `default-not-of-type-text-on-boolean.json` | `{type: boolean, default: "Verification email sent"}` | `Default value "Verification email sent" at POST /posts.RouteBody.value is not a Boolean.` |
| `default-not-of-type-int64-overflow.json` | `{type: integer, format: int64, default: 9223372036854776000}` | `Default value 9223372036854776000 at POST /posts.RouteBody.value is not a Integer.` |
| `enum-not-of-type-strings.json` | `{type: integer, enum: ["BASIC", "FULL"]}` | `Enum value "BASIC" at POST /posts.RouteBody.value is not a Integer.` |
| `enum-not-of-type-labels.json` | `{type: integer, format: int32, enum: ["0 (Unknown)", "1 (ExceededQuota)"]}` | `Enum value "0 (Unknown)" at POST /posts.RouteBody.value is not a Integer.` |
| `control-default-string-7.json` | `{type: integer, default: "7"}` | all phases pass, `compile exit 0`, warning `Default value "7" at POST /posts.RouteBody.value is a string; read as the integer 7 because the schema declares type integer.` |

## What the spec says

- OAS 3.0.3 §4.7.24 Schema Object, `default`: "Unlike JSON Schema, the value MUST conform to the defined type for the
  Schema Object defined at the same level. For example, if `type` is `string`, then `default` can be `"foo"` but
  cannot be `1`." All eight `default` documents violate this.
- `enum` with `type`: JSON Schema applies both, so `{type: integer, enum: ["BASIC","FULL"]}` accepts no value. Legal
  syntax, unsatisfiable schema. Google's real API takes the strings; visualstudio's values are `"0 (Unknown)"` labels.
- OAS 3.1 drops the MUST: `default` is a JSON Schema annotation there. A 3.1 document with a mismatched default is
  valid, so "reject" cannot be the general answer.

What each source actually wrote:

| Document | Pointer (shortened) | Declaration |
| --- | --- | --- |
| openai.com [9c5067bebc6dd5736296] | `CreateChatCompletionRequest/properties/max_tokens` | `{type: integer, default: "inf"}` |
| graphhopper.com [f099a6c66320e9be8695] | `Service/properties/max_time_in_vehicle` (+3) | `{type: integer, format: int64, default: 9223372036854776000}` (2^63 after a double round-trip; Long.MAX_VALUE + 1) |
| motaword.com [7ab666d20e8d3f3df9ea] | query parameters (6) | `{type: boolean, default: 1}` / `default: 0` |
| gov.bc.ca:news [604ac133531b6f2d6348] | query parameters (4) | `{type: integer, format: int32, default: ""}` |
| vtex.local:Price-Simulations [bfd09d72d08e3acf1da1] | response property `id` (3) | `{type: integer, default: ""}` |
| vtex.local:Customer-Credit-API [e2ab914b8f4db862046f] | `creditLimit` (3) | `{type: integer, default: "100.0"}` |
| botify.com [bfe154ad4acd41bea54b] | `CsvExportStatus/properties/area` | `{type: integer, format: int64, default: "current"}` |
| paypi.dev [dae0e5926d82a364d7cd] | response property `message` (2) | `{type: boolean, default: "Verification email sent"}` |
| googleapis.com:cloudidentity [5fbb1d65026411989b34] | query parameter `view` | `{type: integer, enum: ["BASIC","FULL"]}` |
| visualstudio.com [b4364fa718a3655c5950] | 17 schemas, e.g. `BillableOwnerType` | `{type: integer, format: int32, enum: ["0 (User)","1 (Organization)"]}` |
| probely.com [e4fd363fe7102f41fa87] | `Activity/properties/change` | `{type: integer, enum: ["created","comment","found","changed"]}` |

Added on 2026-11-22 (every offending default found by a scan of each spec):

| Document | Pointer (shortened) | Declaration |
| --- | --- | --- |
| ritekit.com [2e1feb4899db4391da92] | query parameter `green` (2) | `{type: boolean, default: "1"}` |
| stoplight.io [a34485b0e3aee8e63040] | request body `options.removeExtraEndpoints` (4) | `{type: boolean, default: ""}` |
| vtex.local:Customer-Credit-API [e2ab914b8f4db862046f] | `value` (1), next to `creditLimit` | `{type: integer, format: number, default: "500.0"}` |
| motaword.com [7ab666d20e8d3f3df9ea] | query parameters: 4 with `default: 0`, 2 with `default: 1` | `{type: boolean, default: 0}` |
| googleapis.com:cloudidentity [5fbb1d65026411989b34] | correction: the parameter is `pageSize` of `GET /v1beta1/{parent}/memberships`, not `view` | `{type: integer, enum: ["BASIC","FULL"]}` |
| gov.bc.ca:jobposting [9f0fc369baad2493ee6a] | `JobTypeID`, `RecordType`, `RegionID` (not reached) | `{type: integer, enum: ["Undefined0", "Full-Time", ...]}` |

For graphhopper.com the literal `9223372036854776000` is in the spec text (2^63, one above `Long.MAX_VALUE`). No other integer, number or boolean default or enum in the 10 `default` documents is unreadable (scan), so each is expected to leave this family once the default is ignored; what comes next was not run.

### The three enum documents

They want three different readings:

| Document | Members | What is right |
| --- | --- | --- |
| googleapis.com:cloudidentity | `["BASIC", "FULL"]` on `pageSize` | the `type`: a page size is an integer, the enum was meant for `view` |
| probely.com | `["created", "comment", "found", "changed"]` on `Activity.change` | the members: they look like the wire values |
| visualstudio.com | `["0 (Unknown)", "1 (ExceededQuota)", ...]`, 17 schemas | neither as written: the members are "value (label)", the wire value is the integer prefix |

So neither "trust the enum" nor "trust the type" is right for all three.

## Root cause (traced)

- `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/transformers/Primitive.kt:104-118` — `default(label, …)`
  passes a primitive default to `parseDefault` (lines 121-137), which does
  `requireNotNull(onLiteral(default.content)) { "Default value $default at ${name.describe()} is not a $label." }`
  (lines 127-129) with `String::toIntOrNull` / `toLongOrNull` / `lowercase().toBooleanStrictOrNull()` from
  `toPrimitive` (lines 56-73). A default that does not parse is an exception, instead of the warning the same
  function already gives for `"7"` (lines 130-135).
- `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/transformers/Enum.kt:164-196` — `toEnumValue` does the same
  per enum value: the inner model is built from the declared `type` (`Enum.kt:78-82`), each member is parsed as that
  type (line 83), and `mismatch` (lines 168-169) throws for a member that does not parse. `enumDefault`
  (lines 198-208) routes an enum's default through it too. The decision that is wrong: `type` wins over the members
  and the conflict is fatal for the document. (An enum without a type is already typed from its members,
  `inferredType`, lines 81 and 155.)

Both treat an inconsistent annotation as a fatal error. Since `f39eb298` they do report the schema location.

### Relation to the parser storing defaults and enums as strings (`exploration/PARSER-AUDIT.md` §2-3)

That data loss is **not** the root cause of these 11 failures: every one is wrong in the source JSON, checked
value by value (table above). It is the reason the check is unreliable in the other direction:

- typed only sees strings (`ExampleValue.Single(value: String)`, `Schema.enum: List<String?>`), so it cannot tell
  `default: "7"` from `default: 7`. `default-wrong-json-type-accepted.json` shows a string default on an integer
  being accepted and rendered as `7L`. vtex Customer-Credit has `{type: integer, default: "0"}` right next to the
  failing `"100.0"`; the first passes.
- `default: null` and `default: "null"` are indistinguishable (`Primitive.kt:100` compares the text with `"null"`).
- `9223372036854776000` reaches typed as a string that `toLongOrNull` rejects; with typed JSON values the model could
  say "integer literal outside int64".

So fixing the parser makes this check exact; it does not make these documents pass.

## Correct final API

`default` is an annotation: it never changes what is valid on the wire. A default that is not a value of the type
cannot be a Kotlin default argument, so there is none, and the user is told:

```kotlin
// {type: integer, default: "inf"}
public val maxTokens: Long? = null
// warning: #/components/schemas/CreateChatCompletionRequest/properties/max_tokens: default "inf" is not an
//          integer; the default is ignored.
```

Wire: the property is omitted unless set — the server applies its own default.

For `enum` on a contradicting `type` no value satisfies the schema, so something must give. Recommended: trust the
`enum` (the literal values are what goes on the wire), type the enum by its values, and warn:

```kotlin
// {type: integer, enum: ["BASIC", "FULL"]}
@Serializable public enum class View { @SerialName("BASIC") BASIC, @SerialName("FULL") FULL }
// warning: ...parameters/3/schema: enum values are strings but type is integer; generated as a string enum.
```

Alternative (stricter): an error diagnostic scoped to the operations that use the schema. Either way, not a
document-wide exception.

Open decision (2026-11-22), replacing the recommendation above: which reading an enum on a contradicting `type` gets.
The corpus has one document for each of three readings (see "The three enum documents"), so trusting the enum is a
guess for two of them. The reading with the least guessing is the declared primitive without the enum (`Long` /
`Int`) and a warning that the members are not of the type and are not enforced. It sends what the type says and
still accepts every value the server may want for cloudidentity and visualstudio. For probely.com that type is
probably wrong on the wire, which only an overlay can correct (`issues/design-openapi-overlays.md`).

For defaults nothing changes: the declared type, no default, a warning naming the location and the value. No
coercion of `0` / `1` / `"1"` / `""` to a boolean and no clamping of 2^63.

## Fix slice

- parser (prerequisite for an exact check, tracked in PARSER-AUDIT): keep `default`/`enum`/`const` as `JsonElement`.
- typed: carry "declared default rejected, reason, pointer" on the model (as `Model.DiscriminatedObject.PropertyOverride`
  does for overrides) instead of throwing in `Primitive.kt:127` and `Enum.kt:168-169` (and the caller at
  `Enum.kt:83`). The smallest change for defaults: a warning and `null` instead of `requireNotNull` at
  `Primitive.kt:127`.
- renderer, `GenerationDiagnostics.kt`: one warning per rejected default / retyped enum.
- Design decisions: (1) enum vs type: trust enum (recommended) or error; (2) int64 default out of range (graphhopper):
  ignore with warning, do not clamp; (3) boolean `default: 0/1` (motaword): ignore with warning, do not coerce —
  coercion is a guess; (4) whether 3.0 documents get an error and 3.1 a warning, or both a warning.
- The messages need the JSON pointer whatever is decided ("not a Integer" -> "not an integer").

## Proof

- Failing tests first: typed tests for each row of the reproducer table; a renderer test asserting the warning text.
- Golden `ClientSpec`: the `max_tokens` property without default; the string enum for `view`.
- Parser test (separate bug): `{type: integer, default: "7"}` must stay a JSON string through decode/encode.
- Integration tests would not catch a regression: `openai.yaml` in the repo is a newer OpenAI spec (3.1.0) without
  `default: inf`; scripted scan of `github.json`, `youtrack.json`, `openai.yaml` finds no integer/boolean schema with
  a mismatched default and no integer enum with non-integer values.

## Affected documents

On 2026-11-14: 11 total, all listed in the table above.

On 2026-11-22: 13. By `default` (10): openai.com [9c5067bebc6dd5736296], graphhopper.com [f099a6c66320e9be8695], motaword.com [7ab666d20e8d3f3df9ea], ritekit.com [2e1feb4899db4391da92], stoplight.io [a34485b0e3aee8e63040], gov.bc.ca:news [604ac133531b6f2d6348], vtex.local:Price-Simulations [bfd09d72d08e3acf1da1], vtex.local:Customer-Credit-API [e2ab914b8f4db862046f], botify.com [bfe154ad4acd41bea54b], paypi.dev [dae0e5926d82a364d7cd]. By `enum` (3): googleapis.com:cloudidentity [5fbb1d65026411989b34], visualstudio.com [b4364fa718a3655c5950], probely.com [e4fd363fe7102f41fa87].

Construct present, not reached: gov.bc.ca:jobposting [9f0fc369baad2493ee6a] (three integer enums with text members; stops earlier on an array `default` of an integer).
