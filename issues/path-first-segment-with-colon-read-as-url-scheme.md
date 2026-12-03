# A path whose first segment contains `:` is read by Ktor as a URL scheme: the request throws or goes out under another protocol

**Status:** fixed in the working tree on 2026-12-03. The generated request sets the encoded relative path directly when the first segment contains a colon. The [runtime test](../renderer/src/jvmTest/kotlin/io/github/nomisrev/render/LiteralPathSegmentRuntimeTest.kt) checks the full URL for a literal and a composite under a custom host, port and base path. The regenerated Google Playable Locations client compiled and passed JVM class loading.
**Confirmed:** generated-client loopback capture on 2026-12-03, below.
**Stage:** runtime (an exception before the request is sent) / wire (another protocol)
**Impact:** 11 operations in 5 of 1,547 census documents (`exploration/build/census-2026-11-25`, counted again for this report): googleapis.com playablelocations [8822fba980a7907626f7] and four more (`v1:initializeCustomer`, `v1beta:estimateCostScenario`, `{resource}:getIamPolicy` and two siblings, `:id`, `:id/info`). The review names them as googleapis.com cloudbilling, cloudsearch, bigquery and nexmo.com:media; the titles were not checked again. None in the three integration clients.
**Source spec valid:** yes. `:` is a `pchar` (RFC 3986 §3.3) and a path key is a path template of such segments (OAS 3.1.1, Path Templating).

## Loopback investigation, 2026-12-03

The generated client used Ktor CIO 3.5.2 with a loopback origin and base path `/api/v2`. The listener returned 204. A generated `POST /v3:log` **succeeded against the wrong path**, `/api/v2/log`, on that origin. The generated `POST /{name}:cancel` with `name = "a/b"` raised `URLParserException` on `a%2Fb:cancel` before reaching the listener.

A temporary generated fixture assigned the relative operation path directly to the request builder’s `url.encodedPath`. The same calls reached the configured host and port at `/api/v2/v3:log` and `/api/v2/a%2Fb:cancel`. Both returned 204. This verifies a candidate renderer change for root-relative navigation against a custom base prefix.

## Symptom

```kotlin
__client.post("v3:samplePlayableLocations")                                   // sent as protocol `v3`
__client.post("${this._resource.encodeURLParameter()}:getIamPolicy")          // throws, or protocol = the value
__client.get(":id/info")                                                      // throws
```

`HttpRequestBuilder.url(String)` hands the string to `URLBuilder.takeFrom`, whose `findScheme` (Ktor
`URLParser.kt:220-263`) takes everything before the first `:` as the scheme, unless a `/`, `?` or `#` comes first:

- `v3:samplePlayableLocations`: letters and digits only, so the protocol is `v3` and the path is
  `samplePlayableLocations`. `DefaultRequest.mergeUrls` (`DefaultRequest.kt:111-114`) keeps a protocol the request
  has, so the URL is `v3://playablelocations.googleapis.com/samplePlayableLocations`. What the engine does with the
  protocol `v3` was not run.
- `:id/info`: the first character is no letter, so `findScheme` throws "Illegal character in scheme at position 0",
  wrapped in `URLParserException("Fail to parse url: :id/info")`.
- `${resource}:getIamPolicy`: a value with a `%` (every encoded `/` of a Google resource name) throws the same way; a
  value of letters, digits, `.`, `+`, `-` that starts with a letter (`abc`) becomes the protocol.

## Minimal reproducer

Not run as a document; the Kotlin below is the shape the census output has for these paths.

```json
{ "openapi": "3.0.3", "info": { "title": "t", "version": "1" },
  "servers": [{ "url": "https://h/api" }],
  "paths": {
    "/v3:log": { "post": { "responses": { "204": { "description": "ok" } } } },
    "/{name}:cancel": { "post": {
      "parameters": [{ "name": "name", "in": "path", "required": true, "schema": { "type": "string" } }],
      "responses": { "204": { "description": "ok" } } } } } }
```

```kotlin
val response = __client.post("v3:log")
val response = __client.post("${this._name.encodeURLParameter()}:cancel")
```

The goldens only have a `:` after a first segment, where the `/` stops the scheme scan: `v1/items:search`,
`v1/entities:search`, `v1/${…}:cancel`, `ops/a:b:c`, `things/~batch:run`. `LiteralPathSegmentRuntimeTest` and
`CompositePathSegmentRuntimeTest` therefore pass.

## What the spec says

RFC 3986 §4.2: "A path segment that contains a colon character (e.g., "this:that") cannot be used as the first
segment of a relative-path reference, as it would be mistaken for a scheme name. Such a segment must be preceded by a
dot-segment (e.g., "./this:that") to make a relative-path reference." OAS 3.1.1, Paths Object: the path "is
appended (no relative URL resolution) to the expanded URL from the Server Object's `url` field", so it is never a
URL reference of its own.

## Root cause

`renderer/.../ParameterSerialization.kt:518-563` (`Route.pathLiteral`): the path is one relative string,
`"owners/$id"`, chosen so that `defaultRequest` appends it to the base path (the KDoc at `:515-516`). A literal
segment is written as it is (`:540`), a composite part too (`:546-548`), and the string is the first argument of
`__client.post(...)`. Nothing looks at whether the first segment holds a `:`. The step names of such segments were
fixed in `path-literal-segment-not-a-kotlin-identifier.md` and `composite-path-segments.md`; both say "request path
unchanged" and neither sends a first segment with a `:` through Ktor.

## The API we want

No change to any signature. Only the request line differs. Options, to decide:

1. Do not give the path to the URL parser. `__client.post { this.url.appendEncodedPathSegments("v3:log") … }` (or
   `this.url.encodedPathSegments = listOf(…)`): segments that are already encoded, no scheme scan. `mergeUrls` still
   appends them to the base path, because the first segment is not empty. For every operation, or only when the first
   segment has a literal `:` (a literal segment or the text of a composite one; a parameter that is a whole first
   segment is safe, its `:` is encoded as `%3A` and a `/` follows it).
2. Keep the string and percent-encode the `:` of the first segment as `%3A`. Smallest diff, but the wire path changes
   (`/v3%3Alog`), and Google's routing of custom verbs on an encoded colon is not known.
3. The `./` of RFC 3986. Ktor does not remove dot-segments (`takeFromUnsafe` only splits on `/`), so the request
   would be `/api/./v3:log`. Not recommended.

Recommendation: 1, for every operation, so the path never depends on what a value or a literal looks like.

## How to prove the fix

- Failing test first: a golden `client/path-first-segment-colon` with the reproducer, and a MockEngine runtime test
  with base `https://h/api`: `api.v3.log.post()` requests `https://h/api/v3:log`; `api.name("a/b").cancel.post()`
  requests `https://h/api/a%2Fb:cancel`; `api.name("abc").cancel.post()` requests `https://h/api/abc:cancel`. Today
  the first has protocol `v3`, the second throws, the third has protocol `abc` (read, not run).
- Integration clients: with option 1 for every operation every request line changes form and no wire path does; the
  existing runtime tests on `request.url` are the check.
- Census: the 11 operations compile as before; this is a runtime fault the census does not see.
