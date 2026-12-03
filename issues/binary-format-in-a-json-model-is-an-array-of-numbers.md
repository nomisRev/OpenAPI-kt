# `type: string, format: binary` inside a JSON model is a `ByteArray` that reads and writes an array of numbers

**Status:** fixed for JSON request and response schemas. The typed layer models a binary-formatted JSON string as Kotlin `String`. Components shared with multipart acquire a JSON variant when their shapes differ. The byte-oriented multipart API keeps its original model.
**Regression coverage:** [generated client request and response](../renderer/src/jvmTest/kotlin/io/github/nomisrev/render/BinaryJsonRuntimeTest.kt), [union dispatch](../renderer/src/jvmTest/kotlin/io/github/nomisrev/render/UnionDecisionArraysRuntimeTest.kt), and [OpenAI loopback capture](../integration-tests/openai/src/test/kotlin/io/openai/BinaryJsonWireTest.kt).

## Original investigation

**Stage:** runtime (a valid response fails to decode), wire (a request sends `[78,69]`)
**Impact:** openai union cases under `application/json`:
`integration-tests/openai/src/main/kotlin/io/openai/model/CreateImageEditRequest.kt:122-134` (the review also names
`CreateSkillBody`, `CreateSkillVersionBody`, whose schema is used under both `multipart/form-data` and
`application/json`). The other `ByteArray` properties of openai (48 lines in 10 files) are multipart request
models, which are right on the wire. Census 2026-11-25: meteosource.com [4dc9a69dc0de7e463bb4],
`model/PointPointCurrentWindData.kt:16`; the review counted 19 to 20 JSON response models there, one more in
apisetu (`DemoAuth.hmac`), and 10 documents with a `ByteArray` property in a model class.
**Source spec valid:** yes, though the format says nothing in JSON: OAS 3.0.3 §4.4 `binary` is "any sequence of
octets", and a `type: string` instance in JSON is a JSON string.

## Symptom

Census `results/4dc9a69dc0de7e463bb4/.../model/PointPointCurrentWindData.kt:16`, a `@Serializable data class`:

```kotlin
public val dir: ByteArray? = null,
```

The document describes `dir` as the wind direction ("N, NNE, NE, ..."). The response `{"dir":"NE"}` throws
(`ByteArraySerializer` expects `[`); a request would send `"dir":[78,69]`.

As a union case (`kotlinTestData/union/all-primitives/Union.kt:128,142`):

```kotlin
value is JsonArray -> CaseBinary(json.decodeCase("Union", "CaseBinary", ByteArraySerializer(), value))
is CaseBinary -> encoder.encodeSerializableValue(ByteArraySerializer(), value.value)
```

A branch the document types as a string is written `[80,75,3,4]` and is never read from a JSON string. In openai
`CreateImageEditRequest.Image`, `null -> CaseBinary(...)` is the branch of an empty array (`:122`), so
`CaseBinaries(emptyList())` is written `[]` and read back as `CaseBinary(byteArrayOf())`.

## Minimal reproducer

Not run as a reduced document:

```yaml
Wind:
  type: object
  properties:
    dir: {type: string, format: binary}
# used as the schema of an application/json response
```

It generates the `dir: ByteArray? = null` shape above.

## What the spec says

OAS 3.0.3 §4.4: `binary` is a format of `string`. JSON has no octet strings, so in a JSON document the value is
text. OAS 3.1 moves raw binary to the media type (`contentMediaType`, no `format: binary` needed) and uses
`contentEncoding: base64` for bytes inside JSON; `format: byte` is the 3.0 spelling of that.

## Root cause

`typed/src/commonMain/kotlin/io/github/nomisrev/openapi/transformers/Primitive.kt:82`:
`"binary" -> Model.ByteArray(description(), isNullable, schema.title)`, wherever the schema stands, and
`renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/TypeMapping.kt:29` (`Model.ByteArray -> BYTE_ARRAY`). No
serializer is attached, so kotlinx uses its default for `ByteArray`. The model has no notion of the media type it
is used under.

## The API we want

`ByteArray` stays for a whole binary body and for a multipart part. Inside a JSON-serialized class or union:

1. `String`, with a warning that `format: binary` has no meaning inside JSON (recommended for a schema that is only
   reachable from JSON bodies; it reads what meteosource sends).
   ```kotlin
   public val dir: String? = null,
   ```
2. `ByteArray` with a generated serializer that reads and writes a JSON string. The encoding must be chosen: Base64
   fails on `"NE"`, UTF-8 text is not what `binary` promises. This is the only option that keeps one class for a
   schema used under multipart and JSON (openai `CreateSkillBody`), because the multipart writer does not go through
   the serializer.
3. Refuse the JSON use with a diagnostic and keep the multipart form.

Recommendation: 1 where the schema is used under JSON only, 2 with Base64 where it is used under both, and the
union predicate (`admitsByteArray`) follows the chosen wire form. `format: byte` belongs to the same decision
(`string-and-integer-formats-fall-back-to-string-and-long.md`). To decide.

## How to prove the fix

- Failing test first: decode `{"dir":"NE"}` with the generated serializer of the reproducer and encode it back;
  for the union, `Json.encodeToString(Union.Serializer, CaseBinary(byteArrayOf(1)))` is `[1]` today and a round
  trip of `CaseBinaries(emptyList())` changes its case.
- Goldens: `union/all-primitives`, a new one for the property; multipart goldens must not change.
- Integration clients: openai's multipart request models keep `ByteArray`; the three union files change.
- Census: meteosource.com models change; no document may stop compiling.
