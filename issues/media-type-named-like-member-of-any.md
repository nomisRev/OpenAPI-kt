# A media type named like a member of `Any` gives a method that hides it, or does not compile

**Status:** known issue, not implemented by the owner's decision of 2026-11-25: a media type named
`application/to-string` or `application/hash-code` gives a method that hides a member of `Any` or does not compile;
not in the corpus.

Found 2026-11-23 in the code that names the methods of several media types
([response-media-type-methods](response-media-type-methods.md), finding d).

## What happens

The method of a media type is named after the media type: `json`, `pdf`, `textPlain`. A media type whose name is a
member of `Any` gives that name:

```json
"200": { "content": {
  "application/json": { "schema": { "$ref": "#/components/schemas/Pet" } },
  "application/hash-code": { "schema": { "type": "string", "format": "binary" } },
  "application/to-string": { "schema": { "type": "string" } } } }
```

- Response side: `suspend fun hashCode(): ByteArray` and `suspend fun toString(): String`. Both hide a member of
  `Any` (`'hashCode' hides member of supertype 'Any'`): the generated client does not compile.
- Request side, with several request media types: `toString(body: Pet? = null)` compiles as an overload, and a call
  without arguments is `Any.toString()`, not the request. `equals(body: Pet)` is an overload of `equals(other: Any?)`
  in the same way.

Only an operation with a method per media type is affected: several response media types of different Kotlin types,
or several request media types.

## History

- `6a809da2` (2026-11-24) numbered the response side: `hashCode2()`, `toString2()`, with the warning `GET
  /members-of-any: the method of the response media type application/to-string would hide the member 'toString' of
  Any, so it is 'toString2'.` The name was chosen without asking.
- 2026-11-25: the owner decided that this is not implemented now, on either side. `449f08bc` reverts `6a809da2`
  with its tests and its golden path `/members-of-any`; the request side was never built. The four suites and the
  integration tests pass; no integration client changed.

## If it is taken up again

`6a809da2` is the response side as it was built: `responseMediaTypeMethodNames` in `ContentTypeStrategy.kt` numbers
a name in `setOf("hashCode", "toString")` past the names that are taken, and `responseMediaTypeMethodRenames` in
`GenerationDiagnostics.kt` reports it. The request side needs `equals` too. The name itself (`toString2`) was never
confirmed.
