# An empty, `.` or `..` path parameter value makes the request address another resource

**Status:** fixed in the working tree on 2026-12-03. The generated client checks the complete expanded scalar segment before sending. Empty strings, `.` and `..` raise `IllegalArgumentException` when they occupy the whole segment. Style punctuation and composite suffixes still count toward the segment. Explicit literal paths, fixed enum navigation and the established empty-array expansion keep their wire forms. The [regression test](../renderer/src/jvmTest/kotlin/io/github/nomisrev/render/PathParameterEncodingRuntimeTest.kt) checks rejection with zero requests and covers valid controls.
**Confirmed:** generated-client loopback capture on 2026-12-03, below.
**Stage:** wire
**Impact:** every string path parameter. YouTrack: `integration-tests/youtrack/src/main/kotlin/io/youtrack/api/Tags.kt:92` (a `DELETE`). GitHub has 1,174 lines with an `encodeURLParameter()}` path interpolation under `io/github/api` (counted for this report; the review counted 1,735 uses by another measure).
**Source spec valid:** yes. The value is the caller's, not the document's.

## Loopback investigation, 2026-12-03

A generated client (Ktor CIO 3.5.2) called a JDK loopback HTTP listener with an API base ending in `/api/v2`. For `GET /items/{id}`, the listener saw the following raw request paths.

| ID | Raw path |
| --- | --- |
| empty string | `/api/v2/items/` |
| `.` | `/api/v2/items/.` |
| `..` | `/api/v2/items/..` |
| `a/b` | `/api/v2/items/a%2Fb` |
| `abc` | `/api/v2/items/abc` |

CIO transmitted both dot segments literally. Whether a deployment normalizes them depends on the proxy or server. In a temporary generated fixture, checking the complete encoded segment before the request rejected the first three inputs with zero requests received. The two controls produced identical raw paths in both runs. Apply the check to a complete dynamic segment after style expansion so a dot embedded in a longer segment stays usable.

## Symptom

```kotlin
public fun id(id: String): IdPath = IdPath(__client, id)
…
val response = __client.delete("tags/${this._id.encodeURLParameter()}")
```

`encodeURLParameter` keeps `A-Z a-z 0-9 - . _ ~` and returns `""` for `""`. Read from the code, not run:

| call | request |
|---|---|
| `api.tags.id("").delete()` | `DELETE …/tags/`: the collection, not a tag |
| `api.tags.id("..").delete()` | `DELETE …/tags/..`: `/` of the API for anything that removes dot-segments |
| `api.tags.id(".").get()` | `GET …/tags/.`: `tags/` after normalisation, the list operation |

The usual way to get there is a variable that is unexpectedly empty (`tags.id(tag.id.orEmpty())`), or a value taken
from user input. An empty value in the last segment turns a request on one item into a request on the collection,
which for `DELETE`, `PUT` or `PATCH` is not what the caller asked for.

With the parameter as the first segment the base path is lost as well. The golden `client/client-path-parameter`
(`ClientPath.kt:26`) has `__client.get("${this._client.encodeURLParameter()}/things")`; an empty value gives
`"/things"`, an absolute path, and `DefaultRequest.concatenatePath` returns the child alone when it starts with `/`:
base `https://h/api/v1` requests `https://h/things`.

## Minimal reproducer

Not run as a document; the Kotlin above is what the YouTrack client has for the same shape.

```yaml
paths:
  /tags/{id}:
    delete:
      parameters: [{ name: id, in: path, required: true, schema: { type: string } }]
      responses: { "204": { description: ok } }
```

## What the spec says

- OAS 3.1.1, Path Templating: the value of a path parameter "MUST NOT contain any unescaped "generic syntax"
  characters described by [RFC3986] Section 3: forward slashes (/), question marks (?), or hashes (#)". The generator meets that by
  encoding. The specification says nothing about an empty value or dots; RFC 6570 expands an empty string to
  nothing.
- RFC 3986 §3.3: "The path segments "." and "..", also known as dot-segments, are defined for relative reference
  within the path name hierarchy"; §5.2.4 and §6.2.2.3 remove them when a reference is resolved or a URI is
  normalised. §2.3: `%2E` is equivalent to `.` and "should be decoded" by normalisers, so writing `..` as `%2E%2E`
  is not a reliable guard.

## Root cause

`renderer/.../ParameterSerialization.kt:428-496` (`expansionCode`): the scalar case (`:490-494`) writes
`${this._id.encodeURLParameter()}` and nothing checks the value. The step function is
`addConcreteParameterNavigationMember` (`renderer/.../ImplRenderer.kt:202-222`): `return IdPath(__client, id)`.
No golden or runtime test passes `""`, `"."` or `".."` (`PathParameterEncodingRuntimeTest` has none).

## The API we want

To decide. Signatures unchanged in every option.

1. As today: the caller's value is sent, whatever it is.
2. Refuse in the step function, where the bad value enters: `require(id.isNotEmpty()) { "id must not be empty" }`,
   and the same for `"."` and `".."`. `IllegalArgumentException` at `api.tags.id("")`, before any request. For a
   parameter in a composite segment (`{id}.json`, `{name}:cancel`) only the empty check applies: `..json` is no
   dot-segment. For an array (`style: simple`) the existing rule stays: an empty array expands to nothing.
3. Refuse the empty value, send `.` and `..` as `%2E` and `%2E%2E`. The request can be made, but RFC 3986 lets any
   intermediary decode and then remove them, so the guard depends on the server.
4. A `minLength: 0` or `enum: [""]` in the document is not a reason to allow the empty value: the segment would
   still vanish (`path-parameter-enum-empty-value-empty-class-name.md` covers the naming side of an empty enum
   value).

Recommendation: 2. A value that cannot name a segment is a caller error, and failing at the step function names the
argument. The `require` costs one comparison per step.

## How to prove the fix

- Failing test first: in `PathParameterEncodingRuntimeTest` (MockEngine), `api.….id("")` and `id("..")`: today the
  request is recorded with `request.url.encodedPath` ending in `/` and `/..`; after the fix both throw
  `IllegalArgumentException` and no request is recorded. A second case on `client/client-path-parameter` with base
  `https://h/api/v1` shows the lost base path today.
- Goldens and integration clients: one `require` line in every step function with a string parameter; no wire
  change for any valid value.
- Census: no change in what compiles.
