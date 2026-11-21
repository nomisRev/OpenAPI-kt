# Completing the union deserializers: a check per type instead of trying cases

**Status:** proposed 2026-11-21, not started. Follows `design-deterministic-union-deserializers.md` (slices 1 to 5).
**Scope:** how a generated `oneOf` / `anyOf` serializer selects its case where the decision tree is not exact.

## Where the unions stand

Census 2026-11-21, at `14fa14e5` (1,548 documents; 1,378 compile): 5 calls in one document (mist.com) still decode
a case to see whether it throws (`attemptDeserialize`); optimade.local's 8 are gone. No outcome or warning changed.

An independent review of the algorithm (a separate agent that read only the source and the goldens, 2026-11-21) found
that the remaining problem is wider than those calls. Its findings, by severity:

| # | Finding | Example | State |
| --- | --- | --- | --- |
| R1 | A property whose decision is ambiguous for one value is ignored for every value | `status: enum [a, b]` next to `status: enum [b, c]`, optional or not a string: `{"status": "c"}` is read as the first case and fails | open |
| R2 | Cases counted as alike for a collection when their items are unions | `Pet[]` next to `(Pet \| String)[]`: `[{"name": "x"}, "y"]` was read as `Pet[]` | fixed in `0834f6da` (introduced by `14fa14e5`) |
| R3 | A free-form case is no fallback once a key or the first element selects another case | `anyOf: [string[], Pet[], {}]`: `["a", 1]` is refused, though `{}` admits it | open; a runtime test asserts it |
| R4 | `null` or an empty array in a property decides the whole object | `p: string \| null` next to `p: integer \| null`: `{"p": null, "q": "x"}` is read as the first case, whatever `q` is | open |
| R5 | Many shapes still try cases, and no golden has one | a `$ref` to a component array; a format anywhere but the value itself; arrays of arrays; a nested union that holds an array; the depth limit of 3; a cycle; a map with properties | open |
| R6 | The presence of a key is taken as proof | `"id" in value` selects a case whose `id` is an integer, for `{"name": "n", "id": "abc"}`, which the other case admits | open, by design so far |

Smaller: an unknown tag next to one case without a tag fails with kotlinx's error, not a union error; `{"type": null}`
matches a tag spelled `null`; a failure inside the selected case carries no union context; two documentation
comments are stale (`UnionDecisionDeserializerSpec`, the KDoc of `UnionDecisionRenderer`).

Encoding is the inverse of decoding for a decoded value. A value built in a case that another case also admits
(`CaseLong(5)` next to `CaseInt`) decodes back as the other case: that follows from the schema, and has its warning.

## The idea

Every one of R1 and R3 to R6 has one cause: the generated code decides from a part of the value (a key, the first
element, one property) or from nothing, and then either trusts that for the whole value or decodes to find out.

Instead, generate for each type that is a case of such a union a function that answers, without decoding and without
throwing, "is this JSON value one of this type?":

```kotlin
internal fun admitsPet(value: JsonElement, json: Json): Boolean =
    value is JsonObject &&
        value["name"].let { it is JsonPrimitive && it.isString } &&                 // required string
        value["age"].let { it == null || it is JsonNull || it.isInt() } &&          // optional integer
        (json.configuration.ignoreUnknownKeys || value.keys.all { it in PetKeys })  // as the serializer reads it
```

- A list is `value is JsonArray && value.all { admitsItem(it, json) }`, a map the same over its values.
- An enum is membership, a format is its parser, a nested union is "any of its cases admits it".
- The functions are named and call each other, so recursion follows the value, which is finite: no depth limit and
  no cycle limit.

The decision tree stays: it is the fast path (a tag, a kind, a required key) and the source of the warnings. Only
where a leaf is not exact does the generated code ask the candidates that are left, in a fixed order (most specific
first, then as declared), and take the first that admits the value. A free-form case is taken exactly when no other
case admits it.

```kotlin
return when {
    value is JsonArray && value.all { admitsPet(it, json) } -> CasePets(...)       // decoded once
    value is JsonArray && value.all { admitsPetOrString(it, json) } -> CasePetsAndNames(...)
    else -> throw UnionSerializationException(value, "no case admits it: ...")
}
```

## What it completes

- No case is decoded to see whether it throws: `attemptDeserialize`, `UnionSerializationException.errors`, its
  filling constructor and `deserializationPriority` are removed.
- R1, R3, R4, R5 and R6: a value that one case admits is that case; a value several admit is the first of them in
  the fixed order; a value none admits is one error that says so.
- `Limit.Depth`, `Limit.Cycle` and `Limit.Values` are no longer limits of what is generated.

## What it does not change

- Cases that admit the same values keep the fixed choice and their warning: the document, or an overlay, has to say
  more. `oneOf`'s "exactly one" is not enforced.
- A value built in a case another case admits decodes back as the other.
- Constraints that the serializers do not check (`pattern`, bounds) are not checked here either, so that the check
  and the serializer agree.

## Risks to settle first

- **Agreement with the serializer.** The check must accept exactly what the case's serializer reads, for the `Json`
  in use (`ignoreUnknownKeys`, `isLenient`, `coerceInputValues`, `explicitNulls`). A check that is stricter refuses
  valid values; one that is looser selects a case that then throws. Each kind of model needs a test that runs the
  check and the serializer on the same values and compares.
- **Size and speed.** One function per type that is a case, and a pass over the value on the paths that are not
  exact. To measure on github.com and microsoft.com:graph before deciding where the fast path ends.
- **Where the functions live.** A type is a case of several unions, in the model and in the client package: one
  function per type, next to it.
