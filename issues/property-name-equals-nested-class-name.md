# A property and its inline type get the identical name (`val _0: _0`, `val context: context`)

**Status:** open
**Confirmed:** census 2026-11-14 (branch openapi-3.2-streaming)
**Stage:** compile
**Impact:** 5 of 1,547 documents fail to compile (vtex.local:Search-API, edrv.io, meraki.com, getpostman.com, alertersystem.com). At least 4 more have the construct and fail before compilation (mist.com, probely.com, box.com, vtex.local:Profile-System).
**Source spec valid:** yes — property names may start with a digit or a symbol.


## Decided and fixed on 2026-11-23 (`b28a93b2`)

Decided by the project owner, closing the open decision on the prefix. The type of a property is always a capitalised name of its own (`nestedTypeNames`, `PropertyNames.kt`): a key that starts with a symbol drops it (`@context` is `Context`, `$template` is `Template`, `{vrrp_group}` is `VrrpGroup`) and spells it when that name is taken (`AtContext`, `DollarTemplate`); a key that starts with a digit takes the name of the class that declares it (`OpeningHours0` in `OpeningHours`, `Ssids14` in `Ssids`); a type that still has the name of a property is numbered. A property name that is taken spells `$` as `dollar`, as `@` as `at`. A class without such a key is generated as before.

Proved by `NestedTypeNamesSpec` (golden `client/nested-type-names`) and `NestedTypeNamesRuntimeTest`, which decodes JSON with every key and encodes it back. edrv.io, meraki.com, vtex.local:Search-API, getpostman.com, alertersystem.com, box.com and vtex.local:Profile-System compile. mist.com has none of this cause left (it fails on the undeclared body of an optional XML request).

getpostman.com and vtex.local:Search-API have a key that is an id of an example (`2a9b8fa8-…`, `"0"` for "Delivery SLA ID"): the document should have a map (`additionalProperties`) there. The client compiles and has one fixed property; no warning says so.

Left open: two properties kept as written that differ in the case of the first letter only (`Foo`, `foo`) clash on the JVM (`getFoo$annotations`); a digit key in the abstract properties of a discriminated base; the type of a property against a definition, the `AdditionalProperties` class and union cases of the same class; a digit key inside the type of a digit key reads like a longer number (`Hours12` for key `2` in key `1`).

## Status on 2026-11-23

Still reproduces at `8383c7f1`. One more document reaches it; it was stopped by an error diagnostic until `347f754e` and is listed under "Construct present" below:

- box.com [4f89bc9851d389307c20]: `components.schemas.Classification.properties.$template` = `{type: string, enum: ["securityClassification-6VMVochwUWo"]}`. `model/Classification.kt:34` `public val template: template? = null` and `:49` `public enum class template`. Its only 2 errors (full run on 2026-11-23).

New variant: the inline type is an enum, where the reports so far had objects, arrays of objects and a union. `<scratchpad>/repro/exposed/property-name-dollar-prefix-inline-enum.json` (run 2026-11-23, `diagnostics: []`, `compile exit 1`):

```json
{"openapi":"3.0.2","info":{"title":"t","version":"1"},
 "paths":{"/p":{"get":{"responses":{"200":{"description":"ok","content":{"application/json":{"schema":{"$ref":"#/components/schemas/C"}}}}}}}},
 "components":{"schemas":{"C":{"type":"object","properties":{
   "$template":{"type":"string","enum":["a"]}}}}}}
```

```kotlin
@Serializable
public data class C(
  @SerialName("${'$'}template")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val template: template? = null,
) {
  @Serializable
  public enum class template(public val `value`: String) { @SerialName("a") A("a"), ; }
}
```

```
model/C.kt:15:14: error: conflicting declarations:
model/C.kt:18:21: error: conflicting declarations:
```

What `73efacb2` (`issues/property-kotlin-name-collisions.md`) changed and did not: the properties of a class are now named together (`propertyNames`, `renderer/.../PropertyNames.kt:56-94`), and an inline type is renamed when two properties' types would share a name (`:78-86`). That allocator compares properties with properties and types with types. It still does not compare a property's name with the names of the types nested in the class, which is the guard this report asks for, and for a class without two properties of one Kotlin name it returns before doing anything (`:59`, `if (groups.isEmpty()) return PropertyNames.None`).

Line references under "Root cause", as of `8383c7f1`:

- the nested class name: `NamingContext.ObjectProperty -> name.toPascalCase()` is `TypeMapping.kt:130` (was `:109`), reached through `simpleNameAt` (`:119-126`); `sanitizeSimpleName` is `TypeMapping.kt:149-152` (was `:126-129`);
- the property name: `toParamName()` is still `NamingUtils.kt:39`; the call is now `PropertyNames.get` (`PropertyNames.kt:22`, `names[jsonName] ?: jsonName.toParamName()`), not `ObjectRenderer.kt:312`.

Total now 7 failing on it (the six of 2026-11-22 were not re-run).

## Status on 2026-11-22

Still reproduces, on the reduced spec and in the census of 2026-11-22 (`exploration/build/census-2026-11-22-exact`, commit `5e51e36d`). No fix was attempted.

Documents that fail on it now: edrv.io [61a95e88b315bda9a720], getpostman.com [fd89481e9ab83eca42e2], meraki.com [91eefd8ca04f7cb31cd7], vtex.local:Search-API [0fe6612abbcb02a3305c] (for these four it is the only cause left), mist.com [5d2a9c76b41d4671c72b] and alertersystem.com [d1c61359c434f9603247] (both have other causes too). mist.com was "construct present, not reached" on 2026-11-14.

New since the first report: a property name in braces (`{vrrp_group}`, mist.com) collides the same way, see "Variants" below. The line references under "Root cause" are the current ones.

## Symptom

```
api/Networks.kt:2026:24: error: conflicting declarations:
data class _0 : Any
            public val _0: _0? = null,
api/Networks.kt:2075: error: conflicting declarations:
val _0: Networks.NetworkIdPath.Clients.Provision.Post.PoliciesBySsid._0?
            public data class _0(
```

alertersystem.com shows the same with a lower-case class: `interface context : Any` against `val context: context?` (93 schemas, from the JSON-LD property `@context`).

## Minimal reproducer

`<scratchpad>/repro/property-vs-nested-class-name.json`

```json
{
  "openapi": "3.0.3",
  "info": { "title": "Nested", "version": "1" },
  "paths": {
    "/hours": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": { "$ref": "#/components/schemas/Hours" } } } } } } }
  },
  "components": { "schemas": {
    "Hours": {
      "type": "object",
      "properties": {
        "0": { "type": "object", "properties": { "open": { "type": "string" } } },
        "@context": { "type": "object", "properties": { "vocab": { "type": "string" } } }
      }
    }
  } }
}
```

Observed: all phases pass, no diagnostics, `compile exit=1`.

```kotlin
@Serializable
public data class Hours(
  @SerialName("0") public val _0: _0? = null,
  @SerialName("@context") public val context: context? = null,
) {
  @Serializable public data class _0(public val `open`: String? = null)
  @Serializable public data class context(public val vocab: String? = null)
}
```

```
model/Hours.kt:15:14: error: conflicting declarations:
model/Hours.kt:18:14: error: conflicting declarations:
model/Hours.kt:22:21: error: conflicting declarations:
model/Hours.kt:29:21: error: conflicting declarations:
```

Kotlin does not allow a member property and a nested class with the same name in one class.

## Variants

Both run on 2026-11-22 with `<scratchpad>/repro/conflicts/property-vs-nested-class-name.json`, which is the spec above plus an array property; all phases pass, `diagnostics: []`, `compile exit 1`.

An array of inline objects (edrv.io):

```json
"1": { "type": "array", "items": { "type": "object", "properties": { "open": { "type": "string" } } } }
```

```kotlin
  @SerialName("1") public val _1: List<_1>? = null,
  ...
  @Serializable public data class _1(public val `open`: String? = null)
```

```
model/Hours.kt:19:14: error: conflicting declarations:
model/Hours.kt:33:21: error: conflicting declarations:
```

A name in braces (mist.com, `{vrrp_group}`; the same spec with `@context` renamed):

```json
"{vrrp_group}": { "type": "object", "properties": { "vocab": { "type": "string" } } }
```

```kotlin
  @SerialName("{vrrp_group}") public val vrrpGroup: vrrpGroup? = null,
  ...
  @Serializable public data class vrrpGroup(public val vocab: String? = null)
```

```
model/Hours.kt:22:14: error: conflicting declarations:
model/Hours.kt:40:21: error: conflicting declarations:
```

In alertersystem.com the type of `@context` is a `oneOf`, so the nested declaration is `interface context`, not a data class; the collision is the same.

## What the spec says

OAS 3.0.3 §4.7.24: `properties` keys are JSON object keys with no naming restriction. `"0"`–`"6"` for weekdays (edrv.io, meraki.com), UUID keys (getpostman.com), `@context` and `@id` (JSON-LD), `$template` (box.com) are all valid.

## Root cause

Traced. The two names are built by different functions that normally differ in the case of the first letter, and here don't:

- Property: `jsonName.toParamName()` (called at `renderer/.../ObjectRenderer.kt:312`, defined at `renderer/.../NamingUtils.kt:39-49`): camel case, non-identifier characters replaced by `_` and trimmed, `_` prefix for a leading digit. `"0"` → `_0`, `"@context"` → `context`, `"{vrrp_group}"` → `vrrpGroup`.
- Nested class: `NamingContext.ObjectProperty -> name.toPascalCase()` (`renderer/.../TypeMapping.kt:109`), then `sanitizeSimpleName` (`TypeMapping.kt:126-129`): characters outside `[A-Za-z0-9_]` removed, `_` prefix for a leading digit. `toPascalCase()` (`typed/.../StringUtils.kt:31-34`) upper-cases the first character of each word only if it is a lower-case letter. For `"0"` there is no letter, and for `"@context"` and `"{vrrp_group}"` the first character is the symbol, which is removed only afterwards, so nothing is capitalised: `_0`, `context`, `vrrpGroup`.

So the names coincide whenever the property name starts with a digit, or with a symbol that `splitToWords` doesn't treat as a boundary (`@`, `$`, `{`, `#`, …) followed by a lower-case letter. The second case also produces a class whose name starts with a lower-case letter, which is wrong on its own. Nothing compares the property names of a class with the simple names of the types nested in it.

Arrays are affected the same way: edrv.io has `"0": { type: array, items: { inline object } }`, giving `val _0: List<_0>?`.

## Correct final API

The class name is always a capitalised identifier distinct from the property:

```kotlin
public data class Hours(
  @SerialName("0") public val _0: Day0? = null,          // or N0 / Item0, see open decision
  @SerialName("@context") public val context: Context? = null,
) {
  public data class Day0(...)
  public data class Context(...)
}
```

Wire behaviour: unchanged; `@SerialName` already carries the JSON key.

## Fix slice

- Renderer: in `sanitizeSimpleName` (or in `toSimpleName` for `ObjectProperty`), capitalise the first letter after sanitising, so `@context` → `Context`, `$template` → `Template`.
- For names with no leading letter (`0`, `2a9b8fa8-…`), choose a class prefix so the class differs from the property: `_0` for the property and for example `Property0` / `N0` for the class. Open decision: which prefix. It should be one rule shared with enum values and schema names that start with a digit.
- A guard for the general case belongs in the property-name allocator proposed in `issues/property-kotlin-name-collisions.md`: a property name must not equal the simple name of a type nested in the same class.
- Check `toParamName()` for property names consisting only of symbols; it falls back to `_`, and two such properties would collide (not seen in the corpus).

## Proof

- Failing test first: an `ObjectSpec` golden case with the reproducer, plus the array variant.
- Round trip: decode `{"0":{"open":"9"},"@context":{"vocab":"x"}}` and encode it back.
- Integration tests would not catch a regression: no inline-typed property in `github.json`, `openai.yaml` or `youtrack.json` has a name that both functions map to the same identifier (checked by script; `github.json` has `+1`/`-1` and `_links`, which don't collide).

## Affected documents

Observed on 2026-11-22, each checked in its compile log and generated source:

- edrv.io [61a95e88b315bda9a720]: `"0"`–`"6"`, arrays of inline objects (`val _0: List<...OpeningHours._0>?`). Its only errors.
- getpostman.com [fd89481e9ab83eca42e2]: UUID property names (`_2a9b8fa8...`). Its only errors.
- meraki.com [91eefd8ca04f7cb31cd7]: `"0"`–`"14"` under `PoliciesBySsid` and `Ssids`. Its only errors.
- vtex.local:Search-API [0fe6612abbcb02a3305c]: `"0"`, in 6 inline response classes. Its only errors.
- mist.com [5d2a9c76b41d4671c72b]: `"0"`–`"3"` (`api/Api.kt:1084-1124`) and `{vrrp_group}` → `val vrrpGroup: vrrpGroup?` / `data class vrrpGroup` (`model/JunosVrrpConfig.kt:30,34`). Not reached on 2026-11-14.
- alertersystem.com [d1c61359c434f9603247]: `@context` (a `oneOf`) → `interface context` / `val context: context?`, 93 schemas. The document also fails on `issues/property-kotlin-name-collisions.md`.

Construct present on 2026-11-14, not looked at again on 2026-11-22: probely.com [e4fd363fe7102f41fa87]; box.com [4f89bc9851d389307c20] (`$template`); vtex.local:Profile-System [02204817aafb791f57d4] (`{fieldName}`).
