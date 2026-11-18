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

Not investigated. The subagent that found it reported that `typed` keeps the component as free-form JSON and not as a
`Model.Enum`, while its references keep the component's name; that is not checked.

## Correct final API

To be proposed. Either the component is declared (the Kotlin shape of an untyped mixed enum is an open question of
`enum-and-default-values-stored-as-strings.md`), or every reference to it is the free-form type it was read as
(`JsonElement`).
