# Completing the union deserializers: a check per type instead of trying cases

**Status:** decided 2026-11-22 (see Decisions). Slice 1 (the checks, used by no union yet) is in `9de4a448`, see
"Slice 1 results". Slice 2 (the cases are asked where the decision does not tell them apart) is in `68468a17`, see
"Slice 2 results". Follows `design-deterministic-union-deserializers.md` (slices 1 to 5).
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
3. `UnionSerializationException.errors`, its constructor and `deserializationPriority` were left for a while, and
   are deleted in `851fc673` (see "The leftovers").
4. Where the fast path ends is decided from the measurements (see "Measurements"). Decided after slice 3's trial:
   correctness is favoured, so a case that a key selects, or that is selected next to a free-form case, is always
   asked (about a fifth more decode time for microsoft.com:graph).
5. Slice 3 goes ahead as shown before and after: a value the selected typed case does not admit is the free-form case
   next to one, and `{}` is the typed case whose properties are all optional.
6. A missing field is not wrapped with the union and the case: the exceptions of kotlinx.serialization and Ktor are
   preferred over our own.
7. Asked, not decided (2026-11-22, about the lenient `Json` of slice 2: "can we do anything to fix this?"): done as
   "Exact first" below, in a commit of its own that can be dropped.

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

## Slice 2 results (2026-11-22, `68468a17`)

Where `deserialize` tried the cases in turn, decoded a format case in a `try`, or decoded one of several cases that the
analysis takes to admit the same values, it now asks the cases whether they admit the whole value and decodes the first
that does, once (`DecisionRenderer.ask`). No generated deserializer decodes a case to see whether it throws: a test
scans every golden for it, and the integration clients have none. `attemptDeserialize` is still generated as a helper
and has no caller.

```kotlin
// Stage: oneOf [Draft {status?: enum [a, b]}, Final {status?: enum [b, c]}], before (R1)
return CaseDraft(json.decodeFromJsonElement(Draft.serializer(), value))

// after: `c` is a Final; `b` and `{}` stay the Draft; `z` is the error of Draft
return when {
  admitsDraft(value, json) -> CaseDraft(json.decodeFromJsonElement(Draft.serializer(), value))
  admitsFinal(value, json) -> CaseFinal(json.decodeFromJsonElement(Final.serializer(), value))
  else -> CaseDraft(json.decodeFromJsonElement(Draft.serializer(), value))
}

// Problem: `errors` is string[] or Cause[], `note` a string or an integer; an empty `errors` (R4)
null -> when {
  admitsSimple(value, json) -> CaseSimple(...)
  admitsDetailed(value, json) -> CaseDetailed(...)
  else -> CaseSimple(...)
}

// Stamp: oneOf [date-time, uuid, string], which was two nested `try`s
admitsInstant(value, json) -> CaseDateTime(...)
admitsUuid(value, json) -> CaseUuid(...)
else -> CaseString(...)
```

- **Who is asked, and in which order.** The cases the decision below that point can select, in the order its checks
  ask (`UnionDecision.candidates()`): a member of an enum before any string, an integer before a number, a format
  before any string, a key before the object without it, the selected of the cases that admit the same values before
  the others, a fallback last. `deserializationPriority` is not used for it.
- **Cases that admit the same values** (`Ambiguous`): the selected one is asked first, so a value they do share is
  read as before, with its warning. Cases that read such a value alike (identical shapes, or another plus optional
  properties the value does not have) are not asked: the selected one is decoded as it is.
- **A part that the cases read alike** (`null` or an empty array in a property, an absent optional property): the case
  the decision selects for it is asked first, then the others that read it alike (`select`). At the value itself (an
  empty array, `null`) nothing is asked.
- **A value no case admits:** the selected case is decoded, for its own error. Where the decision selects none (the
  cases were tried in turn before), a `UnionSerializationException`: `expected a value that one of [CaseText,
  CaseCount] admits`, with empty `errors`.
- **`Limit`** is removed from `UnionDecision`. The analysis still stops below three levels, at a model that refers to
  itself and at the values of a map with properties; the cases are then `Ambiguous`, their warning says that they *may*
  admit the same values, and the generated code asks them, which tells them apart whenever they do differ.
- **`UnionDecision.isExact`** is narrowed to the kind and a tag: an enum, the shape of a number and a format may be
  rendered as asking, and a format always is, so the cases of those unions are checked too. A union of only
  primitives has no class with a check, and its file set still needs `Admits.kt`.

Behaviour that changed:

- A value that only a case other than the selected one admits is that case, where it was the error of the selected one.
- A value no case admits, among cases that were tried in turn, is one error that names the cases asked; it listed the
  error of every case before.
- Under a lenient `Json` (Ktor's `json()`), a string reads a number. Where the decision selects no case, the first
  case asked that admits the value reads it: `{"errors": [], "note": 5}` is `Simple` with `note = "5"`, as a `String`
  property reads `5` with that `Json`. Under the default `Json` it is `Detailed`. A test pins both.

Proof: `UnionAdmitsSpec` and `UnionDecisionSpec` in `typed`; the golden `client/union-decision-asked` with
`UnionDecisionAskedRuntimeTest` (the default `Json` and Ktor's `json()` through a `MockEngine`), which also compares
the check of each of these unions with its serializer under the ten configurations.

Not changed, and seen while testing: `float | double` are taken to read a number alike, so a number beyond the range
of a `Float` is the error of the `float` case.

Integration clients: 24 files change (github.com and openai: the unions of slice 2's shapes, and `Admits.kt`). The
round-trip baselines do not change.

Census at `68468a17` (1,548 documents; 1,378 compile, 48 fail, 2 time out, 119 not run), compared with the run of
slice 1: intellifi.nl compiles again (the fix after slice 1), no other document changes its outcome, and the warnings
are the same. No generated source calls `attemptDeserialize`. 5,628 of the 7,473 unions are not exact, and 9,957
models have a check.

## Slice 3 results (2026-11-22, `b26ee5ec`)

A check of the decision that is no proof of its case is followed by asking the cases (R3 and R6).

```kotlin
// Owner: oneOf [User {id: integer, name?}, object], before
"id" in value -> CaseUser(json.decodeCase("Owner", "CaseUser", User.serializer(), value))
else -> CaseJsonObject(...)

// after: `{"id": "x"}` is any object, where it was the error of User
else -> when {
  admitsUser(value, json) -> CaseUser(json.decodeCase("Owner", "CaseUser", User.serializer(), value))
  else -> CaseJsonObject(json.decodeCase("Owner", "CaseJsonObject", JsonObject.serializer(), value))
}

// Shape: oneOf [Circle {radius}, Square {side}, Triangle {base}]: more than two cases are asked by one local function
fun admitted(): Shape? = when {
  admitsCircle(value, json) -> CaseCircle(...)
  admitsSquare(value, json) -> CaseSquare(...)
  admitsTriangle(value, json) -> CaseTriangle(...)
  else -> null
}
return when {
  value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
  "radius" in value -> when {
    admitsCircle(value, json) -> CaseCircle(...)
    else -> admitted() ?: CaseCircle(...)   // no case admits it: the error of Circle
  }
  ...
}
```

- **A free-form case** is any JSON, any object, and an array or a map of any JSON (`isFreeFormCase`). It is taken
  exactly when no other case admits the value. The case a check of the decision selects is asked first, then the other
  cases the decision can select there; a value the decision selects no case for (no key of a typed case) is asked of
  them too.
- **The presence of a key** selects the case that is asked first. When it does not admit the object, the other cases
  of those keys are asked. When none does, the selected case is decoded for its own error (decision 2), or the
  free-form case is taken next to one.
- **A kind and a tag stay exact.** They narrow the cases that are asked to the ones they select: an object tagged
  `crate` is never read as the case of another tag. A tag no case has, next to a free-form case, is the free-form case.
- **One local function for more than two cases** (`admitted()` in `deserialize`, `anyAdmits()` in the check of the
  union), so that the generated code does not repeat every case at every key: the trial of this slice did.

Behaviour that changed, each asserted by a test that asserted the opposite before:

| Union | Value | Before | After |
| --- | --- | --- | --- |
| `User {id: integer} \| object` | `{"id": "x"}` | the error of `User` | any object |
| `Bio` (all properties optional) \| `object` | `{}` | any object | `Bio` |
| the same | `{"nick": ["n"]}` | the error of `Bio` | any object |
| `string[] \| {}` | `[1]`, `["a", 1]` | the error of `string[]` | any JSON |
| `string[] \| Pet[] \| {}` | `["a", 1]` | the error of `string[]` | any JSON |
| `string[] \| any[]` | `[1]` with Ktor's lenient `json()` | the array of any JSON | the strings `["1"]` |
| `Pet[] \| object[]` (optimade) | `[{"name": "x"}, {"name": 5}]` | the error of `Pet` | the array of any object |
| typed objects \| `{}` | `{"amount": 1, "note": 5}` | the error of the typed case | any JSON |
| `Circle \| Square`, ignoring unknown keys | `{"radius": "x", "side": 1}` | the error of `Circle` | `Square` |

- The row of optimade reverses what slice 4 of `design-deterministic-union-deserializers.md` chose on purpose (a
  malformed pet was its own error, so that it is not silently an array of any object). It follows from decision 1.
- With a `Json` that ignores unknown keys, a typed case whose properties are all optional admits every object whose
  declared properties it reads, so the free-form case next to it is only taken for an object with a declared property
  of another type.

Proof: the golden `client/union-decision-free-form` with `UnionDecisionFreeFormRuntimeTest` (the default `Json`, one
that ignores unknown keys, and Ktor's `json()` through a `MockEngine`), which also compares the check of each of these
unions with its serializer under the ten configurations; nine older runtime tests assert the rows above.

Integration clients: 85 files change (github.com, openai and youtrack). The round-trip baselines do not change.

Census at `b26ee5ec` (2,529 entries, 1,548 documents of a supported dialect; 1,378 compile, 48 fail, 2 time out, 119
not run), compared with the run of slice 2: no document changes its outcome, and the warnings and the counts of
unions are the same.

## Slice 4 results (2026-11-22, `f55bc285`)

`attemptDeserialize` is no longer generated, and `buildAttemptDeserializeCall` and `sortedByDeserializationOrder` are
removed from the renderer. The comments that described nodes as `attemptDeserialize` (the KDoc of
`UnionDecisionRenderer`, `UnionDecisionDeserializerSpec`) say that their cases are asked. A test scans every golden:
none mentions the helper, and none decodes in a `try`.

`SerializerSpec` in `typed` has a helper of the same name of its own, which is no generated code.

## Decided on 2026-11-22, after the leftovers

- The reversal of optimade (`Pet[] | object[]`, an array with a malformed pet is an array of any object) stays: one
  rule for arrays and for objects, and the schema admits the value.
- The error of a failing case is the case's own, with the union suppressed in it (see "the smaller fixes").

## A check that was called and not generated (2026-11-22, `dce29818`)

nexmo.com:reports had two compile errors of the checks behind an older error of its own, so its outcome in the census
never changed: `admits…UnprocessableEntity_One_InvalidParameters` was called and not generated. Two inline unions of
the responses of one operation each have a case named `One`, the two cases have one context, and `checkedModels`
collected by context, so what the second case contains was skipped. It collects by model. Proof: the golden
`client/union-admits-inline-items`, a test that every check that is called is generated, and
`UnionAdmitsInlineItemsRuntimeTest`. No other document of the census calls a check that is not generated.

## The leftovers (2026-11-22, `851fc673`)

Decided after slice 4: `UnionSerializationException.errors`, which was always empty, and the constructor that filled
it are deleted, so the error has one constructor: the value and what the union expected. `deserializationPriority`
and its constants, which nothing called, are deleted. The helper file `AttemptDeserialize.kt` is
`SerializationSupport.kt`; a schema or a client of that name is renamed as one named `AttemptDeserialize` was. A test
scans every golden for the old file name and the old property.

A client whose generated sources are kept (the three of `integration-tests`) keeps the old file next to the new one
until it is deleted by hand, and does not compile with both: `generateOpenApi` does not delete the files of an
earlier run (open in [client-name-from-info-title-not-an-identifier](client-name-from-info-title-not-an-identifier.md)).
Gradle's build cache then holds the directory with both files, and restores both.

## Exact first (2026-11-22, `5e51e36d`)

Slice 2 left one behaviour that depends on the `Json`: where the decision selects no case and two cases admit the
value, the first asked took it. A lenient string reads `5`, so `{"errors": [], "note": 5}` was `Simple` (`note` a
string) under Ktor's `json()` and `Detailed` (`note` an integer) under the default `Json`. The decoder of a JSON tree
also reads the quoted `"5"` as an integer with every `Json`, so with the cases declared the other way around
`{"errors": [], "note": "5"}` was `Detailed`.

Every check takes a third parameter, `exact`. With it a value is admitted only as it is written: a string in quotes,
a number or a boolean without them, the name of an enum in its own case, a required key that is there, and nothing
that `coerceInputValues` would replace. Unknown keys follow the `Json` as before: a schema allows them unless it says
otherwise. A union that asks more than one case asks them for an exact reading first and then for any reading, the
selected case first in both:

```kotlin
null -> when {
  admitsDetailed(value, json, true) -> CaseDetailed(...)
  admitsSimple(value, json, true) -> CaseSimple(...)
  admitsDetailed(value, json, false) -> CaseDetailed(...)
  admitsSimple(value, json, false) -> CaseSimple(...)
  else -> CaseDetailed(...)
}
```

- `5` is the integer and `"5"` the string, with every `Json` and whatever the order of the cases. `true`, which is
  written as neither, is the first case that reads it at all (the lenient string).
- One typed case next to a free-form case is asked once, without `exact`: decision 1 stands, `[1]` for
  `string[] | any[]` is the strings under a lenient `Json`.
- The check of a union passes `exact` on to its cases, so a union in a property of a case is exact when its case is.

Proof: `Trouble` (the cases of `Problem` the other way around) and the lenient assertions of `Problem` and `Reading`
in `UnionDecisionAskedRuntimeTest`, which failed first; the agreement test also checks, for every value and
configuration, that what a check admits exactly it admits.

Census at `5e51e36d` (slice 4 and exact first; 2,529 entries, 1,378 compile, 48 fail, 2 time out, 119 not run),
compared with the run of slice 3: no document changes its outcome, and the warnings and the counts are the same. The
directory of the run is `exploration/build/census-2026-11-22-exact`.

## Measurements

`exploration/src/main/kotlin/DecodeBench.kt` (`cea28d1b`) writes one JSON value per component schema of a document
(every property, three levels deep, one case of each union in turn), keeps those the models of the generator before
the change decode, and times one pass of `Json.decodeFromString` over all of them with the models of each generator:
the minimum of 40 rounds after a warm-up of 40. github.com is the integration client; microsoft.com:graph is
generated by the census worker with a heap of 24 GB (it runs out of memory with the census's 1 GB) and only its model
package is compiled, because the name of one class file of its client package is longer than the file system allows.
Of graph's 1,403 schemas, 996 have a sample that decodes.

| | github.com | microsoft.com:graph |
| --- | ---: | ---: |
| Generated sources before (`b6b0688d`) | 3.51 MB, 589 files | 55.45 MB, 1,463 files (models 11.35 MB) |
| after slice 1 | 3.68 MB (+4.6%), 201 checks | |
| after slice 2 | 3.68 MB (+4.7%) | 59.76 MB (+7.8%; models 15.66 MB, +38%), 5,752 checks |
| Compiled classes before | 93.1 MB | 294.6 MB (models) |
| after slice 2 | 93.9 MB (+0.9%) | 309.6 MB (+5.1%) |
| after slice 3 (with the smaller fixes) | 3.73 MB (+6.4%) | 61.41 MB (+10.7%; models 16.52 MB) |
| after exact first | 3.78 MB (+7.8%) | 61.75 MB (+11.4%; models 16.84 MB) |
| Compiled classes after exact first | 94.0 MB (+0.9%) | 309.8 MB (+5.2%) |
| One pass of decoding before | 3.0 to 3.3 ms (524 payloads, 538 kB) | 1.6 ms (996 payloads, 125 kB) |
| after slice 2 | 3.0 to 3.3 ms | 1.6 ms |
| after slice 3 | 3.2 to 3.3 ms (about +7%) | 1.9 to 2.0 ms (about +20%) |
| after exact first | 3.2 to 3.4 ms (as slice 3) | 1.9 to 2.0 ms (as slice 3) |

After slice 2 the time does not change: the unions of these two documents are decided by a key or next to a free-form
case, which slice 3 changes.

After slice 3 (three runs of 40 rounds each, the minimum of each run compared with the same run's baseline) graph
takes about a fifth longer. Its roughly 4,700 unions are `X | any object`: `X` is now checked in full before it is
decoded, and a sample without the key that selected `X` before is now decoded as `X` where it was kept as a
`JsonObject`, which is more work and a different result. Part of the growth of the sources since slice 2 is the union
and case names that `decodeCase` passes (the smaller fixes). The decision (4): the checks stay everywhere.

## The smaller findings of the review (2026-11-22)

Each with a failing runtime test first, in its own commit; the integration clients' round-trip baselines do not change.

- **`{"type": null}` is not the tag spelled `null`** (`0cbc3771`). The tag was the content of the primitive, and the
  content of the JSON `null` is `null` too. Golden `client/union-decision-tagged`, `Slot`.
- **A failure inside the selected case says which union and case it was** (`d701597e`). A union decodes its case with
  `json.decodeCase("Stage", "CaseDraft", serializer, value)`, which throws the case's error again as
  `Stage: its case CaseDraft does not read the value: <the case's message>`, with the error as its cause. It is a
  `SerializationException`, not a `UnionSerializationException`. A `MissingFieldException` is thrown as it is: the
  decoder of the enclosing value adds the path of the value to it (`... at path: $.assigning_team`), which a new
  exception would lose, and it has no public constructor that takes a message.
  Changed 2026-11-22: the case's error is thrown itself, with its type and its message, and the union and the case are
  a `UnionCaseFailure(union, case)` suppressed in it (`error.suppressedExceptions`, and `Suppressed: … Stage was read
  as its case CaseDraft` in a stack trace). The original exceptions of kotlinx.serialization are preferred to one of
  our own, and the case's path starts at the value of the union, so the union is still said. A missing field is no
  exception to it any more. Proof: `UnionDecisionAskedRuntimeTest`.
- **A tag no case has, next to one case without a tag, is no case** (`a925805f`). It selected the case without a tag,
  which refused the object with kotlinx.serialization's error (an unknown key). That case is asked whether it admits
  the object; when it does not, the union says `expected 'type' to be one of [crate]`. An object without the property
  is still the case without a tag, and its errors are its own. Golden `client/union-decision-tagged`, `Cargo`.
