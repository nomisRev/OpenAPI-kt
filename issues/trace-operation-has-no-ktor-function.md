# A `trace` operation generates a call to `client.trace`, which Ktor does not have

**Status:** open
**Confirmed:** census 2026-11-14 (branch openapi-3.2-streaming)
**Stage:** compile
**Impact:** 1 of 1,547 documents (httpbin.org, 5 TRACE operations)
**Source spec valid:** yes — `trace` is a fixed field of the Path Item Object (OAS 3.0.3 §4.7.9.1)

## Fixed on 2026-11-22 (`fadda8e8`)

`api.anything.trace()` generates `__client.request("anything") { this.method = HttpMethod.Trace }` and sends `TRACE anything`. The typed route was wrong too: `Route.kt` built it as `HttpMethod("Trace")`, now `HttpMethod.Trace`. Proved by `TraceOperationSpec` in typed, `TraceOperationSpec` in the renderer (golden `client/trace-operation`, with a query parameter named `method`) and `TraceOperationRuntimeTest`; httpbin.org compiles.

Left open: the parser's `PathItem` has no `query` and no `additionalOperations` (OpenAPI 3.2), so no such operation reaches a route. The branch that would send them, `HttpMethod("<TOKEN>")` through `request`, cannot be reached from a document and is untested.

## Status on 2026-11-22

Still reproduces, on the reduced spec and in the census of 2026-11-22 (`exploration/build/census-2026-11-22-exact`, commit `5e51e36d`). No fix was attempted.

Document that fails on it now: httpbin.org [860a832b571245275143]. All 9 errors are `trace` (full run): `Anything.kt:10` `import io.ktor.client.request.trace`, `Anything.kt:80` `__client.trace(...)`. The `url` shadowing it also had is fixed (`273df770`).

The reduced spec, run on 2026-11-22 as `<scratchpad>/repro/names-b/trace-operation.json`, gives the two errors below at `5:31` and `16:31` (the client field is now `__client`). The line references under "Root cause" and "Fix slice" are the current ones.

## Symptom

```
api/Anything.kt:10:31: error: unresolved reference 'trace'.
api/Anything.kt:80:29: error: unresolved reference 'trace' on receiver of type 'HttpClient'.
```

## Minimal reproducer

`<scratchpad>/repro/trace-operation.json`:

```json
{
  "openapi": "3.0.3",
  "info": { "title": "trace", "version": "1" },
  "paths": {
    "/anything": {
      "trace": { "responses": { "200": { "description": "ok" } } }
    }
  }
}
```

```
compile exit=1
api/Anything.kt:5:31: error: unresolved reference 'trace'.
api/Anything.kt:16:29: error: unresolved reference 'trace' on receiver of type 'HttpClient'.
```

Line 5 is `import io.ktor.client.request.trace`, line 16 `val response = client.trace("anything")`.

## What the spec says

OAS 3.0.3 §4.7.9.1 lists `get`, `put`, `post`, `delete`, `options`, `head`, `patch`, `trace` on a Path Item. OAS 3.2.0
adds `query` and `additionalOperations` (any method token); if the typed layer of this branch models those, they hit the
same code path (not verified: no census document uses them).

## Root cause

The request function is the lower-cased method name, assumed to exist in `io.ktor.client.request`:

- `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/ImplRenderer.kt:346` `httpMethodName = method.value.lowercase()`,
  used at `:376-389` as `%L.%L(%L)` (client, method name, path);
- `ClientRenderer.kt:44-46` and `:55-57` `addImport("io.ktor.client.request", method)`.

Verified with `javap` on the census classpath (ktor-client-core 3.5.2): `io.ktor.client.request.BuildersKt` has
`get`, `post`, `put`, `delete`, `patch`, `head`, `options`, `query` and `request` for `(HttpClient, String, ...)`;
there is no `trace`. `io.ktor.http.HttpMethod.Companion` does have `Trace`.

## Correct final API

Navigation unchanged (`api.anything.trace()`), request through the generic builder:

```kotlin
val response = client.request("anything") {
  method = HttpMethod.Trace
}
```

Wire: `TRACE anything`.

## Fix slice

Renderer: map the seven methods Ktor has a builder for to it, and every other method to
`client.request(path) { method = HttpMethod("<TOKEN>") }` (or the `HttpMethod.Trace` constant), importing
`io.ktor.client.request.request` and `io.ktor.http.HttpMethod` instead of the method name. `needsRequestConfig`
(`ImplRenderer.kt:348`) must be true for these so the lambda is emitted. OAS 3.2 `query` already has a Ktor builder
(`client.query`); `additionalOperations` methods need the generic form.

## Proof

- Failing test first: `ClientSpec` golden case `trace-operation` and a MockEngine runtime test asserting
  `request.method == HttpMethod.Trace`.
- integration-tests: `github.json`, `youtrack.json` and `openai.yaml` have no `trace` operation; not covered.

## Affected documents

1 total: httpbin.org [860a832b571245275143] (`/anything`, `/delay/{delay}`, `/redirect-to`, `/status/{codes}`, ...);
it also has the `url` query parameter shadowing (`query-parameter-named-url-shadows-request-builder.md`).

On 2026-11-22: the same document, 9 errors, all `trace`. Total 1.
