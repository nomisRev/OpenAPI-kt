# A schema whose `type` keyword is an object stops the whole document in parse, without a location

Found 2026-11-23 (census `exploration/build/census-2026-11-22-fixes`, at `065d42f1`; re-run at `8383c7f1`).

**Status:** open

Stage: parse. 1 of 1,547 documents (codat.io:accounting; it stopped in typed until `0af4488f`, when the parser began to keep `definitions`). One schema of the document has an object where the `type` keyword takes a string or an array: `definitions.itemType` is `{"type": {"description": ..., "enum": [...], "type": "string"}}`. The parser throws `SerializationException: Schema.Type can only be a string or an array` for the whole document; the message does not say where. The same happens when nothing refers to the schema. The document is invalid at that schema.

Behind it the document has a second cause, see "Affected documents".

## Reproducer

`<scratchpad>/repro/exposed/schema-type-keyword-is-an-object.json`

```json
{"openapi":"3.1.0","info":{"title":"t","version":"1"},
 "paths":{"/p":{"get":{"responses":{"200":{"description":"ok","content":{"application/json":{"schema":{"$ref":"#/components/schemas/Item"}}}}}}}},
 "components":{"schemas":{"Item":{"type":"object",
   "properties":{"type":{"$ref":"#/components/schemas/Item/definitions/itemType"}},
   "definitions":{"itemType":{"type":{"description":"Type of the item.","type":"string","enum":["Unknown","Service"]}}}}}}}
```

Observed (run 2026-11-23): `worker exit 1`, no diagnostics, no sources.

```
phases: [{"phase":"parse","status":"fail","exception":"kotlinx.serialization.SerializationException","message":"Schema.Type can only be a string or an array"}]
	at io.github.nomisrev.openapi.parser.Schema$Type$Serializer.deserialize(Schema.kt:300)
	...
	at io.github.nomisrev.openapi.parser.OpenAPI$Companion.fromJson(OpenAPI.kt:73)
```

Variants, run on 2026-11-23; each has an `Item` that is a plain object and one more schema that no operation refers to:

| File under `<scratchpad>/repro/exposed/` | The extra schema | Result |
| --- | --- | --- |
| `v-type-object-unreferenced-definition.json` | `Item.definitions.unused: {"type": {"type": "string"}}` | parse fails, the same message |
| `v-type-object-unreferenced-component.json` | `components.schemas.Unused: {"type": {"type": "string"}}` | parse fails, the same message |
| `v-type-number.json` | `components.schemas.Unused: {"type": 5}` | parse fails, the same message |
| `v-type-unknown-name.json` | `components.schemas.Unused: {"type": "strin"}` | parse fails, `Invalid Basic.Type value: strin` |

So one unreadable `type` anywhere, used or not, refuses the document.

## What the spec says

OAS 3.1 Schema Objects are JSON Schema 2020-12. Validation §6.1.1, `type`: "The value of this keyword MUST be either a string or an array. If it is an array, elements of the array MUST be strings and MUST be unique. String values MUST be one of the six primitive types (`"null"`, `"boolean"`, `"object"`, `"array"`, `"number"`, or `"string"`), or `"integer"`". An object is not a value of `type`: the schema is invalid.

`definitions` is not a 2020-12 keyword (`$defs` is); the generator reads it as a place for schemas since `0af4488f`, because references point into it.

What the author meant can be guessed: `Item.properties.type` refers to `.../definitions/itemType`, and the object under its `type` is a complete schema for that property (a string enum). The document does not say so.

By the project's rule, input that is sloppy but readable is accepted with a warning and only what cannot be read is refused. The keyword here cannot be read as written; the rest of the document can.

## Root cause

Traced.

`parser/src/commonMain/kotlin/io/github/nomisrev/openapi/parser/Schema.kt:286-302`, `Schema.Type.Serializer.deserialize`, JSON branch: an array is the list of the names it knows (other entries are dropped silently, `:290-294`), a string is a `Basic` type or `Invalid Basic.Type value` (`:296-298`), and anything else is `throw SerializationException("Schema.Type can only be a string or an array")` (`:300`; `:323` is the same for YAML). The exception leaves `OpenAPI.fromJson` (`OpenAPI.kt:73`): the document is decoded in one pass by kotlinx.serialization, so a keyword that cannot be decoded fails everything, and the serializer does not know the path it is at.

The schema is reached at all because `Schema.definitions` (`Schema.kt:114`, and `defs` at `:116`) is decoded as `Map<String, ReferenceOr<Schema>>` since `0af4488f`; before, the key was ignored and the document stopped later, in typed, on the reference.

## Correct final API

Open decision: what a schema with a `type` that is not a string or an array does to the document.

1. The document is refused, as today, with a message that names the location and the value: `components.schemas.Item.definitions.itemType: "type" is an object; it must be a string or an array of strings`.
2. The schema is unreadable and the rest is generated: what refers to it is left out with a warning that names it (for operations, as since `347f754e`; for a property of a model there is no such rule yet), and a schema nothing refers to costs a warning at most.
3. The keyword is ignored with a warning and the schema is what its other keywords say; here it has none, so `Item.type` is `JsonElement`.
4. The object under `type` is read as the schema that was meant: `Item.type` is an enum of `Unknown`, `Service`. This repairs the document by a guess, where the generator otherwise models a keyword as it is written.

The same decision covers `"type": "strin"` and `"type": 5`.

Under option 3:

```kotlin
@Serializable
public data class Item(public val type: JsonElement? = null)
```

with `Warning: components.schemas.Item.definitions.itemType: "type" is an object, not a string or an array; the keyword is ignored.`

## Fix slice

- Parser: `Schema.Type.Serializer` does not throw for a value it cannot read; it keeps what it found (a new `Type` case or a field of `Schema`) so that a later stage reports it with the location, which the registry knows (`name.describe()`).
- Typed: the diagnostic and the reading the decision picks.
- In every option: the message has the location.

## Proof

- Failing test first: a parser test that the reproducer decodes; a typed test for the diagnostic and its location; the four variants.
- A golden model case for the reading that is chosen.
- Integration tests: `github.json`, `openai.yaml`, `youtrack.json` parse, so they have no such keyword.

## Affected documents

- codat.io:accounting [b9bd8fafae2703b4c19c] (OAS 3.1.0): `components.schemas.Item.definitions.itemType` = `{"type": {"description": "Type of the item.", "enum": ["Unknown", "Inventory", "NonInventory", "Service"], "type": "string"}}`, referred to by `Item.allOf[0].properties.type`. A scan of the document finds no second schema under `definitions` or `$defs` with a `type` that is not a string or an array.

  Second cause, behind this one: with `itemType` replaced by the object under its `type` (`<scratchpad>/repro/exposed/full/codat-itemtype-patched.json`, run on 2026-11-23) parse passes and typed stops with `Schema reference #/components/schemas/ModifiedDates/allOf/0 at #/components/schemas/BankStatementAccount/properties/modifiedDate points to a schema that generates a type, but not one of its own inside #/components/schemas/ModifiedDates (it is merged into another type, or it is the item of a component that is a list): not supported yet.` That is the undecided shape "a final target that is an inline `allOf` member" of `issues/ref-json-pointer-not-resolved.md`; the document has 25 references of the form `.../allOf/0`. What is behind that was not reached.

Total 1: it is the only document of the census at `065d42f1` that fails in parse. Verified by running: the reproducer, the four variants, the full document and the patched document.
