# Parameters with an empty name or a name containing `:` produce unusable argument names

**Status:** fixed in `137983e3` (2026-11-24), for form and multipart fields (`field0`) and two warnings in `1b65f311` (2026-11-25), and for class properties (`property0`) and the warnings about a path template in `d1dbc72b` (2026-11-25): `query0` for a name without a letter or digit, `insightId` for `insight_id:`; brainbi.net, orthanc-server.com and rapidapi.com:idealspot-geodata compile
**Confirmed:** census 2026-11-14 (branch openapi-3.2-streaming)
**Stage:** compile
**Impact:** 2 of 1,547 documents (brainbi.net, rapidapi.com:idealspot-geodata)
**Source spec valid:** no for brainbi.net (a query parameter with `"name": ""` is meaningless); questionable for idealspot (`{insight_id:}` — `:` is not excluded by the OAS 3.0 text but is clearly a typo)

Related: `keyword-path-parameter-unescaped-at-use-sites.md` covers the unescaped *use* of `_` (brainbi.net) and of
keyword names. This report is about what the name should be in the first place: the missing diagnostic for an empty
name and the unsanitised `:`.

## Built on 2026-11-25 (`d1dbc72b`): class properties, and the warnings that still said `{path0}`

Decision of the owner: a property of a class whose name has no letter or digit follows the rule of parameters and
form fields: `property0`, `property1`, with a warning, serialized under exactly the name of the document
(`@SerialName`), and the next free number when `property0` is a real property. Every warning quotes a path as the
document writes it.

Built:

- `propertyNames` (`renderer/.../PropertyNames.kt`), which names the properties of every class: the properties whose
  JSON name has no letter or digit (`""`, `...`, `--`, `_`, also `*` and `$`) are named `property<n>` from 0, in the
  order of the document, past the names the other properties have. They were `_` (and `_2` for a second one), and
  the code that builds a flattened body said `Body(_ = field0)`, which does not compile. Warning
  (`propertyNameWithoutIdentifierDiagnostics`): `Class OddNames: property '...' is generated as 'property1': the
  name has no letter or digit, so the property is named 'property' and its position among such properties of the
  class. It is serialized as '...'.`
- Chosen: the type such a property declares inline is named after the generated name, `Property0`
  (`nestedTypeNames`); it was `Unnamed`.
- `pathTemplateProblems` (`typed/.../PathSegment.kt`) takes the names the document gives the parameters that are
  generated as `path0` (`Registry.declaredPathParameterNames`) and quotes the path, its segments and its parameters
  with them: `Path '/bare/{--}' has the template expression '{--}' without a declared path parameter. …`. It does
  not report such a name as "not a plain parameter name" a second time: the warning that names it `path0` says so.
- A path parameter of such a name whose type is an enum or a union, as it is today:
  - an enum is a step per member, as every enum in a path (`kinds.a`, `kinds.b` for `/kinds/{...}`); the parameter
    is gone, and a warning of the operation of a member names that step, `GET /kinds/a: …`, as for any enum;
  - a union of scalars is one parameter, and its warnings said `{--}` already;
  - a union with an enum (`anyOf` a string and an enum) is a step per member and the parameter `path0` for the rest.
    The warnings of that last operation said `GET /open/{path0}`; this was the same rule and is fixed
    (`rebuildDynamicPathSegment` in `typed/.../routes/Route.kt` keeps the declared name): `GET /open/{--}`.

Tests: `PropertyNameWithoutIdentifierSpec` (golden `client/property-name-without-identifier`: `OddNames`, `TakenName`
with a real `property0`, `DashNames`, `NestedName` with an inline object, `POST /flat` with a flattened body; its
tests of the names and of every warning failed before, and the golden did not compile) and
`PropertyNameWithoutIdentifierRoundTripTest`, which decodes and encodes each class through its serializer
(`{"":"empty","...":3,"name":"n"}`) and sends the flattened body as `{"":"empty","name":"n"}`.
`ParameterNameWithoutIdentifierSpec` has `/bare/{--}`, `/kinds/{...}` and `/open/{--}` and their warnings (the one of
`GET /open/{--}` failed before); typed `PathSegmentSpec`, "pathTemplateProblems quotes a path whose parameter is named
path0 as the document writes it" (written with the change; it was not run against the code before).

Real documents, generated and compiled without a census, `compile exit 0` each: nic.at:domainfinder
[efc6b0fa3bf1021ade9f] (`''`), lufthansa.com:public [d8d1b22560b54b0aea65] (`'$'`), contract-p.fit
[80ed0134546eb5e81a98] (`'*'`, two classes). stoplight.io [a34485b0e3aee8e63040] has `''` too and stops in typed on
a default that is no Boolean, as before. spoonacular.com, mist.com and sendgrid.com have such a property and were
not run. The integration clients are regenerated without a change.

Left as it is:

- A property named `$` could be the Kotlin property `` `$` ``; it is `property0` by the rule as it is worded (no
  letter or digit), as a parameter `$` is `query0`.
- A discriminated base or a union whose cases name such a property: not tried.

## Built on 2026-11-25 (`1b65f311`): form and multipart fields, and two warnings

Decision of the owner: a form or multipart field whose name has no letter or digit follows the rule of parameters:
`field0`, `field1`, with a warning, sent under exactly the name the document gives, and the next free number when
`field0` is a real field or parameter. The warning for `{insight_id:}` names the argument as generated, and a
warning about a parameter renamed to `path0` quotes the path as the document writes it.

Built:

- `operationArguments` (`renderer/.../OperationArguments.kt`): the fields of the body whose wire name has no letter
  or digit are named `field<n>` from 0, in the order of the document, past the names the other fields and the
  parameters have. Warning (`RenameReason.LocatedField`): `POST /form: request body property '' is generated as
  argument 'field1': the name has no letter or digit, so the argument is named 'field' and its position among such
  fields of the request body.` Chosen: a property of a flattened JSON body of such a name is an argument by the same
  rule (it is the same kind of argument); the property of its class is not renamed.
- `pathTemplateProblems` ends "It is generated as a path parameter named 'insightId'." (`'format'` for `{.format}`).
  The name is `String.toPathParameterName()`, moved with `toCamelCase` to `typed/.../StringUtils.kt`; the renderer's
  `toPathParamName()` calls it, so the warning and the generated code cannot differ.
- A path segment keeps the name the document gives its parameter (`PathSegment.declared`, `declaredName` of
  `Parameter`, `OverloadedParameter` and `Composite.Part.Param`), set when the path is parsed from the names
  `namingPathParameters` records in the registry. `Route.documentPath` and `NamingContext.describe()` print it:
  `GET /folders/{...}: parameter '' (in query) is generated as argument 'query0': …`, `Ignoring header parameter
  Accept of GET /folders/{...}: …`, `Default value "new" at GET /folders/....RouteParam(name=tags) …` (this last
  form never had braces). The warnings of the renderer about an operation use `documentPath`.

Tests: `ParameterNameWithoutIdentifierSpec` (golden `client/parameter-name-without-identifier`: `/form` with `""`,
`...`, a real `field0` and `name`; `/upload`, multipart, with `""` and `--`; `/folders/{...}` with a query parameter
`""`, a scalar default on an array and an `Accept` header), whose second test asserts every warning and failed
before; `ParameterNameWithoutIdentifierRuntimeTest`: the form is sent as `=empty&...=dots&field0=real&name=n`, the
multipart parts are named `""`, `--` and `name`. `CompositePathSegmentSpec` and typed `PathSegmentSpec` for the
names in the warning.

Real documents, generated and compiled without a census: brainbi.net [7feff951ba2385533f01] and
rapidapi.com:idealspot-geodata [cf1304b961a7e2795d0d], `compile exit 0` each; idealspot's two warnings say
`insightId`. The integration clients are regenerated without a change.

Left as it is:

- A path parameter without a letter or digit whose type is an enum or a union that is expanded or split keeps
  `path0` in a message after that step (`replacePathSegment` builds the segment anew). Not in the corpus.
- The warnings of `pathTemplateProblems` for such a path (an expression without a declared parameter) are made
  from the named path and say `/files/{path0}` (fixed in `d1dbc72b`, see above). The warnings about the path as a
  tree node (`Path '…' is generated as …`) were not looked at.
- The property of a class (a schema, or the class of a flattened body) with such a name is still `_` (fixed in
  `d1dbc72b`, see above).
- The points of 2026-11-24 below that are not named here.

## Built on 2026-11-24 (`137983e3`)

Decided by the owner on 2026-11-24, replacing "Correct final API" below: a parameter name with no letter or digit (`""`, `...`, `--`) is an argument named after its location and its index among such parameters of the operation, from 0 (`query0`, `query1`, `path0`, `header0`, `cookie0`), with a warning. It is sent under exactly the name the document gives; the empty name is not left out. If `query0` is a real parameter of the operation, the next free number is taken. `insight_id:` is the argument `insightId` and the class `InsightIdPath`; path parameter names go through the same sanitiser as other parameters, and the template match stays on the raw name.

Built:

- Query, header and cookie: `renderer/.../OperationArguments.kt`, `operationArguments`, a step before the others: the parameters whose name has no letter or digit are named `<location><n>`, counted per location, past the names that the other parameters and the fields of the body have. `RenameReason.Located` is reported by the existing warning for a renamed argument: `GET /content: parameter '...' (in query) is generated as argument 'query0': the name has no letter or digit, so the argument is named after its location and its position among such parameters of the operation.` `_` and `__` are such names too. `toParamName()` is unchanged; no argument reaches its `_` any more.
- Path, without a letter or digit: the typed layer, `namingPathParametersWithoutIdentifier` (`typed/.../PathSegment.kt`) and `PathItem.namingPathParameters` (`typed/.../routes/Route.kt`): before the routes of a path are built, each such template expression and the path parameters declared under its name (on the path item or the operation) are named `path0`, `path1` in the order of the path, past a `path0` the path has. Warning: `Path '/files/{...}': the path parameter '...' has no letter or digit, so it is generated as 'path0'. The path is requested as written.` The name of a path parameter is never sent, so nothing changes on the wire. Everything after that (segments, naming contexts, diagnostics) sees `/files/{path0}`.
- Path, other names: `renderer/.../NamingUtils.kt`, `toPathParamName()` and `toPathParamClassWords()`: the camel or Pascal case name with every character that is not a letter, a digit or `_` replaced by `_` and trimmed, used by the navigation function and its argument (`PathParamUtils.kt`, `ImplRenderer.kt`), the state property (`toStateName`), the class (`routeSegmentWords`) and the inline type of the parameter (`inlinePathParameterClassName`). A name that has only letters, digits and the word breaks of `splitToWords` is as before.

Proof (the golden was generated before the renderer change first: ``invoke(`_`: String)`` with a bare `_`, `` `insightId:` ``):

- Typed: `PathParameterWithoutIdentifierSpec`: the numbering, a taken `path0`, and a route with `/pairs/{path0}/{path1}`, its two inputs and the two warnings.
- `ParameterNameWithoutIdentifierSpec`, golden `client/parameter-name-without-identifier`: `/customers` (`""`), `/content` (`...`, required), `/many` (`query0`, `query1`, `query2`, `header0`, `cookie0`), `/taken` (`query1` next to a real `query0`), `/insights/{insight_id:}` and `…/query`, `/files/{...}`, `/pairs/{--}/{...}`. Its second test asserts every warning.
- `ParameterNameWithoutIdentifierRuntimeTest` (MockEngine): `customers.get(query0 = "a")` requests `/customers?=a`; `content.get(query0 = "a/b")` requests `/content?...=a%2Fb`; `/many` sends `?=a&...=b&_=c`, the header `--: h` and the cookie `__=k`; `insights.insightId("i 1").get()` requests `/insights/i%201`; `pairs.path0("a").path1("b").get()` requests `/pairs/a/b`.
- No other golden changed. The integration clients are regenerated without a change.
- Generated and compiled on 2026-11-24, `compile exit 0` each: brainbi.net [7feff951ba2385533f01] (nine warnings, `query0`), orthanc-server.com [f234a018504203c06411] (one), rapidapi.com:idealspot-geodata [cf1304b961a7e2795d0d].

Left as it is:

- A `$ref` that is a JSON Pointer into a path with a parameter that is renamed to `path0` is named from the path as declared (`Registry.kt:415`), not from `/files/{path0}`. Not tried; not in the corpus.
- A header with the empty name is generated as `header0` and sent as declared; whether Ktor sends a header without a name was not tried.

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
