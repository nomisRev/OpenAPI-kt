# A map of an inline object next to another response is typed `Map<String, Response>`, where `Response` is the sealed interface itself

Found 2026-11-22 (census `exploration/build/census-2026-11-22-exact`, at `5e51e36d`).

**Status:** fixed in `8a0b8a95`. Decided 2026-11-22: an inline element of a response collection is a declared type with a fixed name, `Item` for a list and `Value` for a map, numbered (`Item2`) when the name is taken; this replaces the open decision on the element name below. Proved by `ResponseCollectionElementSpec` (golden `client/response-collection-element`, 18 paths) and `ResponseCollectionElementRuntimeTest`. slack.com, iqualify.com, maif.local:otoroshi and tisane.ai compile and declare the element; mist.com no longer fails on this cause. Left open: whether typed should give elements a naming context of their own; an inline discriminated object as an element is rendered but no spec produces one; since `1bed842a` an equal request body item and response item are one class again.

Stage: none fails; the client compiles and is wrong. 3 of 1,547 documents generate it and compile, all three in the list-of-inline-union variant (slack.com at 2 operations, iqualify.com, maif.local:otoroshi); the map-of-inline-object variant of the title was not seen in a document that reaches render. When an operation has more than one response and one of them is a map of an inline type, or a list of an inline union, the case is `Ok(value: Map<String, Response>)` / `Ok(value: List<Response>)`. The element is referenced by its context name `<Method>.Response`, which is also the name of the operation's sealed response interface, so the reference compiles against the wrong type. The element's own type is not declared, there is no diagnostic, and every non-empty response fails to decode. The construct is valid. It is the compiling twin of `issues/response-collection-inline-element-not-declared.md`, where the operation has a single response, no `Response` type exists, and the same reference is unresolved.

## Reproducer

`<scratchpad>/repro/bodies/side-response-map-value-is-sealed-response.json`

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},
 "paths":{"/query":{"post":{"responses":{
   "200":{"description":"ok","content":{"application/json":{"schema":{
     "type":"object","additionalProperties":{"type":"object","properties":{"a":{"type":"string"}}}}}}},
   "default":{"description":"e","content":{"application/json":{"schema":{
     "type":"object","properties":{"m":{"type":"string"}}}}}}}}}}}
```

Observed (re-run 2026-11-22): all phases pass, `diagnostics: []`, `compile exit 0`. The whole operation class:

```kotlin
public class Post internal constructor(private val __client: HttpClient) {
  public suspend operator fun invoke(): Response {
    val response = __client.post("query")
    return when (response.status.value) {
      200 -> Response.Ok(response.body())
      else -> Response.Default(response.status, response.body())
    }
  }

  public sealed interface Response {
    public data class Ok(
      public val `value`: Map<String, Response>,
    ) : Response

    @Serializable
    public data class DefaultBody(public val m: String? = null)

    public data class Default(
      public val status: HttpStatusCode,
      public val `value`: DefaultBody,
    ) : Response
  }
}
```

The object `{a}` is declared nowhere.

Run time, generated client against a MockEngine:

```
200 {"k":{"a":"x"}}  ->  io.ktor.serialization.JsonConvertException: Illegal input: Class discriminator was missing and no default serializers were registered in the polymorphic scope of 'Response'.
200 {}               ->  Ok(value={})
400 {"m":"x"}        ->  Default(status=400 Bad Request, value=DefaultBody(m=x))
```

Only the empty map decodes: `Response` is an interface without a serializer, so it is decoded as an open polymorphic type.

Variants, run on 2026-11-22; both compile with `diagnostics: []`:

- A second status without content instead of the `default` (`404` with a description only): `Ok(value: Map<String, Response>)` again. Any second response is enough.
- A list of an inline `oneOf[$ref A, $ref B]` next to a `default`: `Ok(value: List<Response>)`. This is the variant found in the census.

## What the spec says

`additionalProperties` with a schema, and `items` with a `oneOf`, are plain Schema Objects, and an operation may declare any number of responses (OAS 3.0.3 §4.7.24, §4.7.16). The `200` body is `{"k":{"a":"x"}}`.

## Root cause

Traced by reading; the variants match it.

1. Typed: every response model of an operation has the naming context `path/method/Response` (`typed/src/commonMain/kotlin/io/github/nomisrev/openapi/routes/Return.kt:46`), and a map passes its own name on to its value type (`transformers/Object.kt:142-143`: `inner = ap.value.toModel(name, context)`), as an array does to its items (`transformers/Collection.kt:77`). The inline value therefore has the class name `<Path>.Post.Response` (`renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/TypeMapping.kt:91-94`).
2. Renderer: with more than one response the operation gets `sealed interface Response` (`needsSealedInterface`, `ClientRendererResponses.kt:16-19`; `buildSealedResponseTypeSpec`, `:343-355`), nested in the method class: the same qualified name.
3. `buildSealedResponseCaseTypeSpec` (`ClientRendererResponses.kt:398-473`): the case's model is the `Model.Dictionary`, which is not a route-inline `ContextHolder` (`isRouteInlineModel`, `ClientRendererInlineModels.kt:93-94`), so no inline type is built (`:438-448`) and the value type is `inlineModelScope.remapResponseType(model, config)` (`:453`).
4. `remapResponseType` (`OperationInlineModelScope.kt:19-39`): a `Model.Dictionary` goes straight to `remap(model.toTypeName(config))` (`:30`, `:38`), that is `Map<String, <Path>.Post.Response>`. No remap exists for the value, because `collectionItemCandidateOrNull` returns `null` for anything but a `Model.Collection` (`:316`) and, for a collection, for a union item (`:341-344`). Nothing declares the value type.
5. The emitted name `Post.Response` resolves to the sealed interface, so the file compiles.

The decode failure follows: `response.body()` asks for `Map<String, Response>`, and `Response` is a sealed interface without `@Serializable`. The message was observed; why kotlinx.serialization chooses a polymorphic serializer for it was not traced.

Not traced: the per-media-type response paths (`buildMultiContentTypeResponseSpecs`, `ClientRendererResponses.kt:49`) and the range cases (`buildRangeResponseCaseTypeSpec`, `:481-535`, which calls the same `remapResponseType` at `:504` but nests the body under the case); a `default`-only map next to a typed `200`.

## Correct final API

The element is a declared type of its own, and the case refers to it.

```kotlin
public sealed interface Response {
  @Serializable
  public data class A(public val a: String? = null)          // name: see the open decision

  public data class Ok(public val `value`: Map<String, A>) : Response

  @Serializable
  public data class DefaultBody(public val m: String? = null)
  public data class Default(public val status: HttpStatusCode, public val `value`: DefaultBody) : Response
}
```

Wire: decoding only. `200 {"k":{"a":"x"}}` -> `Response.Ok(mapOf("k" to A(a = "x")))`. For the list variant, `200 [{"a":"x"},{"b":1}]` -> `Response.Ok(listOf(<case A>, <case B>))`.

Open decision: the name of the element type, shared with `issues/response-collection-inline-element-not-declared.md`. Here the name `Response` is not available at all: it is the sealed interface. Options: after its properties, as the inline object item of a list is named today (`A`, `IdAndName`; `collectionItemSimpleName`); the case's body name (`OkBody`, as `bodyTypeName` gives for an inline object case that is not the case itself); a fixed item name (`Item` / `Value`) for elements without properties, such as a union.

Open decision: whether the typed layer should give the value of a map and the item of an array a naming context of their own (for example a nested `AdditionalProperties` / item step), so that an element can never have the name of its container's context. That would remove this class of collision at the source and changes the context names of every inline collection element, on the request side too.

Until the fix, the minimum is a guard: a case's value type must not mention the sealed interface it is a case of.

## Fix slice

- Renderer: the fix slice of `issues/response-collection-inline-element-not-declared.md`: `collectionItemCandidateOrNull` accepts a `Model.Dictionary` and union elements, the element is declared in the response owner (`responseOwnerClassName`, `OperationInlineModelScope.kt:97-99`), and `remapResponseType` rebuilds `Map<String, ...>` / `List<...>` around the declared name.
- The declared name is allocated against the names the sealed interface already contains (`Ok`, `Default`, `DefaultBody`, other items).
- One slice with that report and `issues/response-array-of-arrays-loses-a-level.md`.

## Proof

- Failing test first: golden `ClientSpec` cases for the reproducer and the list-of-union variant; a test that no generated case property has the type of its own sealed interface.
- Runtime: MockEngine tests on the generated API with the three responses shown above; the first must decode.
- Integration tests: not checked for `github.json`, `openai.yaml`, `youtrack.json`. A generic check over their generated sources (a `value` property of a sealed `Response` case whose type mentions the bare `Response`) would show whether they contain it.

## Affected documents

List-of-inline-union variant, generated and compiling (found by a script scan of the census specs, then verified in the census sources):

- slack.com [4b4bd2539a8ae61e458d]: `GET /pins.list` (`api/PinsList.kt:38`) and `GET /users.identity` (`api/UsersIdentity.kt:39`): `Ok(value: List<Response>)` next to a `default`.
- iqualify.com [650bd450c0795410ed36]: `POST /offerings/{offeringId}/users`, `207`: `MultiStatus(value: List<Response>)` (`api/Offerings.kt:2518`).
- maif.local:otoroshi [87a15ba2538db9ddc816]: `GET /api/auths`, `200`: `Ok(value: List<Response>)` (`api/Api.kt:149`).

Construct present, not reached:

- vercel.com [f9815cb31c0e7dc128b3]: `POST /v8/artifacts`, 200 = map of an inline union, and `GET /v2/deployments/{idOrUrl}/events`, 200 = list of an inline union, both next to other responses. Stops in typed (`issues/null-type-schema-crash.md`).

Total 3 generating it, 4 sites. The map-of-inline-object variant: none in the census outside mist.com, where the operation has a single response and the reference is unresolved (the other report). The scan is a heuristic over inline response schemas; a response that reaches the same model through `allOf` or a `$ref` to a response component with other nesting may be missed. Verified by running: the reproducer, the two variants, and the MockEngine run.
