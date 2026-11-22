# A JSON body that is an inline array of inline objects is flattened as if it were one object

**Status:** open
**Confirmed:** census 2026-11-14 (branch openapi-3.2-streaming)
**Stage:** compile (and wrong output if it compiled)
**Impact:** 5 of 1,547 documents (interactivebrokers.com, vtex.local:Pricing-API, vtex.local:Marketplace-APIs, tvmaze.com, meilisearch.com). tvmaze also has 2 excluded errors.
**Source spec valid:** yes — `type: array` with inline `items` is a plain Schema Object (OAS 3.0.3 §4.7.24). (interactivebrokers declares it on a GET, which 3.0.3 §4.7.10 calls undefined semantics, but the failure does not depend on the method.)

## Fixed on 2026-11-22 (`1bed842a`)

Decided 2026-11-22: the inline element of a collection has a fixed name, `Item` for a list and `Value` for a map, numbered when the name is taken. A body is flattened only when it is an object itself; an array body is `invoke(body: List<Item>)`, the element declared once in the operation class for all media types, with one allocation of names for request and response (equal elements are one class). Proved by `RequestCollectionElementSpec` (golden `client/request-collection-element`, 16 paths) and `RequestCollectionElementRuntimeTest`. interactivebrokers.com, meilisearch.com, tvmaze.com, vtex.local:Marketplace-APIs, vtex.local:Pricing-API, vtex.local:Logistics-API, sendgrid.com, appcenter.ms and docker.com:engine compile (re-checked with `--filter`).

Left open: a root map body of an inline object is an object with `additionalProperties` in the typed model and does not reach this code; an overloaded body that is not the default media type is untouched; with `RequestType.Xml` a `List<Item>` is passed to `setBody` and needs an XML converter the client does not install; two media types with different item schemas still share the first one's type (`issues/two-inline-bodies-of-different-media-types-share-one-class.md`).

## Status on 2026-11-22

Still reproduces, on the reduced spec and in the census of 2026-11-22 (`exploration/build/census-2026-11-22-exact`, commit `5e51e36d`). No fix was attempted.

Documents that fail on it now: the five of the first report (interactivebrokers.com, meilisearch.com, tvmaze.com, vtex.local:Marketplace-APIs, vtex.local:Pricing-API) and three more that failed earlier on something else before: sendgrid.com [ab515774052dd0aacda8], vtex.local:Logistics-API [f5c3036df0e25b62ac13], appcenter.ms [c85f37a5cdb6fcd7bb91] (one operation; its other errors are `issues/additional-properties-type-under-renamed-owner.md`). For the first seven documents this cause accounts for every `Body` error.

New since the first report: the media type may carry a parameter (`application/json; charset=utf-8`, vtex.local:Logistics-API); and when the body is not required a second, empty `invoke()` is generated next to the flattened one, see "Variant" below. Declaring the item type, which the fix needs, is `issues/request-body-array-item-with-several-media-types-not-declared.md` (docker.com:engine, mist.com).

The reproducer file named below is gone with its scratchpad; `<scratchpad>/repro/bodies/array-body-flattened.json` is the same shape. The line references under "Root cause" and "Fix slice" are the current ones.

## Symptom

```
Scrobble.kt:58:11: error: cannot infer type for type parameter 'T'. Specify it explicitly.
Scrobble.kt:58:23: error: unresolved reference 'Body'.
    setBody(Post.Body(episodeId = episodeId, markedAt = markedAt, type = type))
```

## Minimal reproducer

`/private/tmp/claude-501/-Users-simonvergauwen-Developer-OpenAPI-kt/a0df68b9-ccc6-4d18-981e-753c6b12368d/scratchpad/repro/inline-array-body-flattened.json`

```json
{"openapi":"3.0.3","info":{"title":"t","version":"1"},
 "paths":{"/scrobble":{"post":{"operationId":"scrobble",
   "requestBody":{"required":true,"content":{"application/json":{"schema":{"type":"array","items":{"type":"object","properties":{
     "episode_id":{"type":"integer"},"marked_at":{"type":"integer"}}}}}}},
   "responses":{"204":{"description":"ok"}}}}}}
```

Observed (the only `invoke`; no `Body` class, no list overload):

```kotlin
public suspend operator fun invoke(episodeId: Long? = null, markedAt: Long? = null) {
  val response = client.post("scrobble") {
    contentType(ContentType.Application.Json)
    setBody(Post.Body(episodeId = episodeId, markedAt = markedAt))
  }
}
Scrobble.kt:22:9: error: cannot infer type for type parameter 'T'. Specify it explicitly.
Scrobble.kt:22:22: error: unresolved reference 'Body'.
```

## Variant: the body is not required

`<scratchpad>/repro/bodies/array-body-flattened.json`

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},"paths":{"/query":{"post":{"responses":{"200":{"description":"ok"}},"requestBody":{"content":{"application/json":{"schema":{"type":"array","items":{"type":"object","properties":{"Name":{"type":"string"}}}}}}}}}}}
```

Observed (run on 2026-11-22): all phases pass, `diagnostics: []`, `compile exit 1`. No `Body` class, no list parameter.

```kotlin
public suspend operator fun invoke() {
  val response = __client.post("query")
  ...
}

public suspend operator fun invoke(name: String? = null) {
  val response = __client.post("query") {
    contentType(ContentType.Application.Json)
    setBody(Post.Body(name = name))
  }
  ...
}
Query.kt:27:9: error: cannot infer type for type parameter 'T'. Specify it explicitly.
Query.kt:27:22: error: unresolved reference 'Body'.
```

## What the spec says

The body is a JSON array: `[{"episode_id":1,"marked_at":2}, ...]`. A single flattened object can never be the right request.

## Root cause

Traced. `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/ClientRendererRequestBody.kt:278` (`flattenableModelOrNull`, lines 275-282):

```kotlin
val model = body.type.nestedOrNull() as? Model.Object ?: return null
```

`nestedOrNull()` (`typed/.../transformers/Nested.kt:6-8`) looks through `Model.Collection` and `Model.Dictionary` to the element type. So for `List<InlineObject>` (or `Map<String, InlineObject>`) `flattenedBodyRendering` (`:231`) receives the element object, decides the body is a flattenable inline object and emits one parameter per item property plus `setBody(Body(...))` (`buildFlattenedBodyOperationBody`, `:511`). The `Body` class is not emitted because the body type is a collection: `inlineBodyTypeSpec` (`ClientRendererRequestBody.kt:576-598`) asks `bodyModelOrNull()?.takeIf(Model::isRouteInlineModel)`, and the body model is the `Model.Collection`, which is no `ContextHolder` (`ClientRendererInlineModels.kt:93-94`). The same expression is at `:322` (`exceedsFlattenedBodyOverloadLimit`).

## Correct final API

```kotlin
public suspend operator fun invoke(body: List<Post.Body>)      // element type nested in the operation
@Serializable public data class Body(@SerialName("episode_id") val episodeId: Long? = null, @SerialName("marked_at") val markedAt: Long? = null)
```

Wire: `Content-Type: application/json`, body `[{"episode_id":1,"marked_at":2}]`. Open naming question: `Body` vs `Item`/`BodyItem` for the element class.

## Fix slice

- Renderer: flatten only when the body model itself is an inline `Model.Object` (`body.type as? Model.Object`, not through `nestedOrNull()`), at `:278` and `:322`.
- Make sure the non-flattened path emits the inline element type and types the parameter `List<...>` (the response side already has collection-item handling in `OperationInlineModelScope`; the request side has `collectionItemCandidateOrNull` only for `OverloadedBody`).

## Proof

- Failing test first: golden `ClientSpec` case of the reproducer and a `additionalProperties: {inline object}` twin; MockEngine test asserting the request body text is a JSON array.
- Integration tests: neither `github.json` nor `youtrack.json` has an operation whose only JSON body is an inline array of inline objects (checked by script; openai not checked, it compiles). Not covered.

## Affected documents

On 2026-11-14: interactivebrokers.com [30288a85c1db53cb1aa5], vtex.local:Pricing-API [9b0acee859cd5b0b77e6], vtex.local:Marketplace-APIs [c397c11c6a9924ca55a0], tvmaze.com [f318db6f900215665dcf], meilisearch.com [f4ad07296f44e46a790c]. Total 5 (every `unresolved reference 'Body'` on a `setBody(<Method>.Body(...))` line).

On 2026-11-22, each verified by reading: the erroring line is `setBody(<Method>.Body(...))` and the operation's only body is `application/json` = array of an inline object.

- interactivebrokers.com [30288a85c1db53cb1aa5]: `GET /marketdata/snapshot`
- meilisearch.com [f4ad07296f44e46a790c]: `POST` and `PUT /indexes/books/documents`, `POST /indexes/swap-indexes`
- tvmaze.com [f318db6f900215665dcf]: `POST /scrobble/episodes`, `POST /scrobble/shows`
- vtex.local:Marketplace-APIs [c397c11c6a9924ca55a0]: `PATCH /seller-register/pvt/sellers/{sellerId}`
- vtex.local:Pricing-API [9b0acee859cd5b0b77e6]: `POST /pricing/prices/{itemId}/fixed/{priceTableId}`
- vtex.local:Logistics-API [f5c3036df0e25b62ac13] (new): `POST .../freights/{carrierId}/values/update`, `POST /api/logistics/pvt/shipping/calculate` (media type `application/json; charset=utf-8`)
- sendgrid.com [ab515774052dd0aacda8] (new): `PATCH` and `POST /contactdb/recipients`
- appcenter.ms [c85f37a5cdb6fcd7bb91] (new): `POST /v0.1/apps/{owner_name}/{app_name}/test_runs/{test_run_id}/hashes/batch` (`V01.kt:25830`); its other errors have another cause.

Total 8.
