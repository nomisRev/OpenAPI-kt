# A `multipart/form-data` body whose schema is a string, an array or a map is `setBody(value)` labelled `multipart/form-data`, without a boundary

**Status:** fixed in the working tree on 2026-12-03. Unsupported whole-body multipart variants are omitted with a diagnostic. When every variant is unsupported, the operation receives the existing `operation-not-generated` warning. Binary file bodies and forms with named fields remain supported. The [regression suite](../renderer/src/jvmTest/kotlin/io/github/nomisrev/render/MultipartWholeBodySpec.kt) covers strings, arrays, maps and inline unions, alone and alongside JSON. Jira Cloud and Meshery each skipped three unsupported variants and retained their alternative bodies. Both clients compiled and passed JVM class loading.
**Confirmed:** generated-client loopback capture on 2026-12-03, below.
**Stage:** runtime (array, map, union: no converter) / wire (string: a body no server can parse)
**Impact:** census of 2026-11-25, counted again: 9 call sites with `contentType(ContentType.MultiPart.FormData); setBody(…)` in 4 of 1,547 documents. 6 of them are not binary and are still generated this way: The Jira Cloud platform REST API [ae2b609d3d04e763ffcb] (3, `body: List<String>?`) and Meshery API [273f272bf8b411fe785a] (2 `body: String?`, 1 `body: List<SelectedGrafanaConfig>`). The 3 binary ones are a `file` part since `de70a92c`. None in the three integration clients; no golden has the shape.
**Source spec valid:** yes as a document (OAS 3.0.3 §4.7.14 allows any schema under a media type), but it does not describe a form: see "What the spec says".

## Loopback investigation, 2026-12-03

Four generated POST methods sent whole-body multipart inputs to a JDK loopback listener using the generated default client (Ktor CIO 3.5.2 with JSON content negotiation). A string body `hello` arrived as the five literal bytes with `Content-Type: multipart/form-data`, without a boundary or part headers. A list of two strings, a string-to-string map and the string case of a referenced union each raised `IllegalStateException: Fail to prepare request body for sending.` The listener received zero requests for those three calls. Generation emitted no diagnostics for this fixture.

A separate inline union input also exposed a source-generation issue: the operation referenced `Post.Body` without emitting its declaration. The runtime union test used a named component so it could exercise request preparation.

## Symptom

Jira Cloud, `PUT /rest/api/3/filter/{id}/columns`: `"multipart/form-data": {"schema": {"type": "array", "items":
{"type": "string"}}}`. Generated (`results/ae2b609d3d04e763ffcb/sources/…/api/Rest.kt:5854-5858`):

```kotlin
public suspend fun multipart(body: List<String>? = null): Response {
  …
      body?.let {
        contentType(ContentType.MultiPart.FormData)
        setBody(it)
      }
```

Meshery, `POST /api/system/adapter/manage`: `"multipart/form-data": {"schema": {"type": "string"}}` gives
`multipart(body: String? = null)` with the same two statements.

Read from the code and from Ktor, not run:

- `List<String>` (or a list of a component, a map, a union): `ContentNegotiation` has no converter for
  `multipart/form-data`, the list stays the body, and `HttpSend` throws "Fail to prepare request body for sending.
  The body type is: …, with Content-Type: multipart/form-data".
- `String`: Ktor sends a string as it is. The request has `Content-Type: multipart/form-data` without `boundary`
  and a body that is not multipart. A server answers 400 or reads no field.

The method compiles, has an ordinary signature and there is no warning.

## Minimal reproducer

Not run.

```json
"requestBody": { "required": true, "content": {
  "multipart/form-data": { "schema": { "type": "array", "items": { "type": "string" } } } } }
```

Expected today, by `addMultipartRefBodyCode`: `invoke(body: List<String>)` with
`contentType(ContentType.MultiPart.FormData)` and `setBody(body)`, as in the census output above.

## What the spec says

RFC 7578 §4.1: the parts are delimited by a boundary that is given as the `boundary` parameter of the media type,
and §4.2: each part has a `Content-Disposition` with a `name`. OAS 3.0.3 §4.7.14 ("Special Considerations for
multipart Content") describes the parts by the properties of an object schema. A schema that is no object has no part names, so OpenAPI gives no
serialization for it. For Jira the schema leaves out the field name: the description of the operation in the same
document says "The parameters for this resource are expressed as HTML form data" and shows
`curl -X PUT -d columns=summary -d columns=description`.

## Root cause

`typed/.../routes/RequestBody.kt:146-158` (`formDataToBody`): an object becomes `Multipart.Value` with a field per
property, anything else `Route.Body.Multipart.Ref(model, …)`. `renderer/.../ImplRenderer.kt:1243-1265`
(`addMultipartRefBodyCode`): a `Model.ByteArray` is a form with one `file` part (`de70a92c`); the `else` branch
(`:1260-1263`) writes the content type and `setBody(value)`. `renderer/.../GenerationDiagnostics.kt:584` counts every
`Multipart.Ref` as supported, so no diagnostic is raised. The form-urlencoded twin of this shape is
`form-urlencoded-non-object-body.md` (there the document stops in typed; its current state was not checked).

## The API we want

Nothing can be sent that the document describes, so the variant is not generated. To decide:

1. Refuse it the way an unsupported form body is refused: a warning and no method when the operation has another
   request media type; an error for the operation, listed in the root KDoc, when it is the only one (the mechanism
   fixed in `render-with-diagnostics-throws-on-parameter-errors.md`). Recommended.
2. The caller's block, as a media type without a schema gets
   (`multipart(block: HttpRequestBuilder.() -> Unit)`): the operation stays callable and the caller builds the
   form. It hides that the schema was ignored; with a warning it is a reasonable second choice, and the better one
   for Jira, where the caller knows the field name.
3. Guess a part name (as the binary case does with `file`). Not recommended: there is nothing to guess from.

A `$ref` to an object is not concerned: `formModel()` resolves it and it is a `Multipart.Value`.

## How to prove the fix

- Failing test first: a `ClientSpec`-style suite `MultipartNonObjectBodySpec` with three operations (array of
  strings, string, and array next to an `application/json` body). Assert the diagnostics: one error naming the
  media type and the schema kind for the first two, one warning for the third, whose `json(body)` is generated and
  `multipart` is not. Today there is no diagnostic and three `multipart`/`invoke` methods. A MockEngine test of
  today's behaviour (`invoke(listOf("a"))` throws) is optional: it only pins the fault.
- Integration clients: unchanged.
- Census: Jira Cloud loses three `multipart` methods and Meshery three, and both gain warnings. Each of these
  operations declares a second request media type (`*/*` in the Jira operation that was opened, `application/json`
  in the three of Meshery), so no operation is lost. No change in what compiles.
