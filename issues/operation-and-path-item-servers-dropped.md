# `servers` of an operation or a path item are dropped: the request goes to the document-level server

**Status:** implemented in the working tree and verified for GitHub release assets on 2026-12-03. All 84 previously compiling documents in the affected cohort generated, compiled and loaded.
**Confirmed:** the [GitHub loopback test](../integration-tests/github/src/test/kotlin/io/github/ReleaseAssetServerTest.kt) captures the actual HTTP Host and request target on separate listener ports. Listing assets reaches the custom API origin at `/api/v3/repos/octo/test/releases/42/assets`. Uploading reaches the configured upload origin at `/uploads/repos/octo/test/releases/42/assets?name=test.bin`. The [renderer runtime tests](../renderer/src/jvmTest/kotlin/io/github/nomisrev/render/OperationServersRuntimeTest.kt) also cover the spec-declared absolute server with a custom API base, relative server overrides and precedence.
**Stage:** wire
**Impact:** GitHub `POST /repos/{owner}/{repo}/releases/{release_id}/assets` (`parser/src/commonTest/resources/specs/github.json:61443-61448`, `servers: [{url: https://uploads.github.com}]`), generated at `integration-tests/github/src/main/kotlin/io/github/api/Repos.kt:21726`. It is the only operation with `servers` in `github.json` (script, 2026-12-01); no path item of `github.json` or `youtrack.json` has `servers`, and `openai.yaml` has only the root one. The review counted 84 of 1,497 census documents that declare `servers` on a path item (55) or an operation (31 documents, 272 operations).
**Source spec valid:** yes — OAS 3.0.3 §4.7.9 (Path Item Object), §4.7.10 (Operation Object)

## Corpus verification, 2026-12-03

Selected the 84 documents from the 25 November census that compiled and declared a nonempty server list on a path item or HTTP operation. Four further documents with such declarations already stopped before compilation in that census and fall outside this comparison. All 84 input SHA-256 hashes matched. Each emitted the same number of files as before (8,619 total), and all 84 compiled and passed JVM class loading. The run used the working-tree server changes at `5cfc2fa4`. A compiler JAR read failed during a concurrent rebuild and the parallel compile of `github.com:ghes-3.8` timed out. Both passed on retry.

| Documents | New diagnostics compared with November |
| --- | --- |
| `influxdata.com` | Two operations, `GET /health` and `GET /ready`, declare an empty server URL. Both warn that the client needs an absolute operation-server override. |
| `prss.org` | Two RadioDNS operations declare `/` and produce the same warning. |
| `vtex.local:Pricing-API` | One separate warning concerns an ignored `fixedPrices` body default. |
| Other 81 | None. |

There were no removed diagnostics or new error diagnostics. Template defaults yielded absolute URLs in the checked cases, including `{origin}` → `https://uploads.github.com` and Pinecone’s three-variable host. The generated default retains the hostname spelling supplied by the spec. The cohort verifies generation, compilation and loading. The GitHub loopback test above verifies request routing.

Per-document results, hashes, before/after file counts and diagnostic differences are in the local census artifact `exploration/build/operation-servers-84/comparison.jsonl`.

## Symptom

```kotlin
// Repos.kt:21721-21735
public suspend operator fun invoke(
  name: String,
  label: String? = null,
  body: ByteArray? = null,
): Response {
  val response = __client.post("repos/${this._owner.encodeURLParameter()}/${this._repo.encodeURLParameter()}/releases/${this._releaseId}/assets") {
    this.url.encodedParameters.append("name", name.encodeURLParameter())
    ...
```

The path is relative, so the request goes to the base URL of the client, `https://api.github.com`. The document says this operation is served by `https://uploads.github.com`. `uploads.github.com` does not occur in the generated client, there is no KDoc and no diagnostic. What `api.github.com` answers to this request was not tried.

## Minimal reproducer

Not run.

```yaml
openapi: 3.0.3
info: { title: files, version: "1" }
servers:
  - url: https://api.example.com
paths:
  /files:
    servers:
      - url: https://files.example.com
    get:
      responses: { "204": { description: ok } }
    post:
      servers:
        - url: https://uploads.example.com
      responses: { "204": { description: ok } }
```

Generated today, in the shape of `Repos.kt:21726`: `__client.get("files")` and `__client.post("files")`, both resolved against the client's base URL.

## What the spec says

OAS 3.0.3 §4.7.9, Path Item `servers`: "An alternative `server` array to service all operations in this path." §4.7.10, Operation `servers`: "An alternative `server` array to service this operation. If an alternative `server` object is specified at the Path Item Object or Root level, it will be overridden by this value." The order is operation, then path item, then root.

## Root cause

- The parser decodes both: `PathItem.servers` (`parser/src/commonMain/kotlin/io/github/nomisrev/openapi/parser/PathItem.kt:43`) and `Operation.servers` (`parser/.../Operation.kt:74`).
- `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/routes/Route.kt:181-197`, `toRoute`: copies the summary, the parameters, the body, the responses, the extensions and `deprecated`; it does not read `operation.servers`. `Route` (`:198-213`) has no field for servers. The path-item merge for a `$ref` keeps `servers` (`:141`), and nothing reads it afterwards.
- `typed/.../ApiTree.kt:104`: only the root `servers` reach the tree (`globalServers`), and the renderer builds the constructors from those (`ServerStrategy.kt`).

## The API we want

A design choice; to decide. In each option the operation's own server wins over the path item's, and the path item's over the root's.

1. The operation sends to its own server, absolute, whatever base URL the client has:

```kotlin
val response = __client.post {
  url.takeFrom("https://uploads.github.com/")
  url.appendEncodedPathSegments("repos", ...)
```

   Truthful to the document. A caller who passed another base URL (GitHub Enterprise, a mock server, a proxy) still uploads to `uploads.github.com`, and cannot change it.
2. A named server argument on the root for each distinct alternative server, with the document's URL as its default, handed to the operation classes that use it:

```kotlin
public constructor(
  baseUrl: String = "https://api.github.com",
  uploadsUrl: String = "https://uploads.github.com",
  block: HttpClientConfig<*>.() -> Unit = {},
)
```

   The name has to come from somewhere: the host, the `description`, or an index (`server2`). Alternative servers with variables or several alternatives need the sealed server type per group.
3. A warning diagnostic and a KDoc line on the operation naming its server; the request is unchanged.

Recommendation: option 2 for a single fixed alternative server (what the review found in GitHub), with option 3's diagnostic for the forms not yet built. Option 1 is simpler and wrong for every caller that does not talk to the public host.

Whichever is chosen: an alternative server that is relative has the problem of `single-server-url-not-the-default-base-url.md`; and the base-path rule (`addBaseUrlPathEnd`, `FactoryRenderer.kt:167`) applies to the alternative server's path as well.

## How to prove the fix

- Failing tests first: a `typed` test that the route of the reproducer's `post` carries `https://uploads.example.com` and the `get` carries the path item's `https://files.example.com`; a golden `client/operation-servers`; a MockEngine runtime test asserting `request.url.host` for both operations and for an operation without an alternative server.
- Integration clients: GitHub `Repos.kt` changes at the upload operation and the root gains what the decision says; OpenAI and YouTrack: no diff.
- Census: the 84 documents the review counted are the ones whose output changes; none may stop compiling.
