# A multipart part that is an array or a union is sent as JSON text: files as a list of byte numbers, strings with quotes and brackets

**Status:** fixed for the OpenAI image-edit and transcription cases on 2026-12-03. Both tests in [MultipartWireTest](../integration-tests/openai/src/test/kotlin/io/openai/MultipartWireTest.kt) failed before the renderer change and passed after regenerating the client. The image test parses the boundary, checks part names and compares bytes. The transcription test checks a raw file, a string union, referenced enums and repeated strings. Explicit JSON part encodings still use their declared serializer.
**Confirmed:** captured both binary cases of the generated OpenAI image-edit operation on 2026-12-03. The audio and other operations below were inspected in source.
**Stage:** wire
**Impact:** OpenAI, `integration-tests/openai/src/main/kotlin/io/openai/api/`: 30 `append("…", Json.encodeToString(…))` parts (`Audio.kt` 15, `Images.kt` 7, `Videos.kt` 4, `Skills.kt` 2, `Files.kt` 1, `Realtime.kt` 1). Files as JSON: `Images.kt:66,143` (`image`), `Skills.kt:82,246` (`files`). Strings as JSON: `Audio.kt:130,185,319` (`model`), `:144` (`include`), `:147`, `:156`, `:159`. Census of 2026-11-25, counted again: 497 such parts in 28 of 1,547 documents, not split by kind; the review counted 5 documents with a `List<ByteArray>` in a file that has a multipart body.
**Source spec valid:** yes (OAS 3.0.3 §4.7.14, Media Type Object, "Special Considerations for multipart Content").

The part of a `$ref` to a string enum is the neighbouring case and has its own report,
[multipart-ref-enum-part-sent-as-json](multipart-ref-enum-part-sent-as-json.md) (`responseFormat` at `Audio.kt:138`
is one). It has the same root cause and should be fixed with this one. A `null` field is left out, decided
2026-11-24 ([multipart-field-required-nullable](multipart-field-required-nullable.md)); that stands.

## Symptom

`openai.yaml`, `CreateImageEditRequest.image` is `anyOf: [{type: string, format: binary}, {type: array, items:
{type: string, format: binary}}]`; `CreateTranscriptionRequest.model` is `anyOf: [{type: string}, {type: string,
enum: [whisper-1, …]}]`, `include` an array of a string enum, `known_speaker_names` an array of strings.

```kotlin
append("image", Json.encodeToString(image))                  // Images.kt:66, image: CreateImageEditRequest.Image
append("model", Json.encodeToString(model))                  // Audio.kt:130
append("include", Json.encodeToString(include))              // Audio.kt:144, List<TranscriptionInclude>
append("known_speaker_names", Json.encodeToString(knownSpeakerNames))   // Audio.kt:156, List<String>
```

`Image` is `CaseBinary(ByteArray)` or `CaseBinaries(List<ByteArray>)`, serialized with `ByteArraySerializer`: the
part is a text field with `[-119,80,78,71,…]` or `[[…],[…]]`. No file is uploaded. The `model` part is
`"whisper-1"` with the quotes, `include` is `["logprobs"]`, `known_speaker_names` is `["a","b"]`. `images.edits`,
`skills.post` and `audio.transcriptions.post` send what their server does not read as a file or as a model name
(read from the code; no request was made).

## HTTP capture, 2026-12-03

Called `images.edits.post.multipart(image, "edit")` twice on the generated OpenAI client with Ktor 3.3.3 and a loopback HTTP listener. Both POST requests reached `/v1/images/edits` with a matching multipart boundary and a separate four-byte `prompt` part containing `edit`.

| Supplied image case and bytes (hex) | Received parts named `image` | Exact payload received as ASCII |
| --- | ---: | --- |
| `CaseBinary`, one file `89 50 4e 47` | 1 | `[-119,80,78,71]` (15 bytes) |
| `CaseBinaries`, files `89 50 4e 47` and `00 ff` | 1 | `[[-119,80,78,71],[0,-1]]` (24 bytes) |

Each image part carried only Content-Disposition (field name `image`) and Content-Length. A regression test should recover one part per input file, in order, and compare the payload bytes directly.

## Minimal reproducer

Not run as a document. The goldens have two of the three shapes already:

```json
"multipart/form-data": { "schema": { "type": "object", "required": ["files", "tags", "label"], "properties": {
  "files": { "type": "array", "items": { "type": "string", "format": "binary" } },
  "tags":  { "type": "array", "items": { "type": "string" } },
  "label": { "oneOf": [{ "type": "string" }, { "type": "integer" }] } } } }
```

```kotlin
append("tags", Json.encodeToString(tags))     // operations-inline-complex-body-response/Uploads.kt:48, tags: List<String>
append("label", Json.encodeToString(label))   // multipart-ref-union/Uploads.kt:37, CaseString | CaseLong
```

## What the spec says

OAS 3.0.3 §4.7.14, same heading: "If the property is a primitive, or an array of primitive values, the default Content-Type is
`text/plain`. If the property is complex, or an array of complex values, the default Content-Type is
`application/json`. If the property is a `type: string` with `format: binary` or `format: base64` (aka a file
object), the default Content-Type is `application/octet-stream`." Encoding Object `contentType`: "for `array` – the
default is defined based on the inner type." RFC 7578 §4.3: several files for one field are sent as "a separate
part" each, with the same name.

## Root cause

`renderer/.../ImplRenderer.kt:1350-1366`, `Model.isJsonLikeMultipartModel()`: `true` for every `Model.Collection`,
`Model.Union`, `Model.Reference` and `Model.Dictionary`, whatever is inside. `multipartValueExpr` (`:1274-1283`)
then writes `Json.encodeToString(x)`. The decision by content that a form-urlencoded field already gets
(`formModel()` and `isFormScalar()`, `typed/.../routes/ParameterStyle.kt:70-89`: a reference is resolved, an array
of scalars is a repeated key) is not used by the multipart writer.

## The API we want

Signatures unchanged. Per kind of part, with no `encoding` entry:

```kotlin
// primitive, enum, or a union of them: its text (the union already has `val value: String` where every case is a string)
append("model", model.value)
when (label) { is Upload.Label.CaseString -> append("label", label.value); is Upload.Label.CaseLong -> append("label", label.value) }
// array of primitives: one part per item, same name
include.forEach { append("include", it.value) }
// binary, array of binary, union of the two: one file part per file
when (image) {
  is CreateImageEditRequest.Image.CaseBinary -> append("image", image.value)
  is CreateImageEditRequest.Image.CaseBinaries -> image.value.forEach { append("image", it) }
}
// object, map, array of objects: JSON, as today
append("expires_after", Json.encodeToString(expiresAfter))
```

To decide:

1. An array of primitives as repeated parts under the declared name (above; the reading of the OAS default), or
   under the name with `[]`. `openai.yaml` declares the properties `include` and `timestamp_granularities`, and its
   own curl examples send `-F "include[]=logprobs"` and `-F "timestamp_granularities[]=word"` (`openai.yaml:1660`,
   `:1813`): the document and the server disagree on the name, and nothing in the schema says so. Recommendation:
   repeated parts under the declared name, truthful to the document; the `[]` form is for an overlay or a
   configuration switch, not a default. Whether OpenAI accepts the name without `[]` is not known.
2. A part with `encoding.<field>.contentType: application/json` stays JSON whatever its type (`:1276-1277`, as
   today). No change proposed.
3. The file name and content type of a file part are a separate report,
   [multipart-file-part-without-file-name-or-content-type](multipart-file-part-without-file-name-or-content-type.md).

## How to prove the fix

- Failing test first: a golden `client/multipart-array-and-union-parts` with the reproducer and a MockEngine
  runtime test that parses the body: two parts named `files` whose bodies are the bytes, two parts `tags` with `a`
  and `b`, one part `label` with `x` (no quotes) or `7`. Today: one part `files` starting with `[[`, one part `tags`
  `["a","b"]`, `label` `"x"`.
- Goldens that change: `multipart-ref-union/Uploads.kt`, `operations-inline-complex-body-response/Uploads.kt`, and
  with the linked enum report `nullable-enum-member-oas30/Uploads.kt` and its test
  `aMultipartPartIsTheJsonOfARefAndTheWireValueOfAnInlineEnum`. `multipart-nullable-field` and
  `media-type-body-names` keep JSON (`meta` is an object).
- Integration clients: of the 30 OpenAI lines only the object parts stay JSON; the review names `expires_after`,
  `chunking_strategy`, `session` and `image_reference`.
- Census: the 497 parts drop to the object and map parts; no change in what compiles is expected.
