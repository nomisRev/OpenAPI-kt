# An enum default that is not one of the enum values renders a reference to a missing entry

**Status:** fixed in `a9f9fe6b` for an enum as a parameter and as a property; a list default and a server variable default are open
**Confirmed:** census 2026-11-14 (branch openapi-3.2-streaming)
**Stage:** compile, and one silent wrong value (see "Status on 2026-11-22")
**Impact:** 1 of 1,547 documents (contract-p.fit); no excluded errors
**Source spec valid:** no — `default: "predicted"` with `enum: ["FULL", "SOURCE_FILES"]`. OAS 3.0.3 §4.7.24: the default "MUST conform to the defined type"; JSON Schema Validation (`default` keyword) recommends it validate against the schema. The question is the diagnostic.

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
