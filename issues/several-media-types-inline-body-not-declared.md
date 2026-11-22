# With several request media types, only the default body's inline type is considered, and by single-body rules

Found 2026-11-22 (census `exploration/build/census-2026-11-22-exact`, at `5e51e36d`).

**Status:** open

Stage: compile. 2 of 1,547 documents (influxdata.com, mist.com). When a request body has several media types, every media type gets an `invoke` overload typed with the context name `<Method>.Body`, but the declarations are computed from the default body alone and by the rules of the single-body rendering. Two variants: (A) the default JSON body is an inline union, which the single-body rendering never names; (B) an inline object sits under a media type that is not the default. In both, `Post.Body` is referenced and not declared. The source documents are valid. `issues/form-body-inline-types-missing-next-to-json.md` (open) describes the same "only the default body declares" decision for form bodies; it does not cover a `SetBody` or a union.

## Reproducer

All re-run with `run.sh` on 2026-11-22.

### Variant A: the default body is an inline union of `$ref`s (influxdata.com)

`<scratchpad>/repro/bodies/several-media-union-body.json`

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},
 "paths":{"/query":{"post":{
   "requestBody":{"content":{
     "application/json":{"schema":{"oneOf":[{"$ref":"#/components/schemas/A"},{"$ref":"#/components/schemas/B"}]}},
     "application/vnd.flux":{"schema":{"type":"string"}}}},
   "responses":{"200":{"description":"ok"}}}}},
 "components":{"schemas":{
   "A":{"type":"object","properties":{"a":{"type":"string"}}},
   "B":{"type":"object","properties":{"b":{"type":"integer"}}}}}}
```

Observed: all phases pass, `diagnostics: []`, `compile exit 1`. The whole operation class:

```kotlin
public class Post internal constructor(private val __client: HttpClient) {
  public suspend operator fun invoke(body: Post.Body? = null) {
    val response = __client.post("query") {
      contentType(ContentType.Application.Json)
      setBody(body)
    }
    if (response.status.value != 200) throw ResponseException(response, "")
  }

  public suspend operator fun invoke(body: String? = null) {
    val response = __client.post("query") {
      body?.let {
        contentType(ContentType("application", "vnd.flux"))
        setBody(it)
      }
    }
    if (response.status.value != 200) throw ResponseException(response, "")
  }
}
```

```
api/Query.kt:19:51: error: unresolved reference 'Body'.
api/Query.kt:22:9: error: cannot infer type for type parameter 'T'. Specify it explicitly.
```

Control (compiles): the same `oneOf` under `application/json` alone, `<scratchpad>/repro/bodies/oneof-single-media.json`, gives `invoke()`, `invoke(body: A)`, `invoke(body: B)`.

### Variant B: an inline object under a non-default media type (mist.com)

`<scratchpad>/repro/bodies/several-media-non-default-inline-body.json`

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},
 "paths":{"/query":{"post":{
   "responses":{"200":{"description":"ok"}},
   "requestBody":{"content":{
     "application/json":{"schema":{"type":"object"}},
     "application/xml":{"schema":{"type":"object","properties":{"a":{"type":"string"}}}}}}}}}}
```

Observed: all phases pass, `diagnostics: []`, `compile exit 1`.

```kotlin
public suspend operator fun invoke(body: JsonElement? = null) { ... contentType(ContentType.Application.Json) ... }

public suspend operator fun invoke(body: Post.Body? = null) {
  val response = __client.post("query") {
    body?.let {
      contentType(ContentType.Application.Xml)
      setBody(it)
    }
  }
  ...
}
```

```
api/Query.kt:29:51: error: unresolved reference 'Body'.
api/Query.kt:31:15: error: cannot infer type for type parameter 'T'. Specify it explicitly.
api/Query.kt:31:15: error: cannot infer type for type parameter 'R'. Specify it explicitly.
api/Query.kt:31:15: error: candidate 'fun <T, R> T.let(block: (T) -> R): R' is inapplicable because of a receiver type mismatch.
api/Query.kt:31:19: error: cannot infer type for type parameter 'T'. Specify it explicitly.
api/Query.kt:33:11: error: cannot infer type for type parameter 'T'. Specify it explicitly.
```

The same six messages when the JSON body is a `$ref` (`<scratchpad>/repro/bodies/json-ref-next-to-inline-xml.json`: `application/json` = `$ref A`, `application/xml` = inline `{b: integer}`); there the first overload is `invoke(body: A? = null)`.

## What the spec says

Each entry of `content` is an independent representation of the request body with its own schema (OAS 3.0.3 §4.7.13 Request Body Object, §4.7.14 Media Type Object). An inline `oneOf` and an inline object are plain Schema Objects under any media type.

## Root cause

Traced.

`renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/ClientRendererOperations.kt:275-311`: when `bodyVariants.size > 1` every variant gets its own overload through `toInvokeFunSpec(usesNestedBodyType = false, selectedBody = variant.body)`, and `toInvokeParameterSpecs` types the argument as `type.toTypeName(config)` for a `SetBody` (`:855`) and for an `OverloadedBody` (`:869`): the context name `<Method>.Body`.

The declarations are computed independently of the variants, from `body.defaultOrNull()` alone (`typed/src/commonMain/kotlin/io/github/nomisrev/openapi/routes/Route.kt:163-175`: the first JSON, XML, octet-stream or plain-text body):

- Variant A. `ClientRendererOperations.kt:70`, `overloadedBody = body?.defaultOrNull() as? OverloadedBody`, and `directInlineTypeSpecs` (`ClientRendererRequestBody.kt:667-685`) declare only the cases of the union; here the cases are `$ref`s, so nothing. `inlineBodyTypeSpec` returns `null` for an `OverloadedBody` (`ClientRendererRequestBody.kt:583`), because the single-body rendering never names the union: it emits one overload per case. The several-bodies branch does name it. `typed/.../routes/RequestBody.kt:190-200` is where the union becomes an `OverloadedBody`.
- Variant B. `inlineBodyTypeSpec` (`ClientRendererRequestBody.kt:582`) looks at `defaultOrNull()` only, so the inline object of any other variant is never declared.

## Correct final API

Variant A: the JSON variant is rendered as the single-body case is, one overload per case, next to the overload of the other media type.

```kotlin
public suspend operator fun invoke(body: A)          // Content-Type: application/json
public suspend operator fun invoke(body: B)          // Content-Type: application/json
public suspend operator fun invoke(body: String)     // Content-Type: application/vnd.flux
```

Variant B: the XML object is declared, under a name of its own.

```kotlin
public suspend operator fun invoke(body: JsonElement? = null)   // Content-Type: application/json
public suspend operator fun invoke(body: XmlBody? = null)       // Content-Type: application/xml

@Serializable
public data class XmlBody(public val a: String? = null)
```

Open decision: the name of an inline body under a non-default media type.

1. Always qualified by the media type (`XmlBody`), like the response side (`contentTypeResponseTypeName` gives `<ContentType>Response`, `bodyTypeName` gives `<Status><ContentType>Body`, `ContentTypeStrategy.kt:95-111`).
2. `Body` when it is the only inline body of the operation (variant B and the `$ref`-next-to-inline-XML spec), qualified only when two inline bodies would share the name.

The same decision is needed for `issues/two-inline-bodies-of-different-media-types-share-one-class.md`, where two inline bodies differ and today share one class.

Open decision (variant A): whether a nullable/optional union body keeps a no-body overload (`invoke()`), as the single-media control generates, in addition to the per-case overloads.

Wire: each overload sends its own `Content-Type`; the JSON bodies are `{"a":"x"}` / `{"b":1}`, the flux body is the string as given.

## Fix slice

- Renderer: derive the declared inline types from every variant in `toOperationTypeSpec` / `addOperationInlineTypes` (`ClientRendererOperations.kt:62-101`, `135-147`) instead of from `defaultOrNull()`.
- For an `OverloadedBody` variant in the several-bodies branch, emit the per-case overloads (`distinctCaseSignatures`) instead of one overload typed with the unnamed union.
- Name the bodies of different media types differently when both are inline (the decision above); `toKotlinSignature` (`ContentTypeStrategy.kt:234-242`) then tells them apart.

## Proof

- Failing test first: golden `ClientSpec` cases for the three reduced specs.
- Runtime: MockEngine tests on the generated API: variant A, `invoke(A(a = "x"))` sends `application/json` and `{"a":"x"}`, `invoke("from(bucket:...)")` sends `application/vnd.flux` and the text; variant B, the XML overload sends `application/xml`.
- Integration tests: not checked for `github.json`, `openai.yaml`, `youtrack.json`.

## Affected documents

- influxdata.com [0c204911aa4ad745ebae]: `POST /query`, `application/json` = `oneOf[Query, InfluxQLQuery]` next to `application/vnd.flux` = string; `body: Post.Body? = null` at `Query.kt:44` and `:108` (one per response media type). Variant A. `issues/README.md` notes that influxdata.com "fails to compile on errors the duplicate hid", without a report.
- mist.com [5d2a9c76b41d4671c72b]: `POST /api/v1/sites/{site_id}/devices/{device_id}/clear_arp`, `application/json` = `type: object` without properties (rendered `JsonElement`) next to `application/xml` = inline object with 3 properties; `invoke(body: Post.Body? = null)` at `Api.kt:25761`. Variant B.

Total 2. Verified by running: the four reduced specs (three failing, one control). Not run: the full documents; they were verified by source line and spec shape. mist.com also fails on other causes.
