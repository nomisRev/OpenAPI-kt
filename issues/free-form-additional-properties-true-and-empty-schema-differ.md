# `additionalProperties: true` is `JsonElement`, `additionalProperties: {}` is `JsonObject`, and an inline closed empty object is `Unit`

**Status:** fixed for explicit open objects. Both `additionalProperties: true` and `additionalProperties: {}` generate `JsonObject` for fields declared as objects. The separate question about inline closed empty objects remains open.

## Original investigation

Found by the review of the generated code on 2026-11-30.
**Confirmed:** by reading the typed layer, the type mapping, the committed github and openai clients and one census
file; not run.
**Stage:** call site (a type wider than the document, for the first item), documentation (for `Unit`)
**Impact:** github `integration-tests/github/src/main/kotlin/io/github/model/HookDelivery.kt:46,52` (`headers`),
`model/MinimalRepository.kt:229` (`customProperties`); openai `model/AssignedRoleDetails.kt:31`
(`createdByUserObj`), against `model/RunGraderResponse.kt:16` (`subRewards: JsonObject`). The review counted 10
`JsonElement` properties in github, 45 in openai, 30 in youtrack, checked 8 and found 5 with an explicit
`additionalProperties: true`. `Unit`: none in the three clients; the review counted at most 52 properties in 29
census documents.
**Source spec valid:** yes.

## Symptom

1. Two spellings of one schema, two types:
   ```kotlin
   public val headers: JsonElement?,               // {"type":"object","nullable":true,"additionalProperties":true}
   public val customProperties: JsonElement? = null, // {"type":"object","additionalProperties":true}
   public val subRewards: JsonObject,              // additionalProperties: {}
   ```
   With `JsonElement` the caller can send `42` or `[1]` where the document says object, and must cast to read keys.
2. An inline `{type: object, additionalProperties: false}` without properties is `Unit`. Census
   `results/8492c37fc8b42002d93b/.../model/ProblemDetails.kt:36`, for
   `"additionalProperties": {"additionalProperties": false, "type": "object"}`:
   ```kotlin
   public val additional: Map<String, Unit>? = null,
   ```
   The same schema as a component is a `data object`. `Unit` does encode as `{}` (by the review; not run), but at
   the call site `mapOf("k" to Unit)` reads as "nothing", not as "the empty object".

## Minimal reproducer

Not run as a reduced document:

```yaml
Holder:
  type: object
  properties:
    a: {type: object, additionalProperties: true}
    b: {type: object, additionalProperties: {}}
    c: {type: object, additionalProperties: false}
```

By the code below it generates `a: JsonElement?`, `b: JsonObject?`, `c: Unit?`.

## What the spec says

JSON Schema core §4.3.2: the boolean schema `true` and the empty schema `{}` are equivalent, both always pass.
`type: object` restricts the instance to JSON objects in both spellings. `additionalProperties: false` without
`properties` admits exactly `{}`.

## Root cause

`typed/src/commonMain/kotlin/io/github/nomisrev/openapi/transformers/Object.kt`:

- `objectWithoutProperties`, `:95-100`: `is PSchema -> buildTypedAdditionalPropertiesModel(...)` gives a
  `Model.Dictionary`, which `TypeMapping.kt:37-39` renders as `JsonObject` when its values are any JSON. But
  `is Allowed -> if (ap.value) null else ...` and the absent keyword both return `null`, and the caller then uses
  `fallback()` (`:165`), a `Model.FreeFormJson` that is `JsonElement` (`TypeMapping.kt:46-51`). So an explicit
  `true` is treated as the bare `{type: object}`.
- `buildAllowedAdditionalPropertiesModel`, `:152-162`: a referenced schema is an empty `Model.Object` (a
  `data object`), an inline one is `Model.Primitive.Unit`.

## The API we want

1. `JsonObject` for `{type: object, additionalProperties: true}`, as for `{}`. The decision of 2026-11-17 in
   `union-free-form-object-branch-accepts-any-json.md` ("Decided scope: union branches only") keeps a **bare**
   `{type: object}` as `JsonElement` outside unions, because documents generated from Java write it for `Object`.
   That reason does not cover a schema that spells out `additionalProperties: true`: its author stated that it
   is an object with any keys. Recommendation: `JsonObject` for the explicit `true`, the bare form stays as
   decided. To decide, because a server that sends a non-object there would start to fail.
2. For the inline closed empty object: keep `Unit`; or a nested `data object` named after the property; or one
   shared `EmptyObject` in the model package. Recommendation: a `data object`, the rule the component already
   has, so the call site says what is on the wire. Low priority. To decide.

Not part of this report: a real ASP.NET `ProblemDetails` carries `traceId` and so fails against the Swashbuckle
schema above. The generator is truthful to the document there; it is a case for `design-openapi-overlays.md`.

## How to prove the fix

- Failing test first: a golden of the reproducer expecting `a: JsonObject?` and `b: JsonObject?`, and a runtime
  test that `{"a": 1}` fails to decode while `{"a": {"k": 1}}` round-trips; for `c`, the golden and a round trip
  of `{}`.
- Goldens: `client/any-json-map` must not change.
- Integration clients: the properties with an explicit `true` change from `JsonElement` to `JsonObject` (at least
  the three quoted); the bare `{type: object}` ones stay. The smoke tests must still decode real responses.
- Census: no document may stop compiling.
