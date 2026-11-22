# Two properties of one schema get the same Kotlin name (`caller-name` / `caller_name`)

**Status:** open
**Confirmed:** census 2026-11-14 (branch openapi-3.2-streaming)
**Stage:** compile
**Impact:** 3 of 1,547 documents fail to compile (trello.com, nexmo.com:number-insight, alertersystem.com). 6 documents have the construct: meshery.local and mist.com fail before compilation, and zeit.co has it in a schema but shows no such error (not investigated).
**Source spec valid:** yes — property names are arbitrary, case-sensitive JSON object keys.

## Decided and fixed on 2026-11-22 (`73efacb2`)

Decided by the project owner, replacing the open decision below. The names of a class are allocated together (`PropertyNames.kt`); a class without a collision is generated as before. On a collision: a property whose JSON name is a Kotlin identifier keeps it as written; another keeps its camelCase name when free; a name that starts with `@` and is still taken spells it `at` (`atId`); anything left is numbered in document order. One warning per class names the JSON names and the Kotlin names, because some pairs are a mistake in the document (trello.com's `prefs/background` next to `prefs_background`) and nothing says which.

Results: (`@id`, `id`) is `atId`, `id`; (`caller-name`, `caller_name`) is `callerName`, `caller_name`; (`_version`, `version`) keeps both; (`x-axis`, `xAxis`) is `xAxis2`, `xAxis`; (`prefs/background`, `prefs_background`) is `prefsBackground`, `prefs_background`. Inline types of a colliding pair are named after their properties (`CallerType`, `Caller_type`).

Proved by `PropertyNameCollisionsSpec` (golden `client/property-name-collisions`) and `PropertyNameCollisionsRuntimeTest`, which decodes both members of each pair with different values and encodes them back. trello.com, nexmo.com:number-insight and meshery.local compile. alertersystem.com (186 errors) and mist.com (16) have none of this cause left; they fail on `issues/property-name-equals-nested-class-name.md`, and mist.com on an undeclared `Post.Body` of an optional XML body.

Left open:

- A discriminated base whose case names a base property differently (the base has `x-axis`, a case adds `xAxis`): the property is then a member of each case only, not of the sealed interface. Not tested. The alternative is to reserve the base's names in every case.
- The same for the sibling properties of a union: `Model.Union.inheritedMembers` matches by Kotlin name with `checkNotNull` and would throw. Not seen in the corpus.
- A property named `additional` next to the holder of additional properties; local variable names in `UnionDecisionRenderer` derived from property names.

## Status on 2026-11-22

Still reproduces, on the reduced spec and in the census of 2026-11-22 (`exploration/build/census-2026-11-22-exact`, commit `5e51e36d`). No fix was attempted; the report is not under "Fixed since the census".

Documents that fail on it now: alertersystem.com [d1c61359c434f9603247], trello.com [2b9f6fbebdeb82370e5f], nexmo.com:number-insight [3101ace5c3989adb58e6], meshery.local [273f272bf8b411fe785a], mist.com [5d2a9c76b41d4671c72b]. For trello, nexmo and meshery these are the only compile errors of the document. meshery.local and mist.com were "construct present, not reached" on 2026-11-14 and now reach compilation.

New since the first report: the error `initializer type mismatch: expected 'String', actual 'Optional.Absent'` of alertersystem.com (86 times) is this cause, not a separate one, see "Variant" below. The line references under "Root cause" and "Fix slice" are the current ones.

## Symptom

```
model/NiResponseXmlStandard.kt:50:16: error: conflicting declarations:
val callerName: String?
model/NiResponseXmlStandard.kt:46: error: serializable class has a duplicate serial name for property 'caller-name', either in the class itself or in its supertypes.
model/NiResponseXmlStandard.kt:74: error: conflicting declarations:
enum class CallerType : Enum<NiResponseXmlStandard.CallerIdentity.CallerType>
```

The census family "serializable class has a duplicate serial name" (3 documents) is this same bug, not a second one.

## Variant: a required property next to an optional nullable one (`@id` / `id`)

Found on 2026-11-22 in alertersystem.com. `<scratchpad>/repro/conflicts/property-kotlin-name-collision.json` holds this pair next to the two pairs of nexmo:

```json
"Caller": {
  "type": "object",
  "required": ["@id"],
  "properties": {
    "caller-name": { "type": "string" },
    "caller_name": { "type": "string" },
    "caller-type": { "type": "string", "enum": ["a", "b"] },
    "caller_type": { "type": "string", "enum": ["a", "b"] },
    "@id": { "type": "string" },
    "id": { "type": "string", "nullable": true }
  }
}
```

Observed (run on 2026-11-22): all phases pass, `diagnostics: []`, `compile exit 1`.

```kotlin
  @SerialName("@id")
  public val id: String,
  @SerialName("@id")
  public val id: String = Optional.Absent,
) {
  @Serializable
  public enum class CallerType(
  ...
  @Serializable
  public enum class CallerType(
```

```
model/Caller.kt:11:1: error: serializable class has a duplicate serial name for property 'caller-name', either in the class itself or in its supertypes.
model/Caller.kt:11:1: error: serializable class has a duplicate serial name for property 'caller-type', either in the class itself or in its supertypes.
model/Caller.kt:11:1: error: serializable class has a duplicate serial name for property '@id', either in the class itself or in its supertypes.
model/Caller.kt:28:14: error: conflicting declarations:
model/Caller.kt:28:25: error: initializer type mismatch: expected 'String', actual 'Optional.Absent'.
model/Caller.kt:31:21: error: conflicting declarations:
model/Caller.kt:42:21: error: conflicting declarations:
```

The second property (`id`, optional and nullable, so `Optional<String?> = Optional.Absent`) is printed with the annotations and the type of the first property of that name and with its own default value. The two `enum class CallerType` (lines 31 and 42) are the nested inline types of `caller-type` and `caller_type`.

## Minimal reproducer

`<scratchpad>/repro/property-kotlin-name-collision.json`

```json
{
  "openapi": "3.0.3",
  "info": { "title": "Props", "version": "1" },
  "paths": {
    "/caller": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": { "$ref": "#/components/schemas/Caller" } } } } } } }
  },
  "components": { "schemas": {
    "Caller": {
      "type": "object",
      "properties": {
        "caller-name": { "type": "string" },
        "caller_name": { "type": "string" }
      }
    }
  } }
}
```

Observed: all phases pass, no diagnostics, `compile exit=1`.

```kotlin
@Serializable
public data class Caller(
  @SerialName("caller-name")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val callerName: String? = null,
  @SerialName("caller-name")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val callerName: String? = null,
)
```

```
model/Caller.kt:11:1: error: serializable class has a duplicate serial name for property 'caller-name', either in the class itself or in its supertypes.
model/Caller.kt:15:14: error: conflicting declarations:
model/Caller.kt:18:14: error: conflicting declarations:
```

Note that the second property has lost its wire name: both carry `@SerialName("caller-name")`, and `caller_name` appears nowhere.

## What the spec says

OAS 3.0.3 §4.7.24 Schema Object: `properties` follows JSON Schema, a map from property name to schema. JSON object keys are arbitrary strings and are compared exactly, so `caller-name` and `caller_name`, `prefs/background` and `prefs_background`, `@id` and `id`, `x-axis` and `xAxis`, `_version` and `version` are all pairs of distinct properties.

## Root cause

Traced. `renderProperty` in `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/ObjectRenderer.kt:312` names each property `jsonName.toParamName()` independently. `toParamName()` (`NamingUtils.kt:39-49`) camel-cases, replaces non-identifier characters by `_` and trims `_`, so the pairs above meet. The caller (`ObjectRenderer.kt:74-85`) maps over the properties without comparing the results. `DiscriminatedObjectRenderer.kt:212` names abstract properties the same way.

The duplicate `@SerialName` is a consequence, not a separate bug: `renderProperty` puts the annotation on the constructor `ParameterSpec` and returns a `PropertySpec` with `initializer(paramName)` (`ObjectRenderer.kt:373-376`). KotlinPoet merges a property with the constructor parameter of the same name when it prints the class, so both properties are printed with the first parameter's annotations and type; the default value is the second property's own, which gives the `Optional.Absent` mismatch of the variant above. (Inferred from the output; I did not read KotlinPoet's source.)

Inline types collide too. A property with an inline enum or object gets a nested class named `name.toPascalCase()` (`NamingContext.Nested.toSimpleName`, `TypeMapping.kt:107-116`, the `ObjectProperty` branch at line 109), without a uniqueness check. `caller-type` and `caller_type` both declare an inline enum in nexmo, so `enum class CallerType` is emitted twice.

## Correct final API

Both properties exist, each with its own wire name:

```kotlin
@Serializable
public data class Caller(
  @SerialName("caller-name") public val callerName: String? = null,
  @SerialName("caller_name") public val callerName2: String? = null,
)
```

Naming rule, matching what `uniqueNames()` does for path segments (`PathParamUtils.kt:146`): the first declared property keeps the name; a later one whose name is taken gets the first free number from 2, and a warning diagnostic names the schema and both wire names. An alternative for the second name is to keep more of the wire name (`caller_name` as a backticked or snake-case identifier); numbers are simpler and deterministic. Nested inline types follow their property (`CallerType`, `CallerType2`).

Wire behaviour: both keys are read and written independently.

## Fix slice

- Renderer: allocate property names per object before rendering (a map from JSON name to Kotlin name), and pass it to `renderProperty`, to the discriminated-object renderer, and to every place that reads a property by name: `ParameterSerialization.kt:103,147,331,335,376` and the flattened-body constructor call in `ClientRendererRequestBody.kt:423` all call `toParamName()` on the JSON name again.
- Typed or renderer: nested inline class names need the same treatment, so the name must be decided where `NamingContext.ObjectProperty` is turned into a class name (`TypeMapping.kt:107-116`), or the typed layer must hand out unique contexts.
- The allocator must also avoid a property name equal to a nested class name, see `issues/property-name-equals-nested-class-name.md`.
- Open decision: numeric suffix versus a name derived from the punctuation (`callerName` / `caller_name`).

## Proof

- Failing test first: an `ObjectSpec` golden case with the reproducer.
- Round trip: decode `{"caller-name":"a","caller_name":"b"}`, assert both values, encode and compare.
- Integration tests would not catch a regression: no schema in `github.json`, `openai.yaml` or `youtrack.json` has two properties with one Kotlin name (checked by script).

## Affected documents

Observed on 2026-11-22, each checked in its generated source and its spec:

- alertersystem.com [d1c61359c434f9603247]: `@id` and `id` in 93 schemas (93 duplicate serial names, 86 `Optional.Absent` mismatches). The document also fails on `issues/property-name-equals-nested-class-name.md`.
- trello.com [2b9f6fbebdeb82370e5f]: `prefs/background` and `prefs_background` and 7 more pairs in `boards`. Its only compile errors.
- nexmo.com:number-insight [3101ace5c3989adb58e6]: `caller-name`/`caller_name`, `caller-type`/`caller_type` (with the duplicate nested `enum class CallerType`), `last-name`/`last_name`. Its only compile errors.
- meshery.local [273f272bf8b411fe785a]: `x-axis`/`xAxis` and `y-axis`/`yAxis` in `Panel`. Its only compile errors. Not reached on 2026-11-14.
- mist.com [5d2a9c76b41d4671c72b]: `_version`/`version` in an inline response class (`api/Api.kt:14233`) and `_id`/`id` (`model/AssetOfInterest.kt:25`). Not reached on 2026-11-14; the document has other causes too.

Construct present on 2026-11-14, not looked at again on 2026-11-22: zeit.co [c88696f9879d15a8659a] (`created-by`/`created_by`).
