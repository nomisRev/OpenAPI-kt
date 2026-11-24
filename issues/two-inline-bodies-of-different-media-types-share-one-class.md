# Two inline request bodies of different media types share one class; the second schema is dropped

Found 2026-11-22 (census `exploration/build/census-2026-11-22-exact`, at `5e51e36d`).

**Status:** fixed in `5787705c`, see below

Stage: none fails; the client compiles and is wrong. 0 of 1,547 documents were observed generating it; 2 documents have the construct and stop in typed on other causes (loket.nl, spoonacular.com). A request body with an inline object under `application/json` and a different inline object under `application/xml` is generated as one `Body` class, the schema of the first of the two media types, and one `invoke(body, requestType)` that sends that class under either media type. The other schema is not generated and there is no diagnostic. The construct is valid. Found as a side observation while tracing `issues/several-media-types-inline-body-not-declared.md`.


## Decided and fixed on 2026-11-23 (`5787705c`)

Decided by the project owner: one rule for every inline type of the request bodies of an operation with several media types. Equal inline types are declared once (`Body`, `Body.Size`); different ones are each named after the method of their media type (`JsonBody`, `XmlBody`, `FormBody`, `MultipartBody`), never `Body` for the first; a `oneOf` body is an overload per case with every case declared; a form or multipart body whose schema is a `$ref` takes the types of that component. Typed names the bodies (`NamingContext.MediaTypeBody`, `routes/RequestBodyNames.kt`); equal is equality of the models without descriptions and titles, and the target of a reference counts. Proved by `RequestBodyMediaTypeNamesSpec` in typed, `MediaTypeBodyNamesSpec` (golden `client/media-type-body-names`: every type a signature names is declared, no schema is dropped) and `MediaTypeBodyNamesRuntimeTest` (`json` sends `{"a":"x"}`, `xml` sends `{"b":1}`).

remove.bg, clickmeter.com, microsoft.com:cognitiveservices-Training, smart-me.com, here.com:tracking, gerermesaffaires.com, openbankingproject.ch, mist.com and influxdata.com compile. shutterstock.com has 2 errors left, of `issues/inline-enum-list-default-qualifier.md`.

Decided 2026-11-23 and done in `a4e4bfb5`: a type that several media types share is `Body`, one that a single media type has is named after it (`Body` next to `YamlBody`); a nested type that differing bodies share is `Body.Realm`, nested in the class `Body` when there is one and in a namespace `object Body` otherwise. Not decided: two shared groups (JSON and XML share one body, YAML and CBOR another) keep the joined names `JsonXmlBody` and `CborYamlBody`.

Left open: a form that is the only media type and a `$ref` still names its field types by the path (`Post.Body.Protocol`); sharing of nested types is one level deep; a shared nested type in the `Body` namespace is not a target a pointer reference can share; `normalizedForSharingKey` and `normalizedForCompatibility` drop the target of a reference, so two list bodies whose items differ in a `$ref` target only would share one `Item` (read, not run).

## Reproducer

`<scratchpad>/repro/bodies/side-two-inline-bodies-one-class.json`

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},
 "paths":{"/query":{"post":{
   "responses":{"200":{"description":"ok"}},
   "requestBody":{"content":{
     "application/json":{"schema":{"type":"object","properties":{"a":{"type":"string"}}}},
     "application/xml":{"schema":{"type":"object","properties":{"b":{"type":"integer"}}}}}}}}}}
```

Observed (re-run 2026-11-22): all phases pass, `diagnostics: []`, `compile exit 0`. The whole operation class:

```kotlin
public class Post internal constructor(private val __client: HttpClient) {
  public suspend operator fun invoke(body: Body? = null, requestType: RequestType) {
    val response = __client.post("query") {
      body?.let {
        contentType(requestType.contentType)
        setBody(it)
      }
    }
    if (response.status.value != 200) throw ResponseException(response, "")
  }

  @Serializable
  public data class Body(public val a: String? = null)

  public enum class RequestType(public val contentType: ContentType) {
    Json(ContentType.Application.Json),
    Xml(ContentType.Application.Xml),
  }
}
```

The property `b` appears nowhere in the output.

Variants, run on 2026-11-22:

- The two media types in the other order (`application/xml` first): `data class Body(public val b: Long? = null)`; now the JSON schema `{a}` is the one dropped. Which schema survives depends on the order of `content`.
- A third media type with another type (`text/plain` = string) next to the two: `invoke(body: Body? = null, requestType: RequestType)` plus `invoke(body: String? = null)`; `Body` is still `{a}` only.

Run time, generated client of the reproducer against a MockEngine with the JSON content negotiation the generated constructor installs:

```
invoke(Body(a = "x"), RequestType.Json)  ->  Content-Type: application/json, body {"a":"x"}
invoke(Body(a = "x"), RequestType.Xml)   ->  java.lang.IllegalStateException: Fail to prepare request body for sending.
```

The second line fails because no XML converter is installed; that is a separate matter from this report (not investigated). With one installed, the client would send `{a}` as XML where the document declares `{b}`. Not run.

## What the spec says

Each key of `content` is a media type with its own Media Type Object and its own `schema` (OAS 3.0.3 §4.7.13, §4.7.14). Nothing ties the schema of one representation to another. A document may declare different shapes per media type; loket.nl does so for two versions of one JSON media type (`application/json;version=2018-12-31` next to `application/json;version=2021-03-29`).

## Root cause

Traced by reading; each step matches the observed output.

1. Typed: every body of an operation is named `path/method/RouteBody`, whatever its media type (`typed/src/commonMain/kotlin/io/github/nomisrev/openapi/routes/RequestBody.kt:185`). The two `Model.Object`s differ in their properties and have the same naming context, so both have the class name `<Path>.Post.Body` (`renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/TypeMapping.kt:86-89`).
2. Renderer, overloads: `detectSignatureClashes` (`ContentTypeStrategy.kt:204-224`) compares the variants by `toKotlinSignature` (`:234-242`), which for a `SetBody` is `type.toTypeName(config).toString()`: the class name, not the model. The two bodies count as one signature and become `RequestBodyStrategy.ClashingWithEnum`. `addOperationInvokeFunctions` adds the `RequestType` enum (`ClientRendererOperations.kt:187-189`) and one overload (`:242-256`), whose body parameter is taken from `clashingVariants.first().body` (`toInvokeFunSpecWithRequestType`, `:519-527`).
3. Renderer, declaration: `inlineBodyTypeSpec` (`ClientRendererRequestBody.kt:576-598`) renders `defaultOrNull()` only (`:582`): the first JSON, XML, octet-stream or plain-text body in declaration order (`typed/.../routes/Route.kt:163-175`). The other variant's model is never rendered.

No step compares the two models, so nothing can report that they differ.

Not traced: what the typed layer's own consumers of `Route.nested` do with two different models under one context; whether form or multipart bodies next to a JSON body can meet the same clash (they have other signatures, `ContentTypeStrategy.kt:244-256`); response bodies of several media types (in typed they too share one context, `Response`, `routes/Return.kt:46`; the renderer has per-media-type names for them, `contentTypeResponseTypeName`; whether two different inline response objects under one status are kept apart was not examined here).

## Correct final API

Each media type's schema is a type of its own and each overload takes the type of its media type. When the signatures differ there is no `RequestType` argument.

```kotlin
public suspend operator fun invoke(body: JsonBody? = null)   // Content-Type: application/json, {"a":"x"}
public suspend operator fun invoke(body: XmlBody? = null)    // Content-Type: application/xml, <... b ...>

@Serializable public data class JsonBody(public val a: String? = null)
@Serializable public data class XmlBody(public val b: Long? = null)
```

Bodies that really are the same schema under several media types keep one class and the `RequestType` argument, as today.

Open decision: the names.

1. Every inline body of an operation with several inline bodies is qualified by its media type (`JsonBody`, `XmlBody`), like `<ContentType>Response` on the response side.
2. The default body keeps `Body` and only the others are qualified (`Body`, `XmlBody`). Then the meaning of `Body` depends on the order of `content`.

It is the same decision as in `issues/several-media-types-inline-body-not-declared.md`.

Open decision: where the names differ. (a) In typed: the naming context of a body carries the media type when the operation has more than one inline body, so the two models have different identities everywhere. (b) In the renderer: the context stays `RouteBody` and the renderer allocates one class name per distinct model. (a) changes `NamingContext`, which is serialized; (b) leaves two different models under one context name in the typed layer.

Open decision: two media types that differ only in a parameter (loket.nl: `application/json;version=A` / `;version=B`) with different schemas. The identifier of a media type ignores parameters (`contentTypeIdentifierBase`, `ContentTypeStrategy.kt:261-273`), so both would be `JsonBody`; they need a rule (`JsonBody` / `JsonBody2` through `uniqueName`, or the parameter in the name).

Until the fix, the minimum is a diagnostic: two request bodies of one operation with the same class name and different models must not pass silently.

## Fix slice

- Give the inline bodies of different media types different names when their models differ (decision above), in `RequestBody.kt:185` or in the renderer.
- `toKotlinSignature` then distinguishes them and `detectSignatureClashes` yields `SeparateOverloads`.
- Declare the inline type of every variant, not only of `defaultOrNull()`: the fix slice of `issues/several-media-types-inline-body-not-declared.md`. The two reports are one slice.
- A warning or error when two variants still share a class name with different models.

## Proof

- Failing test first: a typed test asserting that the two bodies of the reproducer are two models with two names (if decided in typed); a golden `ClientSpec` case with both classes and both overloads; the same for the reversed order, asserting that the output does not depend on the order of `content`.
- Runtime: MockEngine test on the generated API: `invoke(JsonBody(a = "x"))` sends `application/json` and `{"a":"x"}`; the XML overload sends `application/xml` and a body with `b` (needs an XML converter in the test client).
- Integration tests: not checked for `github.json`, `openai.yaml`, `youtrack.json`.

## Affected documents

None observed generating the wrong class. Construct present, not reached (script scan of the census specs for operations with two or more non-form inline object bodies whose schemas differ after removing descriptions and examples; the scan is a heuristic and the generated output of these documents does not exist):

- loket.nl [3c2fbbbed59d2e29a55f]: 4 operations with two versions of `application/json` and different inline schemas, for example `PUT /providers/employers/employees/{employeeId}` (`application/json;version=2018-12-31` / `;version=2021-03-29`). Stops in typed on a malformed media type key (`Bad Content-Type format: applicationjson;version=2018-01-01`).
- spoonacular.com [4a9c4965908d786c301b]: 3 operations with an empty media type key next to `application/json`, for example `POST /recipes/analyze`. Stops in typed (`Form URL encoded body must be an object`).

Verified by running: the reproducer, the two variants, and the MockEngine run.

## The response side (2026-11-24, `2b9ab244`)

The responses of several media types follow the same idea since `2b9ab244`: equal inline schemas are one `Response`,
the type several media types share is `Response` next to `YamlResponse`, and an operation is only split by its
response media types where their types differ. With several request media types the method is named after the request
media type (`json(body)`, `jsonAcceptingPdf(body)`), no longer after the response first (`jsonJson`). See
`issues/response-media-type-methods.md`.
