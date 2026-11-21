# Completing the union deserializers: a check per type instead of trying cases

**Status:** decided 2026-11-22 (see Decisions). Slice 1 (the checks, used by no union yet) is in `9de4a448`, see
"Slice 1 results". Follows `design-deterministic-union-deserializers.md` (slices 1 to 5).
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

## Decisions (2026-11-22)

1. **A value two cases admit under the `Json` in use** (Ktor's `json()` is lenient, and a lenient `String` reads the
   number `1`): between typed cases, the case the decision tree selects is asked first, so `[1, 2]` for
   `string[] | integer[]` stays the integers. A free-form case is taken only when no other case admits the value, so
   `[1]` for `string[] | any[]` is the strings under a lenient `Json` (it is the free-form array under the default one).
2. **A value no case admits:** the case the tree selects is decoded, so that the error is that case's own, and says
   which union and case it was. It is one decode of a case that is known to fail, for the message.
3. `UnionSerializationException.errors`, its constructor and `deserializationPriority` are not deleted for now.
4. Where the fast path ends is decided from the measurements (see "Measurements").

## Slice 1 results (2026-11-22, `9de4a448`)

For each model of `ApiTree.checkedModels()` the renderer adds `internal fun admitsX(value: JsonElement, json: Json):
Boolean` to the file of the class `X` (`AdmitsRenderer.kt`): `admitsPet` for `Pet`, `admitsPet_Status` for the nested
`Pet.Status`. The helpers they share are in a new file `Admits.kt` of the model package.

- **Which models.** `UnionDecision.isExact`: a decision of only the kind of the value, a tag, and a choice among cases
  that read a whole value alike. The cases of every other union are checked, and every model their values contain
  (properties, items, values of a map, cases of a nested union, subtypes of a discriminated base). The first definition
  also counted an enum, the shape of a number and a format as exact; slice 2 narrowed it, because those are the
  decisions the renderer may not render as their check.
- **An object** mirrors the class as it is rendered: a required property (`admitsRequired`), a required and nullable
  one (`admitsNullable`: a missing key is `null` unless `explicitNulls`), an optional one (`admitsOptional`: missing,
  `null` or a value, for `T? = null` and for `Optional<T>`), and `admitsKeys`, which refuses any other key unless
  `ignoreUnknownKeys`. An object that keeps additional properties checks their values instead. A case with a tag
  (`TaggedCaseSerializer`) checks it. A class around a value (`value class`) is the check of the value.
- **An enum** of strings asks the descriptor of its own serializer (`admitsEnum`), so the names are not repeated; an
  enum of numbers or booleans reads the primitive as its serializer does and compares the `value` of its entries; an
  enum of JSON values uses the comparison of its serializer (`admitsJsonMember`).
- **A union** with its own serializer: its decision tree, rendered a second time with each case asked where
  `deserialize` decodes it, and `false` where it throws. So the check of a union is by construction what its
  `deserialize` reads, also after the slices that change `deserialize`. A union read by kotlinx.serialization's class
  discriminator, and a discriminated base, select the case by the tag and ask it.
- **Primitives and formats** read the JSON value as the decoder of a JSON tree does: a string is a JSON string, and
  any other primitive but `null` when `isLenient`; a number or boolean is read from the content, quoted or not; a
  number that is not finite needs `allowSpecialFloatingPointValues`; `date-time`, `date` and `uuid` use `parseOrNull`
  of the type (`LocalDate.Formats.ISO.parseOrNull`: kotlinx-datetime 0.7.1 has no `LocalDate.parseOrNull`).
- With `coerceInputValues`, an unknown name of an enum property that has a default is dropped, and read as `null` for
  a required nullable one without `explicitNulls`: `admitsOptionalEnum`, `admitsNullableEnum`.

**Proof of agreement** (`UnionAdmitsRuntimeTest`, golden `client/union-admits`): each check and the real serializer
run over the same values and must agree on every one, under ten `Json` configurations (default, `ignoreUnknownKeys`,
`isLenient`, `coerceInputValues`, `explicitNulls = false`, both of those, `decodeEnumsCaseInsensitive`,
`allowSpecialFloatingPointValues`, Ktor's `DefaultJson`, every setting). The values are about 60 atoms of every JSON
kind and spelling, the examples of the model, and each example with every part in turn removed, replaced by each atom,
or joined by an unknown key. Kinds: each primitive and format, a nullable value, enums of strings (also one with a
member spelled `null`, and one with a `null` member), of integers, of numbers, of booleans and of JSON values, objects
(every way a property is declared, no property, additional properties of any JSON and of integers), a map, arrays, a
union by the kind, a union of an enum and a string, a union by a discriminator, a discriminated base, and one object
with all of them, also through the generated client with a `MockEngine`. The test fails when a helper is broken on
purpose (12 tests, for a string that ignores `isLenient` and a nullable property that ignores `explicitNulls`).

Not covered by the agreement test: a `Json` with a `namingStrategy` (the checks compare the keys of the document), a
union with tagged inline cases, a property of the null type.

Found on the way: kotlinx.serialization throws `IndexOutOfBoundsException`, not a `SerializationException`, when a
primitive serializer is given a JSON object or array at the top of `decodeFromJsonElement`. The generated unions only
decode a primitive case after a check of the kind, so it does not reach a caller.

Integration clients: every model that a union has to ask gets its check (github.com 201, openai 424), and `Admits.kt`.
The round-trip baselines do not change: no union uses a check.

Census at `9de4a448` (1,548 documents; 1,377 compile, 49 fail, 2 time out, 119 not run), compared with the run at
`14fa14e5`: one document changed its outcome, intellifi.nl, which did not compile. A property referred to the read
variant of a schema whose class is shared with an equal variant that was not checked, so the check it calls was not
generated. Fixed in the commit after (`RenderConfig.checkedClassNames`: a class has the check when any variant of its
schema is checked), and re-checked with `--filter intellifi.nl`. With the first definition of exact, 5,312 of the
7,473 unions are not exact, and 9,869 models are checked. No compile error is in a generated check otherwise: the
checks compile for 1,377 documents.
