# A response that is an array of arrays of an inline object returns `List<A>`: one level is lost

Found 2026-11-22 (census `exploration/build/census-2026-11-22-exact`, at `5e51e36d`).

**Status:** fixed in `b99bb900` on the response side: the type keeps every level (`List<List<A>>`, `List<Map<String, A>>`), proved by `NestedCollectionResponseSpec` and `NestedCollectionResponseRuntimeTest`; vtex.local:Logistics-API now returns `List<List<Response>>`. Left open: the request side (overloaded-body cases) is still untraced, and an item declared nullable appears to lose its `?` on this path (read in the code, no reproducer yet).

Stage: none fails; the client compiles and is wrong. 1 of 1,547 documents generates it (vtex.local:Logistics-API, which fails to compile on another cause); 1 more has the construct and stops in typed (loket.nl). A response `array<array<inline object>>` is returned as `List<A>`. Every wrapper between the outermost array and the inline object or enum is dropped: a third array level, and a map (`array<map<inline object>>`), are lost the same way. There is no diagnostic, and decoding a real response fails at run time. The construct is valid. Found as a side observation while tracing `issues/response-collection-inline-element-not-declared.md`.

## Reproducer

`<scratchpad>/repro/bodies/side-response-list-of-list-flattened.json`

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},
 "paths":{"/query":{"post":{"responses":{"200":{"description":"ok","content":{"application/json":{"schema":{
   "type":"array","items":{"type":"array","items":{"type":"object","properties":{"a":{"type":"string"}}}}}}}}}}}}}
```

Observed (re-run 2026-11-22): all phases pass, `diagnostics: []`, `compile exit 0`. The whole operation class:

```kotlin
public class Post internal constructor(private val __client: HttpClient) {
  public suspend operator fun invoke(): List<A> {
    val response = __client.post("query")
    if (response.status.value != 200) throw ResponseException(response, "")
    return response.body()
  }

  @Serializable
  public data class A(public val a: String? = null)
}
```

Run time, generated client against a MockEngine:

```
200 [[{"a":"x"}],[{"a":"y"}]]  ->  io.ktor.serialization.JsonConvertException: Illegal input: Unexpected JSON token at offset 1: Expected start of the object '{', but had '[' instead at path: $[0]
200 []                         ->  []
```

Only the empty outer array decodes.

Variants, run on 2026-11-22; all compile with `diagnostics: []`:

| Response schema | Generated return type | Expected |
|---|---|---|
| `array<array<{a}>>` (the reproducer) | `List<A>` | `List<List<A>>` |
| `array<map<{a}>>` (`items: {type: object, additionalProperties: {a}}`) | `List<A>` | `List<Map<String, A>>` |
| `array<array<array<enum x, y>>>` | `List<Response>` (`enum class Response`) | `List<List<List<Response>>>` |
| `array<array<{a}>>` next to a `default` response | `Response.Ok(value: List<A>)` | `Response.Ok(value: List<List<A>>)` |

The last row shows that the sealed-response path is affected as well as the direct return.

## What the spec says

`items` is a Schema Object and may itself be `type: array` (OAS 3.0.3 §4.7.24). The response is `[[{"a":"x"}]]`.

## Root cause

Traced by reading; the variants match it.

- `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/OperationInlineModelScope.kt:310-346`, `collectionItemCandidateOrNull`: for a `Model.Collection` response it finds the item to declare with `collection.inner.nestedOrNull()` (`:317`). `nestedOrNull()` (`typed/src/commonMain/kotlin/io/github/nomisrev/openapi/transformers/Nested.kt:6-8`) is recursive: it looks through every `Model.Collection` and `Model.Dictionary` down to the innermost model. The candidate records the innermost object or enum and where it is declared, not the wrappers it was found under.
- `responseCollectionItemGroupingKey` (`OperationInlineModelScope.kt:362-374`) computes the lookup key the same way (`inner.nestedOrNull()`, `:363`).
- `remapResponseType` (`:19-24`): for a `Model.Collection` whose key has a remap, the type is rebuilt as `ResponseCollectionListType.parameterizedBy(it)`: exactly one `List` around the item, whatever was between them. Only the nullability of the outer collection is kept.

It is called for the direct return (`ClientRendererResponses.kt:269-270`) and for a case of a sealed response (`:453`), hence the fourth variant.

A union item is not affected by this defect, because `collectionItemCandidateOrNull` has no candidate for it (`:341-344`) and `remapResponseType` then falls back to `model.toTypeName(config)`, which keeps the levels (`List<List<Post.Response>>`); that case does not compile, see `issues/response-collection-inline-element-not-declared.md`.

Not traced: request bodies. `nestedOverloadedBodyCandidates` (`:254-307`) and the `OverloadedCollectionItem` candidates also use `nestedOrNull()`, but their result is a class-name remap (`remap`, `:17`), not a rebuilt `List`; whether a case `array<array<inline object>>` of an overloaded body keeps its levels was not run. The same `nestedOrNull()` look-through on the request side is the cause of `issues/inline-array-body-flattened-as-object.md`.

## Correct final API

```kotlin
public suspend operator fun invoke(): List<List<A>>

@Serializable
public data class A(public val a: String? = null)
```

Wire: decoding only. `[[{"a":"x"}],[{"a":"y"}]]` -> `listOf(listOf(A(a = "x")), listOf(A(a = "y")))`. A map level stays a map: `List<Map<String, A>>`.

The name of the item class is not in question here (`A`, after its properties, `collectionItemSimpleName`); for elements that have no declaration today the name is an open decision in `issues/response-collection-inline-element-not-declared.md`.

## Fix slice

- Renderer: `remapResponseType` keeps the shape of the model and replaces only the innermost item: recurse through `Model.Collection` (`List<...>`) and `Model.Dictionary` (`Map<String, ...>`), keeping each level's nullability, and apply the remap at the leaf. Equivalently, apply `remap` (the class-name remap) to `model.toTypeName(config)` once the item's context name is registered in `typeRemaps`.
- `collectionItemCandidateOrNull` and `responseCollectionItemGroupingKey` may keep looking through the wrappers to find the item; they must not be the source of the type's shape.
- Fix together with `issues/response-collection-inline-element-not-declared.md` (same two functions).

## Proof

- Failing test first: golden `ClientSpec` cases for the four variants in the table.
- Runtime: MockEngine test on the generated API of the reproducer: `[[{"a":"x"}],[{"a":"y"}]]` decodes to two lists of one `A` each.
- Integration tests: not checked for `github.json`, `openai.yaml`, `youtrack.json`.

## Affected documents

- vtex.local:Logistics-API [f5c3036df0e25b62ac13]: `POST /api/logistics/pvt/shipping/calculate`, 200 `application/json; charset=utf-8` = array of array of an inline object. Generated `invoke(...): List<AditionalTimeBlockedDaysAnd...>` (`Api.kt:2359`): one `List`. Verified in the census sources and the spec. The document fails to compile on another cause (`issues/inline-array-body-flattened-as-object.md`), so this site was never the reported error.

Construct present, not reached (script scan of the census specs for inline response schemas that are an array wrapping at least one more array or map around an inline object or enum; a heuristic):

- loket.nl [3c2fbbbed59d2e29a55f]: `GET /providers/employers/conceptemployees/metadata/payrollAdministration/{payrollAdministrationId}/payScale/{payscaleKey}/paygrade/{paygradeKey}`, 200 = array of array of inline object. Stops in typed on a malformed media type key.

The scan found no such response in a document that compiles. Total 1 generating it. Verified by running: the reproducer, the three variants, and the MockEngine run.
