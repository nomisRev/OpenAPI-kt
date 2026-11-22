# The item class of an array request body is never declared (visible when the body has several media types)

Found 2026-11-22 (census `exploration/build/census-2026-11-22-exact`, at `5e51e36d`).

**Status:** fixed in `1bed842a` with `issues/inline-array-body-flattened-as-object.md`: the element is declared once as `Item` for all media types; docker.com:engine compiles, mist.com fails on other causes.

Stage: compile. 2 of 1,547 documents (docker.com:engine, mist.com). A request body that is an array of an inline object is typed `List<Post.Body>`, and no code declares `Post.Body`. With a single media type the defect is hidden behind the wrong flattening of `issues/inline-array-body-flattened-as-object.md` (open); with two or more media types the operation is not flattened and the missing class shows. The second bullet of that report's fix slice anticipates it ("make sure the non-flattened path emits the inline element type"). The source documents are valid.

## Reproducer

`<scratchpad>/repro/bodies/array-item-several-media.json`

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},
 "paths":{"/query":{"post":{
   "responses":{"200":{"description":"ok"}},
   "requestBody":{"content":{
     "application/json":{"schema":{"type":"array","items":{"type":"object","properties":{"Name":{"type":"string"}}}}},
     "text/plain":{"schema":{"type":"array","items":{"type":"object","properties":{"Name":{"type":"string"}}}}}}}}}}}
```

Observed (re-run 2026-11-22): all phases pass, `diagnostics: []`, `compile exit 1`. The whole operation class:

```kotlin
public class Post internal constructor(private val __client: HttpClient) {
  public suspend operator fun invoke(body: List<Post.Body>? = null, requestType: RequestType) {
    val response = __client.post("query") {
      body?.let {
        contentType(requestType.contentType)
        setBody(it)
      }
    }
    if (response.status.value != 200) throw ResponseException(response, "")
  }

  public enum class RequestType(public val contentType: ContentType) {
    Json(ContentType.Application.Json),
    TextPlain(ContentType.Text.Plain),
  }
}
```

```
api/Query.kt:19:56: error: unresolved reference 'Body'.
```

There is no `Body` class anywhere in the output.

## What the spec says

`type: array` with inline `items` is a plain Schema Object, and each entry of `content` is one representation of the request body (OAS 3.0.3 §4.7.13 Request Body Object). The body is a JSON array of objects: `[{"Name":"x"}]`.

## Root cause

Traced.

- With more than one media type the operation is not flattened: `Route.Bodies.flattenableModelOrNull`, `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/ClientRendererRequestBody.kt:276` (`if (types.size != 1) return null`).
- `addOperationInvokeFunctionsForContentType` then takes the branch `bodyVariants.size > 1` (`ClientRendererOperations.kt:275`), or the `ClashingWithEnum` branch (`:242`, the reduced spec and docker), and calls `toInvokeFunSpec(usesNestedBodyType = false)` / `toInvokeFunSpecWithRequestType(usesNestedBodyType = false)`. The parameter type is `type.toTypeName(config)` (`ClientRendererOperations.kt:855`), that is `List<<Path>.Post.Body>`: the context name of the item. Every request body is named `path/method/RouteBody` (`typed/src/commonMain/kotlin/io/github/nomisrev/openapi/routes/RequestBody.kt:185`) and an array passes its name on to its items (`transformers/Collection.kt:77`).
- Nothing declares that class. The declarations of an operation (`addOperationInlineTypes`, `ClientRendererOperations.kt:135-147`) are (a) `inlineBodyTypeSpec` (`ClientRendererRequestBody.kt:576-598`), which requires the body model itself to be a route-inline `ContextHolder`, and a `Model.Collection` is not one; and (b) `OperationInlineModelScope`, whose `collectionItemCandidateOrNull` is applied to request bodies only for the cases of an `OverloadedBody` (`OperationInlineModelScope.kt:108-114`).

So the item type of a request-body collection has no declaration site at all.

Inferred, not run: a `Model.Dictionary` body (`additionalProperties: {inline object}`) with several media types fails the same way, by the same reading of `inlineBodyTypeSpec`.

Side observations in the same output, not traced: the required `requestType` comes after the optional `body` (reduced spec and docker); mist's two overloads both default to `null`.

## Correct final API

```kotlin
public suspend operator fun invoke(body: List<Body>? = null, requestType: RequestType)

@Serializable
public data class Body(@SerialName("Name") public val name: String? = null)   // declared once in the operation
```

Wire: `Content-Type` as chosen, body `[{"Name":"x"}]`.

Open decision: the name of the element class, `Body` or `Item` / `BodyItem`. It is the naming question already open in `issues/inline-array-body-flattened-as-object.md`; one answer for both. (The response side names the inline object item of a list after its properties, `collectionItemSimpleName`, `OperationInlineModelScope.kt:356`.)

When the media types declare different item schemas, each needs a class of its own: see `issues/two-inline-bodies-of-different-media-types-share-one-class.md`.

## Fix slice

- Renderer: in `addOperationInlineTypes`, declare the collection (and dictionary) item of every `SetBody` variant, once per distinct item, and reference it by that declared name from `toInvokeParameterSpecs` (`ClientRendererOperations.kt:851-863`).
- Do this together with `issues/inline-array-body-flattened-as-object.md`: once the single-media-type body is no longer flattened through `nestedOrNull()`, it reaches the same missing declaration.

## Proof

- Failing test first: golden `ClientSpec` case of the reproducer, and its single-media-type twin from the other report.
- Runtime: MockEngine test on the generated API asserting that the request body text is `[{"Name":"x"}]` under `application/json`.
- Integration tests: not checked whether `github.json`, `openai.yaml` or `youtrack.json` have an array-of-inline-object request body with several media types.

## Affected documents

- docker.com:engine [72153fdeeb7f32d0f9f5]: `POST /plugins/pull` and `POST /plugins/{name}/upgrade`, both `$ref: '#/components/requestBodies/PluginPullBody'` = `application/json` and `text/plain`, each an array of the same inline object. The `$ref` to the request body plays no part: the reduced spec has none.
- mist.com [5d2a9c76b41d4671c72b]: `POST /api/v1/orgs/{org_id}/assets/import` (`Api.kt:5154`) and `POST /api/v1/sites/{site_id}/assets/import` (`Api.kt:20711`): `application/json` = array of inline object next to `multipart/form-data`; generated `invoke(body: List<Post.Body>? = null)`.

Total 2. Verified by running: the reduced spec. Docker and mist verified by source line and spec shape, not by a full run. mist.com also fails on other causes.
