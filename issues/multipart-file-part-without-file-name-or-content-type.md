# A multipart file part has no file name and no content type, and the caller cannot give either

**Status:** fixed for scalar binary fields, binary arrays, and single-or-array binary unions. Found by the review of the generated code on 2026-11-30 (two reviewers, on the integration clients and on the corpus).
**Confirmed:** loopback captures on 2026-12-03 using the generated OpenAI client and a reduced generated client. Provider acceptance was outside the experiment.
**Stage:** wire / call site (a value the caller cannot express)
**Impact:** OpenAI: `Files.kt:85`, `Audio.kt:129` and the other `ByteArray` parts (the review counted 9 file parts); YouTrack: `integration-tests/youtrack/src/main/kotlin/io/youtrack/api/Issues.kt:391`. Corpus: the review counted 134 multipart bodies with a binary part in 53 documents (ably.net `p12File`, quotes.rest `image`, sakari.io `media`); one of them was opened again for this report (`69fbedc01d2851b4cfe4`, `Apps.kt:981`).
**Source spec valid:** yes (OAS 3.0.3 §4.7.14, "Special Considerations for multipart Content"; RFC 7578 §4.2).

## Wire investigation, 2026-12-03

The [OpenAI test](../integration-tests/openai/src/test/kotlin/io/openai/MultipartWireTest.kt) now parses the filename parameter and per-part Content-Type. With Ktor 3.3.3, both the one-image and two-image edit calls sent the supplied bytes in order. Each image carried its form field name and omitted both filename and media type. The transcription file showed the same behavior.

A reduced generated client using Ktor CIO 3.5.2 sent a scalar PDF field and two items of a binary array. With explicit `encoding.file.contentType: application/pdf` and `encoding.images.contentType: image/png`, the respective parts carried PDF, PNG and PNG media types. All three omitted the filename.

A temporary Kotlin prototype kept the byte-only method and added a separately named method accepting file values. Ktor’s filename-aware form builder emitted a PDF named `paper.pdf` and two parts named `images`, with filenames `first image.png` and `second.jpg`, media types PNG and JPEG, and payloads `89 50` and `00 ff`, in that order. This last experiment tested the writer’s ability to vary headers; a PNG-only schema would need to reject the JPEG override. The original byte-only call produced its original headers in the same run.

**Generated Kotlin API.** Keep the existing byte-only operation. Add a multipart-specific entry point accepting a file value with bytes, filename and optional media type. A distinct method name also works for `List<ByteArray>` and `List<FilePart>`, which erase to the same JVM parameter type. Keep file metadata out of shared JSON models. For OpenAI image edits, the existing union already accepts either one file or several; a metadata-aware entry point can accept an ordered list of file values for that field. Use the declared concrete media type when the caller omits it, and reject incompatible overrides. The generated OpenAI image-edit operation exposes this as `multipartFiles(image: List<FilePart>, prompt: String, …)`. A loopback regression verifies the filename, media type, order and payload of both images and the default media type of the mask.

## Symptom

`openai.yaml`, `CreateFileRequest`: `file: {type: string, format: binary}`, "The File object (not file name) to be
uploaded".

```kotlin
public suspend operator fun invoke(
  `file`: ByteArray,
  purpose: CreateFileRequest.Purpose,
  expiresAfter: FileExpirationAfter? = null,
): OpenAIFile {
  val response = __client.post("files") {
    setBody(MultiPartFormDataContent(formData {
      append("file", file)
```

Ktor's `append(key, ByteArray)` without headers writes the part

```
Content-Disposition: form-data; name=file
Content-Length: 1234
```

and nothing else: no `filename`, no `Content-Type`. The signature has no place for either. Server frameworks tell a
file from a text field by the `filename` parameter (multer, Spring `MultipartFile`, PHP `$_FILES`, Ktor's own
`PartData.FileItem`; named by the reviewers, not tested here). Where the name carries meaning the request cannot be
made right at all: OpenAI takes the audio format from the extension of the file name, YouTrack names the attachment
after it (both from the review, not checked against the services), and the description of Jira Cloud's attachment
operation in the census document `ae2b609d3d04e763ffcb` shows `curl … --form 'file=@"myfile.txt"'`.

## Minimal reproducer

Not run as a document; the Kotlin above is the generated code for this shape.

```json
"multipart/form-data": { "schema": { "type": "object", "required": ["file"], "properties": {
  "file": { "type": "string", "format": "binary" } } } }
```

## What the spec says

- RFC 7578 §4.2: "For form data that represents the content of a file, a name for the file SHOULD be supplied as
  well, by using a "filename" parameter of the Content-Disposition header field."
- OAS 3.0.3 §4.7.14, same heading: a `type: string` with `format: binary` has the default part `Content-Type`
  `application/octet-stream`; `encoding.<name>.contentType` may list the media types the part accepts
  (`image/png, image/jpeg`), and `encoding.<name>.headers` further part headers.

## Root cause

`renderer/.../ImplRenderer.kt:1205-1242`: `addMultipartValueBodyCode` builds the headers of a part only from
`formData.contentType`, and `appendStatement` writes `append(%S, %L)` or `append(%S, %L, %L)` with the argument
itself. `Route.Body.Multipart.FormData` (`typed/.../routes/Route.kt:375-380`) carries `name`, `type`, `contentType`
and `isRequired`; `encoding.headers` is not read (`typed/.../routes/RequestBody.kt:152` reads `contentType` only).
The argument type of a binary field is `kotlin.ByteArray` (`ClientRendererOperations.kt:823-832`).

## The API we want

A file part needs a value type that holds what a part has. To decide:

1. A generated (or runtime) type instead of the bare `ByteArray`:

   ```kotlin
   public class FilePart(
     public val content: ByteArray,
     public val fileName: String? = null,
     public val contentType: ContentType? = null,
   )
   // invoke(file: FilePart, purpose: …)
   append("file", file.content, Headers.build {
     append(HttpHeaders.ContentDisposition, "filename=${(file.fileName ?: "file").quote()}")
     append(HttpHeaders.ContentType, (file.contentType ?: ContentType.Application.OctetStream).toString())
   })
   ```

   The default content type is the single concrete type of `encoding.contentType` when the document gives one, else
   `application/octet-stream`. A later step lets `content` be a channel provider, so an upload need not sit in
   memory ([bodies-always-buffered](bodies-always-buffered.md)).
2. Keep `ByteArray` and add arguments per file field: `file: ByteArray, fileName: String? = null, fileContentType:
   ContentType? = null`. No new type; three arguments per file, and it does not extend to an array of files.
3. Keep `ByteArray`, always send `filename="file"` (or the field name) and `application/octet-stream`. The part is
   a file for every server; the name is still not the caller's.

Recommendation: 1. It is the only one that covers an array of files
([multipart-array-or-union-part-sent-as-json-text](multipart-array-or-union-part-sent-as-json-text.md):
`List<FilePart>`, a union of one or several) and streaming. Sub-question: when `fileName` is `null`, send a fixed
name (the part is a file everywhere) or no `filename` (as today). Recommended: a fixed name.

The same type serves a binary body under `multipart/form-data` or `multipart/*`, which today is a part named
`file` without a file name
([multipart-range-binary-body-invents-a-part-name](multipart-range-binary-body-invents-a-part-name.md)).

## How to prove the fix

- Failing test first: in `MultipartNullableFieldRuntimeTest` style (MockEngine, parse the body), on the golden
  `client/operations-body-multipart`: the `Content-Disposition` of the file part contains `filename="a.png"` and the
  part has `Content-Type: image/png` when the caller gives them, `application/octet-stream` when not. Today neither
  header value can be produced. Stronger: a Ktor test server with `receiveMultipart()` that asserts the part is a
  `PartData.FileItem`.
- Goldens and integration clients: every binary multipart field changes type; OpenAI and YouTrack call sites change
  from `file = bytes` to `file = FilePart(bytes, "a.mp3")`. A source-breaking change of the generated API.
- Census: no change in what compiles.
