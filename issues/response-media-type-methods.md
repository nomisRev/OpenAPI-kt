# The methods of an operation with several response media types

**Status:** built in `2b9ab244`, after four findings in the same code (`b01fc5f3`, `60659bdb`, `ea9ed809`, `6a809da2`;
the last is taken out again in `449f08bc`, see finding d).
The regression of `2b9ab244` in the statuses that are no success status is fixed in `5107fcbc` (see "2026-11-25").
A method of several response media types is named after all of them since `963439a3` (see the last section; the
sections before it still say `json()` and `videoMp4()` for such a method, as they were written).
The places marked "chosen" below were not decided by the owner and wait for confirmation.

Decided by the owner on 2026-11-24 (`issues/README.md`, "Third round"). This report first describes the design, then
lists four findings that were seen on 2026-11-23 in the code that names and splits these methods; each was proved with
a failing test before it was fixed.

## What a document says, and what was generated

An OpenAPI response declares its content per media type, and a request body does too:

```json
"post": {
  "requestBody": { "content": { "application/json": { "schema": { "$ref": "#/components/schemas/Pet" } },
                                "application/xml":  { "schema": { "$ref": "#/components/schemas/Pet" } } } },
  "responses": { "200": { "content": {
    "application/json": { "schema": { "$ref": "#/components/schemas/Pet" } },
    "application/xml":  { "schema": { "$ref": "#/components/schemas/Pet" } } } } } }
```

Until `2b9ab244` an operation whose success responses (`2XX` statuses and ranges) declare more than one media type had
a method per response media type, whatever the types: `get.json()` and `get.xml()`, each with its own type
(`JsonResponse`, `XmlResponse`) even for equal schemas. With several request media types it had a method per pair,
named response first: `jsonJson(body)`, `jsonXml(body)`, `xmlJson(body)`, `xmlXml(body)` for the document above.

## The three rules

Whether the response media types split the operation is decided by the success responses, as before (chosen: the rules
say "every response media type of the operation"; the media types of a `4XX`, `5XX` or `default` response never were
a method, see "Open" below). Two media types give the same Kotlin type when the whole result of their methods is the
same: for every success status the same primitive, the same component, a list or map of the same, or inline schemas
that are equal, descriptions and titles aside (`kotlinTypeKey` and `returnTypeKey` in `ContentTypeStrategy.kt`). A
constraint or a default of a primitive does not make another type. A status that one media type does not declare
makes the results differ (chosen: its sealed type has no case for that status): `200` as JSON and XML with `201` as
JSON only stays `json()` and `xml()`.

### 1. Every response media type gives the same Kotlin type: no split

The operation has the methods it has with one response media type: `invoke`, or a method per request media type. Each
sends every success media type as `Accept`, one value per media type in the order of the document, and the response is
read by its `Content-Type` through the content negotiation of the client (`response.body()`). The document above:

```kotlin
public suspend fun json(body: Pet): Pet {
  val response = __client.post("same-with-body") {
    `header`(HttpHeaders.Accept, ContentType.Application.Json)
    `header`(HttpHeaders.Accept, ContentType.Application.Xml)
    contentType(ContentType.Application.Json)
    setBody(body)
  }
  if (response.status.value != 200) throw ResponseException(response, "")
  return response.body()
}
public suspend fun xml(body: Pet): Pet  // the same, with contentType(ContentType.Application.Xml)
```

Equal inline schemas under several media types are declared once, as `Response` (or as the case of the sealed
`Response`, `Created(value: CreatedBody)`), like `Body` on the request side. A string under JSON and under another
media type is one `String`; Ktor does not convert a `String`, so the generated code reads a JSON string when the
response arrives as JSON and the text otherwise:

```kotlin
return if (response.contentType()?.let { it.match(ContentType.Application.Json) || it.contentSubtype.endsWith("+json", ignoreCase = true) } == true)
  response.body<JsonPrimitive>().let { ... it.content ... } else response.body()
```

Chosen: an operation with one success media type sends no `Accept` of its own, as before (the content negotiation of
the client sends that of its converters); `Accept` lists the success media types, not those that only an error status
declares, as the methods per media type always did.

### 2. The types differ and the request has no choice: a method per response media type

No body, or one request media type. As before: `"application/json": Pet` next to `"application/pdf": binary` is

```kotlin
public suspend fun json(): Pet        // Accept: application/json
public suspend fun pdf(): ByteArray   // Accept: application/pdf
```

### 3. The types differ and the request has several media types

The method is named after the request media type, and accepts the same response media type when the response declares
it, otherwise the first response media type of the document. Every other pair is `<request>Accepting<Response>`.
Request JSON or XML, response JSON (`Pet`) or PDF (bytes):

```kotlin
public suspend fun json(body: Pet): Pet                    // sends JSON, accepts JSON
public suspend fun xml(body: Pet): Pet                     // sends XML, accepts JSON: the first declared
public suspend fun jsonAcceptingPdf(body: Pet): ByteArray
public suspend fun xmlAcceptingPdf(body: Pet): ByteArray
```

This replaces `jsonJson`, `jsonXml`, `pdfJson`, `pdfXml`. Chosen: an optional body of several media types is left out
by a method named after each response media type, `json()` and `pdf()`, the methods rule 2 gives a request without a
body (before, `json()` and `pdf()` too). `json()` then stands next to `json(body: Pet? = null)`; both accept JSON, and
a call without arguments is the first.

### Some response media types give one type

Decided: the media types of one type are one method, named after the first of them, which accepts them all; a media
type of another type is its own method. JSON and XML with `Pet` next to PDF: `json(): Pet` (`Accept: application/json,
application/xml`) and `pdf(): ByteArray`. In rule 3 a request media type is paired with the method that accepts it
(`xml(body)` accepts JSON and XML here).

Chosen, by the names of the request side (`Body` next to `YamlBody`): the inline type several media types share is
`Response`, next to the type of a single media type, `YamlResponse`; with two such groups each has the names of its
media types in alphabetical order, `JsonXmlResponse` and `CborYamlResponse`, as `JsonXmlBody` and `CborYamlBody` (the
method is still named after the first in the document, `yaml()`).

The names of media types are those of the request side (`requestMediaTypeNames`): `json`, `xml`, `textPlain`,
`form`, `multipart`, a range by its type (`image`, `application`, `any`), numbered from 2 when two methods would have
one name, with a warning (findings c and d below).

## Tests

- `ResponseMediaTypeMethodsSpec` (golden `client/response-media-type-methods`, 16 paths): the signatures and the
  `Accept` statements of every rule. 10 of its 12 tests failed before the change; the two that passed pin what did
  not change (rule 2 and `/coverage`).
- `ResponseMediaTypeMethodsRuntimeTest` (MockEngine, on the generated client): the `Accept` and `Content-Type` each
  method sends, read through a client without content negotiation so that the header is what the method sends, and
  that a response of each accepted `Content-Type` decodes. No XML, YAML or CBOR format is on the test classpath: the
  client reads those media types with its JSON converter, so the tests prove that a response labelled
  `application/xml` is read by its `Content-Type`, not that XML is parsed.
- `ContentTypeStrategyTest`: the grouping, the names and the pairing.
- Changed goldens, each by rule 1: `response-separate-methods` (`invoke(): Response`), `json-string-bodies`,
  `ignored-header-parameters` (a string as JSON and as text or CSV is one `invoke(): String`),
  `operations-body-request-type` (`textPlain(body)`, `textXMarkdown(body)` in place of four crossed methods),
  `request-media-type-methods` (`/negotiated`: `xml`, `form`, `multipart`; `/ranged-response`: `json`, `form`).
  `operation-named-step` kept its two methods next to a step: its `text/plain` response is now bytes.
- Integration clients: OpenAI `POST /images/edits` is `multipart`, `json`, `multipartAcceptingTextEventStream`,
  `jsonAcceptingTextEventStream` (was `jsonMultipart`, `jsonJson`, `textEventStreamMultipart`, `textEventStreamJson`);
  `GET /videos/{video_id}/content` is `videoMp4()`, which accepts `video/mp4` and `image/webp` (both bytes), next to
  `json()` (was `videoMp4()`, `imageWebp()`, `json()`). GitHub and YouTrack did not change.
- Real documents, generated and compiled without a census, all 13 compile: godaddy.com (two documents), bigoven.com,
  Magento B2B, Noosh, ndhm.gov.in Gateway, apisetu.gov.in transportmn (their crossed methods are all rule 1 now),
  Alerter System API (`jsonAcceptingLdJson`, `ldJsonAcceptingJson`, `textHtmlAcceptingLdJson`), PdfBroker.io
  (`jsonAcceptingPdf`, `multipartAcceptingImageGif`), VocaDbWeb, vtex Subscriptions, elmah.io, QuickChart.

## Open

- Decided and fixed in `5107fcbc`, see "2026-11-25": a status that is no success status with several media types of
  different types.
- Whether `Accept` should also list the media types that only an error status declares.
- A response body that is the target of a JSON Pointer `$ref` is named by its media type in the typed layer, so two
  equal inline schemas of which one is such a target count as different types and still split. Looked at on
  2026-11-25 and left: it is not the rule of pointers; `issues/ref-json-pointer-not-resolved.md` ("2026-11-25") says
  what a change needs.
- A media type named `toString`, `hashCode` or `equals`, on either side: a known issue, not implemented by the
  owner's decision of 2026-11-25 ([media-type-named-like-member-of-any](media-type-named-like-member-of-any.md)).

## Findings in the same code

Document of the proofs: `ResponseMediaTypeFindingsSpec` (golden `client/response-media-type-findings`), read at runtime
by `ResponseMediaTypeFindingsRuntimeTest`. Before the fixes the generated client of that document did not compile
(`conflicting overloads` for `textPlain`, `'hashCode' hides member of supertype 'Any'`, the same for `toString`).

### a. The range of every media type after JSON returned the JSON model (fixed in `b01fc5f3`)

```json
"200": { "content": {
  "application/json": { "schema": { "$ref": "#/components/schemas/Pet" } },
  "*/*": { "schema": { "type": "string", "format": "binary" } } } }
```

`any()` was `suspend fun any(): Pet`: `modelForContentType` took the first media type of the response that the
accepted one matches in either direction, and `application/json` matches `*/*`. With `*/*` written first the result
was right. Now a media type the operation accepts reads the model declared under it, or else under a range the
response declares that admits it (a `2XX` that only declares `*/*` still answers `json()`); a declared media type is
never the answer for an accepted range. `any(): ByteArray`; at runtime `any()` sends `Accept: */*` and returns the
bytes of an `application/pdf` response.

### b. A status with two media types was read as its case, which has no serializer (fixed in `60659bdb`)

```json
"404": { "content": {
  "application/json": { "schema": { "type": "object", "properties": { "message": { "type": "string" } } } },
  "application/problem+json": { "schema": { "type": "object", "properties": { "message": { "type": "string" } } } } } }
```

With several media types the case of a status holds the body (`data class NotFound(val value: NotFoundBody)`), with
one it is the body. The operation read `response.body<Response.NotFound>()` for both, and `NotFound` is not
serializable when it holds the body: every such `404` failed at runtime. It is now `Response.NotFound(response.body())`.
The golden `client/json-pointer-unshared-response` had the same line and changed with it. At runtime a `404` of
either media type is `NotFound(NotFoundBody("gone"))`.

Not changed, and open (see the README): the body that is read is the one of `application/json`, or of the first media
type, whatever the `Content-Type` of the response. Here the two schemas are equal; where they differ, the response of
the other media type is read as the wrong type.

### c. Two response media types with one name were two methods of one signature (fixed in `ea9ed809`)

```json
"200": { "content": {
  "text/plain": { "schema": { "type": "string" } },
  "application/text-plain": { "schema": { "type": "integer" } } } }
```

Both were `textPlain()` (`conflicting overloads`); the types were numbered already (`TextPlainResponse`,
`TextPlain2Response`), the methods were not. The methods of response media types are now named by
`requestMediaTypeNames`, the rules of the request side: numbered from 2 in the order of the document, a media type
before a range, and `form` and `multipart` for `application/x-www-form-urlencoded` and `multipart/form-data`
(they were `xWwwFormUrlencoded` and `multipartFormData` as a response; no golden and no integration client had one).
The type a method returns is named after the method. Each numbered method is a warning:
`GET /same-name: the response media types text/plain and application/text-plain would both be the method 'textPlain',
so application/text-plain is 'textPlain2'.` The request side numbered without a warning
until `022f4c7a` (see "2026-11-25" below).

### d. A response media type named like a member of `Any` does not compile (`6a809da2`, taken out again in `449f08bc`)

Known issue, not implemented by the owner's decision of 2026-11-25; see
[media-type-named-like-member-of-any](media-type-named-like-member-of-any.md). What follows describes `6a809da2`,
which `449f08bc` reverts: the methods are `hashCode()` and `toString()` again, and the path `/members-of-any` is no
longer in `ResponseMediaTypeFindingsSpec`.

```json
"200": { "content": {
  "application/json": { "schema": { "$ref": "#/components/schemas/Pet" } },
  "application/hash-code": { "schema": { "type": "string", "format": "binary" } },
  "application/to-string": { "schema": { "type": "string" } } } }
```

`suspend fun hashCode(): ByteArray` and `suspend fun toString(): String` hide members of `Any`. The method of
such a media type takes the first free number, `hashCode2()`, `toString2()`, with a warning:
`GET /members-of-any: the method of the response media type application/to-string would hide the member 'toString' of
Any, so it is 'toString2'.` At runtime `toString2()` sends `Accept: application/to-string` and returns the text.

The name is chosen without asking, by the rule for a name that is taken (a number); the owner may prefer another.
`equals` is left: a method of a response media type never takes one argument of type `Any?`. Seen and not changed:
the method of a *request* media type of such a name, `toString(body: Pet? = null)`, compiles as an overload, and a
call without arguments is then the member of `Any`.

## 2026-11-25: a status with media types of different types is read by `Content-Type` (fixed in `5107fcbc`)

Decision of the owner: an operation that is not split dispatches a status with several media types by the
`Content-Type` of the response to the case of that media type, exactly as a split operation does; where the media
types of the status give the same Kotlin type it is one case. Nothing the document declares may become undecodable.

What was built, for every operation alike (`mediaTypeCases` in `ContentTypeStrategy.kt`):

- The media types of a status that is no success status are grouped by Kotlin type, with the key that decides the
  split of the operation. One group is one case (`NotFound`), also in a split operation, which had a case per media
  type for equal types before. Several groups are a case each, named after the first media type of the group
  (`JsonNotFound`, `ScimJsonNotFound`); in an operation that is not split they are cases of its `Response`.
- The response is read into the case whose media types its `Content-Type` matches, a media type before a range, a
  string as a JSON string under a JSON media type and as the text otherwise. A `Content-Type` the status does not
  declare, or none, is read as the case of `application/json`, or else the first (as the split operations did).
- Chosen, by the same rule: a range of statuses (`JsonStatus4XX`, `TextPlainStatus4XX`) and `default` (`JsonDefault`,
  `TextPlainDefault`). `default` read one body in every operation before, also in a split one.
- Chosen: an operation whose only response is such a status returns a sealed `Response` of its cases; it returned
  the JSON body.
- A consequence: the body of such a media type that a JSON Pointer leads to has a class now, so a reference to it is
  that class (`Problems.Get.Response.XmlNotFound.NotFoundXmlBody` in the golden `client/json-pointer-unshared-response`)
  and no longer a copy in each place.

Tests: `ResponseSeparateMethodsStatusRuntimeTest` (failed at `5107fcbc^` on the `application/scim+json` response of
the golden `client/response-separate-methods`, which has `JsonNotFound` and `ScimJsonNotFound` again);
`ResponseStatusMediaTypeCasesSpec` (golden `client/response-status-media-type-cases`, 7 paths) and
`ResponseStatusMediaTypeCasesRuntimeTest`, which reads a response of every declared `Content-Type` of a status, a
range and `default`, in a split operation too; `ContentTypeStrategyTest`; `JsonPointerUnsharedResponseSpec` and its
runtime test for the consequence above.

Integration clients: in GitHub 56 operations whose `400` declares `BasicError` as JSON and `ScimError` as
`application/scim+json` have `JsonBadRequest` and `ScimJsonBadRequest` in place of `BadRequest`, and 3 have
`JsonUnprocessableEntity` and `ScimJsonUnprocessableEntity`. OpenAI and YouTrack did not change. No other real
document was run.

Not changed: the names of the cases are not reserved against the other types of the class of a split operation, as
before.

## 2026-11-25: the method of a request media type that is numbered is a warning (built in `022f4c7a`)

Decision of the owner: the request side gets the warning the response side has. Two request media types of one
operation with one name are `form` and `form2` as before, and each numbered method is now a warning:
`POST /form-charsets: the request media types application/x-www-form-urlencoded and
application/x-www-form-urlencoded; charset=utf-8 would both be the method 'form', so
application/x-www-form-urlencoded; charset=utf-8 is 'form2'.` Test: `RequestMediaTypeMethodsSpec`, "two request media
types with one name are numbered, with a warning" (failed before). No golden and no integration client changed.

Not built, by the decision of the owner of the same day: the method of a request media type named like a member of
`Any` (`toString(body: Pet? = null)`, of which a call without arguments is `Any.toString`). No document of the
corpus has such a media type.

## 2026-11-25: one method after grouping is `invoke`; `GET /videos/{video_id}/content` has two (not changed, needs a decision)

Decision of the owner: when an operation ends up with exactly one method after the response media types are grouped
(rule 1) and the request has no choice (no body, or one request media type), that method is the plain `invoke`
(`get()`, `post(body)`), not a method named after the first media type of the group. A named method stays only
where the caller really chooses: several request media types, or response groups of different types. As the example
of what must change, OpenAI `GET /videos/{video_id}/content` was named: today `videoMp4()`, accepting `video/mp4`
and `image/webp`; it must be `get()`.

What was found, before anything was built:

- The rule is what `2b9ab244` built. `contentTypeStrategy()` (`ContentTypeStrategy.kt`) groups the success media
  types by Kotlin type, and one group is `ContentTypeStrategy.SingleContentType`: the operation has `invoke`, which
  accepts every media type of the group. `ResponseMediaTypeMethodsSpec` pins it ("response media types of one type
  are one method that accepts each": `/same` is `operator fun invoke(): Pet`, `/strings` is
  `operator fun invoke(): String`), and so do the goldens `client/response-separate-methods` and
  `client/json-string-bodies`. No operation of a golden or of an integration client has one group and a named
  method.
- `GET /videos/{video_id}/content` does not have one method after grouping. Its `200` declares three media types:
  `video/mp4` and `image/webp`, both bytes, and `application/json`, a string. That is two groups of different types,
  so two methods: `videoMp4(variant): ByteArray`, which accepts `video/mp4` and `image/webp`, and
  `json(variant): String`. `videoMp4` is named so because a group of several media types is named after the first
  of them in the document ("Some response media types give one type" above); the pin is "the response media types of
  one type next to another are one method that accepts them" (`/grouped`: `json(): Pet` next to `pdf(): ByteArray`).
- By the decision as it is worded this operation keeps its named methods: the caller chooses between the bytes and
  the JSON string, which are response groups of different types. `get()` for it contradicts that sentence, so
  nothing was changed, and no hand-written integration code calls either method.

What is to decide, for an operation with several groups, one of which has several media types:

1. As it is: `videoMp4()` and `json()`.
2. The first group of the document is `invoke`, the others are named: `get(): ByteArray` and `get.json(): String`.
   This is a rule for every split operation (`get.json(): Pet` and `get.pdf()` would be `get(): Pet` and
   `get.pdf()`), and it makes one media type the default of the operation.
3. Another name for a group of several media types than its first member (the name says `mp4` and the method
   accepts `image/webp` too).

## 2026-11-25: a method of several media types is named after all of them (built in `963439a3`)

Decision of the owner, on the question above (option 3): a group of several response media types that give one
Kotlin type is named after all its members, joined with `Or` in the order of the document. OpenAI
`GET /videos/{video_id}/content` is `videoMp4OrImageWebp()` next to `json()`. This holds wherever a group names
something: the method, and under rule 3 the part after `Accepting`. A group of one media type is unchanged, and one
group with no request choice stays `invoke`. The names of types do not change.

What was built (`responseMediaTypeMethodNames` and `responseMediaTypeGroupName` in `ContentTypeStrategy.kt`):

- The name of a method is the name of each of its media types by the rules of the request side
  (`requestMediaTypeNames`), joined with `Or`: `jsonOrXml()`, `yamlOrCbor()`, `jsonOrTextPlain()`. Under rule 3:
  `jsonAcceptingTextPlainOrTextCsv(body)`. The method a request media type is paired with keeps the name of the
  request media type (`xml(body)` accepts JSON and XML).
- Chosen: two media types of one group with one name (`text/plain` and `application/text-plain`, both a string) say
  it once, `textPlain`.
- Two methods with one name are numbered from 2 with the warning of finding c, a method of media types before the
  method of a range; the warning lists the media types of each method.
- Not changed, by "do not change type names": `Response`, `JsonXmlResponse`, `CborYamlResponse`, and the cases of a
  status that is no success status, which are still named after the first media type of their group
  (`JsonNotFound` for JSON and XML of one type). Whether those cases follow the rule is for the owner to say.

Tests, failing before: `ContentTypeStrategyTest` (the grouping and the names, numbering included);
`ResponseMediaTypeMethodsSpec` (`/grouped`, `/grouped-inline`, `/grouped-statuses`, `/grouped-strings`,
`/two-groups`, and the new path `/grouped-crossed` for rule 3); `ResponseMediaTypeMethodsRuntimeTest` calls each
renamed method and reads a response of every media type of the group
(`aGroupOfResponseMediaTypesIsNamedAfterAllOfThemAfterAccepting`).

Integration clients: OpenAI `GET /videos/{video_id}/content` is `videoMp4OrImageWebp(variant)` (was `videoMp4`);
no hand-written code calls it. GitHub, YouTrack and the round-trip example did not change. No other real document
was run.
