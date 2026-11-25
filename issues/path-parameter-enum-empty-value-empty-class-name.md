# A path parameter whose enum has the member `""` becomes a step class with the empty name, and writing the files crashes

Found 2026-11-23 (census `exploration/build/census-2026-11-22-fixes`, at `065d42f1`; re-run at `8383c7f1`).

**Status:** fixed in `73b3cc7c` (2026-11-24): the member `""` is the step `empty`, with a warning; brex.io compiles. Since `1a1815d8` (2026-11-25) a member the document names `empty` keeps that name and `""` is `empty2`; that name is a known issue the owner accepted, as `slash2` for a trailing slash next to a segment `slash` is

## Built on 2026-11-25 (`1a1815d8`): the member the document names keeps its name

Decision of the owner: with `enum ["", "empty"]` the real member keeps `empty` and the member `""` takes the number,
`empty2`. A name the document wrote is never renamed by a name the generator invented. Until now the member declared
first kept the name, so `""` was `empty` and `empty` was `empty2`.

Built: `uniqueNames` (`renderer/.../PathParamUtils.kt`) names the nodes whose name the document writes first, and
after them those whose name the generator gives (`PathSegment.hasGeneratedName`: the member `""`, which is `empty`,
and the empty segment of a trailing slash, which is `slash`). Chosen, by the same rule: `/owners/` next to
`/owners/slash` is `slash2`, and `/owners/slash` is `slash` (it was the other way round). The numbered step is
reported: `Path '/d/' is generated as 'empty2' (class Empty2): another path segment has this Kotlin name by what the
document writes, which is kept; this name is given by the generator, so it is numbered.`

Tests: `PathEnumEmptyValueSpec` (`/d/{kind}` with `enum ["", "empty"]` and the new `/e/{kind}` with
`enum ["empty", ""]`; the warning test failed before) and `PathEnumEmptyValueRuntimeTest`: `d.empty.get()` requests
`/d/empty`, `d.empty2.get()` requests `/d/`, the same for `e`. The golden `client/path-identifier-collision` and
`PathSegmentCollisionRuntimeTest` for `slash`. The integration clients are regenerated without a change; no real
document was run, none has the pair.

Known issue, accepted by the owner on 2026-11-25: `empty2` for `GET c/` is an odd name, and any other word the
generator invents can clash with a member of the document in the same way. No document of the corpus has the pair
(`""` next to `empty`, or a trailing slash next to a segment `slash`).

The trailing slash, accepted by the owner on 2026-11-25 as the same known issue: `/owners/` next to `/owners/slash`
gives `slash` to the path the document wrote and `slash2` to the path that ends in a slash, which was chosen above
without asking. `owners.slash2.get()` for `GET /owners/` is as odd as `empty2`; no code is changed for it.

## Built on 2026-11-24 (`73b3cc7c`)

Decided by the owner on 2026-11-24: option 1 of "Correct final API". The member `""` of a path enum is a step like the others, named `empty` (class `Empty`), requesting the path with the empty segment (`c/`), with a warning; it is numbered by the existing `uniqueNames()` when `empty` is taken by a sibling. The guard of "Fix slice" is added.

Built:

- `renderer/.../PathParamUtils.kt`: `PathSegment.FixedValue.navigationName` is `wireValue.ifEmpty { "empty" }`, as a literal has `slash`; the class and the member of a fixed-value step are named from it. The request is unchanged: the encoded wire value between the slashes.
- `renderer/.../GenerationDiagnostics.kt`, `renamedPathDiagnostics`: the warning `Path '/c/' is generated as 'empty' (class Empty): it is the member "" of the enum of the path parameter 'kind', and requests the path with an empty segment there.` And the guard: a node whose class or member has no name is an error, `Path '…' has no Kotlin name for its navigation member (class 'Path', member ''). Nothing can be generated for it; report this path.`, so `throwOnErrors` stops before files are written. The guard covers the classes and members of path nodes; the names of other generated classes are not checked by it.

Proof (run before the fix first: the golden test and the warning test failed with `NoSuchElementException: Char sequence is empty.`, the guard test with no error):

- `PathEnumEmptyValueSpec`, golden `client/path-enum-empty-value`: `/c/{kind}` (`empty`, `b`, `p`), `/order/{type}/{search}` (a segment below the empty one), `/d/{kind}` with `enum ["", "empty"]` (`empty` and `empty2`: the member declared first keeps the name). Its second test asserts the warnings; its third gives a parameter node the empty name by hand, which no document does any more, and asserts the error.
- `PathEnumEmptyValueRuntimeTest` (MockEngine): `c.empty.get()` requests `/c/`, `c.b.get()` requests `/c/B`, `order.empty.search("x").get()` requests `/order//x`, `d.empty2.get()` requests `/d/empty`.
- No other golden changed. The integration clients are regenerated without a change.
- brex.io [3c0f694afc91bc4ac5f6], generated and compiled on 2026-11-24: `compile exit 0`, two warnings (`/api/v1/company/{id}/`, `/api/v1/pepsanction/order/`).
- cpy.re:peertube [2f4c975ba6843b78308f] still stops in typed, before this is reached: `Form URL encoded body must be an object` (`issues/form-urlencoded-non-object-body.md`). Its `/api/v1/jobs/{state}` is the shape of `/c/{kind}`; not run on the document.

Stage: emit (the files are being written). 1 of 1,547 documents (brex.io, "KYC API Documentation"; it stopped in typed until `0af4488f`); 1 more has the construct and stops in typed first (cpy.re:peertube). A path parameter with a closed string enum is expanded into one step per member, a class named after the member's value. The member `""` gives a class with the empty name, and KotlinPoet throws `NoSuchElementException: Char sequence is empty.` when it writes the file. No diagnostic, no generated client. The document is valid as a schema; an empty value for a path parameter is at least unusual, see below.

Two fixed reports are next to this and did not cover it: `issues/path-literal-segment-not-a-kotlin-identifier.md` named literal segments without letters or digits (`-`, `*`) and the empty literal of a trailing slash (`slash`), and `issues/enum-empty-identifier.md` named the enum entry of `""` (`Empty`). A fixed-value step is neither a literal nor an enum entry.

## Reproducer

`<scratchpad>/repro/exposed/path-parameter-enum-empty-value.json`

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},
 "paths":{"/c/{kind}":{"get":{
   "parameters":[{"in":"path","name":"kind","required":true,"schema":{"type":"string","enum":["","B","P"]}}],
   "responses":{"204":{"description":"ok"}}}}}}
```

Observed (run 2026-11-23): parse, typed, render and diagnostics pass, `diagnostics: []`, emit fails. `api/T.kt` (the client class) is written, `api/C.kt` is created and left empty.

```
java.util.NoSuchElementException: Char sequence is empty.
	at kotlin.text.StringsKt___StringsKt.first(_Strings.kt:77)
	at com.squareup.kotlinpoet.UtilKt.escapeIfNotJavaIdentifier(Util.kt:357)
	at com.squareup.kotlinpoet.UtilKt.escapeIfNecessary(Util.kt:295)
	at com.squareup.kotlinpoet.CodeBlock$Builder.addArgument(CodeBlock.kt:354)
	at com.squareup.kotlinpoet.CodeWriter.emitCode(CodeWriter.kt:246)
	at com.squareup.kotlinpoet.TypeSpec.emit$kotlinpoet(TypeSpec.kt:189)
	at com.squareup.kotlinpoet.TypeSpec.emit$kotlinpoet(TypeSpec.kt:356)
	at com.squareup.kotlinpoet.FileSpec.writeTo(FileSpec.kt:129)
```

`TypeSpec.kt:189` writes the name of a class; one level of `TypeSpec.kt:356` is the nesting in `C` (four levels in brex.io: `Api.V1.Pepsanction.Order.<empty>`). The `unresolved reference 'C'` that `run.sh` prints afterwards is the compile of the half-written output, not a second defect.

Control, `<scratchpad>/repro/exposed/v-path-enum-control.json` (the same spec with `enum: ["B","P"]`): compiles.

```kotlin
public class C internal constructor(private val __client: HttpClient) {
  public val b: B = B(__client)
  public val p: P = P(__client)
  public class B ... { public class Get ... { public suspend operator fun invoke() { val response = __client.get("c/B") ... } } }
  public class P ... { public class Get ... { ... __client.get("c/P") ... } }
}
```

## What the spec says

`enum` may hold any value, `""` included (OAS 3.0.0 Schema Object; JSON Schema Validation §5.20). For the parameter: "If the parameter location is `"path"`, this property is REQUIRED and its value MUST be `true`" (Parameter Object, `required`), and `allowEmptyValue` is "valid only for `query` parameters". Nothing forbids the empty string as the value of a path parameter in 3.0; it produces `/c/`, a different path from `/c/B` by RFC 3986. cpy.re:peertube documents the member: `/api/v1/jobs/{state}`, "The state of the job ('' for for no filter)", so there the server takes the request with the empty segment.

The document is readable. By the project's rule it is accepted, with a warning where the generator has to choose a name.

## Root cause

Traced by reading; the control matches it.

1. `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/routes/Route.kt:455-468`, `expandFiniteEnumPathSegmentAt`: a path parameter that is a closed enum becomes one route per member, with `PathSegment.FixedValue(wireValue = wireValue, sourceName = segment.name)`. The member `""` is a route with `wireValue = ""`.
2. `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/PathParamUtils.kt:12`: the class of a fixed-value step is `wireValue.pathNameSource().toPascalCase()`, and its member (`:33`) is `name.pathNameSource().toParamName()`.
3. `PathParamUtils.kt:107-112`, `pathNameSource()`: a text without letter or digit is spelled character by character (`-` is `dash`). The empty text has no characters: the result is `""`. This is the decision that produces the empty name. A literal segment never reaches it empty, because `PathSegment.Literal.navigationName` (`:25-26`) is `name.ifEmpty { "slash" }`; a fixed value has no such fallback.
4. `uniqueNames()` (`PathParamUtils.kt:146-190`) takes the empty name as it is, and `TypeSpec.classBuilder("")` (`ClientRenderer.kt:168`) is accepted; KotlinPoet fails only when the file is written.

Read, not run: the request path of the empty member would be `c/` (`ParameterSerialization.kt:538`, the encoded wire value between the slashes).

## Correct final API

Open decision: what the member `""` of a path parameter generates.

1. A step like any other member, named `empty` (the enum entry of `""` is `Empty`), which requests the path with the empty segment, as the document says:

```kotlin
public class C internal constructor(private val __client: HttpClient) {
  public val empty: Empty = Empty(__client)   // GET c/
  public val b: B = B(__client)               // GET c/B
  public val p: P = P(__client)               // GET c/P
}
```

   A warning names the step. Before a further segment the request has an empty segment in the middle: brex.io `/api/v1/pepsanction/order/{type}/{search}` is `api/v1/pepsanction/order//{search}`.
2. The operations of the parent itself: `api.c.get()` requests `c/`. This reads well for the peertube shape ("no filter") and collides when the document also declares `/c` or `/c/`.
3. The member is left out with a warning, and the other members are generated.

Options 1 and 2 keep every request the document describes; option 3 drops one. In every option the files are written.

## Fix slice

- Renderer: a fixed-value step gets a name for the empty wire value (the decision above), from the same place that names literals without letters; `uniqueNames()` numbers it when `empty` is taken by a sibling (`/c/empty`).
- A guard for every generated class: an empty simple name is an error diagnostic with the path, not a crash while files are written.
- Typed or renderer: the warning.

## Proof

- Failing test first: golden `ClientSpec` case for the reproducer; a `PathParamUtils` test that no segment of any kind has an empty class or member name.
- Runtime: MockEngine on the generated API: the empty member requests `c/` (option 1 or 2), `b.get()` requests `c/B`.
- Integration tests: not checked for `github.json`, `openai.yaml`, `youtrack.json`; they generate, so they have no such member.

## Affected documents

- brex.io [3c0f694afc91bc4ac5f6] (KYC API Documentation): `/api/v1/pepsanction/order/{type}/{search}`, `type` = `enum ["", "B", "P"]`, and `/api/v1/company/{id}/{dataset}`, `dataset` = `enum ["", "mini", "master", "full", "refresh"]`. Emit fails in `api/Api.kt`. With `""` removed from the two path enums (`<scratchpad>/repro/exposed/full/brex-path-enum-patched.json`) the document generates and compiles (`compile exit 0`), so this is its only cause. Its query parameters `lang` have `""` too and are not affected.

Construct present, not reached:

- cpy.re:peertube [2f4c975ba6843b78308f]: `GET /api/v1/jobs/{state}`, `state` = `enum ["", "active", "completed", "failed", "waiting", "delayed"]`. Stops in typed (`issues/form-urlencoded-non-object-body.md`; re-run on 2026-11-23).

Total 1 failing on it, 2 with the construct, by a script scan of the census specs (a path parameter whose `enum` contains `""`; parameters behind a `$ref` into `components.parameters` are followed, others are not). Verified by running: the reproducer, the control, the full document and the patched document.
