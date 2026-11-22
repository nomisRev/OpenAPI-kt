# A response that is a map of an inline type, or a list of an inline union, returns a type nobody declares

Found 2026-11-22 (census `exploration/build/census-2026-11-22-exact`, at `5e51e36d`).

**Status:** fixed in `8a0b8a95`. Decided 2026-11-22: an inline element of a response collection is a declared type with a fixed name, `Item` for a list and `Value` for a map, numbered (`Item2`) when the name is taken; this replaces the open decision on the element name below. Proved by `ResponseCollectionElementSpec` (golden `client/response-collection-element`, 18 paths) and `ResponseCollectionElementRuntimeTest`. slack.com, iqualify.com, maif.local:otoroshi and tisane.ai compile and declare the element; mist.com no longer fails on this cause. Left open: whether typed should give elements a naming context of their own; an inline discriminated object as an element is rendered but no spec produces one; since `1bed842a` an equal request body item and response item are one class again.

Stage: compile. 2 of 1,547 documents (mist.com at 2 operations, tisane.ai; for tisane.ai it is the only error). An operation whose single response is a collection is returned "directly", without a `Response` type. Its element is referenced by its context name `<Method>.Response`, and the only code that declares elements handles the inline object or enum item of a list. The element of a map, and a union element of a list, have no declaration. The source documents are valid. When the operation has a second response, the same reference compiles against the sealed `Response` interface and is wrong at run time: `issues/response-map-of-inline-object-typed-as-sealed-response.md`.

## Reproducer

Three reduced specs, all re-run with `run.sh` on 2026-11-22. In each: all phases pass, `diagnostics: []`, `compile exit 1`, and the operation class declares no type at all.

### Map of an inline object

`<scratchpad>/repro/bodies/response-collection-element-map.json`

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},
 "paths":{"/query":{"post":{"responses":{"200":{"description":"ok","content":{"application/json":{"schema":{
   "type":"object","additionalProperties":{"type":"object","properties":{"a":{"type":"string"}}}}}}}}}}}}
```

```kotlin
public class Post internal constructor(private val __client: HttpClient) {
  public suspend operator fun invoke(): Map<String, Post.Response> {
    val response = __client.post("query")
    if (response.status.value != 200) throw ResponseException(response, "")
    return response.body()
  }
}
```

```
api/Query.kt:18:60: error: unresolved reference 'Response'.
```

### List of an inline `oneOf`

`<scratchpad>/repro/bodies/response-collection-element-union.json`

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},
 "paths":{"/query":{"post":{"responses":{"200":{"description":"ok","content":{"application/json":{"schema":{
   "type":"array","items":{"oneOf":[{"$ref":"#/components/schemas/A"},{"$ref":"#/components/schemas/B"}]}}}}}}}}},
 "components":{"schemas":{
   "A":{"type":"object","properties":{"a":{"type":"string"}}},
   "B":{"type":"object","properties":{"b":{"type":"integer"}}}}}}
```

```kotlin
public suspend operator fun invoke(): List<Post.Response>
```

```
api/Query.kt:17:53: error: unresolved reference 'Response'.
```

### List of lists of an inline `anyOf`

`<scratchpad>/repro/bodies/response-collection-element-nested-union.json`

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},
 "paths":{"/query":{"post":{"responses":{"200":{"description":"ok","content":{"application/json":{"schema":{
   "type":"array","items":{"type":"array","items":{"anyOf":[{"type":"number"},{"type":"string"}]}}}}}}}}}}}
```

```kotlin
public suspend operator fun invoke(): List<List<Post.Response>>
```

```
api/Query.kt:17:58: error: unresolved reference 'Response'.
```

## What the spec says

`additionalProperties` with a schema and `items` with `oneOf` / `anyOf` are plain Schema Objects (OAS 3.0.3 §4.7.24). The responses are `{"k":{"a":"x"}}`, `[{"a":"x"},{"b":1}]` and `[[1,"x"]]`.

## Root cause

Traced.

- `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/ClientRendererResponses.kt:337-341`, `isSingleDirectModelResponse`: a single response whose model is not itself a route-inline `ContextHolder` is returned directly, with no `Response` type. A `Model.Collection` / `Model.Dictionary` is no `ContextHolder`, so it always qualifies, whatever its element is.
- The return type is then `inlineModelScope.remapResponseType(model, config)` (`ClientRendererResponses.kt:269-270`; `OperationInlineModelScope.kt:19-39`), which falls back to `model.toTypeName(config)`: the context name `<Method>.Response` of the element. Every response model of an operation is named `path/method/Response` (`typed/src/commonMain/kotlin/io/github/nomisrev/openapi/routes/Return.kt:46`), and both an array and a map pass that name on to their element (`transformers/Collection.kt:77`, `transformers/Object.kt:142-143`).
- The only code that declares an element is `responseCollectionItemCandidates` -> `collectionItemCandidateOrNull` (`OperationInlineModelScope.kt:133-167`, `310-346`). It returns `null` for anything but a `Model.Collection` (`:316`, so never for a dictionary) and, for the element, handles `Model.Object` and `Model.Enum` only (`DiscriminatedObject` / `Reference` / `OneOf` / `AnyOf` -> `null`, `:341-344`).

## Correct final API

The element is declared in the operation, and the collection type refers to it with every level of nesting kept.

```kotlin
public suspend operator fun invoke(): Map<String, A>          // map of the inline object {a}
public suspend operator fun invoke(): List<Item>              // list of the inline oneOf[A, B]
public suspend operator fun invoke(): List<List<Item>>        // list of lists of the inline anyOf[number, string]
```

Open decision: the name of the element type.

1. `Response`, the name the reference has today (`Map<String, Post.Response>`). It reads as "the response" where it is one entry of it, and it is the name the sealed response interface takes as soon as the operation has a second response.
2. An item name. The inline object item of a list is already named after its properties (`collectionItemSimpleName`, `OperationInlineModelScope.kt:356`: `A`, `IdAndName`); the same rule gives `Map<String, A>`. A union has no properties, so it needs a fixed name (`Item`, `Value` for a map, or `ResponseItem`).

One answer should cover the direct response here and the sealed-response case of `issues/response-map-of-inline-object-typed-as-sealed-response.md`.

Wire: decoding only. `{"k":{"a":"x"}}` -> `mapOf("k" to A(a = "x"))`; `[{"a":"x"},{"b":1}]` -> the two cases of the union; `[[1,"x"]]` -> a list of one list of two cases.

## Fix slice

- Renderer: `collectionItemCandidateOrNull` accepts a `Model.Dictionary` and union elements (`Model.Union`, `Model.DiscriminatedObject`), and `StandaloneInlineType.toTypeSpec` (`OperationInlineModelScope.kt:376-402`) renders them.
- `remapResponseType` (`OperationInlineModelScope.kt:19-39`) rebuilds the collection type around the remapped element, keeping maps and every list level. Today it rebuilds a single `List<item>` (`:21-23`), which is the defect of `issues/response-array-of-arrays-loses-a-level.md`; fix both together.
- The union's own nested names, serializer and `admits...` helpers must follow the declared name. Not traced.

## Proof

- Failing test first: golden `ClientSpec` cases for the three reduced specs.
- Runtime: MockEngine tests on the generated API decoding the three bodies above.
- Integration tests: not checked for `github.json`, `openai.yaml`, `youtrack.json`.

## Affected documents

- mist.com [5d2a9c76b41d4671c72b]: `GET /api/v1/const/insight_metrics`, 200 = object with only `additionalProperties` = inline object: `Map<String, Get.Response>` (`Api.kt:991`). `GET /api/v1/sites/{site_id}/stats/clients`, 200 = array of `oneOf[stats_client_detail, stats_client_wired]`: `List<Get.Response>` (`Api.kt:35703`). These are the document's two `unresolved reference 'Response'` errors; it also fails on other causes.
- tisane.ai [70a57da68a5c857d8f21]: `GET /hypernyms`, 200 = array of array of `anyOf[number, string]`: `List<List<Get.Response>>` (`Hypernyms.kt:24`). Its only error.

Total 2. Verified by running: the three reduced specs. Documents verified by source and spec. No existing report mentions it (searched `issues/` for `collectionItemCandidateOrNull`, `remapResponseType`, `List<Get.Response>`, `Map<String,`).
