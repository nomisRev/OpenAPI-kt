# The `x-*` keywords of a schema are dropped by the parser (`Schema` had no `extensions`)

**Status:** fixed in `9277166f`. `Schema` has `extensions`, read from JSON and YAML and written back, also for the
keywords next to a schema `$ref`. An `allOf` merge treats schemas that differ only in their extensions as one schema and
keeps the extensions of both. Generated code does not change: nothing reads them yet. The first reader is the tag of a
discriminated subtype (`x-ms-discriminator-value`, see `discriminator-without-mapping-ignored`).
**Confirmed:** 2026-11-17 (branch openapi-3.2-streaming), while tracing windows.net:graphrbac
**Stage:** parse (silent data loss; no effect on generated code by itself)
**Impact:** not counted in full. `x-ms-discriminator-value` alone occurs 828 times in 3 documents (appcenter.ms,
microsoft.com:graph, windows.net:graphrbac), where it is the only statement of a subtype's tag; the openai integration
spec has 687 `x-stainless-const`.
**Source spec valid:** yes

## Symptom

```kotlin
val schema = OpenAPI.fromJson(document).components.schemas.getValue("ADGroup")
// "ADGroup": { "allOf": [...], "x-ms-discriminator-value": "Group" }
schema.valueOrNull()   // no trace of x-ms-discriminator-value, and toJson() does not write it
```

Info, Contact, License, Operation, Response, MediaType, Encoding, Example, Link, Components and Paths kept theirs; the
document root still does not (`root-extensions-dropped`).

## Left open

- Schemas nested in a schema are compared with their extensions: two property declarations that differ only in an
  extension are no longer equal where a merge compares them. No test, golden or integration client changed.
- A YAML document is written without the keywords next to a `$ref`, as before.
- The keywords next to a `$ref` to something other than a schema (parameter, response) are still dropped.
