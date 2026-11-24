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

### b. A status with two media types was read as its case, which has no serializer (fixed in `60659bdb`)

```json
"404": { "content": {
  "application/json": { "schema": { "type": "object", "properties": { "message": { "type": "string" } } } },
  "application/problem+json": { "schema": { "type": "object", "properties": { "message": { "type": "string" } } } } } }
```

With several media types the case of a status holds the body (`data class NotFound(val value: NotFoundBody)`), with
one it is the body. The operation read `response.body<Response.NotFound>()` for both, and `NotFound` is not
serializable when it holds the body: every such `404` failed at runtime. It is now `Response.NotFound(response.body())`.
The golden `client/json-pointer-unshared-response` had the same line and changed with it. At runtime a `404` of
either media type is `NotFound(NotFoundBody("gone"))`.

Not changed, and open (see the README): the body that is read is the one of `application/json`, or of the first media
type, whatever the `Content-Type` of the response. Here the two schemas are equal; where they differ, the response of
the other media type is read as the wrong type.

### c. Two response media types with one name were two methods of one signature (fixed in `ea9ed809`)

```json
"200": { "content": {
  "text/plain": { "schema": { "type": "string" } },
  "application/text-plain": { "schema": { "type": "integer" } } } }
```

Both were `textPlain()` (`conflicting overloads`); the types were numbered already (`TextPlainResponse`,
`TextPlain2Response`), the methods were not. The methods of response media types are now named by
`requestMediaTypeNames`, the rules of the request side: numbered from 2 in the order of the document, a media type
before a range, and `form` and `multipart` for `application/x-www-form-urlencoded` and `multipart/form-data`
(they were `xWwwFormUrlencoded` and `multipartFormData` as a response; no golden and no integration client had one).
The type a method returns is named after the method. Each numbered method is a warning:
`GET /same-name: the response media types text/plain and application/text-plain would both be the method 'textPlain',
so application/text-plain is 'textPlain2'.` The request side numbers without a warning; that is left as it is.

### d. A response media type named like a member of `Any` did not compile (fixed in `6a809da2`)

```json
"200": { "content": {
  "application/json": { "schema": { "$ref": "#/components/schemas/Pet" } },
  "application/hash-code": { "schema": { "type": "string", "format": "binary" } },
  "application/to-string": { "schema": { "type": "string" } } } }
```

`suspend fun hashCode(): ByteArray` and `suspend fun toString(): String` hide members of `Any`. The method of
such a media type takes the first free number, `hashCode2()`, `toString2()`, with a warning:
`GET /members-of-any: the method of the response media type application/to-string would hide the member 'toString' of
Any, so it is 'toString2'.` At runtime `toString2()` sends `Accept: application/to-string` and returns the text.

The name is chosen without asking, by the rule for a name that is taken (a number); the owner may prefer another.
`equals` is left: a method of a response media type never takes one argument of type `Any?`. Seen and not changed:
the method of a *request* media type of such a name, `toString(body: Pet? = null)`, compiles as an overload, and a
call without arguments is then the member of `Any`.
