# A multipart part that is a `$ref` to a string enum is sent as JSON text, with quotes

**Status:** fixed in the working tree. Referenced and inline enums use the same multipart wire representation.
**Verified:** the OpenAI transcription loopback test captures `response_format=json` and `include=logprobs`. The renderer fixture covers numeric and string enum values and omission of null parts.
**Stage:** runtime (the client compiles and sends a value the server does not expect)
**Impact:** not counted in the corpus.
**Source spec valid:** yes.

## Symptom

```json
"Fields": { "type": "object", "properties": {
  "plainName": { "$ref": "#/components/schemas/PlainName" },
  "kind": { "type": "string", "enum": ["a", "b"] } } },
"PlainName": { "type": "string", "enum": ["alpha", "beta"] }
```

as a `multipart/form-data` body:

```kotlin
append("plainName", Json.encodeToString(plainName))   // sends "alpha", with the quotes
append("kind", kind.value)                            // sends b
```

The same enum sends two different parts depending on whether it is inline or a component. An integer enum component
sends `300` either way, because its JSON text has no quotes.

A required, nullable `$ref` field is appended the same way without a null check and sends the text `null`; that is
the runtime side of `multipart-field-required-nullable.md` (whose reproducer, a nullable string, does not compile).
Since `cba2d453` (2026-11-24) such a field that is `null` sends no part; the quotes of a `$ref` string enum part are
unchanged.

## Root cause

Not investigated. The part of a `$ref` field is its JSON encoding; the part of an inline enum is its wire value.

## Correct final API

To be proposed. OpenAPI's default content type of a multipart part that is a primitive (or an enum of one) is
`text/plain`, so the part of a string enum is its wire value without quotes, inline or by `$ref`; a `null` field is
left out, as a null form field is.
