# Server variable enums: values without letters collapse to an empty name, and a default outside the enum is referenced as a constant

**Status:** fixed: values without letters since `bf24fce5` (see 2026-11-22), a default outside the enum in `a774df39` (2026-11-24)
**Confirmed:** census 2026-11-14 (branch openapi-3.2-streaming)
**Stage:** compile (plus one silent drop)
**Impact:** 2 of 1,547 documents (amazonaws.com:s3, vtex.local:VTEX_TEMPLATE); 1,078 server objects in the census use variable enums and go through this code
**Source spec valid:** mixed — s3 (`enum: [".", "-"]`) is valid; vtex (`default: "{environment}"` not in `enum`) violates a SHOULD in 3.0 and a MUST in 3.1

## Decided and built on 2026-11-24

Decided by the owner: a server variable default that is not in its enum is a warning diagnostic, and the generated
variable has no default (the caller passes it).

Built in `a774df39`:

- `Server.Variable.hasUsableDefault()` (`FactoryRenderer.kt`): any default without an `enum`, a member of the `enum`
  otherwise. `buildServerCaseWithVariables` writes the default only then (`public val environment: Environment,`).
- `serverVariableDefaultDiagnostics` (`GenerationDiagnostics.kt`), a warning:
  `Default value "{environment}" of server variable 'environment' in 'https://{accountName}.{environment}.com.br' is
  not a member of the enum ["vtexcommercestable", "myvtex"] and is ignored: the variable has no default.`
- The default server of the client (`buildSecondaryConstructors`) is still the first server. When the first server
  has such a variable, `Case()` does not exist, and the constructors take the server without a default
  (`public constructor(server: ApiServer)`). This is the "no default server" alternative of the fix slice, chosen
  without asking: a later server as the default would be a guess. No census document has this shape (vtex's first
  server has no variables); say so if the first server that needs no argument is wanted instead.
- The servers are the parser's `Server` objects, which the typed layer passes on as they are, so there is no typed
  test: the renderer decides.

Proof:

- `ServerVariableDefaultNotInEnumSpec`: goldens `client/factory-server-variable-default-no-member` (a server without
  variables first, the shape of vtex) and `client/factory-server-variable-default-no-member-first` (the server with
  the variable first), and two tests of the diagnostic and of the constructors. Before the fix the first golden had
  ``Environment.`{environment}` `` and both diagnostic tests failed.
- `ServerVariableDefaultNotInEnumRuntimeTest`: the URL of the case with the variable passed, the default server, and
  the requests of a client built with each server.
- vtex.local:VTEX_TEMPLATE [9b403a0344823228bea7] compiles, with the one warning above (single run with the rebuilt
  jars, no census).
- Integration clients: unchanged (one server each, no variables).

Not done: `buildServerUrlTemplate` still builds the URL by string replacement into a `"…"` literal (the "Related"
point of the fix slice: a `$` or `"` in a server URL). No document has it; not looked at.

`EnumEntryNames.nameOf` is no longer asked for a server variable default that is no member; see
`issues/enum-default-not-in-enum.md` for the fallback itself.

## Status on 2026-11-22

Half fixed, half still reproduces (census of 2026-11-22, `exploration/build/census-2026-11-22-exact`, commit `5e51e36d`).

- Values without letters (`.`, `-`): no longer reproduces. The first reproducer below, rebuilt from its JSON and run on 2026-11-22, compiles: `enum class Sep { Dot("."), Minus("-") }`, `val sep: Sep = Sep.Dot`, neither value dropped. `buildVariableEnum` now names its constants through `enumEntryNames` (`FactoryRenderer.kt:333`, `EnumEntryNames.kt:99`). Inferred, not checked in the history: this came with `bf24fce5`, which `issues/README.md` lists as the fix of the three schema-enum naming reports. amazonaws.com:s3 [1eed5a530ab5251aee4b] no longer fails on this report.
- Default outside the enum: still reproduces. That fix did not touch it: the default is still named without a membership check, now at `FactoryRenderer.kt:295`. Document that fails on it now: vtex.local:VTEX_TEMPLATE [9b403a0344823228bea7] (its only error).

The symptom and root cause of the first half are kept below as written on 2026-11-14; where a line reference is given as "now", it is the current one.

## Symptom

amazonaws.com:s3 [1eed5a530ab5251aee4b], server `http://s3{dash-or-dot}{region}.amazonaws.com` with `dash-or-dot: {enum: [".", "-"], default: "."}`:

```kotlin
public val dashOrDot: DashOrDot = DashOrDot.``,     // syntax error: Expecting an element
public enum class DashOrDot(public val `value`: String) {
  ``("-"),                                          // "." is gone: both values got the name `` and one replaced the other
  ;
}
```

vtex.local:VTEX_TEMPLATE [9b403a0344823228bea7], `environment: {enum: [vtexcommercestable, myvtex], default: "{environment}"}`:

```kotlin
public val environment: Environment = Environment.`{environment}`,   // unresolved reference '{environment}'
public enum class Environment(…) { Vtexcommercestable("vtexcommercestable"), Myvtex("myvtex"), ; }
```

## Minimal reproducer

`<scratchpad>/repro/server-variable-enum-symbols.json`:

```json
{"openapi":"3.0.3","info":{"title":"t","version":"1"},
 "servers":[{"url":"https://s3{sep}{region}.example.com","variables":{
   "sep":{"enum":[".","-"],"default":"."},"region":{"enum":["us","eu"],"default":"us"}}}],
 "paths":{"/ping":{"get":{"responses":{"200":{"description":"ok"}}}}}}
```

```
worker exit=0 phases: parse pass, typed pass, render pass, emit pass
diagnostics: []
compile exit=1
api/T.kt:19:33: error: unresolved reference 'url' on receiver of type 'TServer'.
api/T.kt:40:19: error: unresolved reference 'Sep'.
api/T.kt:40:29: error: syntax error: Expecting an element.
api/T.kt:40:30: error: syntax error: Expecting comma or ')'.
api/T.kt:41:22: error: unresolved reference 'Region'.
api/T.kt:42:3: error: function declaration must have a name.
```

Generated: `public val sep: Sep = Sep.``,` and an `enum class Sep` whose only constant is ```` ``("-") ````.

`<scratchpad>/repro/server-variable-enum-default.json` (`"env":{"enum":["stable","beta"],"default":"{env}"}`):

```
compile exit=1
api/T.kt:40:29: error: unresolved reference '{env}'.
```

Run again on 2026-11-22 as `<scratchpad>/repro/names-a/server-variable-default-not-in-enum.json`:

```json
{"openapi":"3.0.3","info":{"title":"t","version":"1"},"servers":[{"url":"https://{env}.example.com","variables":{"env":{"enum":["stable","beta"],"default":"{env}"}}}],"paths":{"/ping":{"get":{"responses":{"204":{"description":"ok"}}}}}}
```

All phases pass, `diagnostics: []`, `compile exit 1`:

```kotlin
public data class TServer(
  public val env: Env = Env.`{env}`,
```

```
api/T.kt:40:29: error: unresolved reference '{env}'.
```

## What the spec says

OAS 3.0.3 §4.7.6 Server Variable Object: `enum` — "An enumeration of string values to be used if the substitution options are from a limited set"; `default` — REQUIRED, "the value … SHALL be sent if an alternate value is not supplied"; "Note this behavior is different than the Schema Object's treatment of default values". 3.0.3 adds that the default "SHOULD exist in the enum's values"; OAS 3.1.0 §4.8.6 tightens it: "If the enum is defined, the value MUST exist in the enum's values." Enum values are arbitrary strings; `.` and `-` are legitimate (they are URL punctuation in s3).

## Root cause

Traced, `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/FactoryRenderer.kt`:

- `buildVariableEnum` (lines 308-325; now 324-342) names each constant `toEnumValueName(enumValue)`. `toEnumValueName` (`renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/NamingUtils.kt:83-98`; now `EnumEntryNames.kt:140`) special-cases only `*` and `/`; for any other value without a letter or digit `toPascalCase()` is `""`, and the fallback branch returns ```"`$sanitized`"``` = an empty backticked name. Two such values get the same name; `TypeSpec.Builder.addEnumConstant` keeps one entry per name, so `.` is dropped without a diagnostic. No longer true on 2026-11-22: the constants are named by `enumEntryNames(values)` (`FactoryRenderer.kt:333-336`).
- `buildServerCaseWithVariables` (lines 281-287) writes the default as `"%T.%L", enumClassName, toEnumValueName(variable.default)` without checking that `variable.default` is one of `variable.enum`, so a default outside the enum names a constant that does not exist. Still true on 2026-11-22, at `FactoryRenderer.kt:295`:

  ```kotlin
  .defaultValue("%T.%L", enumClassName, enumEntryNames(variable.enum!!).nameOf(variable.default))
  ```

  `EnumEntryNames.nameOf` (`EnumEntryNames.kt:18`) falls back to `toEnumValueName(default)` for a value the enum does not have, the same fallback as in `issues/enum-default-not-in-enum.md`. Same mechanism, different call site and different model (a `Server.Variable`, not a `Model.Enum`), so the typed check proposed there would not cover it.

The same empty-name fallback in `toEnumValueName` is what produces ```` `` ```` constants for schema enums containing `""` (xero, fec.gov, clickmeter, …; another investigator's report) — shared helper, separate call site.

## Correct final API

```kotlin
public data class TServer(
  public val sep: Sep = Sep.Dot,
  public val region: Region = Region.Us,
) {
  public val url: String get() = "https://s3${sep.value}${region.value}.example.com"
  public enum class Sep(public val `value`: String) { Dot("."), Dash("-") }
}
```

Every enum value is a constant with a valid, distinct name (punctuation spelled out, then a positional fallback such as `Value1` if two still collide); none is dropped. For a default that is not in the enum: a `GenerationDiagnostics` warning naming the server and variable, and the parameter is generated without a default (`environment: Environment`, caller must choose) — the declared default is not a legal value, so inventing an enum constant for it or falling back to the first value would both be guesses. Wire: the URL is the template with each variable's `value` substituted, unchanged.

## Fix slice

- renderer: give enum-constant naming a total, injective mapping for a list of raw values (names for common punctuation, uniqueness pass), used by `buildVariableEnum`; coordinate with the schema-enum empty-name report so both call sites share it.
- renderer: in `buildServerCaseWithVariables`, look the default up in the enum; if absent, no default argument + diagnostic. `buildSecondaryConstructors` (lines 62-70) then cannot use `Case()` as the client's default server when a variable has no default — it needs either no default server or the first server that is fully defaulted.
- Open decisions: 3.0 says SHOULD — is the missing default a warning (generate, no default) or an error? Names for punctuation (`Dot`/`Dash` vs `Period`/`Hyphen`).
- Related, by reading the code only (no corpus document hits it): `buildServerUrlTemplate` (lines 327-340; now 345-357) builds the template by string replacement into a raw `"…"` literal, so a `$` or `"` in a server URL, or a variable whose camel-cased name is a keyword, would also break; worth covering in the same change.

## Proof

- Golden `ClientSpec` cases beside `renderer/src/jvmTest/resources/kotlinTestData/client/factory-servers-variable-default/`: enum `[".", "-"]`; default outside the enum (assert diagnostic and no default).
- Runtime assertion: `TServer(sep = Sep.Dash).url == "https://s3-us.example.com"` and `TServer().url == "https://s3.us.example.com"`.
- integration-tests do not cover it: `github.json`, `youtrack.json`, `openai.yaml` have one server each with no variables.

## Affected documents

On 2026-11-22: vtex.local:VTEX_TEMPLATE [9b403a0344823228bea7], verified in source and spec: server `https://{accountName}.{environment}.com.br`, `environment: {default: "{environment}", enum: ["vtexcommercestable","myvtex"]}` -> ``public val environment: Environment = Environment.`{environment}` `` (`PetsApi.kt:48`). Its only error. The default is the unsubstituted placeholder, so the author meant "no default"; the client's default server must then be one that needs no argument (here `VtexLocal`, the first). Total 1.

On 2026-11-14: amazonaws.com:s3 [1eed5a530ab5251aee4b] (also fails on duplicate server names, composite `#` path keys and 25 `conflicting declarations`), vtex.local:VTEX_TEMPLATE [9b403a0344823228bea7] (its only error). Total 2. Spec scan for both conditions over all census documents: `<scratchpad>/cc/servers.py` and the inline scan recorded in the session; no other document has an enum value without a letter/digit or a default outside its enum.
