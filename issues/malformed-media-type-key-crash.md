# A `content` key that is not a media type crashes with Ktor's BadContentTypeFormatException

**Status:** open
**Confirmed:** census 2026-11-14 (branch openapi-3.2-streaming)
**Stage:** typed
**Impact:** 6 of 1,547 documents (vtex Catalog, vtex Promotions, isendpro, loket.nl, whatsapp, apple app-store-connect)
**Source spec valid:** no — in all 6 the key is not a media type; the question is which diagnostic to give

## Status on 2026-11-22

Still reproduces: all six reduced specs fail at typed with `BadContentTypeFormatException` (run on 2026-11-22). In the census of 2026-11-22 (`exploration/build/census-2026-11-22-exact`, commit `5e51e36d`) 12 documents stop on it, not 6.

Documents that fail on it now: the six of the first report (vtex.local:Catalog-API, vtex.local:Promotions-, isendpro.com, loket.nl, whatsapp.local, apple.com:app-store-connect) and six that were missing from it: snyk.io [1ca3b421f63392f7058f], osf.io [467c923b8416ac55398c], vmware.local:vrni [7a84acec33ee8d68a45a], biapi.pro [fa452a26d77a1838b8ad], zoom.us [f1f4ca5024e6431d6985], truora.com [0cb5532798f3e3394c08]. The six new ones are the leftover that `issues/README.md` records for `response-media-type-without-schema` ("malformed media type keys on responses still abort the document") and that `discriminator-without-mapping-ignored` notes for vrni ("stops on a content key `expiry`"). 9 of the 12 stop on the response side, 3 on the request side.

What the earlier fix missed: the fix for plaid.com guards one case only, a request key that is no media type and has no schema (`RequestBody.kt:44-52`: a warning, and the entry is ignored). It was not applied to responses, and neither side handles a bad key that has a schema. (The commit of that fix was not identified: `issues/README.md` names plaid.com under the census after `3e55150c` without a hash.)

New since the first report:

- Three shapes the first report does not have: a key that carries only examples next to a valid media type (vrni, biapi.pro, osf.io, zoom.us), a key with `,` where `;` was meant (snyk.io), and a key whose value is `{}` and that is the only content of the response (truora.com `PDF`). See "Variants" below.
- 11 of the 12 documents are readable without a guess. loket.nl is not: for 5 of its 6 operations the bad key is the only content of the request body and the header to send is unknown. vtex.local:Promotions- is readable only partly. See the table under "Affected documents".

The line references under "Root cause" are the current ones.

## Symptom

```
io.ktor.http.BadContentTypeFormatException: Bad Content-Type format: gzip
	at io.ktor.http.ContentType$Companion.parse(ContentTypes.kt:144)
	at io.github.nomisrev.openapi.routes.ReturnKt.toReturnType(Return.kt:54)
```

A Ktor exception escapes `toApiTree`. It names neither the operation nor whether the key is on a request or a
response. One bad key fails the whole document.

## Minimal reproducer

`<scratchpad>/repro/malformed-media-type-response.json`

```json
{
  "openapi": "3.0.3",
  "info": { "title": "Repro", "version": "1" },
  "paths": { "/reports": { "get": { "responses": { "200": { "description": "ok",
    "content": { "gzip": { "schema": { "type": "string", "format": "binary" } } } } } } } }
}
```

Observed:

```
worker exit=1 phases: parse pass, typed fail
io.ktor.http.BadContentTypeFormatException: Bad Content-Type format: gzip
	at io.ktor.http.ContentType$Companion.parse(ContentTypes.kt:144)
	at io.github.nomisrev.openapi.routes.ReturnKt.toReturnType(Return.kt:54)
```

`<scratchpad>/repro/malformed-media-type-request.json` — a request body with `"form-data"` next to a valid
`"application/json"`:

```
io.ktor.http.BadContentTypeFormatException: Bad Content-Type format: form-data
	at io.github.nomisrev.openapi.routes.RequestBodyKt.toBodies(RequestBody.kt:39)
```

The valid JSON body does not save the operation.

## Variants

Run on 2026-11-22, specs under `<scratchpad>/repro/typed/`. All: `worker exit 1`, phase typed fails with `io.ktor.http.BadContentTypeFormatException`, `no sources`. The exception names no operation.

| Spec | Shape | Message | Throwing frame |
| --- | --- | --- | --- |
| `media-type-key-response-only.json` | response, only key `gzip`, with schema | `Bad Content-Type format: gzip` | `Return.kt:49` |
| `media-type-key-response-empty-only.json` | response, only key `PDF`, value `{}` | `Bad Content-Type format: PDF` | `Return.kt:49` |
| `media-type-key-response-example-name.json` | response, `expiry` (examples only) next to `application/json` | `Bad Content-Type format: expiry` | `Return.kt:49` |
| `media-type-key-response-comma.json` | response, `application/json, charset=utf-8` next to the `;` spelling | `Bad Content-Type format: application/json, charset=utf-8` | `Return.kt:49` |
| `media-type-key-request-next-to-valid.json` | request, `form-data` with schema next to `application/json` | `Bad Content-Type format: form-data` | `RequestBody.kt:55` |
| `media-type-key-request-only.json` | request, only key `applicationjson;version=2018-01-01` | `Bad Content-Type format: applicationjson;version=2018-01-01` | `RequestBody.kt:55` |

The three shapes that are new, as the `content` of one response each.

Example names under `content` (vmware.local:vrni, 398 such keys):

```json
"content": {
  "application/json": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
  "expiry": { "examples": { "response": { "value": 1509332642427 } } }
}
```

A comma for a semicolon (snyk.io):

```json
"content": {
  "application/json, charset=utf-8": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
  "application/json; charset=utf-8": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } }
}
```

The only key, without a schema (truora.com):

```json
"content": { "PDF": {} }
```

## What the spec says

OAS 3.0.3 §4.7.13 Request Body Object and §4.7.17 Response Object, `content`: "The key is a media type or media type
range" (RFC 7231 §3.1.1.1: `type "/" subtype *( OWS ";" OWS parameter )`). None of these keys has a `/`:

| Document | Where | Key | Probably meant |
| --- | --- | --- | --- |
| vtex.local:Catalog-API [182cfc323e411b36cdf6] | request | `form-data` (also `xml` on a response) | `multipart/form-data`, `application/xml` |
| loket.nl [3c2fbbbed59d2e29a55f] | request, 52 places | `applicationjson;version=2018-01-01` | `application/json;version=2018-01-01` |
| whatsapp.local [835a1c4e625565ee61ee] | request | `codecs=opus` (sibling of `audio/ogg`) | `audio/ogg; codecs=opus`, split by a converter |
| isendpro.com [3333e066d4d57810d89d] | response | `file`, `etat`, `exemple1` (7) | example names placed under `content` |
| apple.com:app-store-connect [a29b842821ae0032bd46] | response | `gzip` | `application/a-gzip` (Apple's header) |
| vtex.local:Promotions- [f36133494e28a3b79c91] | response | `Promotion`, `Tax` | example names placed under `content` |

## Root cause (traced)

`ContentType.parse(key)` is called unguarded on the raw map key at four places:

- `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/routes/RequestBody.kt:55` (request bodies that have a schema; 3 documents stop here). Since the plaid.com fix the schema-less case is guarded (`RequestBody.kt:44-52`).
- `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/routes/Return.kt:49` (every response content key, before looking at whether the entry has a schema; 9 documents stop here) and `:66` (`itemSchema` streams)
- `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/routes/SchemaContext.kt:87` (parameter `content`; no document reaches it, not reproduced)

The decision that is wrong: the response side has no equivalent of the request side's "a key that is no media type and has no schema describes no body" rule, and neither side handles a bad key that has a schema.

The parser accepts any string as a `content` key (`Map<String, MediaType>`), so typed is the first place the key is
interpreted, and it has no error handling there.

Not reproduced, same code area: `RequestBody.kt:125` parses `encoding.<name>.contentType` with `ContentType.parse`,
but the Encoding Object allows a comma-separated list there ("image/png, image/jpeg"). I did not test what Ktor
returns for a list; worth a test when touching this.

## Correct final API

No guessing what the author meant. The entry cannot be sent or matched, so it is not generated, and that is reported:

- The operation has other usable content (vtex Catalog request with JSON next to `form-data`; isendpro `200` with
  `application/json` next to `file`): generate from the valid entries, **warning**
  `POST /files request body: content key 'form-data' is not a media type (expected type/subtype); ignored.`
- The malformed key is the only content of a request body or of a response (apple `gzip`, loket): an **error**
  diagnostic for that operation, consistent with the form-field rule in `GenerationDiagnostics.kt` ("error when it is
  the operation's only request body, warning with the overload skipped otherwise"). For a response the lenient
  alternative is to keep the status code and return the raw `HttpResponse`/bytes with a warning; pick one rule.

Either way the rest of the document generates, and the message names method, path, request/response + status code
and the key.

From the notes of 2026-11-22, per shape:

- A bad key without a schema (example names; `PDF: {}`; `xml: {}`): it describes no body. Left out with a warning, as
  the request side already does. When it is the only content of a response (truora.com, one response of osf.io), the
  status keeps a case with the raw response.
- A bad key with a binary schema that is the only content of a response (apple `gzip`): raw bytes need no media type,
  so the response is readable.
- A bad key with a schema that is the only content of a request body (loket.nl, 5 operations): an error for that
  operation only. The header to send is unknown.
- Open decision: for `application/json, charset=utf-8` (snyk.io), ignore the entry (a valid sibling exists) or read
  `,` as `;`. Reading it is a repair, which the "no auto-repair" decision below excludes.
- Open decision: vtex.local:Promotions- has two schemas under `Promotion` and `Tax` and no valid sibling. Decoding
  them needs a guess (JSON); without it the response is the raw body.

## Fix slice

- typed: one helper `parseMediaTypeOrNull(key)` (catching `BadContentTypeFormatException`) used at the four call
  sites; entries that fail are collected on `Route.Bodies` / `Route.ReturnType` (e.g. `ignoredContent: List<String>`)
  instead of thrown.
- renderer, `GenerationDiagnostics.kt`: turn them into warnings/errors as above.
- Optional, in the parser or an `OpenApiPreprocessor`: validate `content` keys once so the same message is available
  without running typed.
- Decision: no auto-repair (`applicationjson` -> `application/json`). If repair is wanted, it belongs in a
  user-supplied preprocessor, not in the default pipeline.

## Proof

- Failing tests first: typed test for both reproducers asserting no exception and the recorded ignored key;
  renderer test asserting the diagnostic text and severity (only-content vs one-of-several).
- Golden `ClientSpec` for `malformed-media-type-request.json`: only the JSON overload is generated.
- Integration tests would not catch a regression: every request/response `content` key in `github.json`,
  `youtrack.json` and `openai.yaml` is a well-formed media type (checked by script).

## Affected documents

On 2026-11-14: 6 total, all in the table above.

On 2026-11-22: 12. Each checked by script (`<scratchpad>/repro/typed/ct.py`) over every `content` map of a response or request body; the census message of each document names one of the keys in its row.

| Document | Bad keys (count) | Where | Has schema | Valid sibling | Readable |
| --- | --- | --- | --- | --- | --- |
| snyk.io [1ca3b421f63392f7058f] (new) | `application/json, charset=utf-8` (3) | response 400 | yes | yes, `application/json; charset=utf-8` | yes: ignore, or read `,` as `;` |
| osf.io [467c923b8416ac55398c] (new) | `data`, `meta`, `links` (6) | response | no (examples) | 4 yes; 2 in one response without (`data` + `meta` only) | yes: example names; the one response has no typed content |
| vmware.local:vrni [7a84acec33ee8d68a45a] (new) | 398 keys such as `expiry`, `token`, `results`, `entity_id` | response | no (examples) | always `application/json` | yes |
| biapi.pro [fa452a26d77a1838b8ad] (new) | 38, `jwt_token`, `payload`, `expires_in`, … | response | no (examples) | always | yes |
| zoom.us [f1f4ca5024e6431d6985] (new) | `new` (1) | response 201 | no (examples) | yes | yes |
| truora.com [0cb5532798f3e3394c08] (new) | `PDF` (1), value `{}` | response 200 | no | no | yes: a response with no typed content (raw body), plainly `application/pdf` |
| isendpro.com [3333e066d4d57810d89d] | `file` (2, schema binary), `etat`, `exemple1` (5, examples) | response | 2 yes / 5 no | always | yes; `file` means "a file of unknown type" |
| vtex.local:Catalog-API [182cfc323e411b36cdf6] | `form-data` (request, 1), `xml` (response, 1, `{}`) | both | request yes | request yes (`application/json`); response no | yes |
| vtex.local:Promotions- [f36133494e28a3b79c91] | `Promotion`, `Tax` (one response) | response | yes (schema with example) | no | partly: two schemas, no media type; a guess (JSON) is needed to decode |
| apple.com:app-store-connect [a29b842821ae0032bd46] | `gzip` (2) | response 200 | yes, binary | no | yes: the schema is `string`/`binary`, raw bytes need no media type |
| whatsapp.local [835a1c4e625565ee61ee] | `codecs=opus` (1) | request `POST /media` | yes, binary | yes (`audio/ogg`, pdf, …) | yes: ignore the fragment |
| loket.nl [3c2fbbbed59d2e29a55f] | `applicationjson;version=2018-01-01` (5), `…=YYYY-MM-DD` (1) | request | yes | 5 no, 1 yes | not without a guess: the header to send is unknown. An error for those 5 operations, not for the document |
