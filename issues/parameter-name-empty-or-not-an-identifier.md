# Parameters with an empty name or a name containing `:` produce unusable argument names

**Status:** open
**Confirmed:** census 2026-11-14 (branch openapi-3.2-streaming)
**Stage:** compile
**Impact:** 2 of 1,547 documents (brainbi.net, rapidapi.com:idealspot-geodata)
**Source spec valid:** no for brainbi.net (a query parameter with `"name": ""` is meaningless); questionable for idealspot (`{insight_id:}` — `:` is not excluded by the OAS 3.0 text but is clearly a typo)

Related: `keyword-path-parameter-unescaped-at-use-sites.md` covers the unescaped *use* of `_` (brainbi.net) and of
keyword names. This report is about what the name should be in the first place: the missing diagnostic for an empty
name and the unsanitised `:`.

## Status on 2026-11-22

Still reproduces, both halves, on the reduced specs and in the census of 2026-11-22 (`exploration/build/census-2026-11-22-exact`, commit `5e51e36d`).

Documents that fail on it now: brainbi.net [7feff951ba2385533f01] (18 errors, all this cause), orthanc-server.com [f234a018504203c06411] (new; its only error), rapidapi.com:idealspot-geodata [cf1304b961a7e2795d0d] (7 errors, all this cause).

What the earlier fix missed: `bb15dd58` (`keyword-path-parameter-unescaped-at-use-sites.md`) back-ticks the uses of path parameter names, so for `insight_id:` the syntax errors are gone and only `name contains illegal characters: :` is left. It did not change the name itself, and it did not reach `_`: `issues/README.md` lists "parameter names `_` / empty" as left open by that commit. A warning diagnostic for the template expression `{insight_id:}` exists now; there is still none for an empty name.

New since the first report: orthanc-server.com declares a query parameter named `...`. It becomes the same argument `_` and fails the same way, but the name is not empty and it is valid. The "Correct final API" below ("ignore an empty name with a warning") does not cover it: `...` must be an argument and must be sent as `...=value`. See "Variant" below. The line references under "Root cause" and "Fix slice" are the current ones.

## Symptom

- brainbi.net: nine operations declare `{ "in": "query", "name": "", "schema": { "type": "string" } }`. The argument
  is named `_`, declared as `` `_` `` and used bare:
  `names _, __, ___, ... can only be used in back-ticks`. The request would add a query pair with an empty name.
- rapidapi.com:idealspot-geodata: path `/data/insights/{insight_id:}` with parameter `insight_id:`.
  `` public fun `insightId:`(`insightId:`: String): `InsightId:Path` = `InsightId:Path`(client, insightId:) `` ->
  `name contains illegal characters: :` plus syntax errors from the unescaped use.

## Minimal reproducer

`<scratchpad>/repro/parameter-empty-name.json`

```json
{ "openapi": "3.0.3", "info": { "title": "Repro", "version": "1" },
  "paths": { "/orders": { "get": { "operationId": "g",
    "parameters": [{ "name": "", "in": "query", "schema": { "type": "string" } }],
    "responses": { "204": { "description": "ok" } } } } } }
```
```
diagnostics: []
compile exit=1
api/Orders.kt:19:13: error: names _, __, ___, ... can only be used in back-ticks (`_`, `__`, `___`, ...).
api/Orders.kt:20:44: error: names _, __, ___, ... can only be used in back-ticks (`_`, `__`, `___`, ...).
```
```kotlin
public suspend operator fun invoke(`_`: String? = null) {
  val response = client.get("orders") {
    if (_ != null) {
      url.encodedParameters.append("", _.encodeURLParameter())
```

The `{insight_id:}` case was reproduced with a one-path spec (`<scratchpad>/t/colonparam.json`):
`api/Data.kt:17:16: error: name contains illegal characters: :`.

Run again on 2026-11-22 as `<scratchpad>/repro/names-b/path-parameter-name-colon.json`:

```json
{"openapi":"3.0.3","info":{"title":"t","version":"1"},"paths":{"/insights/{insight_id:}":{"get":{"parameters":[{"name":"insight_id:","in":"path","required":true,"schema":{"type":"string"}}],"responses":{"204":{"description":"ok"}}}}}}
```
```
diagnostics: [{"severity":"Warning","message":"Path '/insights/{insight_id:}' has the template expression '{insight_id:}', which is not a plain parameter name. It is generated as a path parameter named 'insight_id:'."}]
compile exit 1
api/Insights.kt:12:14: error: name contains illegal characters: :.
api/Insights.kt:12:27: error: name contains illegal characters: :.
api/Insights.kt:14:16: error: name contains illegal characters: :.
api/Insights.kt:16:17: error: name contains illegal characters: :.
api/Insights.kt:22:19: error: name contains illegal characters: :.
```
```kotlin
public fun `insightId:`(`insightId:`: String): `InsightId:Path` = `InsightId:Path`(__client, `insightId:`)

public class `InsightId:Path` internal constructor(
  private val __client: HttpClient,
  private val `_insightId:`: String,
)
```

Every use is back-ticked now; a back-ticked Kotlin name may not contain `:` on the JVM.

## Variant: a name without a letter or digit that is not empty (`...`)

Found on 2026-11-22 in orthanc-server.com: `GET /instances/{id}/content` has `{"in": "query", "name": "...", "required": true}`. `<scratchpad>/repro/names-b/parameter-name-underscore.json` holds it next to the empty name:

```json
{"openapi":"3.0.3","info":{"title":"t","version":"1"},"paths":{"/customers":{"get":{"parameters":[{"name":"","in":"query","schema":{"type":"string"}}],"responses":{"204":{"description":"ok"}}}},
"/content":{"get":{"parameters":[{"name":"...","in":"query","required":true,"schema":{"type":"string"}}],"responses":{"204":{"description":"ok"}}}}}}
```
```
diagnostics: []
compile exit 1
api/Content.kt:19:50: error: names _, __, ___, ... can only be used in back-ticks (`_`, `__`, `___`, ...).
api/Customers.kt:19:13: error: names _, __, ___, ... can only be used in back-ticks (`_`, `__`, `___`, ...).
api/Customers.kt:20:49: error: names _, __, ___, ... can only be used in back-ticks (`_`, `__`, `___`, ...).
```
```kotlin
public suspend operator fun invoke(`_`: String) {
  val response = __client.get("content") {
    this.url.encodedParameters.append("...", _.encodeURLParameter())
```

The wire name is right (`append("...", …)`); only the argument is unusable. Two such parameters on one operation (`...` and `""`, or `...` and `--`) would both be `_`; not seen in the corpus.

## What the spec says

OAS 3.0.3 Parameter Object: `name` — "REQUIRED. The name of the parameter. Parameter names are case sensitive."
(https://spec.openapis.org/oas/v3.0.3.html#parameter-object). An empty string satisfies "string" but names nothing;
for `in: path` the name must match a template expression, and OAS 3.2.0's ABNF
(`template-expression-param-name = 1*( %x00-7A / %x7C / %x7E-10FFFF )`, everything except `{` and `}`) does allow
`insight_id:`. So the second document is formally valid under 3.2 rules, the first is a broken export
(Postman-to-OpenAPI conversion of an empty query row).

`...` (orthanc-server.com) is valid: any string is a query parameter name. Orthanc documents it as the rest of the
path, but declares it `in: query`, and truthful to the document it is the query pair `...=value`.

## Root cause (traced)

- `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/NamingUtils.kt:39-50` `toParamName()`: an empty or
  all-symbol name becomes `_` (`.ifEmpty { "_" }`, line 47), which `isValidParamName()` (`NamingUtils.kt:134`:
  `IdentifierRegex` and not a keyword) accepts although `_` is reserved in Kotlin. So `toParamName` returns it bare,
  and `OperationArguments.kt:104` (`String.escaped()`, the one place that decides how an argument is written in
  generated code) does not back-tick it. The declaration is escaped by KotlinPoet (`ParameterSpec`), the uses in the
  body are emitted as text from `arguments.parameter(param)` (`ImplRenderer.kt:905-921`).
- Path parameters do not go through `toParamName()` at all but through `toCamelCase()`
  (navigation function `renderer/.../PathParamUtils.kt:31-32`, its argument `ImplRenderer.kt:145` and `:196`, state
  property `NamingUtils.kt:61` `toStateName() = "_" + toCamelCase()`), which keeps `:`; the class name
  `InsightId:Path` comes from `PathParamUtils.kt:10-11` (`name.toPascalCase() + "Path"`). The unescaped use was the
  `constructorArgs` defect described in `keyword-path-parameter-unescaped-at-use-sites.md`, fixed by `bb15dd58`.
- No diagnostic exists for parameters whose name is empty (`renderer/.../GenerationDiagnostics.kt`).

## Correct final API

- Empty parameter name: a **warning diagnostic** and the parameter is not generated
  ("GET /orders: query parameter with an empty name ignored"), or an error for a required one. Sending `?=value`
  is not something a typed client should offer by accident.
- A name that is not empty but has no letter or digit (`...`): an argument with a usable name that sends
  `...=value`. It is not ignored: the document declares it, here as required. Open decision: the name, for example
  `` `...` `` back-ticked consistently at the declaration and at every use, or a spelled name.
- `insight_id:`: argument `insightId`, class `InsightIdPath`, URL `data/insights/${insightId.encodeURLParameter()}`.
  The identifier is sanitised; the template match stays on the raw name.

## Fix slice

- renderer: `toParamName()` must never return `_`/`__`…; fall back to `param`/`value` or (preferred) leave empty
  names to a diagnostic in the typed layer (`typed/.../routes/SchemaContext.kt:73`, `toRouteInput`). The typed
  diagnostic covers only the empty name; `...` still needs the renderer half (`toParamName` / `isValidParamName`:
  `_`-only names are not valid bare identifiers).
- renderer: path parameter names through the same sanitiser as other parameters (`PathParamUtils.kt:10-11, 31-32`,
  `ImplRenderer.kt:145, 196`, `NamingUtils.kt:61`), references emitted with `%N`.
- Open decision: drop-with-warning vs. hard error for an empty name. Low priority: two documents, one of them invalid.

## Proof

- Failing golden `ClientSpec` cases for both specs; diagnostics test expecting the warning for the empty name.
- integration-tests: no empty or `:`-containing parameter names in `github.json`, `youtrack.json`; not seen in
  `openai.yaml`. No coverage needed beyond the goldens.

## Affected documents

On 2026-11-14: brainbi.net [7feff951ba2385533f01] (also hits `query-parameter-named-url-shadows-request-builder.md`),
rapidapi.com:idealspot-geodata [cf1304b961a7e2795d0d].

On 2026-11-22, each verified in its generated source and spec, and by a full run:

- brainbi.net [7feff951ba2385533f01]: nine operations declare `{"in": "query", "name": "", "schema": {"type": "string"}}`.
  `Api.kt:77-80`: ``invoke(`_`: String? = null)``, then `if (_ != null)` and `append("", _.encodeURLParameter())`.
  All 18 errors are this message.
- orthanc-server.com [f234a018504203c06411] (new): `GET /instances/{id}/content`, query parameter `...`, required.
  `Instances.kt:652-654`: ``invoke(`_`: String)``, `append("...", _.encodeURLParameter())`. Its only error.
- rapidapi.com:idealspot-geodata [cf1304b961a7e2795d0d]: paths `/data/insights/{insight_id:}` and
  `/data/insights/{insight_id:}/query`. `Data.kt:24`, `39`, `41`. All 7 errors are `name contains illegal characters: :`.

Total 3.
