# An `allOf` of two schemas that each refer to themselves through the same property is refused

**Status:** open, deferred by decision on 2026-12-03: it is the size of a feature. Found while comparing with oasdiff (`flatten/allof`, commit `079357ff`), which resolves this case.
**Confirmed:** typed probe at `1b800531`, error quoted below.
**Stage:** typed
**Impact:** 0 of 1,547 documents: the error text does not occur in `exploration/build/census-2026-11-25/results-full.jsonl`.
**Source spec valid:** yes.

## Reproducer

```json
"NodeA": { "type": "object", "properties": { "a": { "type": "string" }, "child": { "$ref": "#/components/schemas/NodeA" } } },
"NodeB": { "type": "object", "properties": { "b": { "type": "string" }, "child": { "$ref": "#/components/schemas/NodeB" } } },
"Thing": { "type": "object", "properties": { "v": {
  "allOf": [{ "$ref": "#/components/schemas/NodeA" }, { "$ref": "#/components/schemas/NodeB" }] } } }
```

Observed:

```
IllegalArgumentException: allOf members of 'Thing.v' are incompatible: allOf members declare property 'child'
incompatibly: NodeA and NodeB cannot be intersected: allOf members declare property 'child' incompatibly: NodeA and
NodeB refer to themselves, so their intersection is a recursive type that is not generated.
```

## What is correct

A value of `v` is a `NodeA` and a `NodeB`, so its `child` is too: `child` has the type of `v` itself.

```kotlin
data class V(val a: String? = null, val b: String? = null, val child: V? = null)
```

## How oasdiff does it

`flatten/allof/merge_allof.go` keeps the set of `allOf` member combinations it is merging. When the merge of
`child` asks for the combination that is already in flight (`NodeA` and `NodeB`), it does not merge again: it
hoists the merge to a component (`AllOfMerged_…`) and puts a `$ref` to it in its place. The generator has the same
idea for one schema that leads back to itself (`Registry.Scope.expandingMerge` in `resolveMerged`); it is missing
for a pair. The key has to be the set of members, not one schema, and the type has to have a name `child` can refer
to: for an inline `allOf` the name of the place it is declared at, as `expandingMerge` already uses.

The opposite case is one oasdiff gets wrong and the generator gets right: a recursive schema next to a member that
constrains one level (`allOf: [Node, {properties: {child: {required: [x]}}}]`). oasdiff applies the constraint at
every depth; here it applies at one.

## Proof

A typed test for the reproducer (the model above, `child` a reference to the type of `v`), one for three members,
one where only one of the two is recursive (already generated, has to stay as it is), and a renderer golden.
