# An array as the `default` of an integer schema aborts the document

Found 2026-11-22 (census `exploration/build/census-2026-11-22-exact`, at `5e51e36d`).

**Status:** open

Stage: typed. 1 of 1,547 documents (gov.bc.ca:jobposting). A schema `{type: integer, default: [1]}` ends the whole document with `Multiple default values not supported for Integer`. The document is wrong (the default does not conform to the declared type) and readable: the property is an integer without a usable default. Closest reports: `issues/default-or-enum-value-not-of-declared-type.md` (a default that is not of the declared type) and `issues/enum-structured-members-fail-parse.md`, which lists this property for its enum members and says the property "falls back to the declared type (`Long`)"; neither mentions the array default.

## Reproducer

`<scratchpad>/repro/typed/default-array-on-integer-no-enum.json`

```json
{
  "openapi": "3.0.3",
  "info": { "title": "Repro", "version": "1" },
  "paths": {
    "/posts": { "post": {
      "requestBody": { "content": { "application/json": { "schema": {
        "type": "object",
        "properties": { "value": { "type": "integer", "default": [1] } }
      } } } },
      "responses": { "204": { "description": "ok" } }
    } }
  }
}
```

Observed (re-run 2026-11-22): `worker exit 1`, parse passes, typed fails, no sources.

```
java.lang.IllegalArgumentException: Multiple default values not supported for Integer at POST /posts.RouteBody.value.
```

The same result with the document's `"enum": [[1], [2]]` next to the default (`<scratchpad>/repro/typed/default-array-on-integer.json`, re-run): the structured enum members are dropped before this point, so the default alone decides.

## What the spec says

OAS 3.0.3 §4.7.24, `default`: "Unlike JSON Schema, the value MUST conform to the defined type for the Schema Object defined at the same level." `[1]` is not an integer, so the schema is invalid. The rest of the schema is readable: `type: integer`.

## Root cause

Traced.

`typed/src/commonMain/kotlin/io/github/nomisrev/openapi/transformers/Primitive.kt:104-118`: a `default` that is a JSON array of primitives goes to `onMultiple` (the array branch at `:114-115`). For every primitive but string, the overload at `:139-147` passes an `onMultiple` that throws `IllegalArgumentException("Multiple default values not supported for $label at ...")` (`:146`). A default that is a primitive of the wrong kind takes the other path (`parseDefault`, `:120-137`).

Inferred from the same lines, not run: the same throw for `type: number` and `type: boolean` with an array default.

## Correct final API

The property keeps its declared type, has no default, and the generator warns.

```kotlin
// reduced spec, the body is flattened
public suspend operator fun invoke(`value`: Long? = null)
```

```
warning: Default value [1] at POST /posts.RouteBody.value is an array; the schema declares type integer, so the default is ignored.
```

Wire: `invoke(value = 2)` sends `{"value":2}`; `invoke()` sends no `value`.

The generator does not retype the property to a list on the strength of the default (or of the enum members `[[1], [2]]`): the declared type is what the document says. An API whose author meant an array is a case for an overlay (`issues/design-openapi-overlays.md`).

## Fix slice

- Typed: at `Primitive.kt:146`, warn and return no default instead of throwing: the same warning-and-no-default path as for a default that does not parse (`issues/default-or-enum-value-not-of-declared-type.md`). The `onMultiple` of the non-string overload then has no throwing implementation left.

## Proof

- Failing test first: a typed test with the reproducer asserting the integer primitive (`Model.Primitive.Long`) without default and one warning; the same for `number` and `boolean`.
- Renderer golden for the operation (`value: Long? = null`).
- Runtime: MockEngine test on the generated API asserting the two request bodies above.
- Integration tests cannot cover it: their specs have no such default.

## Affected documents

- gov.bc.ca:jobposting [9f0fc369baad2493ee6a]: `POST /jobs` request body property `jobTypes`: `{"default": [1], "enum": [[1], [2]], "type": "integer", "description": "ID values for types of job to filter on ..."}`. The author meant an array of integers and wrote `type: integer`. The only place in the document. The same document also has three integer enums with text members (`issues/default-or-enum-value-not-of-declared-type.md`); that it fails on those next is inferred, not run.

Total 1. Verified by running: both reduced specs.
