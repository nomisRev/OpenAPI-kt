# A union case that is a map of a named type is called `Case<X>ListMap`

**Status:** open. Found 2026-11-19 while fixing `recursive-union-descriptor-crash.md`.
**Confirmed:** 2026-11-19 at `f8d27684`: the golden `client/union-recursive/Dict.kt` has
`CaseDictListMap(Map<String, Dict>)`; the cause was read in the code.
**Stage:** generated API (it compiles and works; the name is misleading)
**Impact:** 1 document in the corpus has a union branch whose `additionalProperties` is a `$ref` (counted on the raw
JSON, so an approximation; map values that are inline objects, enums or unions get the same name and are not
counted).
**Source spec valid:** yes.

## Symptom

```json
"Dict": { "oneOf": [
  { "type": "string" },
  { "type": "object", "additionalProperties": { "$ref": "#/components/schemas/Dict" } }
] }
```

```kotlin
public value class CaseDictListMap(public val value: Map<String, Dict>) : Dict
```

The name reads as a map of lists of `Dict`. A map of strings is `CaseStringsMap`, and an array of `Dict` is
`CaseDictList`.

## Root cause

`Model.collectionEntryName` (`renderer/.../UnionRendererNaming.kt:92`) returns the name of a *collection of* the
model: `Strings` for a string, and `<X>List` for a reference, an object, an enum, a union and a discriminated
object. The case of an array is `Case` plus that name (`collectionCaseSimpleName`, line 89), which is right:
`CaseStrings`, `CaseDictList`. The case of a map reuses it and appends `Map` (line 32, and line 107 for a map nested
in a collection): `StringsMap` reads well, `DictListMap` does not. It follows that a real map of lists of `Dict` is
`CaseDictListListMap`.

## Correct final API

To be proposed. A map of a named type is named after the type: `CaseDictMap` for `Map<String, Dict>`, and
`CaseDictListMap` for `Map<String, List<Dict>>`; primitives keep `CaseStringsMap`. That renames the case in
generated clients that have one, so it is an API change for their users, and `CaseDictListMap` changes its meaning:
the proposal has to say whether the rename is worth that, and check the goldens and the integration clients for
cases that change.
