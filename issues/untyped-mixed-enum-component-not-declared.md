# A component that is an untyped enum of mixed JSON types is referenced and never declared

**Status:** open. Found 2026-11-18 while writing the golden for slice 3 of
`design-deterministic-union-deserializers.md`.
**Confirmed:** 2026-11-18 at `95613ec7`, by generating a client for the document below with the census worker and
reading the sources. Not compiled: the missing class is visible in the sources.
**Stage:** compile (the generated client refers to a class that no file declares)
**Impact:** 0 documents in the corpus have such a component (counted: a component schema with `enum`, no `type`, and
members of more than one JSON type other than `null`). An inline enum of this shape is generated, as a string enum
(`enum-and-default-values-stored-as-strings.md`, still open there).
**Source spec valid:** yes.

## Symptom

```json
"Loose": { "enum": ["a", 1] },
"U": { "oneOf": [{ "$ref": "#/components/schemas/Loose" }, { "type": "integer" }] },
"Holder": { "type": "object", "properties": { "loose": { "$ref": "#/components/schemas/Loose" } } }
```

```kotlin
public data class Holder(public val loose: Loose? = null)                // no file declares Loose
public value class CaseLoose(public val `value`: Loose) : U
... CaseLoose(json.decodeFromJsonElement(Loose.serializer(), value))
```

`model/` holds `Holder.kt` and `U.kt` only.

## Root cause

`toClosedEnum` handles an enum that cannot be a Kotlin enum by transforming it again as an anonymous schema
(`typed/.../transformers/Enum.kt:53`, `ResolvedSchema.Value(name, underlying)`), which drops that it was a named
component (`ResolvedSchema.Reference`). The component's own model becomes `Model.FreeFormJson`, for which the
renderer writes no file (`renderer/.../Generate.kt:101-117`), while every `$ref` to it stays `Model.Reference("Loose")`
and renders as the class `Loose`. A reference that goes through the primitive or fallback transformer is wrapped in a
named value class (`Object.kt:168`, `Primitive.kt:17-24`); this path skips that.

The same happens for a typed enum with a member that is no primitive (`{type: string, enum: ["a", ["x"]]}` as a
component). The inline forms are fine: they are `JsonElement` (property) and `CaseJsonElement` (union case), with the
warning "it is not generated as a Kotlin enum; its values are kept as JSON".

## Correct final API

To be proposed. Either the component is declared (the Kotlin shape of an untyped mixed enum is an open question of
`enum-and-default-values-stored-as-strings.md`), or every reference to it is the free-form type it was read as
(`JsonElement`).
