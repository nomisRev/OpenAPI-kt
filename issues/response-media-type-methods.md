# The methods of an operation with several response media types

Decided by the owner on 2026-11-24 (`issues/README.md`, "Third round"). This report first lists four findings that
were seen on 2026-11-23 in the code that names and splits these methods; each was proved with a failing test before it
was fixed.

## Findings in the same code

Document of the proofs: `ResponseMediaTypeFindingsSpec` (golden `client/response-media-type-findings`), read at runtime
by `ResponseMediaTypeFindingsRuntimeTest`. Before the fixes the generated client of that document did not compile
(`conflicting overloads` for `textPlain`, `'hashCode' hides member of supertype 'Any'`, the same for `toString`).

### a. The range of every media type after JSON returned the JSON model (fixed in `b01fc5f3`)

```json
"200": { "content": {
  "application/json": { "schema": { "$ref": "#/components/schemas/Pet" } },
  "*/*": { "schema": { "type": "string", "format": "binary" } } } }
```

`any()` was `suspend fun any(): Pet`: `modelForContentType` took the first media type of the response that the
accepted one matches in either direction, and `application/json` matches `*/*`. With `*/*` written first the result
was right. Now a media type the operation accepts reads the model declared under it, or else under a range the
response declares that admits it (a `2XX` that only declares `*/*` still answers `json()`); a declared media type is
never the answer for an accepted range. `any(): ByteArray`; at runtime `any()` sends `Accept: */*` and returns the
bytes of an `application/pdf` response.
