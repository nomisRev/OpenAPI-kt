# A declared `3XX` response of a `GET` cannot be received: Ktor follows the redirect, the operation sees the status of the target and throws

**Status:** Open, deferred on 2026-12-03. Callers can set `followRedirects = false` in the generated client's configuration block. The tarball operation returns `Unit`, so accessing `Location` remains an open response-header API question.
**Confirmed:** On 2026-12-03, a Ktor 3.5.2 `MockEngine` run of the generated GitHub tarball operation followed a `302` to `/archive`, received `200 OK`, and threw `ResponseException` on the generated status check.
**Stage:** runtime
**Impact:** `github.json` declares `302` on 12 `GET` operations and `301` on 12 `GET` operations. Five of the `302` ones declare nothing else and are generated as a status check: `integration-tests/github/src/main/kotlin/io/github/api/Repos.kt:1401` (job logs), `:2881` (run attempt logs), `:3109` (run logs), `:23834` (tarball), `:24262` (zipball). The rest are cases of a sealed result: in the generated GitHub client 28 lines `301 ->`, 8 `302 ->`, 1 `303 ->`, 3 `307 ->` (per-media-type methods repeat a case). Not counted over the census.
**Source spec valid:** yes — OAS 3.0.3 §4.7.16 (Responses Object: any HTTP status code may be a key)

## Symptom

`GET /repos/{owner}/{repo}/tarball/{ref}` declares one response: `302` with the header `Location`. Generated:

```kotlin
// Repos.kt:23832-23835
public suspend operator fun invoke() {
  val response = __client.get("repos/${this._owner.encodeURLParameter()}/${this._repo.encodeURLParameter()}/tarball/${this._ref.encodeURLParameter()}")
  if (response.status.value != 302) throw ResponseException(response, "")
}
```

`HttpClient { }` has `followRedirects = true`, and `HttpRedirect` follows `301`, `302`, `303`, `307` and `308` for `GET` and `HEAD` when the response has a `Location`. By reading: the client downloads the tarball from the target into memory (see `bodies-always-buffered.md`), `response.status` is the `200` of the target, and the method throws a `ResponseException` for a call that succeeded. The declared status can never be the one the generated code sees.

With `followRedirects = false` (which a caller can set only through the constructor with `block`) the method returns `Unit`: the `Location`, which is the whole content of the response, is not returned (`response-headers-not-modelled.md`). The sealed form is the same: `302 -> Response.Found` with `public data object Found` (7 declarations in the GitHub client), never produced for a `GET` with the default client, and without the location when it is.

A `3XX` declared on `POST`, `PUT`, `PATCH` or `DELETE` (GitHub: `301` on 7 operations, `303` on one, `307` on two) is not followed by default (`checkHttpMethod = true`), so those cases are reachable; they lose `Location` alike.

## Minimal reproducer

The reduced specification below was not run separately.

```yaml
openapi: 3.0.3
info: { title: archive, version: "1" }
paths:
  /archive:
    get:
      responses:
        "302":
          description: the archive is at Location
          headers:
            Location: { schema: { type: string } }
```

Generated today, in the shape of `Repos.kt:23832-23835`: `invoke()` returning `Unit`, with `if (response.status.value != 302) throw ResponseException(response, "")`.

## What the spec says

OAS 3.0.3 §4.7.16: a Responses Object maps "a HTTP response code to the expected response"; `3XX` codes are not special. RFC 9110 §15.4: a user agent MAY follow a redirect automatically; nothing says it must, and a document that declares `302` with `Location` describes the redirect itself as the result.

## Root cause

- `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/ImplRenderer.kt:551-558` (direct) and `:575-600` (`addSealedResponseStatusCases`): a status is a number to compare with; redirect statuses are not treated differently, and nothing in the request (`addRequestInvocation`, `:398-443`) or in the generated constructors (`FactoryRenderer.kt:83-158`) concerns redirects.
- Headers of a response are not modelled, so `Found` has nothing to hold.

## The API we want

`Found(location: String)` (or the result class of a direct operation) from the declared header: that part is `response-headers-not-modelled.md`. For reaching the status, a design choice; to decide.

1. The generated constructors set `followRedirects = false` when the document declares a `3XX` (other than `304`) on any operation. Every declared redirect is then a value. An undeclared redirect of another operation is no longer followed and is an undeclared status (an exception); a client built from the caller's own `HttpClient` (`client-cannot-be-built-from-an-http-client.md`) is outside the generator's control.
2. Per request. Not found in Ktor 3.5.2: `HttpRedirect` is installed for the client when `followRedirects` is set (`HttpClient.kt:1389`) and has no per-request attribute in `HttpRedirect.kt`. The generated code could send such an operation through a second client derived with `__client.config { followRedirects = false }`; whether the derived client shares the engine and what it costs was not checked.
3. Leave following on, and treat the declared `3XX` of a `GET` as "the result is what the target returns": the operation accepts a `2XX` and returns the raw `HttpResponse` of the target. This is what a caller of the tarball endpoint usually wants, and it is not what the document says.
4. No change in behaviour; a warning diagnostic and KDoc on the operation that the case needs `followRedirects = false`.

Recommendation: option 2 if a derived client proves cheap, because it is the only one that is right per operation; otherwise option 1 with the diagnostic of option 4. Option 3 is an overlay case under the owner's rule "truthful to the spec over common misuse".

## How to prove the fix

- Failing test first: a MockEngine runtime test on the reproducer's client: the engine answers `302` with `Location: /blob` on `/archive` and `200` on `/blob`; today `archive.get()` throws a `ResponseException` whose `response.status` is `200` (predicted by reading, not run). After the fix it returns the declared result with the location, and the engine has seen one request.
- A second test for a `POST` that declares `303`, which is reachable today, to pin that it keeps working.
- Integration clients: GitHub changes at the 24 `GET` operations (and the root constructor with option 1); OpenAI and YouTrack: no diff (`youtrack.json` declares no `3XX`, by script; a search of `openai.yaml` for a `30x` response key finds none).
- Census: count the documents that declare a `3XX` on a `GET` before choosing option 1, since it changes the client of each.
