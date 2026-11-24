# An enum default that is not one of the enum values renders a reference to a missing entry

**Status:** fixed: an enum as a parameter and as a property in `a9f9fe6b`, a server variable default in `a774df39`, a list default in `e8e463bf`, a list default of another item type in `63bc0cad` and, for every item type, in `4109a0ec`; a `null` entry of a list default of nullable items is kept since `a72a849a`; `EnumEntryNames.nameOf` no longer invents a name
**Confirmed:** census 2026-11-14 (branch openapi-3.2-streaming)
**Stage:** compile, and one silent wrong value (see "Status on 2026-11-22")
**Impact:** 1 of 1,547 documents (contract-p.fit); no excluded errors
**Source spec valid:** no — `default: "predicted"` with `enum: ["FULL", "SOURCE_FILES"]`. OAS 3.0.3 §4.7.24: the default "MUST conform to the defined type"; JSON Schema Validation (`default` keyword) recommends it validate against the schema. The question is the diagnostic.

## Decided and built on 2026-11-25 (`4109a0ec`): a list default of every other item type, and an object on an array

Decision of the owner: a default that can be read is generated; one that cannot is dropped with a warning, never
without one. An object `default` on an array follows the rule of a scalar on an array (`cf018e02`): readable as a
list of one entry of the item type it is kept with the warning, otherwise it is dropped with a warning.

Before, the default of an array whose items are no string, integer, number, boolean or enum was kept in the typed
layer and left out by the renderer without a word, and an object on an array was a list of one entry (its JSON text)
that the renderer left out the same way.

What was built (`collectionDefault` in `typed/.../transformers/Collection.kt`, `CollectionRenderer.kt`):

- Dates, date-times and UUIDs are read entry by entry, as the other primitives are, and generated as
  `listOf(LocalDate.parse("2020-01-31"))`, `Instant.parse(...)`, `Uuid.parse(...)`. An entry that the type does not
  parse (`2021-02-29`) ignores the default whole: `Default value ["2021-02-29"] at Plan.leap is ignored: its entry
  "2021-02-29" cannot be read as the type of its items, date.` Chosen: these three are generated; the task named
  them among the types that vanish, and their literal is certain.
- A `$ref` to an enum was read already (`listOf(State.Off)`); it is now in the golden.
- Items of any other type (objects, inline or by `$ref`, lists, maps, unions, binary values, values of any type):
  no default is written for them. The empty list is kept (`emptyList()`), any other default is ignored:
  `Default value [{"x":1}] at Plan.points is ignored: no default is generated for a list of objects.` Chosen: a
  default of objects is not generated as constructor calls; it could be, and that is a feature of its own.
- An object on an array is read as one entry of the type of the items. No type whose default is written reads an
  object, so in practice it is always dropped, with one warning that says both: `Default value {"x":1} at
  Plan.single is not an array, which the schema declares, and is ignored: no default is generated for a list of
  objects.` (for items that are strings: `... and is ignored: it cannot be read as one entry of the type of its
  items, string.`; for an enum: `... it is not a member of the enum [...]`). A scalar on a list of such items says
  the same in one warning.

Tests: typed `ListDefaultSpec` (three new tests, all failed before), renderer `ListDefaultSpec` (golden
`client/list-default`, path `/items` and the schema `Plan`) and `ListDefaultRuntimeTest`
(`aDefaultOfDatesDateTimesUuidsAndAReferencedEnumIsSent`: the query and the body that are sent with the defaults).

Integration clients: no generated file changed; OpenAI has one new warning, for the default `"eval"` of
`Eval.testing_criteria`, a list of unions. No other real document was run.

Not changed: the default of a property or parameter that is one date, date-time, UUID or object (not a list) is
still left out without a warning; that is the scalar side of the same rule and was not part of this finding.

## Decided and built on 2026-11-24 (`63bc0cad`): a list default whose items are no enum

Reproduced first (`<scratchpad>/listdefault6.json`, run on 2026-11-24, `diagnostics` without a word about them):
`ids` = `{type: array, default: [1, "x"], items: {type: integer}}` was `ids: List<Long>? = null`, and
`flags` = `[true, "maybe"]` for booleans `flags: List<Boolean>? = null`: the typed layer kept the texts and
`toListLiteral` (`CollectionRenderer.kt`) returned no literal. Seen in the same run and worse: for string items a
`null` entry was the text (`names: List<String>? = listOf("null", "a")`) and an array entry its JSON
(`listOf("[\"a\"]")`).

Decided by the owner: the whole default is dropped with a warning, the same rule as for the enum entry.

Built: `primitiveListDefault` (`typed/.../transformers/Collection.kt`), asked by `collectionDefault` for items that
are a string, an integer, a number or a boolean. Each entry is read as the renderer writes it (`toIntOrNull`, …); an
array, an object or `null` is of no such type. With an entry that cannot be read the default is `null` and the
registry has `Default value [1,"x"] at GET /unreadable.RouteParam(name=ids) is ignored: its entry "x" cannot be read
as the type of its items, integer.` A number or a boolean in a list of strings is still its text (`[1]` is
`listOf("1")`), as a member of a string enum is.

Proof (the typed test failed before the fix):

- Typed: `ListDefaultSpec`, "a list default with an entry that cannot be read as the type of the items is ignored
  whole, with a warning" (integer, number, boolean, an array and a `null` in a list of strings).
- Renderer: `ListDefaultSpec`, golden `client/list-default`, path `/unreadable`, and the warnings.
- Runtime: `ListDefaultRuntimeTest.aDefaultWithAnEntryThatCannotBeReadIsNotSent`: `unreadable.get()` requests
  `?ok=1&ok=2` only.
- No other golden changed; the integration clients are regenerated without a change and without such a warning.

Not done: a list of any other item type (a date, a UUID, a `$ref`, an object, free-form JSON) still has no default
literal in the renderer and no warning; read in `collectionEntryLiteral`, not reproduced. No document of the corpus
was run for this finding; whether one has such a default is not known.

## Decided and built on 2026-11-24 (`a72a849a`): a `null` entry in the list default of nullable items

Decided by the owner: `null` is a valid entry of the default of a list whose items are a nullable enum
(`default: [null, "start"]`, items `{type: string, enum: [start, stop], nullable: true}`, and the 3.1 spelling
`type: [string, "null"]` or an `enum` with the member `null`). The default is `listOf(null, Active.Start)` for a
`List<Active?>`. It was "no member" and the default was ignored with the warning (the last sentence of the second
bullet of the section below is no longer true). For items that are not nullable a `null` entry stays no member.

Built:

- `Model.Collection.default` is a `Default<List<String?>>`: an entry `null` is the entry `null`.
- `enumListDefault` (`typed/.../transformers/Enum.kt`) keeps a `null` entry of an enum that is nullable;
  `primitiveListDefault` (`Collection.kt`) does the same for nullable strings, integers, numbers and booleans, which
  had the text `"null"` before the commit above (`[null, "a"]` is `listOf(null, "a")` for a `List<String?>`).
- `toListLiteral` (`renderer/.../CollectionRenderer.kt`) writes the entry as `null`.

On the wire: a JSON body has the entry (`{"active":[null,"start"]}`). In a query a null item has no serialization and
is left out, by the rule and the warning that exist for every nullable item of a query parameter (`GET /nullable
parameter active: items are nullable, but a null item has no defined serialization in a query; null items are left
out of the request.`): `get()` requests `?active=start`. The default of the argument is what the document says; what
the query cannot say is left out as for a list the caller passes.

Proof (before the fix the typed test did not compile: a list default could not hold `null`; the repro
`<scratchpad>/listdefault6.json` had `active: List<Active?>? = null` and the "not a member" warning):

- Typed: `ListDefaultSpec`, "a null entry of a list default is an entry where the items are nullable" (3.0
  `nullable`, 3.1 `type: [string, 'null']` with and without the member `null`, an untyped enum with `null`, nullable
  strings and integers) and "a null entry of a list default is no member of an enum that is not nullable".
- Renderer: `ListDefaultSpec`, golden `client/list-default`, path `/nullable` (`active: List<Active?>? =
  listOf(null, Active.Start)`, `strict: List<Strict>? = null` with its warning, `labels: List<String?>? =
  listOf(null, "a")`) and the component `Schedule` (`val active: List<Active?> = listOf(null, Active.Start)`); the
  test of the 3.1 spelling asserts the two signatures and no warning about a default.
- Runtime: `ListDefaultRuntimeTest`: `post(Schedule())` sends `{"active":[null,"start"]}`; `nullable.get()` requests
  `?active=start&labels=a`.
- No other golden changed; the integration clients are regenerated without a change. No document of the corpus was
  run: none is known to have such a default.

## Decided and built on 2026-11-24 (`e8e463bf`): a list default

Decided by the owner: a list default with an entry that is no member of the enum of its items is dropped whole, with
a warning (not the entry alone: a default with fewer entries is a value the document does not state).

Built in `e8e463bf`:

- Typed: `collectionDefault(inner)` (`transformers/Collection.kt`) asks `enumListDefault` (`transformers/Enum.kt`) when
  the items are an enum. Each entry is the member of its value (`memberKey`, the same rule as `enumDefault`), and the
  default names the members as they are declared (`[2.0]` next to the member `2` is `["2"]`). With an entry that is
  no member the default is `null` and the registry has the warning
  `Default value ["open","all"] at GET /issues.RouteParam(name=states) is ignored: its entry "all" is not a member of
  the enum ["open", "closed"].`
- An entry that cannot be read as the type of the members (`"x"` in a list of an integer enum) is no member; it does
  not stop the document, unlike a scalar enum default (`issues/default-or-enum-value-not-of-declared-type.md`). An
  entry `null` is no member either, also of a nullable enum: `listOf(null)` was never generated for it (changed in
  `a72a849a`, see the section above: `null` is an entry of the default of a nullable enum).
- `EnumEntryNames.nameOf(wireValue)` fails (`IllegalStateException`, "'no' is no value of the enum ['yes', ' no'] …
  This is a bug in the generator") instead of naming the value alone. Checked by reading every caller in
  `renderer/src/jvmMain`: the declarations and serializers iterate the values of the enum itself; the defaults of
  `ClientRendererOperations.kt` and `ObjectRenderer.kt` come from `Model.Enum.default`, which only `Enum.kt` builds,
  from members; the list literal of `CollectionRenderer.kt` comes from `enumListDefault`; the server variable
  (`FactoryRenderer.kt`) is guarded by `hasUsableDefault` since `a774df39`. An `allOf` of two lists merges only equal
  enums (`AllOf.kt`, anything else is a `TODO`), so its default is one of a checked list. No caller reaches the
  fallback; the 1,499 renderer tests and the three integration clients pass with it failing.

Proof:

- Typed: `EnumJsonTypesSpec`, "a list default with an entry that is no member of the item enum is ignored whole, with
  a warning" and "a list default whose entries are all members of the item enum stays, without a warning". Both
  failed before the fix.
- Renderer: `EnumListDefaultNotInEnumSpec`, golden `client/enum-list-default-no-member` and the test of the two
  warnings (before the fix: `states: List<States>? = listOf(Issues.States.Open, Issues.States.All)`);
  `EnumEntryNamesTest.aValueTheEnumDoesNotHaveHasNoEntry`.
- Runtime: `EnumListDefaultNotInEnumRuntimeTest` (MockEngine): nothing is sent for the ignored default, not `open`
  either; a property keeps a default of members.
- Integration clients: unchanged.

Documents: a scan of the census specs of 2026-11-23 for a `default` next to `items` with an `enum` finds two, both a
scalar with a comma where a list was meant: art19.com [81a0d9abd056f6140cf9] (`GET /people`, `sort`,
`"default": "last_name,first_name"`), which now has the warning and one compile error less (7 left, all
`issues/inline-enum-list-default-qualifier.md`), and [4decc1c4e4621c895cdc] (`components/parameters/access`,
`"default": "playable,preview"`), which stops in typed on a form body before it gets here. The scan follows local
`$ref` items only. No census was run, so that no other document reaches the failing `nameOf` is the reading above, not
a run over the corpus.

Still open from the list of 2026-11-22 below: the wording of the warning for a parameter
(`DELETE /documents.RouteParam(name=how)`), and an enum default that cannot be read as the declared type. A scalar
default on an array is read as a list of one entry, since `cf018e02` with a warning
(`issues/inline-enum-list-default-qualifier.md`, "Second finding"). A list default of another item type with an entry
that is not of that type (`[1, "x"]` for integers) was left out without a warning; reproduced and fixed in `63bc0cad`,
see the section above.

## Fixed on 2026-11-22 (`a9f9fe6b`)

The default of an enum is the member with its value, decided in the typed layer by JSON type and value (`enumDefault`, `typed/.../transformers/Enum.kt`). A default that is no member is ignored with a warning: `Default value "no" at … is not a member of the enum ["yes", " no", " only"] and is ignored.` Proved by `EnumJsonTypesSpec`, `EnumDefaultNotInEnumSpec` (golden `client/enum-default-no-member`) and `EnumDefaultNotInEnumRuntimeTest`: calling without the argument no longer sends `test=%20no`. contract-p.fit, ticketmaster.com:discovery and nexmo.com:reports compile (re-checked with `--filter`).

Left open:

- A list default with an entry that is no member: it is built in `collectionDefault()` (`typed/.../transformers/Collection.kt`) and does not pass through `enumDefault`. Open decision: ignore the whole default, or only the entries that are no member.
- A server variable default (`FactoryRenderer.kt:295`): see `issues/server-variable-enum-names.md`.
- `EnumEntryNames.nameOf` still invents a name for a value that is no member; those two sites depend on it.
- The warning names a parameter as `DELETE /documents.RouteParam(name=how)` (`NamingContext.describe()`), not as the sentence proposed below.
- An enum default that cannot be read as the declared type still stops the document (`issues/default-or-enum-value-not-of-declared-type.md`).

## Status on 2026-11-22

Still reproduces, on the reduced specs and in the census of 2026-11-22 (`exploration/build/census-2026-11-22-exact`, commit `5e51e36d`). No fix was attempted.

Documents that fail on it now: contract-p.fit [80ed0134546eb5e81a98] (its only error), ticketmaster.com:discovery [94c7421cd5897673cca2] (12 errors, all this cause), nexmo.com:reports [08b5ce21c4b3cc70f5f6] (its only error left; `issues/README.md` already names it as stopping here after `7e2f5586`).

**Silent wrong value, compiles.** ticketmaster.com:discovery, parameter `includeTest`: `default: "no"`, `enum: ["yes", " no", " only"]`. `"no"` is not a member; the member is `" no"` with a leading space. The name invented for the default, `No`, happens to be the entry of `" no"`, so the default compiles and the client sends `includeTest=%20no` whenever the caller passes nothing. No diagnostic. Reduced and run, see "Variants" below. This is the reason to fix the cause in typed and not by guarding the literal: a guard that only asks "does the entry exist" keeps this case.

Two more shapes of the cause in ticketmaster.com:discovery: an empty default (`Source.Empty`) and a sentence as default (a back-ticked name with a comma). The line references under "Root cause" are the current ones.

## Symptom

```
Documents.kt:250:58: error: unresolved reference 'Predicted'.
    public suspend operator fun invoke(how: How? = How.Predicted): Response {
```

## Minimal reproducer

`/private/tmp/claude-501/-Users-simonvergauwen-Developer-OpenAPI-kt/a0df68b9-ccc6-4d18-981e-753c6b12368d/scratchpad/repro/enum-default-not-in-enum.json`

```json
{"openapi":"3.0.3","info":{"title":"t","version":"1"},"paths":{"/documents":{"delete":{
  "parameters":[{"in":"query","name":"how","schema":{"type":"string","default":"predicted","enum":["FULL","SOURCE_FILES"]}}],
  "responses":{"204":{"description":"ok"}}}}}}
```

Observed: no diagnostics; `invoke(how: How? = How.Predicted)`; `Documents.kt:19:56: error: unresolved reference 'Predicted'.`

## Variants

Found on 2026-11-22. `<scratchpad>/repro/names-a/enum-default-not-in-enum.json`: the parameter above and three from ticketmaster.com:discovery.

```json
{"openapi":"3.0.3","info":{"title":"t","version":"1"},"paths":{"/documents":{"delete":{"parameters":[
  {"in":"query","name":"how","schema":{"type":"string","default":"predicted","enum":["FULL","SOURCE_FILES"]}},
  {"in":"query","name":"source","schema":{"type":"string","default":"","enum":["a"," b"]}},
  {"in":"query","name":"tba","schema":{"type":"string","default":"no if date parameter sent, yes otherwise","enum":["yes"," no"]}},
  {"in":"query","name":"test","schema":{"type":"string","default":"no","enum":["yes"," no"]}}],
  "responses":{"204":{"description":"ok"}}}}}}
```

Observed (run on 2026-11-22): all phases pass, `diagnostics: []`, `compile exit 1`.

```kotlin
public suspend operator fun invoke(
  how: How? = How.Predicted,
  source: Source? = Source.Empty,
  tba: Tba? = Tba.`NoIfDateParameterSent,YesOtherwise`,
  test: Test? = Test.No,                       // compiles: No is the entry of " no"
)
...
public enum class Test(public val `value`: String) {
  @SerialName("yes") Yes("yes"),
  @SerialName(" no") No(" no"),
}
```

```
api/Documents.kt:20:23: error: unresolved reference 'Predicted'.
api/Documents.kt:21:32: error: unresolved reference 'Empty'.
api/Documents.kt:22:23: error: unresolved reference 'NoIfDateParameterSent,YesOtherwise'.
```

There is no error for `test`. Its value is appended as `test.value.encodeURLParameter()`, so the default request carries `test=%20no`, where the document's default is `no`.

A default that reads as "no filter" (nexmo.com:reports), `<scratchpad>/repro/names-b/enum-default-not-in-enum.json`:

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},
 "paths":{"/records":{"get":{
   "parameters":[{"name":"status","in":"query","schema":{"type":"string","default":"none","enum":["delivered","expired"]}}],
   "responses":{"200":{"description":"ok"}}}}}}
```

Observed (run on 2026-11-22): `diagnostics: []`; `invoke(status: Status? = Status.None)`; `api/Records.kt:19:65: error: unresolved reference 'None'.`

## What the spec says

The default has to be a valid instance of the schema. Here it is a string (type conforms) but not an enum member, so the document is wrong, not the generator's reading of it.

## Root cause

Traced. The default is turned into an entry name without checking membership: `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/ClientRendererOperations.kt:826` (`CodeBlock.of("%T.%L", enumClassName, publicModel.entryNames().nameOf(d.value))`), likewise `ObjectRenderer.kt:668` for properties and `CollectionRenderer.kt:45` for list defaults. The name comes from `EnumEntryNames.kt:18`:

```kotlin
fun nameOf(wireValue: String): String = byWireValue[wireValue] ?: toEnumValueName(wireValue)
```

The fallback invents the name of the value alone (`Predicted`, `Empty`, `None`, a back-ticked name with a comma). When that invented name equals the name of another member (`No` for `"no"` and for `" no"`), the default compiles with the other member's value. (That `ObjectRenderer.kt:668` and `CollectionRenderer.kt:45` fail the same way is inferred from the shared `nameOf`, not run.)

Typed never checks membership for a typed enum: `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/transformers/Enum.kt:198-208` (`enumDefault`), `is JsonPrimitive -> Model.Default.Value(inner.toEnumValue(defaultValue, this))`. The sibling for enums of mixed JSON values does check and warns (`jsonPrimitiveEnum`, `Enum.kt:102-114`, "is not a member of the enum … and is ignored"). `GenerationDiagnostics.kt` does not validate `default` against `values` either.

## Correct final API

```kotlin
public suspend operator fun invoke(how: How? = null): Response
```

with a warning diagnostic: `DELETE /documents/{document_id}: parameter 'how' default "predicted" is not one of its enum values [FULL, SOURCE_FILES]; default ignored`. Not sent when null. No silent drop: the diagnostic names operation, parameter and value.

## Fix slice

- typed (preferred, one place): when building `Model.Enum`, drop a default that is not in `values` and record a diagnostic; or renderer: guard the three literal sites. On 2026-11-22: check membership in `enumDefault` (`Enum.kt:198-208`) the way `jsonPrimitiveEnum` does, and make `nameOf` not invent names for defaults. Membership is by value, not by Kotlin name: for `"no"` against `" no"` the same warning and no default, because matching by name is a guess.
- The typed check does not cover a server variable default outside its enum (`FactoryRenderer.kt:295`, a `Server.Variable`, not a `Model.Enum`), which uses the same `nameOf` fallback: `issues/server-variable-enum-names.md`.
- Decision: warning vs error. Warning fits (the operation is fully usable).

## Proof

- Failing test first: golden case of the reproducer plus a diagnostics assertion; a property twin (`ObjectRenderer`).
- Integration tests: `github.json` has one enum whose default is not among its values (script) and still compiles, so that one is not rendered as a Kotlin default; not a regression guard for this path.

## Affected documents

On 2026-11-14: contract-p.fit [80ed0134546eb5e81a98]. Total 1.

On 2026-11-22, each verified in its generated source and spec:

- contract-p.fit [80ed0134546eb5e81a98]: `DELETE /documents/{document_id}`, `how`: `default: "predicted"`, `enum: ["FULL","SOURCE_FILES"]`. Its only error.
- ticketmaster.com:discovery [94c7421cd5897673cca2], 12 errors, all this cause:
  - `source`: `default: ""`, `enum: ["ticketmaster"," universe"," frontgate"," tmr"]` -> `Source.Empty` (4 operations);
  - `includeTBA` / `includeTBD`: `default: "no if date parameter sent, yes otherwise"`, `enum: ["yes"," no"," only"]` -> ``IncludeTBA.`NoIfDateParameterSent,YesOtherwise` `` (8 errors);
  - `includeTest`: `default: "no"`, `enum: ["yes"," no"," only"]` -> `IncludeTest.No`, no error, sends `%20no` by default.
- nexmo.com:reports [08b5ce21c4b3cc70f5f6]: `GET /v2/reports/records`, query parameter `status` with `"default": "none"` and `enum: [delivered, expired, failed, rejected, accepted, buffered, unknown, deleted]`. `V2.kt:1241` `status: Status? = Status.None`; `enum class Status` (`V2.kt:1361`) has no `None`. Its only error left.

Total 3. Documents that only have the silent shape (a default whose invented name is another member's entry) compile and are not counted; the corpus was not scanned for them.
