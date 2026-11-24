# A form body next to a JSON body references `Post.Body.<Enum>` types that are never generated

**Status:** fixed in `5787705c`, see below
**Confirmed:** census 2026-11-14 (branch openapi-3.2-streaming)
**Stage:** compile
**Impact:** 4 of 1,547 documents (clickmeter.com, microsoft.com:cognitiveservices-Training, remove.bg, smart-me.com). clickmeter also has 2 `conflicting declarations`; all four have other errors from other reports (empty enum name, `url` shadowing, response owner, renamed path class).
**Source spec valid:** yes — several media types for one request body, each with the same `$ref` schema (OAS 3.0.3 §4.7.13 Request Body Object, `content` map).


## Decided and fixed on 2026-11-23 (`5787705c`)

Decided by the project owner: one rule for every inline type of the request bodies of an operation with several media types. Equal inline types are declared once (`Body`, `Body.Size`); different ones are each named after the method of their media type (`JsonBody`, `XmlBody`, `FormBody`, `MultipartBody`), never `Body` for the first; a `oneOf` body is an overload per case with every case declared; a form or multipart body whose schema is a `$ref` takes the types of that component. Typed names the bodies (`NamingContext.MediaTypeBody`, `routes/RequestBodyNames.kt`); equal is equality of the models without descriptions and titles, and the target of a reference counts. Proved by `RequestBodyMediaTypeNamesSpec` in typed, `MediaTypeBodyNamesSpec` (golden `client/media-type-body-names`: every type a signature names is declared, no schema is dropped) and `MediaTypeBodyNamesRuntimeTest` (`json` sends `{"a":"x"}`, `xml` sends `{"b":1}`).

remove.bg, clickmeter.com, microsoft.com:cognitiveservices-Training, smart-me.com, here.com:tracking, gerermesaffaires.com, openbankingproject.ch, mist.com and influxdata.com compile. shutterstock.com has 2 errors left, of `issues/inline-enum-list-default-qualifier.md`.

Decided 2026-11-23 and done in `a4e4bfb5`: a type that several media types share is `Body`, one that a single media type has is named after it (`Body` next to `YamlBody`); a nested type that differing bodies share is `Body.Realm`, nested in the class `Body` when there is one and in a namespace `object Body` otherwise. Not decided: two shared groups (JSON and XML share one body, YAML and CBOR another) keep the joined names `JsonXmlBody` and `CborYamlBody`.

Left open: a form that is the only media type and a `$ref` still names its field types by the path (`Post.Body.Protocol`); sharing of nested types is one level deep; a shared nested type in the `Body` namespace is not a target a pointer reference can share; `normalizedForSharingKey` and `normalizedForCompatibility` drop the target of a reference, so two list bodies whose items differ in a `$ref` target only would share one `Item` (read, not run).

## Status on 2026-11-23

Still reproduces at `8383c7f1`; no fix was attempted. One more document, stopped by an error diagnostic until `347f754e`:

- gerermesaffaires.com [37d0bed704388e1f57cc]: 24 operations have `application/json` next to `multipart/form-data`, each through a `$ref` to `components.requestBodies`. The multipart schema is inline (`allOf` of one inline object) and has fields with inline types: the object `Accounting` (with an enum `Workbook` inside), the enums `Type`, `Status`, `Order`, and others. 20 errors `unresolved reference` on arguments typed `Post.Body.<X>` (`api/Spaces.kt:6501` `accounting: Post.Body.Accounting? = null`) and 3 `unresolved reference 'value' on receiver of type 'Any'` cascades (`:7073` `append("Type", type.value)`); 23 of its 38 errors (full run on 2026-11-23). The other 15 are the JSON union of the same operations, `issues/several-media-types-inline-body-not-declared.md`.

This is a multipart body, where the reports so far had form bodies; half 2 of the root cause is the same branch. An inline object field is new: it is sent as `append("Accounting", Json.encodeToString(accounting))` and its class is not declared either. In 15 of the operations the JSON body is an inline `oneOf`, so there is no `Body` class at all; the reference is unresolved at its first step where the both-inline variant below fails at the second.

Reduced: `<scratchpad>/repro/exposed/several-media-inline-union-next-to-multipart.json`, shown in the other report's section of the same date; lines 42 and 46 of its output are this cause.

Line references under "Root cause", as of `8383c7f1`:

- half 1: `formUrlEncoded` names the schema at `typed/.../routes/RequestBody.kt:152` (was `:143`); `formDataToBody` at `:111-120`; the JSON body at `:95`;
- half 2: `inlineBodyTypeSpec` is `ClientRendererRequestBody.kt:579-600`, the form and multipart branches at `:587-588` (were `:584-585`); `defaultOrNull` is `typed/.../routes/Route.kt:185-197`; the form and multipart argument types are `formData.type.toTypeName(config)` at `ClientRendererOperations.kt:932` and `:944` (were `:882`, `:894`).

Total now 6 (the five of 2026-11-22 were not re-run).

## Status on 2026-11-22

Still reproduces, on the reduced specs and in the census of 2026-11-22 (`exploration/build/census-2026-11-22-exact`, commit `5e51e36d`). No fix was attempted; nothing changed for it.

Documents that fail on it now: clickmeter.com [23d8e065f3aa6785b5e0] (16 errors, all this cause), microsoft.com:cognitiveservices-Training [39cdf9cd72fdf1d39084] (6, all this cause), remove.bg [4d455157dea43d5708dc] (10, plus their 10 cascades; no other error), smart-me.com [e3426242c60b04dcddba] (14, all this cause), and shutterstock.com [78f9beaa8179a6b4b749] (2 of its 4 errors) through a new variant.

New since the first report:

- The other errors the Impact line mentions for the four documents (empty enum name, `url` shadowing, response owner, renamed path class) are gone; this cause is all that is left in them. For smart-me.com the references are now `Post.Body.FolderType`, relative to the right class: the owner-class part (`issues/route-inline-type-owner-class-mismatch.md`, suffix variant) no longer shows.
- `unresolved reference 'value' on receiver of type 'Any'` in remove.bg is the cascade of `unresolved reference 'Body'` on the parameter type (exactly 10 of each), not a separate cause.
- Two inline variants, see "Variants" below: an inline form schema next to a JSON `$ref`, and both schemas inline (shutterstock.com), where the form fields are looked up in the JSON body's class.
- nexmo.com:sms and nexmo.com:verify hit half 1 of the root cause without a JSON body next to the form: their form body is a `$ref`, gets a path context, and then fails on the fixed-value variant of `issues/route-inline-type-owner-class-mismatch.md`. With the component's name they would not hit that defect.

The reproducer file named below is gone with its scratchpad; the same spec is `<scratchpad>/repro/names-b/form-body-inline-types-missing-next-to-json.json` (and, with other names, `<scratchpad>/repro/bodies/form-next-to-json.json`) and gives the same two errors on 2026-11-22. The line references under "Root cause" are the current ones.

## Symptom

```
Removebg.kt:58:22: error: unresolved reference 'Body'.              channels: Post.Body.Channels? = null,
Removebg.kt:86:41: error: unresolved reference 'value' on receiver of type 'Any'.   append("channels", channels.value)
```

## Minimal reproducer

`/private/tmp/claude-501/-Users-simonvergauwen-Developer-OpenAPI-kt/a0df68b9-ccc6-4d18-981e-753c6b12368d/scratchpad/repro/form-body-ref-inline-types.json`

```json
{"openapi":"3.0.3","info":{"title":"t","version":"1"},
 "paths":{"/removebg":{"post":{"requestBody":{"required":true,"content":{
   "application/x-www-form-urlencoded":{"schema":{"$ref":"#/components/schemas/RemoveBg"}},
   "application/json":{"schema":{"$ref":"#/components/schemas/RemoveBg"}}}},
   "responses":{"204":{"description":"ok"}}}}},
 "components":{"schemas":{"RemoveBg":{"type":"object","properties":{
   "channels":{"type":"string","enum":["rgba","alpha"]},"size":{"type":"string"}}}}}}
```

Observed:

```kotlin
public class Post internal constructor(private val client: HttpClient) {
  public suspend operator fun invoke(channels: Post.Body.Channels? = null, size: String? = null) { ... append("channels", channels.value) ... }
  public suspend operator fun invoke(body: RemoveBg) { ... }
  // no `object Body`
}
Removebg.kt:22:55: error: unresolved reference 'Body'.
Removebg.kt:27:41: error: unresolved reference 'value' on receiver of type 'Any'.
```

With only the form media type the same spec compiles: `public object Body { enum class Channels }` is emitted in `Post`.

## Variants

Found on 2026-11-22; both run on that day, all phases pass, `diagnostics: []`, `compile exit 1`.

### An inline form schema next to a JSON `$ref`

`<scratchpad>/repro/bodies/form-inline-next-to-json.json`

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},"paths":{"/query":{"post":{"responses":{"200":{"description":"ok"}},"requestBody":{"required":true,"content":{"application/x-www-form-urlencoded":{"schema":{"type":"object","properties":{"channels":{"type":"string","enum":["rgba","alpha"]}}}},"application/json":{"schema":{"$ref":"#/components/schemas/R"}}}}}}},"components":{"schemas":{"R":{"type":"object","properties":{"size":{"type":"string"}}}}}}
```

```kotlin
public suspend operator fun invoke(channels: Post.Body.Channels? = null) { ... }
public suspend operator fun invoke(body: R) { ... }
// no `object Body`
Query.kt:21:55: error: unresolved reference 'Body'.
Query.kt:26:41: error: unresolved reference 'value' on receiver of type 'Any'.
```

Half 1 of the root cause does not apply here (there is no reference to name the schema by); half 2 alone is enough.

### Both schemas inline: the form fields are looked up in the JSON body's class (shutterstock.com)

`<scratchpad>/repro/names-a/form-enum-next-to-json-body.json`

```json
{"openapi":"3.0.3","info":{"title":"t","version":"1"},"paths":{"/token":{"post":{"requestBody":{"content":{"application/json":{"schema":{"type":"object","properties":{"expires":{"type":"boolean"}}}},"application/x-www-form-urlencoded":{"schema":{"type":"object","properties":{"expires":{"type":"string","enum":["true","false"]}}}}}},"responses":{"204":{"description":"ok"}}}}}}
```

```kotlin
public suspend operator fun invoke() { ... }
public suspend operator fun invoke(body: Body? = null) { ... }
public suspend operator fun invoke(expires: Body.Expires? = null) { ... }
public data class Body(val expires: Boolean? = null)        // the JSON body; no `Expires` anywhere
Token.kt:40:54: error: unresolved reference 'Expires'.
Token.kt:45:39: error: unresolved reference 'value' on receiver of type 'Any'.
```

Here a `Body` class exists, the JSON one, and the form field types are resolved inside it. Two different schemas have one name, `<path>.Post.Body`: typed names the form body under the same context as the JSON body (`RequestBody.kt:143` for the form, `RequestBody.kt:94,119` for JSON).

This can compile with the wrong types. In shutterstock.com, `grantType: Body.GrantType` and `realm: Body.Realm` of the form overload compile only because the JSON body's class happens to nest enums of those names; the form overload is typed with the JSON body's enums.

Side observation, read from the generated reduced client, not a compile error and not investigated further: `invoke()`, `invoke(body: Body? = null)` and `invoke(expires: Body.Expires? = null)` can all be called without arguments; the two optional-only overloads differ only by parameter type.

## What the spec says

Each entry of `content` is an independent representation of the body; the form entry must be callable with the fields of `RemoveBg`.

## Root cause

Traced; two halves.

1. `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/routes/RequestBody.kt:143` (`formUrlEncoded`): the form schema is always converted under `NamingContext.path(segments, method).nest(RouteBody)`, also when it is a `$ref`. So `RemoveBg.channels` is a second enum named `<Path>.Post.Body.Channels`, not the component's `RemoveBg.Channels`. The multipart twin does it the other way: `formDataToBody` (`RequestBody.kt:116-120`) names a `$ref` schema by the reference (remove.bg's multipart overload correctly says `RemoveBgMultipart.Channels`).
2. `renderer/.../ClientRendererRequestBody.kt:576-598` (`inlineBodyTypeSpec`): the `Body` namespace object for form/multipart nested types is emitted only when the form body is `defaultOrNull()` (the form and multipart branches at lines 584-585). `Route.Bodies.defaultOrNull` (`typed/.../routes/Route.kt:163-175`) prefers JSON/XML/octet-stream/text, so next to a JSON body nothing emits `Body`, while the form overload still references it (`ClientRendererOperations.kt:882`, `formData.type.toTypeName(config)`).

Half 2 is the same decision as `issues/several-media-types-inline-body-not-declared.md` (influxdata, mist).

## Correct final API

One enum per schema, shared by both overloads:

```kotlin
public suspend operator fun invoke(channels: RemoveBg.Channels? = null, size: String? = null)   // form
public suspend operator fun invoke(body: RemoveBg)                                             // JSON
```

Wire: the form overload sends `channels=rgba&size=...` as `application/x-www-form-urlencoded`; JSON unchanged. For an inline (non-`$ref`) form schema next to another body, the nested types stay under the operation, in a namespace that does not collide with the JSON body's public `Body` class (cbe28917).

## Fix slice

- typed: in `formUrlEncoded`, name a `$ref` schema by its reference, as `formDataToBody` does. This fixes all 4 census documents (all are `$ref` schemas shared between JSON and form). It does not fix shutterstock.com (2026-11-22, both schemas inline): that needs the renderer half, and typed must give the form body a context distinct from the JSON body's (`RequestBody.kt:143`).
- renderer: emit the nested types of every form/multipart body of the operation, not just the default one. Open decision: where they live when the JSON body is an inline `Body` class (nest them in that class if structurally equal, or a `FormBody` namespace).
- Check `Read`/`Write` context suffixes when switching to the reference name (`SchemaContext.Write`).

## Proof

- Failing test first: golden `ClientSpec` case of the reproducer (JSON + form, same `$ref`, inline enum property), asserting `RemoveBg.Channels` in the form overload; a second case with inline schemas.
- MockEngine: form overload sends `channels=rgba`.
- Integration tests: `openai.yaml` has 3 operations with JSON + form bodies, `github.json` has form/multipart mentions; none has an inline-typed field in a non-default form body (the integration projects compile), so they do not cover this.

## Affected documents

clickmeter.com [23d8e065f3aa6785b5e0], microsoft.com:cognitiveservices-Training [39cdf9cd72fdf1d39084], remove.bg [4d455157dea43d5708dc], smart-me.com [e3426242c60b04dcddba]. Total 4 (every `unresolved reference 'Body'` on a parameter typed `<Method>.Body.<X>`).

On 2026-11-22 the same four, verified by source and spec (not rerun, except remove.bg): every erroring line is a form-overload argument typed `<Method>.Body.<X>`, and the operation has `application/x-www-form-urlencoded` with a `$ref` schema next to `application/json` with the same `$ref`.

- clickmeter.com [23d8e065f3aa6785b5e0]: 16 errors, all this cause (for example `protocol: Post.Body.Protocol?`, `type: Post.Body.Type?`).
- microsoft.com:cognitiveservices-Training [39cdf9cd72fdf1d39084]: 6, all this cause.
- remove.bg [4d455157dea43d5708dc]: `POST /removebg` and `POST /improve` have `application/json`, `application/x-www-form-urlencoded` (both `$ref RemoveBgJson`) and `multipart/form-data`. `Removebg.kt:58` `channels: Post.Body.Channels?`; the file has no `object Body`. 10 errors plus the 10 `value` cascades, no other error (full run).
- smart-me.com [e3426242c60b04dcddba]: 14, all this cause.

New on 2026-11-22, the both-inline variant:

- shutterstock.com [78f9beaa8179a6b4b749]: `POST /v2/oauth/access_token`. JSON schema: `expires: boolean`, `grant_type` and `realm` enums. Form schema: `expires: {type: string, enum: ["true","false"]}`, same `grant_type` and `realm`. `V2.kt:5299` `expires: Body.Expires? = null` -> `unresolved reference 'Expires'`; `V2.kt:5315` `expires.value` -> the `value` cascade. 2 of its 4 errors; the other 2 are `issues/inline-enum-list-default-qualifier.md`.

Total 5.

## The response side (2026-11-24, `2b9ab244`)

The responses of several media types follow the same idea since `2b9ab244`: equal inline schemas are one `Response`,
the type several media types share is `Response` next to `YamlResponse`, and an operation is only split by its
response media types where their types differ. With several request media types the method is named after the request
media type (`json(body)`, `jsonAcceptingPdf(body)`), no longer after the response first (`jsonJson`). See
`issues/response-media-type-methods.md`.
