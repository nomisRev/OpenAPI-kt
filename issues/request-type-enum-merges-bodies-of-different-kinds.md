# A form body and a multipart body with the same fields share one `invoke`, and `requestType` is not read

Found 2026-11-22, while fixing `issues/binary-and-multipart-body-jvm-clash.md`.

**Status:** fixed in `dc260879`. Decided 2026-11-22: option 1, a method per media type for bodies that are sent differently. Bodies are merged under `requestType` only when they are of the same kind in the typed model (`sentAs()`, `ContentTypeStrategy.kt`). Proved by `OptionalRequestBodiesRuntimeTest` (it failed with `expected: <multipart/form-data> but was: <application/x-www-form-urlencoded>`), `BodyKindClashSpec` (golden `client/body-kind-clash`) and `BodyKindClashRuntimeTest`. The second shape was run: `post("a b", RequestType.XWwwFormUrlencoded)` sent `a b` where `text=a+b` is asked for.

Left open:

- Two form-urlencoded bodies, or two multipart bodies, under different media types (`; charset=utf-8`, `multipart/*`) still merge into `invoke(..., requestType)` and do not read it (read in `addBodyCode`, not generated).
- An operation has one `RequestType`. With two groups of same-kind bodies only the first keeps `requestType`; the bodies of the second are named methods. Open decision: that, or an enum per group. No test covers it.
- A form and a multipart body with the same field types in another order count as one signature (`toKotlinSignature` sorts them) and become named methods; not covered by a test.

Stage: none fails; the client compiles and is wrong. Documents affected: not counted. When two request bodies of an operation have the same Kotlin signature, they are merged into one overload with a `requestType: RequestType` argument (`RequestBodyStrategy.ClashingWithEnum`). The overload is built from the first body alone. For bodies of the same kind (two media types that both send the serialized value) the argument selects the content type. For bodies of different kinds it is never read: the request is always sent as the first body.


## Superseded on 2026-11-23 (`eb36cee9`)

Decided by the project owner: an operation with several request media types has a method per media type, always (`json(body)`, `xml(body)`, `form(...)`, `multipart(...)`, `octetStream(body)`), and no `RequestType`. The code the sections below describe (`RequestBodyStrategy`, `detectSignatureClashes`, `sentAs`, `jvmParameterSignature`, `addBodyVariantFunctions`) is removed; `Bodies.mediaTypeMethods()` in `ContentTypeStrategy.kt` and `addMediaTypeMethods` in `ClientRendererOperations.kt` replace it. The open points recorded below about a `requestType` that is not read, an operation with two groups of bodies, and bodies that differ in nullability only no longer exist. Proved by `RequestMediaTypeMethodsSpec` (golden `client/request-media-type-methods`; no generated file contains `RequestType`) and `RequestMediaTypeMethodsRuntimeTest`.

## Reproducer

The committed golden `renderer/src/jvmTest/resources/kotlinTestData/client/optional-request-bodies/FormOrMultipart.kt`: `application/x-www-form-urlencoded` and `multipart/form-data` with the fields `name` (required) and `note`.

```kotlin
public suspend operator fun invoke(
  name: String,
  note: String? = null,
  requestType: RequestType,
) {
  val response = __client.post("form-or-multipart") {
    contentType(ContentType.Application.FormUrlEncoded)
    setBody(Parameters.build {
      append("name", name)
      if (note != null) {
        append("note", note)
      }
    }.formUrlEncode())
  }
  if (response.status.value != 204) throw ResponseException(response, "")
}

public enum class RequestType(public val contentType: ContentType) {
  XWwwFormUrlencoded(ContentType.Application.FormUrlEncoded),
  MultipartFormData(ContentType("multipart", "form-data")),
}
```

`invoke("a", requestType = RequestType.MultipartFormData)` sends `Content-Type: application/x-www-form-urlencoded` and `name=a`. Read in the golden; no runtime test asserts the multipart request.

Second shape, reported by the investigation and not run here: a `text/plain` string body next to a form with one required string field becomes `invoke(body: String, requestType)`; with `XWwwFormUrlencoded` the raw string is sent under the form content type and the field name is lost.

## What the spec says

Each key of `content` is its own representation of the body (OAS 3.0.3 §4.7.13). A `multipart/form-data` body is sent as parts, a form-urlencoded body as pairs.

## Root cause

Traced by reading. `detectSignatureClashes` / `toKotlinSignature` (`renderer/.../ContentTypeStrategy.kt`) group bodies by the Kotlin types of their parameters, whatever the kind of body (`SetBody`, form, multipart). `ClashingWithEnum` then renders one overload from the first variant of the group and adds `requestType`; the content type is taken from it only on the `SetBody` path. `toKotlinSignature` also sorts the field types of a form, so two forms with the same fields in another order count as one signature (not verified at run time).

## Correct final API

Open decision:

1. A method per media type for bodies of different kinds, as `4503a795` does for bodies with one JVM signature (`xWwwFormUrlencoded(name, note)`, `multipartFormData(name, note)`). `requestType` stays for bodies of one kind only.
2. Keep `invoke(name, note, requestType)` and send what `requestType` says: a `when` over it in the request.

Either way: a `requestType` that is not read must not be generated.

## Fix slice

- Renderer: group bodies under `ClashingWithEnum` only when they are of the same kind and are sent the same way; otherwise option 1 or 2.
- The golden `client/optional-request-bodies` changes: it contains the defect.

## Proof

- Failing test first: a MockEngine test on `client/optional-request-bodies` that calls with `RequestType.MultipartFormData` (or the multipart method) and asserts `multipart/form-data` with the parts `name` and `note`.
- The same for the `text/plain` next to a form shape.
- Census: count the operations whose `RequestType` has entries of different kinds.

## Affected documents

Not counted.
