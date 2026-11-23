# A binary body and a multipart body with one binary field give two `invoke(ByteArray)` overloads

**Status:** open
**Confirmed:** census 2026-11-14 (branch openapi-3.2-streaming)
**Stage:** compile
**Impact:** 1 of 1,547 documents (sakari.io); no excluded errors
**Source spec valid:** yes — two media types for one request body (OAS 3.0.3 §4.7.13)


## Superseded on 2026-11-23 (`eb36cee9`)

Decided by the project owner: an operation with several request media types has a method per media type, always (`json(body)`, `xml(body)`, `form(...)`, `multipart(...)`, `octetStream(body)`), and no `RequestType`. The code the sections below describe (`RequestBodyStrategy`, `detectSignatureClashes`, `sentAs`, `jvmParameterSignature`, `addBodyVariantFunctions`) is removed; `Bodies.mediaTypeMethods()` in `ContentTypeStrategy.kt` and `addMediaTypeMethods` in `ClientRendererOperations.kt` replace it. The open points recorded below about a `requestType` that is not read, an operation with two groups of bodies, and bodies that differ in nullability only no longer exist. Proved by `RequestMediaTypeMethodsSpec` (golden `client/request-media-type-methods`; no generated file contains `RequestType`) and `RequestMediaTypeMethodsRuntimeTest`.

## Fixed on 2026-11-22 (`4503a795`)

The overloads of an operation are compared by the erased types of their parameters (`jvmParameterSignature`, `ContentTypeStrategy.kt`); those that share a signature become methods named after their media type, every other overload stays `invoke` (`addBodyVariantFunctions`, `ClientRendererOperations.kt`). Proved by `BodyJvmSignatureClashSpec` (golden `client/body-jvm-signature-clash`) and `BodyJvmSignatureClashRuntimeTest`; sakari.io compiles with `octetStream(body: ByteArray)` and `multipartFormData(media: ByteArray? = null)`.

Where this differs from the sections below:

- No strategy "one method per content type" existed for request bodies; `ClashingWithEnum` would have sent the bytes under `multipart/form-data` without a part. The methods are new rendering.
- The multipart method is `multipartFormData`, not `formData`: the name `contentTypeMethodNameBase` already gives the `RequestType` constant and the response methods. Open decision: keep it, or `formData`.
- `toKotlinSignaturePart` does not include the field name; the description of the cause below is wrong on that point.

Left open:

- Two bodies whose only difference is the nullability of a generated regular class are not detected (a generated type may be a value class, whose `V` and `V?` do not clash).
- The no-body `invoke()` and the `RequestType` overload are not compared with the others.
- `ClashingWithEnum` merges bodies of different kinds and does not read `requestType`: `issues/request-type-enum-merges-bodies-of-different-kinds.md`.

## Status on 2026-11-22

Still reproduces, on the reduced spec and in the census of 2026-11-22 (`exploration/build/census-2026-11-22-exact`, commit `5e51e36d`). No fix was attempted.

Document that fails on it now: sakari.io [a59a5fb8faf3214473d7], `POST /v1/tools/sharefile`; its only two errors (full run). The two overloads are now at `V1.kt:854` and `V1.kt:867`.

The reproducer file named below is gone with its scratchpad; the same spec is `<scratchpad>/repro/names-b/binary-and-multipart-body-jvm-clash.json` and gives the same two `platform declaration clash` errors (lines 21 and 29) on 2026-11-22. The line references under "Root cause" are the current ones.

## Symptom

```
V1.kt:830:33: error: platform declaration clash: The following declarations have the same JVM signature (invoke([BLkotlin/coroutines/Continuation;)Ljava/lang/Object;):
    public suspend operator fun invoke(body: ByteArray): Response      // application/octet-stream
    public suspend operator fun invoke(media: ByteArray? = null): Response   // multipart/form-data
```

## Minimal reproducer

`/private/tmp/claude-501/-Users-simonvergauwen-Developer-OpenAPI-kt/a0df68b9-ccc6-4d18-981e-753c6b12368d/scratchpad/repro/binary-and-multipart-body-jvm-clash.json`

```json
{"openapi":"3.0.3","info":{"title":"t","version":"1"},"paths":{"/sharefile":{"post":{
  "requestBody":{"required":true,"content":{
    "application/octet-stream":{"schema":{"type":"string","format":"binary"}},
    "multipart/form-data":{"schema":{"type":"object","properties":{"media":{"type":"string","format":"binary"}}}}}},
  "responses":{"204":{"description":"ok"}}}}}}
```

Observed:

```
Sharefile.kt:21:29: error: platform declaration clash: ... (invoke([BLkotlin/coroutines/Continuation;)Ljava/lang/Object;)
21:    public suspend operator fun invoke(body: ByteArray) {
29:    public suspend operator fun invoke(media: ByteArray? = null) {
```

With `required` left out both are `ByteArray? = null` and the error is `conflicting overloads`.

## What the spec says

Both representations are valid ways to send the file; the client must offer both and let the caller choose.

## Root cause

Traced. `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/ContentTypeStrategy.kt:204-224` (`detectSignatureClashes`) groups bodies by `toKotlinSignature` (`:234-259`) and only names methods per content type when two strings are equal. The strings are not what Kotlin or the JVM compare: a `SetBody` is its type name (`kotlin.ByteArray`), a multipart/form body is its sorted `toKotlinSignaturePart`s (`:308`), which include the field name and nullability. `ByteArray` vs `media:ByteArray?` look different, so `SeparateOverloads` is chosen, but overload resolution ignores parameter names and the JVM erases nullability. Any single-field form or multipart body whose field type equals the other body's type clashes the same way (`String` text body + one string form field).

## Correct final API

The existing clash strategy, one method per content type:

```kotlin
public suspend fun octetStream(body: ByteArray): Response
public suspend fun formData(media: ByteArray? = null): Response
```

Wire: the first sends the bytes as `application/octet-stream`, the second a `multipart/form-data` body with part `media`.

## Fix slice

- Renderer: compare JVM-level signatures in `toKotlinSignature`: positional parameter types only, nullability and names dropped (and operation parameters are common to all variants). Then `ClashingWithEnum` handles it.

## Proof

- Failing test first: golden `ClientSpec` case of the reproducer (required and optional), compiled; MockEngine test of both content types.
- Integration tests: `openai.yaml` has one `application/octet-stream` mention and compiles; no such pair in `github.json` / `youtrack.json` (script). Not covered.

## Affected documents

sakari.io [a59a5fb8faf3214473d7]. Total 1. (1password.com:events also reports `conflicting overloads`, but on its client constructors: a server-name problem owned by another report.)
