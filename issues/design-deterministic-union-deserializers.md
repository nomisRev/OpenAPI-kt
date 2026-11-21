# Design: deterministic union deserializers

**Status:** decided 2026-11-17 (see Decisions). Slice 1 (analysis and warnings, no generated-code change) is in
`58c625a3`, see "Slice 1 results". Slice 2 (kind, tag and key decide in the generated `deserialize`) is in `6a2143e6`,
see "Slice 2 results". Slice 3 (enum membership, integer or number, string formats) is in `4b5e71e8`, see "Slice 3
results". Slice 4 (arrays, by their elements) is in `441809ad`, see "Slice 4 results". Slice 5 (every union is read from its decision; the old deserializers are removed) is in `e40279ac`, see
"Slice 5 results". The decisions it left open are in "After slice 5".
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

## Slice 2 results (2026-11-18, `6a2143e6`)

For a union without a discriminator (`UnionDispatch.Structural`) that has a decision, `deserialize` is generated from
the tree (`renderer/.../UnionDecisionRenderer.kt`). Rendered: `ByKind`, `Case`, `ByTag`, `ByKey`, `Fallback`,
`MostSpecific`. A subtree of a later slice (`ByEnum`, `ByNumberShape`, `ByFormat`, `ByFirstElement`, `ByProperty`) or
an `Ambiguous` one is still `json.attemptDeserialize`, over the cases of that subtree only, followed by the cases of
an enclosing `Fallback`. `NativeDiscriminator` and `TaggedCustom` unions are not changed.

```kotlin
// oneOf [Circle (requires radius), Square (requires side)], before
return json.attemptDeserialize(value, Pair(CaseCircle::class) { ... }, Pair(CaseSquare::class) { ... })

// after
return when {
  value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
  "radius" in value -> CaseCircle(json.decodeFromJsonElement(Circle.serializer(), value))
  "side" in value -> CaseSquare(json.decodeFromJsonElement(Square.serializer(), value))
  else -> throw UnionSerializationException(value, "expected one of the keys [radius, side]")
}
```

Behaviour that changed, as decided:

- A typed object next to an any-object or any-JSON case is that typed case when the object has its first required
  key (any declared key when it requires none); otherwise the free-form case. `{}` is the free-form case; a wrong
  field type is the typed case's own error and no longer falls to the free-form case.
- An unknown key under a strict `Json`, or a wrong field type, is the error of the selected case. It no longer
  selects another case.
- A value no case admits says what was expected (`expected an object`, `expected a string or an object`,
  `expected one of the keys [radius, side]`, `expected 'type' to be one of [card, bank]`), through a new
  `UnionSerializationException(payload, expected)` constructor.

Two analysis gaps showed while rendering the tree, each fixed in its own commit: `d53bb877` (object cases that all
declare a key and only some require it had no decision) and `0dde2cd4` (a typed object next to an any-JSON case,
`oneOf [{}, Cat]`, took every object).

Goldens: 60 union serializers changed. 40 are decided by the JSON kind alone, 9 by a key or a tag, 8 keep
`attemptDeserialize` in a deferred subtree, 3 are the free-form cases above (`freeformobject-union-branch/Anything`,
`union-token-kind-dispatch/MapOrList` and `FreeFormOrCat`). New goldens `client/union-decision` and
`client/union-decision-write-only`, with runtime tests under the default `Json`.

Integration clients: `attemptDeserialize` calls 113 to 20 in github.com, 224 to 35 in openai; youtrack changes in the
exception helper only. Three findings of the github example round-trip baseline changed their reason, for examples
that failed before and still fail: `decode-failed UnionSerializationException` is now `example lacks required key(s)
'type'` at `$.assigning_team`, `$.protection_rules[1]` and `$[0].reviewers[1].reviewer`.

Census with compilation (1,432 documents emitted: 1,371 compile, 48 fail, 8 time out, 5 not run): no compile error
is in the generated code of a union decision. The errors inside a `deserialize` are in an additional-properties
object (appcenter.ms) and an enum serializer (amazonaws.com:s3). There is no compile census of the commit before to
compare document by document. The analysis numbers are those of "Before slice 2", except `ByKey` roots 464 to 465 and
`Ambiguous` roots 42 to 41 (`d53bb877`); unions with an `Ambiguous` node stay 150, and their warnings go from 313 to
319. In the generated sources (microsoft.com:graph is not rendered), counted by text: about 1,312 structural union
deserializers in 104 documents, 434 of them still with an `attemptDeserialize` call (1,088 calls, 62 documents).

Open:

- Not covered by a test: a `Null` branch below `ByKind`; the guard that keeps the old code when the tree would not
  route a JSON kind a case's serializer reads (Enum cases, a `$ref` to a nullable target; no union in the goldens or
  in five checked documents hits it); an `anyOf` object with the unique keys of two cases, which is now the case of
  the first key in tree order.
- `Case.nested` is not used: a case that is a union decodes through its own serializer.
- `TaggedCustom` trees are approximate (`taggedByDispatch` keeps the first case per tag and leaves untagged cases
  out). They must be exact before slice 5 renders them.
- The golden `union/protection-rules/ProtectionRules.kt` imports `jsonObject` without using it.

## Slice 3 results (2026-11-18, `4b5e71e8`)

`ByEnum`, `ByNumberShape` and `ByFormat` are rendered. `ByFirstElement`, `ByProperty` and `Ambiguous` subtrees are
still `json.attemptDeserialize`.

```kotlin
// anyOf [string, AssistantSupportedModels (string enum)] (openai), before
if (!(value is JsonPrimitive && value.isString)) throw UnionSerializationException(value, "expected a string")
return json.attemptDeserialize(value, Pair(CaseAssistantSupportedModels::class) { ... }, Pair(CaseString::class) { ... })

// after
if (!(value is JsonPrimitive && value.isString)) throw UnionSerializationException(value, "expected a string")
return when (value.content) {
  "gpt-5", "gpt-5-mini", ... -> CaseAssistantSupportedModels(json.decodeFromJsonElement(AssistantSupportedModels.serializer(), value))
  else -> CaseString(json.decodeFromJsonElement(String.serializer(), value))
}

// oneOf [integer (int64), number], after the number check
return when {
  value.longOrNull != null -> CaseLong(json.decodeFromJsonElement(Long.serializer(), value))
  else -> CaseDouble(json.decodeFromJsonElement(Double.serializer(), value))
}

// oneOf [date-time, uuid], after the string check
return try {
  CaseDateTime(json.decodeFromJsonElement(Instant.serializer(), value))
} catch (e: IllegalArgumentException) {
  try {
    CaseUuid(json.decodeFromJsonElement(Uuid.serializer(), value))
  } catch (e: IllegalArgumentException) {
    throw UnionSerializationException(value, "expected a string of format date-time or uuid")
  }
}
```

- **Enum.** A `when` on `value.content` for a string enum; on `value.longOrNull`, `doubleOrNull`, `floatOrNull` or
  `booleanOrNull` for an enum whose serializer reads that kind. Values that select the same case share a branch, and
  a branch equal to the `else` is left out. No match and no other case: `expected one of [a, b]`.
- **Exactness rule.** The check is rendered only when every enum the values select is a `Model.Enum` whose Kotlin
  serializer reads exactly that kind and those values. An untyped or mixed enum is a string enum in Kotlin (see
  `enum-and-default-values-stored-as-strings.md`); a check on the number would select a case that cannot read it,
  so those keep `attemptDeserialize`. An enum with a `null` member is the enum of its other members and nullable,
  so it gets the check, and the JSON `null` is the `null` of the nullable union. Two spellings of one
  number (`1`, `1.0`) with different decisions also keep it.
- **Integer or number.** `value.intOrNull != null`, `value.longOrNull != null`, else the number case. Without a
  number case: `expected an integer`.
- **Format.** The formats are tried in the order date-time, date, uuid, then the plain string case. The parse of
  the format's own serializer is the check, so there is no second parser to keep in step. Rendered only when every
  format decides a single case.

Behaviour that changed:

- A value no case admits has a short message (`expected one of [red, green]`, `expected an integer`, `expected a
  string of format date-time or uuid`) and empty `errors`.
- With `decodeEnumsCaseInsensitive = true`, `"RED"` no longer selects an enum case with the value `red`: it is the
  string case when there is one, otherwise the error above. Before, the enum's serializer was tried and accepted
  it.
- The order of the formats is fixed; it was the priority order of the cases. No string is both a date-time, a date
  and a uuid, so the selected case is the same.

Two gaps showed while rendering, each fixed in its own commit: `cdc837a8` (since slice 2, a single enum, format or
integer case next to an any-JSON case took every value of its kind: `anyOf [Color, {}]` failed on `"blue"`) and
`95613ec7` (a union of only a date-time and a uuid did not compile, the `serializer` import was missing). One new
report, not fixed: `untyped-mixed-enum-component-not-declared.md`.

Goldens: 7 existing union serializers changed (3 enum, 1 integer or number, 3 format; `union/all-primitives` counts
for a format, its `Float` next to `Double` is `Ambiguous` and keeps `attemptDeserialize`). New golden
`client/union-decision-primitives` (21 unions) with 19 runtime tests under the default `Json`.

Integration clients: 4 files in github.com and 7 in openai change; `attemptDeserialize` calls 20 to 17 and 35 to 31.
The round-trip baselines do not change. openai `ModelIdsResponses | string`-style unions with two plain string
cases keep `attemptDeserialize` in the `else`: they are ambiguous.

Census with compilation (1,432 documents emitted: 1,377 compile, 48 fail, 2 time out, 5 not run): the failure groups
are those of slice 2, and no compile error is in the generated code of a union decision. The 6 more that compile
timed out before. The analysis summary does not change. In the generated sources, counted by text: 1,348 structural
union deserializers in 105 documents, 396 of them still with an `attemptDeserialize` call (1,050 calls, 59
documents); the slice 2 figures were 434, 1,088 and 62 (its totals of 1,312 and 104 came from a slightly different
text count). A number check is in 35 deserializers, an enum check in 3, a format check in 1: in the corpus most of
what is left is `Ambiguous` or waits for slices 4 and 5.

Open:

- Verified under the default `Json` only. `allowSpecialFloatingPointValues` with a float enum check and `isLenient`
  are not tested.
- For slice 4: a single array case next to an any-JSON case with a wrong element is the array case's own error
  since slice 2; before, it fell to the free-form case.
- The open items of slice 2 still stand.

## Slice 4 results (2026-11-19, `441809ad`)

`ByFirstElement` is rendered. The rule is wider than "the first element": an array case is selected when it admits
every element, the most specific of those that do (decision 1). The first element alone is the shortcut that is
exact when the item types exclude each other. Every leaf decodes the whole array once, and every error carries it.

```kotlin
// oneOf [Cat[], Dog[]]: item types that exclude each other, the first element decides
return when (val first = value.firstOrNull()) {
  null -> CaseCatList(json.decodeFromJsonElement(ListSerializer(Cat.serializer()), value))
  else -> when {
    first !is JsonObject -> throw UnionSerializationException(value, "expected the first element to be an object")
    "meow" in first -> CaseCatList(json.decodeFromJsonElement(ListSerializer(Cat.serializer()), value))
    "bark" in first -> CaseDogList(json.decodeFromJsonElement(ListSerializer(Dog.serializer()), value))
    else -> throw UnionSerializationException(value, "expected the first element to have one of the keys [meow, bark]")
  }
}

// oneOf [string[][], integer[][]]: an element every case reads alike is skipped
return when (val first = value.firstOrNull { !(it is JsonArray && it.isEmpty()) }) { ... }

// oneOf [Color[], Size[], string[]]: item types that overlap, every element is checked
value.all { it is JsonPrimitive && it.isString && it.content in setOf("red", "green") } -> CaseColorList(...)
value.all { it is JsonPrimitive && it.isString && it.content in setOf("small", "large") } -> CaseSizeList(...)
else -> CaseStrings(...)

// oneOf [integer(int32)[], integer(int64)[], number[]]
value.all { it is JsonPrimitive && !it.isString && it.intOrNull != null } -> CaseInts(...)
value.all { it is JsonPrimitive && !it.isString && it.longOrNull != null } -> CaseLongs(...)
else -> CaseDoubles(...)

// anyOf [Pet[], Puppy[]] (Puppy is Pet plus an optional `tricks`)
value.any { it is JsonObject && "tricks" in it } -> CasePuppyList(...)
else -> json.attemptDeserialize(value, ...)   // a single object without `tricks` is Ambiguous too
```

- **First element:** `ByKind`, `ByTag`, a `ByKey` whose branches share no case, a `ByEnum` without `otherwise`, and
  a nested `ByFirstElement` (`firstOfFirst`). The messages name the element: `expected the first element to be a
  string or an object`, `expected 'type' of the first element to be one of [card, bank]`.
- **Skipped elements:** a `null` where several item types are nullable, an empty inner array, an inner array of
  only such elements. The first element that is not one decides; an array of only such elements is the case of the
  empty array (or, where the two differ, `value.isEmpty()` tells them apart). `[[], [1]]` is the integer rows,
  `[null, 5]` the integers.
- **Every element:** a `ByEnum` or `ByNumberShape` with an `otherwise` (`all`), a `ByKey` whose branches share a
  case through an optional key (`any`), and item types of any JSON value next to primitive items. The enum
  exactness rule of slice 3 applies to the item model.
- **An empty array** is the first array case in declaration order.
- **Still tried:** `ByFormat` under an element (trying the format case first is already "every element parses");
  every-element checks below the first level of elements (`Color[][]` next to `string[][]`); `ByProperty`,
  `Ambiguous` and the `MostSpecific` of objects; free-form items next to array, object, enum or integer items.

Behaviour that changed:

- With a lenient `Json` (Ktor's `json()`), `[1, 2]` for `string[] | integer[]` was read as strings, because a lenient
  string reads a number. It is the integers now (openai `prompt` and `input`).
- A malformed later element is the selected case's own error (`["a", 1]`), also next to a free-form case, as for
  objects since slice 2. An array whose first element no array case admits is the free-form case when there is one,
  otherwise `expected the first element to be ...` with empty `errors`.
- A quoted later element (`[true, "true"]` for `Flag[] | boolean[]`) is not a member, so the plain array is
  selected, and kotlinx reads the quoted value as it does for a `List<Boolean>` property. Before, the enum array
  read it. Neither is valid by the schema; a test pins it.

Found while rendering, fixed in its own commit `998f06b5`: a union that contains an array of itself (`Tree: oneOf
[string, array of Tree]`) threw `ExceptionInInitializerError` on the first use of its serializer
(`recursive-union-descriptor-crash.md`). Not caused by this slice.

Goldens: 1 existing union serializer changed (`union/collection-item-union/CreateModerationRequest`). New golden
`client/union-decision-arrays` (29 unions) with 30 runtime tests under the default `Json` and Ktor's `json()`.

Integration clients: 2 files in github.com (`SimpleUser[] | Stargazer[]`, `StarredRepository[] | Repository[]`, by
a key) and 3 in openai (`string | string[] | integer[] | integer[][]`, by the kind of the first element) change;
`attemptDeserialize` calls 17 to 15 and 31 to 28. The round-trip baselines do not change.

Census with compilation (1,432 documents emitted: 1,376 compile, 48 fail, 3 time out, 5 not run): the failure groups
are those of slice 3, and no compile error is in the generated code of a union decision. The analysis summary does
not change. In the generated sources, counted as for slice 3: 1,348 structural union deserializers in 105 documents,
355 of them still with an `attemptDeserialize` call (1,009 calls, 59 documents), from 396 and 1,050. 41
deserializers look at a first element; none in the corpus needs the skip or the every-element checks.

Open:

- Verified under the default `Json` and Ktor's `json()` only; `ignoreUnknownKeys` and `coerceInputValues` are not
  tested.
- The check of a number enum repeats the kind condition (`it.doubleOrNull != null && it.doubleOrNull in ...`).
- The open items of slices 2 and 3 still stand.

## Slice 5 results (2026-11-20, `e40279ac`)

Every union is deserialized from its decision. The token-kind dispatch, the unique-key dispatch of an `anyOf` and the
tag dispatch that tried the cases of a shared tag are removed (`ad8b868d`), with the guard that fell back to them. A
union that reaches the renderer without a decision is an error; `toApiTree` gives every union one.

Step 1 of the plan, counting the remaining tries by cause in code, was not built: the warning texts and a count of
`attemptDeserialize` calls in the generated sources of each census gave the same answer.

What was added, each with a golden and runtime tests under the default `Json` and Ktor's `json()`:

| Commit | Rule | Calls that try each case (corpus) |
| --- | --- | ---: |
| slice 4 | | 1,009 |
| `f11868a9` | `ByProperty`: objects with the same keys, by the value of a property they declare differently | 850 |
| `edb15d64`, `c7e243bb` | tagged unions through the decision: a tag two cases share, or that a case does not have | 447 |
| `257592a5` | `ByNullProperty`: a property only some cases admit `null` for | 487 |
| `51220d47` | `Ambiguous` reads one fixed case | 15 |
| `0fb01ea6` | `binary` next to `binary[]`, by the first element | 15 |
| `e40279ac` | the property that tells every object apart is preferred to an earlier one that does not | 14 |

(`257592a5` rendered 40 more calls because it split some decisions that were one call before; `51220d47` removed
them.)

```kotlin
// Assigned | Unassigned (golden `client/union-decision-properties`, after github.com's `assigned-issue-event` and
// `unassigned-issue-event` in the corpus): only `Unassigned` admits null for `app`
when {
  value["app"] is JsonNull -> CaseUnassigned(...)
  else -> CaseAssigned(...)
}

// PhoneNumber | InvalidPhoneNumber (ideal-postcodes.co.uk): `valid` is `enum [true]` or `enum [false]`
when (valid.booleanOrNull) { true -> CasePhoneNumber(...); false -> CaseInvalidPhoneNumber(...); else -> throw ... }
```

**Cases that admit the same values.** The decision names the case such a value is read as
(`Ambiguous.selected`), the generated code decodes that case only, and the warning says which:

- identical shapes: the first declared case;
- a case that is another plus optional properties: an object with one of those properties is the case that
  declares it, an object without them the base case, wherever it is declared (dracoon:
  `PasswordPolicyViolationResponse` with the extra key, otherwise `ErrorResponse`);
- a property only some cases admit `null` for: `null` is one of those, any other value a case that does not admit
  it (never drops a case class);
- objects no key or property tells apart: the first declared case.

No tag is inferred from schema names (decided 2026-11-20). The warning for objects ends with what to change in the
document: `To tell them apart, give each case a required property with its own `enum` or `const` value, or declare a
`discriminator`.` A reference to the overlay system goes there once it exists.

Warnings in the corpus (397 in 60 documents): identical shapes 214 (34 documents), a case that is another plus
optional properties 113 (31), no key or property tells them apart 56 (27), only the values of a map differ 12 (3).

**Still tried in turn** (`attemptDeserialize`, 14 calls in 3 documents, none in the integration clients):

- maps whose values differ (`additionalProperties` of string next to number): 7 calls, mist.com and influxdata.com.
  The analysis does not look at the values of a map (`Limit.Values`), and warns. The depth and cycle limits render
  the same way; the corpus has neither.
- an array of a named object next to an array of any JSON value: 7 calls, optimade.local. The typed array is tried,
  and the free-form array reads what it does not. Not warned: the order is fixed and nothing is lost.
- not in the corpus, but still rendered so (slice 4): `ByFormat` under an element, every-element checks below the
  first level of elements, and items of the same shape under different names (`Pet[] | Animal[]`).

So the helper and the priority order it tries cases in (`deserializationPriority`) stay, for these.

Behaviour that changed:

- A value that several cases admit used to be the first case that decoded it, in the order of the priority table.
  It is the selected case now, and a value that is malformed for it is that case's own error, not a union error
  that lists every attempt.
- `[]` for `binary | binary[]` is the first declared case; it was the array of binaries.

Found on the way, each in its own commit: the discriminator property of a nested union's cases (`edb15d64`), and
five generated files in the integration clients that the generator no longer writes (`4cc5259f`,
`gradle-task-keeps-files-it-no-longer-generates.md`, open: the Gradle task removes nothing, and the build cache
restores what is deleted by hand).

Census at `e40279ac` (1,548 documents; 1,378 compile, 48 fail, 2 time out, 119 not run): the failure groups are those
of slice 4, and each step was compared with the one before it: no document changed its outcome. 1,347 structural
union deserializers in the generated sources.

Integration clients: no `attemptDeserialize` call is left in github.com, openai or youtrack. The round-trip baselines
do not change.

## After slice 5: decided 2026-11-21

**Maps are told apart by their first value** (`fa8c0bf0`). A union of maps whose values differ is decided as a union
of arrays is, by the first value of the object (`ByFirstElement.ofMap`): its kind, a key or a tag of it, an enum that
every value is a member of; `null` values are skipped. An empty object is the first declared case. An object whose
properties are all optional next to a map is the map when it has a value that is no property of it (influxdata.com:
`values` is an object in one case, an array in another and a map in a third).

```kotlin
return when (val first = value.values.firstOrNull()) {
  null -> CaseStringsMap(...)
  else -> when {
    first is JsonPrimitive && first.isString -> CaseStringsMap(...)
    first is JsonPrimitive && !first.isString && first.doubleOrNull != null -> CaseLongsMap(...)
    else -> throw UnionSerializationException(value, "expected the first value to be a string or a number")
  }
}
```

Proof: three typed tests, the golden `client/union-decision-maps` with `UnionDecisionMapsRuntimeTest`, and
`TextsOrNumbers` of `client/union-decision-ambiguous`. Census 2026-11-21 (full run): no document changes outcome; 12
warnings less (mist.com 10, influxdata.com 1, box.com 1), none added, and no "tried in turn" warning is left in the
corpus. The integration clients do not change.

Still tried in turn (`attemptDeserialize`, 12 calls in 2 documents, none warned, none in the integration clients):

- optimade.local, 8: an array of a named object next to an array of any JSON value, as before.
- mist.com, 3: maps of objects where no value has a key that tells two cases apart; those cases read such values
  alike, as arrays of such items do (`PetsOrPuppies`).
- mist.com, 1: two objects that are told apart by keys, for an object with none of them; as before.
- Not in the corpus: a map that also declares properties (`Limit.Values` stays for it), and what slice 4 lists.

**`UnionSerializationException.errors`**: the property stays while those calls fill it, and is dropped with the
helper once nothing does.

**A union without a decision is decided by the renderer** (`5c7f31e0`). A tree that `toApiTree` did not build is
decided with the same analysis, from the models of the tree, when it is rendered. Cases that admit the same values
are reported as for a document. A case that refers to a model that is not in the tree is reported too: nothing is
known about the values it admits, so it is read as a case that admits any value. A union rendered on its own
(`Model.Union.toFileSpec`) is decided from the models of the config, without a report. Proof:
`UnionDecisionComputedSpec`.

**Collections whose elements the cases read alike** (`14fa14e5`, corrected by `0834f6da`). Items of a declared
object next to items of any object are the declared ones when every element has their key (optimade.local); items
that only optional keys tell apart, or of one shape under two names, are the selected case when no element has such
a key. Not where an item type is a union. Census: no outcome or warning changes; 5 calls in mist.com still try cases
(objects in a map that no key or property tells apart), optimade.local's 8 do not.

Open:

- What is left, and how to remove trying altogether: `design-union-admits-predicates.md`.
- The open items of slices 2 to 4 still stand.
