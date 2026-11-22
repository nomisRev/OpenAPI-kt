# A schema with `type: "null"` crashes with "Null should always be resolved ... Please report this bug"

**Status:** fixed in `48ee0043` (decided 2026-11-19 and 2026-11-20): the null type is a model of its own, generated as
`JsonNull`; `type: "null"` next to a `oneOf` / `anyOf` without a branch that admits `null` is a precise error, not a
repair into a nullable union; a query, header or cookie parameter of the null type is left out with a warning, and a
path parameter of it is an error. vercel.com still stops in typed, now on that error for `EdgeConfigItemValue`. See
"Decided and fixed" below; the sections after it describe the state before the fix.
**Confirmed:** census 2026-11-14 (branch openapi-3.2-streaming)
**Stage:** typed
**Impact:** 1 of 1,547 documents (vercel.com)
**Source spec valid:** mixed — `{type: "null"}` alone is valid OAS 3.1; `{type: "null", oneOf: [...non-null...]}` is legal syntax that no value satisfies

## Status on 2026-11-22

The crash no longer reproduces; the refusal that replaced it does, as decided. In the census of 2026-11-22 (`exploration/build/census-2026-11-22-exact`, commit `5e51e36d`) one document stops on it: vercel.com [f9815cb31c0e7dc128b3], in typed.

What the fix `48ee0043` left, on purpose: `type: "null"` next to a `oneOf` / `anyOf` without a branch that admits `null` is an error, not repaired. The error is raised at `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/transformers/NullType.kt:25` (`nullType`, lines 22-32); its doc comment says the schema "is not repaired into that (vercel.com …)". It is an `IllegalStateException` that leaves `toApiTree`, so one schema still stops all of vercel.com.

vercel.com has 17 schemas of this shape (scan), none with a branch that admits null. The first one reached is `EdgeConfigItemValue = {type: "null", oneOf: [string, number, boolean, object, array of EdgeConfigItemValue]}`; another is `gitAccount.namespaceId = {type: "null", oneOf: [{type: string}, {type: number}]}`. It is the output of a converter that turned "nullable union" into `type: "null"` + `oneOf`, and the intent (one of the branches, or null) is plain.

Reduced, run on 2026-11-22: `<scratchpad>/repro/typed/null-type-next-to-oneof.json` (3.1.0; a component like `EdgeConfigItemValue`, referenced from a property and from itself):

```json
"components": { "schemas": {
  "Item": { "type": "object", "properties": { "value": { "$ref": "#/components/schemas/Value" } } },
  "Value": { "type": "null", "oneOf": [ { "type": "string" }, { "type": "number" },
    { "type": "object", "additionalProperties": { "$ref": "#/components/schemas/Value" } } ] }
} }
```

```
worker exit 1 ; phases: parse pass, typed fail
java.lang.IllegalStateException: Schema Value: `type: "null"` next to `oneOf` admits only `null`, and no branch of the `oneOf` admits `null`, so no value is valid. For a value that is one of the branches or `null`, remove `type` and add the branch { "type": "null" } to the `oneOf`.
```

Open decision: under the rule "sloppy but readable is accepted with a warning" this is the one decided exception in its family. If the decision of 2026-11-19 / 2026-11-20 stands, the smaller change is to scope the error to the operations that use such a schema instead of the document. If it is reopened, the reading is the nullable union with a warning (the "Recommended" option further down, not taken then).

## Decided and fixed

- `{type: "null"}`, `{type: ["null"]}` and a `$ref` to a component of the null type are `Model.FreeFormJson(isNull =
  true)`, rendered as `kotlinx.serialization.json.JsonNull`. The model is not nullable: `null` is its value. A required
  property is `JsonNull`, an optional one `JsonNull? = null` (absent or `null`; a `null` read from the wire is the
  Kotlin `null`, so it is not written back), an array is `List<JsonNull>`. Anything but `null` fails to decode. A
  component of the null type declares no class.
- `{type: "null", oneOf|anyOf: [...]}`: every keyword applies. With a branch that admits `null` the only value is
  `null`, so it is the null model. Without one no value is valid: an `IllegalStateException` names the schema and says
  how to write "one of the branches, or `null`" (remove `type`, add the branch `{ "type": "null" }`). The
  "recommended" repair below was not taken: no silent repair.
- A query, header or cookie parameter of the null type has no value to send: it is left out, with a warning that
  names the operation and the parameter. A path parameter of the null type is an error, since the path cannot be
  built.
- Not covered: `allOf` next to `type: "null"` is not checked (the null model is generated); a form field of the null
  type is reported like any field without a form serialization; `{enum: [null]}` is still the nullable free-form JSON
  (`JsonElement?`) of `OnlyNullEnumSpec`, not `JsonNull`.

Proof: typed `NullTypeSpec` (13 tests, all failing before the fix), renderer golden `client/nulltype` and
`NullTypeRuntimeTest` with the default `Json` and `MockEngine`. The two tests that pinned the crash
(`SchemaTransformerEngineSpec`, `PrimitiveSpec`) are updated or removed. Corpus count (script, pinned snapshot):
`type: "null"` outside a union branch occurs in vercel.com only, 17 times next to `oneOf` and once bare
(`joinedFrom.ssoUserId`); no document has a parameter of the null type or `type: ["null"]`.

Census 2026-11-20 (1,548 documents, against the run of 2026-11-19 on `16e9a9d7`): no document changes status, file
count or warnings. The only difference is vercel.com's typed message, from the "Please report this bug" crash to
`Schema EdgeConfigItemValue: `type: "null"` next to `oneOf` admits only `null`, and no branch of the `oneOf`
admits `null`, so no value is valid. [...]`. vercel.com generates once its 17 schemas are written as a `oneOf` with
a `{ "type": "null" }` branch (an overlay can do that); the generator does not do it for the author.

## Symptom

```
IllegalStateException: Null  should always be resolved to result in nullable types. Please report this bug.
{"oneOf":[{"type":"string"},{"type":"number"}],"type":"null"}
	at io.github.nomisrev.openapi.pipeline.SchemaTransformerEngine.transformNormalized(SchemaTransformerEngine.kt:71)
```

## Minimal reproducer

`<scratchpad>/repro/null-type-with-oneof.json` (vercel's shape, 17 places such as `aliasAssigned`, `gitRepo`)

```json
{
  "openapi": "3.1.0",
  "info": { "title": "Repro", "version": "1" },
  "paths": { "/thing": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
    "schema": { "type": "object", "properties": {
      "value": { "type": "null", "oneOf": [{ "type": "string" }, { "type": "number" }] },
      "id": { "type": "string" } } } } } } } } } }
}
```

Observed:

```
worker exit=1 phases: parse pass, typed fail
java.lang.IllegalStateException: Null  should always be resolved to result in nullable types. Please report this bug. {"oneOf":[{"type":"string"},{"type":"number"}],"type":"null"}
```

Variants of the `value` schema (files `null-type-*.json`, `null-enum-only.json` in `<scratchpad>/repro/`):

| `value` schema | Result |
| --- | --- |
| `{"type":"null","oneOf":[{string},{number}]}` | crash (above) |
| `{"type":"null"}` (vercel has it once: `joinedFrom.ssoUserId`) | same crash, message ends `{"type":"null"}` |
| `{"type":"array","items":{"type":"null"}}` | same crash |
| `{"oneOf":[{string},{number},{"type":"null"}]}` | passes (nullable union) |
| `{"type":["null"]}` | passes, but generates a `sealed interface Value` with no cases (nothing can be decoded) |
| `{"enum":[null]}` | passes, but generates `enum class Value { @SerialName("null") Null("null") }` — the string `"null"`, not JSON `null` |

The last two are wrong output found on the way, not census failures; the last one is the parser's enum
stringification (`exploration/PARSER-AUDIT.md` §2).

## What the spec says

- OAS 3.1.0 §4.8.24 Schema Object uses JSON Schema 2020-12: `type: "null"` is a type like any other; the only valid
  instance is `null`. As a property schema it means "always null when present".
- `type` and `oneOf` are both applied. `{type: "null", oneOf: [{type: string}, {type: number}]}` requires `null` and
  exactly one of string/number: unsatisfiable. Vercel's generator emits it for "string or number or null"; the valid
  spelling is the fourth row.

## Root cause (traced)

`typed/src/commonMain/kotlin/io/github/nomisrev/openapi/pipeline/SchemaTransformerEngine.kt:70-72`:

```kotlin
if (schema.schema.type == Schema.Type.Basic.Null) {
    error("Null  should always be resolved to result in nullable types. Please report this bug. ${schema.schema}")
}
```

The engine assumes `null` only appears where something else removes it first: as a `oneOf`/`anyOf` branch
(`OneOfNullableFlattenPlugin`, `AnyOfNullableFlattenPlugin`, `AllOfNullableFlattenPlugin`) or in a type array
(`flattenSingleTypeArray`, `pipeline/plugins/typed/TypeArrayPlugin.kt:23-34`, which only rewrites arrays with exactly
one non-null type). A scalar `type: "null"` on a property, an array item or next to a composite reaches the
pre-check. There is no model for "the null type": `Model` has no such case and `Primitive.kt:33` also rejects it.

## Correct final API

`{type: "null"}`: a property whose only value is `null`.

```kotlin
public val ssoUserId: JsonNull? = null   // kotlinx.serialization.json.JsonNull; absent or null
```

A dedicated `Model.Null` rendered as `JsonNull` (or `Nothing?` with a custom serializer) is a design decision; it
must decode `null`, reject anything else, and encode `null`.

`{type: "null", oneOf: [string, number]}`: design decision.

- Strict: unsatisfiable, so an error diagnostic for the schema (and the operations that need it).
- Recommended: read `type: "null"` beside `oneOf`/`anyOf` as an extra null branch — the same meaning 3.0's
  `nullable: true` beside `oneOf` already has in this code base (`SchemaTransformerEngine.kt:75-79`) — and warn:

```kotlin
public val value: Value? = null          // sealed interface Value { CaseString, CaseDouble }
// warning: .../properties/value: type "null" next to oneOf accepts no value as written; generated as a nullable union.
```

Wire: `"a"`, `1.5` and `null` all decode.

## Fix slice

- typed: add the null model (`Model.kt`) and a plugin for scalar `type: "null"`; remove the pre-check or turn it into
  a named error with the schema's naming context.
- typed: normalise `{type: "null", oneOf|anyOf: [...]}` in the engine next to `flattenSingleTypeArray`
  (`SchemaTransformerEngine.kt:46`) to `{oneOf: [..., {type: "null"}]}` and record the warning.
- renderer: render the null model; `GenerationDiagnostics.kt` for the warning.
- Separate, smaller: `type: ["null"]` should be the same null model, not a sealed interface without cases.

## Proof

- Failing tests first: typed tests for the three crashing rows.
- Golden `ClientSpec` for `{type: "null"}` and for the vercel shape; example round-trip with `null`, a string and a
  number.
- Integration tests would not catch a regression: `openai.yaml` (3.1.0) has 391 `type: "null"` schemas, every one a
  bare `oneOf`/`anyOf` branch (checked by script); `github.json` and `youtrack.json` are 3.0 and have none.

## Affected documents

1 total. vercel.com [f9815cb31c0e7dc128b3] (17 schemas with `type: "null"` + `oneOf`, 1 bare `type: "null"` property,
7 as union branches).

On 2026-11-22: the same document, still stopped in typed, on the refusal for the 17 schemas (see "Status on 2026-11-22").
