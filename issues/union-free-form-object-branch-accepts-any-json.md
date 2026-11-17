# A `{type: object}` branch of a union accepts any JSON value

**Status:** fixed in `6edef826` for union branches (decided 2026-11-17). Re-checked with `--filter`:
github.com:api.github.com (387 files) and github.com:ghec (415 files) compile; apideck.com:webhook, vercel.com and
stripe.com stop before compile as in the 18th census. No existing golden changed; github's `Deployment.payload` and
the `payload` of the create-deployment body changed as below; openai and youtrack did not change.
**Confirmed:** 2026-11-17, generated code at `58c625a3` (branch openapi-3.2-streaming)
**Stage:** renderer (silent wrong output: the client accepts values the document does not allow)
**Impact:** 3,731 direct `oneOf`/`anyOf` branches in 45 documents; 3,512 of them are microsoft.com:graph's
`anyOf: [{$ref: X}, {type: object, nullable: true}]`, the rest mostly `[{type: object}, {type: string}]`
(github.com 13 to 14 per document, stripe.com 9, vercel.com 7). Counted with a `python3 -I` script over the pinned
snapshot.
**Source spec valid:** yes.

## Symptom

```json
"payload": { "oneOf": [{ "type": "object", "additionalProperties": true }, { "type": "string" }] }
```

```kotlin
public value class CaseJsonElement(public val value: JsonElement) : Payload
public value class CaseString(public val value: String) : Payload

when {
  value is JsonPrimitive && value.isString -> json.attemptDeserialize(value, CaseString..., CaseJsonElement...)
  else -> json.attemptDeserialize(value, CaseJsonElement...)   // 42, true and [1, 2]
}
```

## Root cause

`type: object` without properties and with `additionalProperties` absent or `true` is `Model.FreeFormJson`
(`FallbackPlugin`), the same model as a schema without `type`. The renderer reads it as every JSON kind
(`UnionTokenKindDispatch.jsonTokenKinds`), so the case is the `else` of the kind dispatch.

## Fix

A direct branch that is an inline free-form object (`type: object`, also in a type array with `null`) is
`Model.FreeFormJson(isObject = true)` (`transformers/Union.kt`, `asFreeFormObjectBranch`): `JsonObject`, case
`CaseJsonObject`, object kind only.

```kotlin
public value class CaseJsonObject(public val value: JsonObject) : Payload

when {
  value is JsonPrimitive && value.isString -> json.attemptDeserialize(value, CaseString...)
  value is JsonObject -> json.attemptDeserialize(value, CaseJsonObject...)
  else -> throw UnionSerializationException(value, emptyMap())
}
```

## Decided scope: union branches only

A property, body, array item or component that is `{type: object}` stays `JsonElement`
(`untyped-schema-parameters-and-form-fields-refused.md`: "Free-form JSON in bodies and properties stays
`JsonElement`"). 15,749 schemas in 794 documents have this shape, and documents generated from Java write
`type: object` for a field of type `Object`: youtrack's `IssueCustomField.value` and `ActivityItem.added`,
`removed` and `target` are strings, numbers and arrays in responses (from the API's documentation, not from a
test here). In a union the document lists the alternatives, so the branch is read as written.

## An object of any JSON values is a `JsonObject` (`da0ddef8`)

`additionalProperties: {}` was `Map<String, JsonElement>`, `additionalProperties: true` on an object with
properties `JsonObject`. Both are `JsonObject` now (property, `additional`, array item, union case; the model
stays `Model.Dictionary`, the rule is `Model.Dictionary.isAnyJsonObject` in `TypeMapping.kt`), and a union with a
`{type: object}` and an `additionalProperties: {}` branch is one case. `Map<String, V>` is for values with a
schema. Wire behaviour is unchanged (golden `client/any-json-map`, `AnyJsonMapRuntimeTest`). Changed: golden
`client/discriminator-without-mapping` (8 `additional` properties); openai `RunGraderResponse.subRewards`,
`modelGraderTokenUsagePerModel`, `Metadata.scores` and `Tool.Function.parameters`. In the corpus 242 schemas in
27 documents have `additionalProperties: {}`. Not tested: a query or form parameter with
`additionalProperties: {}`.

## Left open

- A `$ref` branch to a component `Free: {type: object}` is `value class Free(val value: JsonElement)` and is
  still read as any kind.
- `anyOf: [{$ref: X}, {type: object, nullable: true}]` (graph) is `CaseX` or `CaseJsonObject`: an `X` that
  fails to decode becomes the object case without an error. Whether that branch means `null` only is undecided.
- Read in the code, not reproduced: an array whose items are a free-form object branch would be a `JsonArray`
  (`TypeMapping.kt:31`); `AdditionalProperties.shape()` in `Union.kt` treats any-JSON values and `true` as
  different shapes.
- Found in the test harness, not traced: a golden directory whose name has a keyword segment (`-object-`) gets
  `object_` as the package of the models and ```object``` in `Api.kt` (`TestBalloonDsl.kt:191`); a path
  class and a model of one name overwrite each other's golden file.

## Proof

- typed `FreeFormObjectUnionBranchSpec`: the branch with `additionalProperties: true`, `properties: {}`,
  `nullable`, in `anyOf`, in a type array, next to a `$ref`; a branch without type, a property, a query
  parameter and a component stay as they are. `UnionDecisionSpec`: the branch is an object-only case.
- renderer golden `client/freeformobject-union-branch` and `FreeFormObjectUnionBranchRuntimeTest` (default
  `Json`, `MockEngine`): a number and an array are rejected, an object round-trips.
