# Review of `allOf`, `oneOf` and `anyOf` (2026-11-21)

**Status:** review done; every finding but 10 is fixed, see each.
**Branch:** openapi-3.2-streaming, after `d101ae95`.

## Method

119 small documents, one per scenario, each generated and compiled like a corpus document
(`exploration/scenarios/composition.py`, read by the census). Every generated model was read. Each finding was then
counted in the corpus (1,548 documents) by its shape.

| Outcome | Scenarios |
| --- | ---: |
| Generates and compiles | 110 |
| Not generated (an error, or a crash) | 8 |
| Generates, fails to compile | 1 |

"Compiles" was not taken as "correct": the findings below are mostly from scenarios that compile.

## Findings

### Wrong output or a crash

| # | Finding | Corpus | Status |
| --- | --- | --- | --- |
| 1 | A member of an `allOf` that is an `allOf` itself loses what its members require | 835 schemas, 23 documents | fixed in `61503431` |
| 2 | `anyOf` of objects is read as `oneOf` | 311 schemas, about 50 documents | fixed in `a7f18113`: `anyof-of-objects-read-as-oneof.md` |
| 3 | A base with a `oneOf` of children that `allOf` the base overflows the stack | 0 | fixed in `2b959e34` |
| 4 | A union in a multipart body does not compile | not counted | fixed in `58b88b9a` |
| 5 | An optional key is looked at before a required integer or boolean tag | 5 schemas, 2 documents | fixed in `c6ad04f6` |
| 6 | A union of subtypes of one discriminated base ignores their tag | 0 | fixed in `ad94e65e` |
| 7 | An `anyOf` / `oneOf` of `required` only, as a member of an `allOf`, is a union | 4 schemas, 1 document | fixed in `cb517889` |
| 8 | `allOf: []` crashes | 0 | fixed in `f2d4b383` |
| 9 | `type` next to a union is not applied to a branch without one | 1 schema | fixed in `22065695` |
| 10 | `type: object` next to a `oneOf` of `required` only, without `properties`, is any JSON | 0 seen | open |

**1. Nested `allOf` loses `required`.** `C: {allOf: [{$ref: AB}, {...}]}` with `AB: {allOf: [{$ref: A}, {$ref: B}]}`:
the properties `A` and `B` require were optional in `C`. `Schema.merge` set the merged `required` to that of the two
schemas it was given, over what the merge of a nested `allOf` had computed. The client compiles; the types are weaker
than the document. Fixed in `61503431`: the generated sources of 10 documents change (50 files), no outcome
changes. By shape: 746 `allOf` members that are a `$ref` to an `allOf` with a `required` (19 documents: beezup.com,
...) and 89 inline ones (4 documents: zoom.us, ...).

**2. `anyOf` of objects is read as `oneOf`.** A value may satisfy several branches of an `anyOf`:
`anyOf: [{properties: {a}}, {properties: {b}}]` admits `{"a": "x", "b": 1}`. The generated union selects one case by
the first key it finds, and that case does not know the properties of the other: with the default `Json` the value
fails as an unknown key, and with `ignoreUnknownKeys` the property is dropped. No warning.

Counted: 311 `anyOf` without a discriminator have object branches that can both hold (stripe.com 76, telegram.org
34, adyen.com 23, ...); in 66 the branches exclude each other (a tag, a property of another type, a closed object);
3,230 are an object next to an object without properties (microsoft.com:graph), which is another case.

Decided (2026-11-21): object branches that can both hold are one type with the properties of each, a property
required when every one of them requires it. Staying with what the specification says comes first; a document that
writes `anyOf` where it means `oneOf` is for a setting or an overlay later.

**3. Cyclic inheritance.** `Pet: {properties, discriminator, oneOf: [Cat, Dog]}` with `Cat: {allOf: [Pet, ...]}`:
`StackOverflowError` with an empty message, in `Schema.merge` (`mergeCompositeUnion` merges the branch `Cat`, whose
`allOf` expands `Pet`, whose `oneOf` is merged again). It is what `recursive-allof-ref-stack-overflow.md` left open
("cyclic `allOf` inheritance still overflows"). The corpus has none, but tools that write both directions of an
inheritance produce it. The same documents without the `oneOf` in the base, or with the `oneOf` in a schema of its
own, generate well.

**4. A union in a multipart body.** A multipart body that is a `$ref` to an object with a union property declares the
union twice (`Root.F` in the model package, `Thing.Post.Body.F` in the client package), and the client package has no
`UnionSerializationException`: unresolved reference. The part is also sent as JSON text (`"x"` for a string).

**5. An optional key before a non-string tag.** `oneOf: [Ok, Err]` with `success: {enum: [true]}` and
`success: {enum: [false]}` required, and optional `data` and `error`: the decision looks at the optional keys first,
so `{"success": false, "data": null, "error": "x"}` is read as `Ok`, which fails on `success`. A string tag is
looked at first (`ByTag`); an integer or boolean one only after the keys (`ByProperty`). ideal-postcodes.co.uk and one
more document.

**6. Subtypes of a discriminated base in a union.** `oneOf: [Cat, Dog]`, no discriminator on the union, where both
are `allOf` children of `Pet` with a discriminator: decided by their optional keys, and an object with neither is the
first case. The tag of the base tells them apart exactly.

**7. A constraint as a member of `allOf`.** `allOf: [{$ref: Opt}, {anyOf: [{required: [a]}, {required: [b]}]}]` is a
union of two cases with the same properties, with two warnings. Next to `properties` the same `anyOf` is recognised
as a constraint and the object is generated (`hasOnlyConstraintBranches`). digitalocean.com, which is not generated
for another reason.

**8. `allOf: []`.** `UnsupportedOperationException: Empty collection can't be reduced.` It should be the schema
without the keyword.

**9. `type` next to a union.** `type: string, oneOf: [{enum: [a, b]}, {format: uuid}]`: the branch without a `type`
is any JSON value (`CaseJsonElement`), and the cases are named `One` and `Two`. The keywords next to a union apply to
each branch: `properties` and `required` do since `76d31040`, `type` does not. wealthreader.com.

**10. `type: object` next to constraint branches only.** `type: object, oneOf: [{required: [a]}, {required: [b]}]`
without `properties` is `JsonElement`, not a JSON object.

### Left out without a warning

| # | Finding | Corpus | Status |
| --- | --- | --- | --- |
| 11 | `not` is ignored (`{not: {type: string}}` is any JSON; as a member of `allOf` it is dropped) | 2 schemas, 1 document | a warning since `96304cf6` |
| 12 | `if` / `then` / `else` are ignored | 0 | read by the parser, a warning since `c5e57e98` |
| 13 | A discriminator `mapping` entry for a schema that is not a branch of the `oneOf` is dropped | not counted | a warning since `96304cf6` |
| 14 | `oneOf: []` is any JSON value | 0 seen | a warning since `c5e57e98` (it admits no value; still read as any JSON) |
| 15 | "Cat, Dog are not referenced and are not generated" is reported for subtypes that are generated, as `Pet.Cat` and `Pet.Dog`, when only their base is referenced | not counted | fixed in `b270774e` |

### Names

| # | Finding | Status |
| --- | --- | --- |
| 16 | A case that is an inline `allOf` is named `AOrX`; `oneOf` of `const` values is three enums of one member, `One`, `Two`, `Three` | `AAndX` since `c5e57e98`; a union of single values is the enum of them since `945f2add` (decided 2026-11-21: the type `enum: [...]` gives) |
| 17 | A component that is only a `$ref` to a discriminated subtype (`Alias: {$ref: Cat}`) becomes one more subtype, with the tag `Alias` | fixed in `c5e57e98`: it is that subtype |
| 18 | `type: [object, array]` with `items` is an array of any JSON value: the `items` are not read | fixed in `c5e57e98` |
| 19 | An enum of integers as a case is `CaseLong` (`CaseLong2` next to an integer) | `Value99`, `Value300Or600` since `945f2add` |

## After the fixes (2026-11-21)

The 119 scenarios again: 112 generate and compile; the 7 others are the two contradictions and the five refusals
listed below. One more finding came from this run, fixed in `30adcb51`: an inline enum case with the name of another
case (`type: integer, oneOf: [{minimum: 0}, {enum: [99]}]`, an integer next to an enum of integers) was declared
under its own name while the union referred to its numbered one, which did not compile.

Census for findings 3 to 9, 11 and 13 together (full run, against the run of `a7f18113`): no document changes
outcome, 1,378 compile; two warnings more, both for `not` (here.com:positioning). The integration clients change in
the OpenAI client only: three files lose the second declarations of finding 4 (`25d43982`).

The rest (12, 14, 16 to 19) was fixed on 2026-11-21 too, see each; the census for them together shows no change in
outcome or in the warnings but their wording.

Open: 10 (`type: object` next to branches of `required` only, without `properties`, is any JSON value).

## Checked and right

- `allOf`: two `$ref`s, a `$ref` and inline properties, keywords next to it, an alias of one `$ref`, refining a
  property (an `enum`, a bound), a closed member (with its warning), a union as a member (each branch gets the other
  members; two unions give every combination), primitives, the intersection of two enums, arrays, `null` members,
  recursion, a `required`-only member, an `allOf` of a property, of items, a map and properties, one property declared
  as two `$ref`s (with its warning).
- Contradictions are an error that names the schema: a property that is a string and an integer, a string and an
  object.
- `oneOf` / `anyOf`: primitives, a string next to an enum (an open enum), objects by a required key, by an optional
  key, by a tag with and without `mapping`, a tag inferred from an `enum` or `const`, inline cases, nested unions with
  and without discriminators, `null` branches and `nullable`, one branch, the same branch twice, one or many, an
  object next to a map, free-form branches, `true` as a branch, `type` arrays, recursion, enums that share a value
  (with its warning), string formats, integer and number, a case that extends another, cases whose property differs
  in type, read-only and write-only properties, unions as items, map values and properties.

## Refused, already recorded

- A query parameter that is a string or an enum, or an object or a string: `parameter-union-with-enum-case-refused.md`.
- A form field that is a union of scalars: `form-field-union-of-scalars-refused.md`.
- A form body that is a union: "Form URL encoded body must be an object" (10 documents).
