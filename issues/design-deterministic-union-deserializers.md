# Design: deterministic union deserializers

**Status:** decided 2026-11-17 (see Decisions). Slice 1 (analysis and warnings, no generated-code change) is in
`58c625a3`, see "Slice 1 results"; slices 2 to 5 are not implemented.
**Scope:** how a generated `oneOf`/`anyOf` serializer picks the case for an incoming JSON value. Not about how `typed`
builds the cases (that is `allof-union-merge-drops-branches-silently.md`, fixed in `cfba4c52`).

## Today

Every union gets a `UnionDispatch` (`typed/.../Model.kt:9`):

- `NativeDiscriminator` / `TaggedCustom`: a declared `discriminator` (or an inferred tag property). Deterministic: the
  tag's value selects the case.
- `Structural`: everything else. The renderer (`UnionRendererSerialization.kt:124-240`) then
  1. dispatches on the JSON kind of the value (`UnionTokenKindDispatch.kt`: string, number, boolean, null, array,
     object), so a case is only tried for the kinds its schema permits;
  2. for an `anyOf` of objects whose cases each have a property no other case has, dispatches on that property
     (`AnyOfUniqueKeyDispatch.kt`, at most one case without such a key);
  3. otherwise calls `json.attemptDeserialize(value, case1, case2, ...)`: decodes the cases in a fixed priority order
     (objects with few properties first, `String` and free-form JSON last, `UnionRendererSerialization.kt:33-53`) and
     returns the first that does not throw `IllegalArgumentException`.

Step 3 is what the maintainer called "guessing". Its problems:

- **It depends on what the decoder happens to reject.** Which case wins depends on `Json` settings
  (`ignoreUnknownKeys`, `isLenient`, `coerceInputValues`), on kotlinx.serialization's checks (an enum rejects an
  unknown value, a `String` accepts any string), and on the priority table, not on the schema. linqr.app's
  `uri: anyOf [Icon, string]` is correct only because the enum case is tried first and throws for other strings.
- **It cannot tell "no case matches" from "this case is malformed".** The error lists every case's exception; a
  value meant for case 2 with one wrong field is reported as matching nothing.
- **`oneOf` is not enforced.** A value that two cases accept silently becomes the first one.
- **Cost and control flow by exception.** Every miss is a decode plus a thrown exception, also on hot response paths.

## Corpus

Static classification of every `oneOf`/`anyOf` with two or more non-null branches in the 1,547 documents
(`$ref`s resolved, `allOf` members merged shallowly; script in the session scratchpad, `scripts/unions.py`). Each
union is put in the cheapest bucket that tells all its cases apart:

| Distinguished by | Unions | Documents | Example |
| --- | ---: | ---: | --- |
| JSON kind alone | 3,424 | 76 | stripe.com (736), microsoft.com:graph |
| A required key only one case has | 3,890 | 67 | microsoft.com:graph (3,208), github.com (47) |
| A property key only one case declares | 256 | 65 | |
| A property with a distinct `const` / single-value `enum` per case (implicit tag) | 178 | 45 | |
| A declared `discriminator` | 103 | 23 | |
| Enum membership (disjoint string/number enums, at most one plain) | 240 | 8 | linqr.app `Icon` vs `string` |
| String format (`date-time` vs `date` vs plain) | 39 | 7 | |
| A branch without type, or itself a union | 171 | 35 | |
| **Ambiguous by these rules** | **375** | **70** | ljaero.com:dflight (24), rebilly.com (17) |

The ambiguous ones, by the JSON kind their cases share: object 217, array 60 (github.com: `oneOf` of two arrays of
different items), array and object 40, number 34 (`integer` vs `number`), string 23, number and string 1.

So about 95% of the unions can be decided by checks on the JSON tree that never decode a case speculatively.

The "ambiguous" bucket above only compares the cases' top-level kinds and keys. Most of it is decided one or two
levels deeper in the same tree, so the analysis must recurse:

| Ambiguous cases share | Unions | What separates them |
| --- | ---: | --- |
| Objects with identical property names | 232 | mostly the kind or item kind of a shared property (github.com's 422 `oneOf [validation-error, validation-error-simple]`: `errors` is an array of objects vs of strings); 17 the enum values of a shared property; 4 have the same shape |
| Arrays with the same item kind | 53 | the items' own properties, recursively |
| Arrays with different item kinds | 45 | the first element's kind |
| `integer` vs `number` | 32 | whether the number is integral |
| One object's properties a subset of another's | 24 | presence of an extra key |
| Strings with nothing to compare | 24 | nothing |

What remains is not a deserializer problem: values the schema admits in both cases (an empty `errors` array, the
number `5` for `integer` vs `number`, `{message}` when one case only adds optional keys, identical shapes). Both
readings are valid per the spec (and such a value violates a `oneOf`), so they need a rule, not more inspection:
open decision 1.

## Proposal

Replace step 3 with a decision tree computed at generation time and emitted as plain code. Decoding then happens
exactly once, with the chosen case's serializer.

1. **Discriminant analysis** (new, in `typed` or the renderer, over `Model.Union.cases`). For each union, find a
   predicate per case on the `JsonElement`, in this order of preference, recursing per JSON kind:
   - JSON kind (as today);
   - declared or implicit tag: a property whose `const`/single `enum` value differs per case;
   - presence of a required key no other case has; then of a declared property no other case has;
   - enum membership for primitives (`value.content in setOf(...)`), with at most one non-enum case as the else;
   - number shape: an integer case vs a number case (`value.longOrNull != null`), only meaningful when the integer
     case is listed first or the number case excludes integers — otherwise ambiguous;
   - string format: `date`, `date-time`, `uuid` parse checks, plain string as the else;
   - array: the JSON kind (and tag, recursively) of the first element; an empty array is the first array case.
   The result is either `Deterministic(tree)` or `Ambiguous(cases, reason)` listing the cases no predicate separates.
2. **Code generation.** The renderer turns the tree into a `when` over the `JsonElement` and calls exactly one case
   serializer. A value that no branch of the tree admits throws `UnionSerializationException` naming the predicate
   that failed ("expected one of the keys [radius, side]"), and a malformed value for the chosen case surfaces that
   case's own error.
3. **Ambiguous unions** need a policy (open decision 1). They are 4% of unions; the analysis reports each one as a
   generation warning naming the overlapping cases, so specs can be fixed upstream.
4. **`attemptDeserialize` stays** only for ambiguous unions (if decision 1 keeps a fallback) and free-form branches.

What this does not change: the encoding side (the case already knows its serializer), the case classes and names, and
the `TaggedCustom`/`NativeDiscriminator` paths.

### Example (linqr.app)

```kotlin
// today
value is JsonPrimitive && value.isString -> json.attemptDeserialize(value,
    CaseIcon::class to { CaseIcon(decodeFromJsonElement(Icon.serializer(), it)) },
    CaseString::class to { CaseString(decodeFromJsonElement(String.serializer(), it)) })

// proposed
value is JsonPrimitive && value.isString -> when (value.content) {
    "icon://appstore", "icon://bitcoin" -> CaseIcon(json.decodeFromJsonElement(Icon.serializer(), value))
    else -> CaseString(value.content)
}
```

### Example (objects told apart by a required key)

```kotlin
value is JsonObject -> when {
    "radius" in value -> RadiusAndColor(json.decodeFromJsonElement(RadiusAndColor.serializer(), value))
    "side" in value -> SideAndColor(json.decodeFromJsonElement(SideAndColor.serializer(), value))
    else -> throw UnionSerializationException(value, "expected one of the keys [radius, side]")
}
```

## Interactions and risks

- **Required-key dispatch trusts the server to send required keys.** A response missing a required key fails today
  too (the case's own decoder rejects it); with dispatch it fails with a clearer message, or picks another case that
  does not require it. That is a behaviour change only for invalid responses.
- **Unknown keys.** Today a case that rejects an unknown key (default `Json`) makes `attemptDeserialize` try the next
  case. With dispatch the chosen case's error is reported. More correct, but a client that relied on the fallback
  would now fail; worth a release note.
- **Nullable and `null` branches** are already a separate JSON kind.
- **Recursive unions** (`A: oneOf [string, array of A]`): the predicates only look one level deep, so no recursion.
- **Regression surface:** the committed github and openai clients change in every structural union (generated code
  only; the cases do not change). The runtime tests per golden are the check.

## Decisions (2026-11-17)

Every union is decided deterministically: one input always selects one case, with no try-and-catch and no
declaration order. Where the choice can be wrong, the generator warns, and every such warning is one diagnostic
category so that the census counts and lists them all.

1. **Values two cases both admit:** the most specific case that admits it. A warning only where the result can be
   inaccurate. An overlap that loses nothing has no warning: an integral number between an integer and a number case,
   or an empty array between two array cases. An overlap that can pick the wrong case has a warning naming the union,
   the cases and the value shape: an object case that is another plus optional properties, or identical shapes under
   different names.
2. **`oneOf` exclusivity:** the same rule. The tree selects one case; a `oneOf` whose branches can admit one value is
   warned about and collected like 1.
3. **Where the analysis lives:** in `typed`, as a field on `Model.Union` next to `dispatch`.
4. **Formats:** a predicate. `string(date-time)` (or `date`, `uuid`) vs `string` is decided by parsing with the same
   parser the case's serializer uses: it parses, so the format case; it fails, so the plain `string` case. A malformed
   value meant for the format case then decodes as the string case. That is accepted, and the union gets a warning.

## Slices

1. Analysis only: compute the tree, report ambiguous unions as warnings, no generated-code change. Corpus run to
   confirm the numbers above against the real models (the static script approximates `allOf` merging).
2. Objects: tag, required key, declared key. Covers most of microsoft.com:graph and github.com.
3. Primitives: enum membership, integer vs number, formats.
4. Arrays by first-element kind.
5. Remove `attemptDeserialize` from every union the tree decides; keep it per decision 1.

Each slice: failing runtime tests first against a golden per predicate (including a malformed value for the chosen
case and a value no case admits), regenerate the integration-tests clients, census.

## Slice 1 results (2026-11-17, `58c625a3`)

`Model.Union.decision` (`typed/.../UnionDecision.kt`) is filled by a pass over the finished tree at the end of
`toApiTree` (`UnionDecisionAnalysis.kt`), so it sees the models the serializers are generated from. The warnings have
the diagnostic category `ambiguous-union`; the census writes `unions.json` per document and counts both in
`summary.json` (`unions`, `diagnostic_categories`).

Readings taken where this document was open or contradicted itself:

- Integer against number is `ByNumberShape` without a warning (decision 1), also when the number case is listed first.
- The analysis recurses through shared properties and array items, three levels deep, and stops at a schema it meets
  again. Stopping at either is ambiguous.
- A free-form case (any JSON value, or any object) is the fallback of the other cases, without a warning. A case that
  is itself a union is decided through its cases. Both are in `UnionDecisionRules`. The first was open until
  2026-11-18, see "The free-form object branch of microsoft.com:graph".
- `null` that several cases admit, an empty array, and an object without the one optional property that tells two
  cases apart select the first such case without a warning: they read the value alike.
- A key that a group of cases all require and no other case declares selects the group, which is decided further.
- A format case next to a plain string is `ByFormat` with a warning (decision 4).

Census without compiling, over the documents whose typed phase passes (1,480 of 1,547): 7,521 unions in 138
documents. This is not comparable one to one with the static table above (8,676), which counts schemas in every
document and before any merging.

| Root of the decision | Unions |
| --- | ---: |
| Fallback (free-form case) | 5,416 |
| ByKind | 1,214 |
| ByKey | 464 |
| ByTag | 165 |
| ByEnum | 77 |
| ByProperty | 50 |
| ByFirstElement | 50 |
| Ambiguous | 42 |
| ByNumberShape | 24 |
| ByFormat | 14 |
| Case | 5 |

- Ambiguous somewhere in the tree: 150 unions in 50 documents (static estimate: 375 in 70). Format against plain
  string: 2 unions. Together 313 warnings in 51 documents: identical shapes 188, no key or property tells them apart
  56, a case that is another plus optional properties 67, format 2.
- 5,424 unions depend on the free-form fallback, 5,291 of them in microsoft.com:graph
  (`anyOf: [{$ref: X}, {type: object, nullable: true}]`). 3 depend on a nested union's cases.
- github.com: 100 unions, 3 ambiguous (`issue-event-for-issue` and `timeline-issue-events`, whose cases differ only
  by the value of a plain-string `event`; `environment.protection_rules`). openai: 264 unions, 1 ambiguous
  (`ModelIdsCompaction`). youtrack: none.

Not seen by the analysis: values that only a description states (GitHub's `event`), string patterns and number
ranges. A discriminated hierarchy as a case counts as one object with the keys of all its subtypes. A nested union's
own discriminator is not used once its cases are flattened.

## The free-form object branch of microsoft.com:graph (decided 2026-11-18)

`anyOf: [{$ref: X}, {type: object, nullable: true}]` stays what the document says: a case for `X`, a case for any
object, and a nullable union (`null` is the union's own, not a case). It is not read as "nullable `X`".

- The shape is in one document of the 2,528 in the snapshot: 3,512 times in microsoft.com:graph, always `anyOf` with
  exactly these two branches, and `{type: object, nullable: true}` appears nowhere else in it. 303 of the `$ref`
  targets are string enums, 2,097 objects, 1,112 `allOf` objects. No other document has a nullable branch that only
  says `type: object`; about 150 not-nullable ones in about 30 documents are real alternatives (github.com
  `oneOf [string, object]`).
- It is how Microsoft's OpenAPI.NET.OData 1.x wrote a nullable type reference
  (`OpenApiEdmTypeSchemaGenerator.cs` on the branch `support/v1`: `AnyOf = [reference, { Type = "object", Nullable =
  true }]` when `typeReference.IsNullable`, for structured, enum and type-definition references). The current `main`
  writes `{ Type = JsonSchemaType.Null }` as the second branch. So the document means `X?`.
- Decided: no special case. Reading one shape of one document against the specification would make
  `{type: object, nullable: true}` and `{type: object}` behave differently. A user who wants `X?` rewrites the
  document; an overlay or a transformer for that does not exist yet and is a feature of its own.

## Before slice 2 (2026-11-18, census at `899894dd`)

`unions.json` also has `shapes`: the unions by `<OneOf|AnyOf>/<dispatch>:<the node kinds of the decision>`. The same
7,521 unions in 138 documents, after `6edef826` and `da0ddef8` (root `Fallback` 4,735, `ByKind` 1,895; 4,743 depend
on the free-form fallback):

| Decision uses | Unions | Documents |
| --- | ---: | ---: |
| `Case`, `ByKind`, `MostSpecific` only (the JSON kind decides) | 1,675 | 66 |
| those and `ByTag`, `ByKey`, `Fallback` (slice 2) | 5,082 | 76 |
| a node of a later slice, or `Ambiguous` | 610 | 71 |
| a declared or inferred discriminator (`NativeDiscriminator`, `TaggedCustom`) | 154 | 34 |

4,701 of the 5,082 are one shape, `ByKey, Case, Fallback`: 4,700 in microsoft.com:graph (`anyOf: [{$ref: X},
{type: object, nullable: true}]`). The 610: `ByEnum` 269, `Ambiguous` 150, `ByFirstElement` 156, `ByProperty` 157,
`ByNumberShape` 36, `ByFormat` 16 (a union counts once per node kind it has).

The committed integration clients today: github.com 84 union serializers with 113 `attemptDeserialize` calls,
openai 147 with 224, youtrack none.
