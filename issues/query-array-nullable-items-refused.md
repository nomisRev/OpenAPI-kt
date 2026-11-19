# A query array whose items are `nullable` fails the whole document

**Status:** fixed in `438a4595`: a query, header, cookie or path parameter that is an array of nullable scalars or a map of nullable scalar values (also as a named array or map component), and a form-urlencoded array field of nullable scalars, keep the nullable items the schema declares (`caseTypeArray: List<String?>? = null`); a `null` item or value is left out of the request, before an exploded array is repeated or a non-exploded or delimited one is joined, and an array of only `null` items is sent as the empty array is (left out). Each such parameter or field is reported with a `Warning`, instead of failing the document: `GET /x parameter caseTypeArray: items are nullable, but a null item has no defined serialization in a query; null items are left out of the request.` (`in a header`, `in a cookie`, `in a path`, `form field <name>` … `in a form`; `values` for a map). An array of nullable objects stays refused. Not covered: an array of nullable items as a case of a union parameter goes through the same serialization but is not reported and not tested; multipart array parts are not affected by this fix.
**Confirmed:** census 2026-11-14 (branch openapi-3.2-streaming)
**Stage:** render (`OpenAPI generation failed:`)
**Impact:** 1 of 1,547 documents, 33 parameters on 12 of 158 operations (unicourt.com)
**Source spec valid:** yes — `nullable: true` on `items` is valid OpenAPI 3.0; what a null item means in a query string is not defined

## Symptom

```
OpenAPI generation failed:
- GET /pacerCaseLocator/caseSearch/allCourts parameter caseTypeArray (in query, style form, explode true) has no supported serialization for its type, location, `style` and `explode`.
```

## Minimal reproducer

`<scratchpad>/repro/query-array-nullable-items.json`:

```json
{
  "openapi": "3.0.3",
  "info": { "title": "Repro", "version": "1" },
  "paths": { "/x": { "get": {
    "operationId": "op",
    "parameters": [ { "name": "caseTypeArray", "in": "query",
      "schema": { "type": "array", "items": { "type": "string", "nullable": true } } } ],
    "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": { "type": "string" } } } } }
  } } }
}
```

```
worker exit=1 phases: parse pass, typed pass, render fail
- GET /x parameter caseTypeArray (in query, style form, explode true) has no supported serialization for its type, location, `style` and `explode`.
no sources emitted
```

Removing `"nullable": true` makes it pass.

## What the spec says

OAS 3.0.3 §4.7.12.2 defines `form` for an array of primitives (`color=blue&color=black`). RFC 6570 §2.3: "A variable
defined as a list value is considered undefined if the list contains zero members"; undefined *members* are not part
of the model — a list is a list of strings. There is no representation for a null member, so a client can only omit
it or send an empty value, and the two are different requests.

In unicourt.com the flag is almost certainly generator noise (every array parameter of the document has
`items.nullable: true`), not a statement that the server accepts null entries.

## Root cause

`typed/src/commonMain/kotlin/io/github/nomisrev/openapi/routes/ParameterStyle.kt:76-78`:

```kotlin
model is Model.Collection ->
    style != Style.deepObject && !(delimited && explode) &&
        !model.inner.isNullable && model.inner.formModel()?.isFormScalar() == true
```

`!model.inner.isNullable` rejects the parameter; `GenerationDiagnostics.kt:281-294` makes it an `Error`. The same
condition exists for form fields (`RequestBody.kt:242-244`) and maps (`ParameterStyle.kt:87`).

## Correct final API

The parameter keeps the type the schema declares, and a `null` item is left out on the wire:

```kotlin
public suspend operator fun invoke(caseTypeArray: List<String?>? = null, ...)
// [null, "bla"]           -> caseTypeArray=bla
// explode false: [a, null, b] -> caseTypeArray=a,b (delimited styles alike, path and header too)
// [null]                  -> left out, as an empty list is
```

plus a `Warning` per parameter or form field: `GET /x parameter caseTypeArray: items are nullable, but a null item has
no defined serialization in a query; null items are left out of the request.`

Rationale: OpenAPI and RFC 6570 define no token for a `null` array item, and leaving it out is what the generator
already does for a `null` scalar parameter. The client stays faithful to the schema; if its nullability is wrong
(as it most likely is in unicourt.com), the user corrects the spec with an overlay or a transformer rather than the
generator narrowing the type. A map follows the same rule: an entry whose value is `null` is left out.

Considered and rejected: generating the parameter with non-null items (`List<String>`). It sends the same requests,
but it changes the declared type behind the user's back, so the generated signature no longer matches the spec.

## Fix slice

- typed: `isSerializableParameter` (`ParameterStyle.kt`) and `isFormUrlEncodable` (`RequestBody.kt`) accept an array
  of nullable scalars and a map of nullable scalar values; `Model.nullableItems()` finds them (through the value class
  of a named array or map component), and `toRouteInput` (`SchemaContext.kt`) and `formUrlEncoded` (`RequestBody.kt`)
  record the warning.
- renderer: `ParameterSerialization.kt` leaves out `null` items (`filterNotNull()`) and `null` map values before it
  repeats, joins or expands them, in queries, cookies, form bodies, headers and paths.

## Proof

- typed `NullableItemParameterSpec`: 3.0 `nullable: true` and 3.1 type-array items of string, integer, an inline
  nullable enum and a `$ref` to a nullable enum and integer, in a query (`form` with and without `explode`,
  `spaceDelimited`, `pipeDelimited`), header, cookie and path (`simple`, `label`, `matrix`); a query map; a form array
  field; a named array component: supported, nullable items kept, the warning (failing first: 56 of 58).
- renderer goldens `client/nullable-item-parameters-oas30` and `-oas31`, `NullableItemParametersSpec` (the warnings)
  and `NullableItemParametersRuntimeTest` (MockEngine: `[a, null, b]` sends `a` and `b` in every style and location,
  only `null` items send what an empty list sends).
- unicourt.com generates and compiles.

## Affected documents

unicourt.com [cf72223edc58a6f71cd1] — 1 in total.
