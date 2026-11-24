# Two inline parameter types of one name, each shared by two operations of a path, are both declared in the path class

Found 2026-11-23 (census `exploration/build/census-2026-11-22-fixes`, at `065d42f1`; re-run at `8383c7f1`).

**Status:** fixed in `5effa13a` (2026-11-24): the operations of a path whose parameter type differs in `default` only share one type; atlassian.com:jira compiles

## Built on 2026-11-24 (`5effa13a`)

Decided by the owner on 2026-11-24: the operations of a path whose inline parameter type differs in `default` only share one type, and the default stays on each `invoke` (`get(mode: Mode? = Mode.Live)`, `put(mode: Mode? = null)`). For two shared groups that really differ (not in the corpus), option 1 of "Correct final API": the first group keeps the class of the path and the name, each later group is declared per operation.

Built, in `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/InlineParameterScope.kt`:

- `sharingKey()` compares the model without its `default` (of an enum or a union; the `default` of the properties of an inline object stays, it is part of the declared class).
- `sharedInlineParameterModels()` returns one shared group per type name, the first in the order of the methods (`delete`, `get`, `post`, `put`). The keys of the later groups are not shared, so `routeSpecificInlineParameterModels` declares them in the class of each operation and `inlineParameterClassName` refers to them there: declarations and references answer from the one list. The class of the client (operations on `/`) and the holders of an enum path parameter use the same function.

A side effect that is intended: two operations with the default and a third without (the variant `v-shared-parameter-enum-default-one-without.json`) now share the one `Mode`; the third declared an equal `Put.Mode` again.

Proof (the golden was generated before the fix first: two `enum class Mode` in `P`, `Differ` and `Api`, and the runtime test did not compile against it):

- `SharedParameterDefaultSpec`, golden `client/shared-parameter-default`: `/p` and `/` (four operations, two with the default) declare one `Mode`; `/one` (two with, one without) one `Mode`; `/differ` (`enum [a, b]` on `get` and `post`, `enum [c, d]` on `delete` and `put`) declares `Differ.Mode` with `c` and `d`, `Differ.Get.Mode` and `Differ.Post.Mode` with `a` and `b`.
- `SharedParameterDefaultRuntimeTest` (MockEngine): `p.get()` requests `/p?mode=live`, `p.put()` requests `/p`, `p.put(mode = P.Mode.Draft)` requests `/p?mode=draft`, the same on `/`; `differ.delete(mode = Differ.Mode.C)`, `differ.get(mode = Differ.Get.Mode.A)` and `differ.post(mode = Differ.Post.Mode.B)` are each typed with their own enum and send their member.
- No other golden changed. The integration clients (`github`, `openai`, `youtrack`, `example-roundtrip`) are regenerated without a change.
- atlassian.com:jira [ae2b609d3d04e763ffcb], generated and compiled on 2026-11-24: `compile exit 0`.

Not done: the names of two parameters whose names differ and give one type name (`foo-bar` and `foo_bar`, both shared) follow the same rule (the first keeps the class of the path), which is not tested.

Stage: compile. 1 of 1,547 documents (atlassian.com:jira; it was stopped by an error diagnostic until `347f754e`). A query, header or cookie parameter with an inline enum that two operations of one path declare identically is declared once, in the class of the path. When the operations of the path declare the parameter in two ways, and each way is used by at least two operations, both are declared there, under the one name the parameter gives them: `conflicting declarations`. In the document the two ways differ only by `default`. The document is valid.

## Reproducer

`<scratchpad>/repro/exposed/shared-parameter-enum-default-differs.json`

```json
{"openapi":"3.0.1","info":{"title":"t","version":"1"},
 "paths":{"/p":{
   "get":{"parameters":[{"in":"query","name":"mode","schema":{"type":"string","enum":["live","draft"],"default":"live"}}],
          "responses":{"204":{"description":"ok"}}},
   "post":{"parameters":[{"in":"query","name":"mode","schema":{"type":"string","enum":["live","draft"],"default":"live"}}],
          "responses":{"204":{"description":"ok"}}},
   "delete":{"parameters":[{"in":"query","name":"mode","schema":{"type":"string","enum":["live","draft"]}}],
          "responses":{"204":{"description":"ok"}}},
   "put":{"parameters":[{"in":"query","name":"mode","schema":{"type":"string","enum":["live","draft"]}}],
          "responses":{"204":{"description":"ok"}}}}}}
```

Observed (run 2026-11-23): all phases pass, `diagnostics: []`, `compile exit 1`.

```kotlin
public class P internal constructor(private val __client: HttpClient) {
  public val delete: Delete = Delete(__client)
  public val `get`: Get = Get(__client)
  public val post: Post = Post(__client)
  public val put: Put = Put(__client)

  @Serializable
  public enum class Mode(public val `value`: String) { @SerialName("live") Live("live"), @SerialName("draft") Draft("draft"), ; }

  @Serializable
  public enum class Mode(public val `value`: String) { @SerialName("live") Live("live"), @SerialName("draft") Draft("draft"), ; }

  public class Delete ... { public suspend operator fun invoke(mode: Mode? = null) ... }
  public class Get ...    { public suspend operator fun invoke(mode: Mode? = Mode.Live) ... }
  public class Post ...   { public suspend operator fun invoke(mode: Mode? = Mode.Live) ... }
  public class Put ...    { public suspend operator fun invoke(mode: Mode? = null) ... }
}
```

```
api/P.kt:26:21: error: conflicting declarations:
api/P.kt:37:21: error: conflicting declarations:
```

Variants, run on 2026-11-23:

- `<scratchpad>/repro/exposed/v-shared-parameter-enum-values-differ.json`: `get` and `post` declare `mode` as `enum [a, b]`, `put` and `delete` as `enum [c, d]`, no default. The same two errors; the two `Mode` enums differ, and all four `invoke` say `mode: Mode?`. A fix that only removes the second declaration would type `put` and `delete` with the wrong enum.
- `<scratchpad>/repro/exposed/v-shared-parameter-enum-default-one-without.json`: two operations with the default, one without. Compiles: `P.Mode` for the two, `Put.Mode` (an equal enum, declared again) for the third.
- Two operations, one with the default and one without (the first spec tried): compiles, each operation declares its own `Mode`.

## What the spec says

Each operation has its own list of parameters, and a parameter's schema is a plain Schema Object (OAS 3.0.1 §4.7.10 Operation Object, §4.7.12 Parameter Object). Two operations may give a parameter of one name different schemas; `default` is an annotation of the schema and does not change which values it allows.

## Root cause

Traced by reading; the variants match it.

1. `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/InlineParameterScope.kt:22-23`: `sharingKey()` of an inline parameter model is its name and the whole model as JSON (with `encodeDefaults`; only the HTTP method in the naming context is blanked). The model holds the default, so `mode` with `default: live` and `mode` without are two keys. Different members are two keys as well.
2. `InlineParameterScope.kt:34-50`, `sharedInlineParameterModels()`: every key that at least two operations of the path have is shared. Keys are never compared by the name they will be declared under.
3. `ClientRenderer.kt:179-190` (a path class; `:121-132` is the same code for the class of the client): each shared model is declared with `toInlineParameterTypeSpec(config, className, inline.simpleName)`, and `simpleName` is `name.toPascalCase()` (`InlineParameterScope.kt:15-16`). Two keys with one parameter name are two types named `Mode` in one class.
4. The references agree with the declarations: `inlineParameterClassName` (`InlineParameterScope.kt:59-74`) sends a shared key to `pathClassName.nestedClass(name.toPascalCase())`, so both groups refer to `P.Mode`.

Not traced: whether the description of a parameter is part of the model that is compared. In atlassian.com:jira the four descriptions differ in pairs other than the default does (`get` and `post` say `*live*`, `delete` and `put` say `` `live` ``; `get` differs from all), and the enums are grouped by default, so it is not.

## Correct final API

The default is a property of the argument, not of the type: one enum for the four operations, and the default where it is declared.

```kotlin
public class P internal constructor(private val __client: HttpClient) {
  @Serializable
  public enum class Mode(public val `value`: String) { @SerialName("live") Live("live"), @SerialName("draft") Draft("draft") }

  public class Get ...    { public suspend operator fun invoke(mode: Mode? = Mode.Live) }
  public class Post ...   { public suspend operator fun invoke(mode: Mode? = Mode.Live) }
  public class Delete ... { public suspend operator fun invoke(mode: Mode? = null) }
  public class Put ...    { public suspend operator fun invoke(mode: Mode? = null) }
}
```

Wire: unchanged. `get()` sends `?mode=live`, `put()` sends no `mode`, `put(mode = Mode.Draft)` sends `?mode=draft`.

Open decision: what two shared groups that really differ (`enum [a, b]` for two operations, `enum [c, d]` for two others) are named. Options: (1) the first group keeps the path class and the name, every later group is declared per operation (`Put.Mode`, `Delete.Mode`), as an unshared parameter is today; (2) both stay in the path class and the later one is numbered (`Mode2`) with a warning, as colliding path segments and properties are; (3) parameter types are never hoisted when the operations of a path disagree on the parameter. Not seen in the corpus.

## Fix slice

- Renderer: compare inline parameter types without their default (and without what else does not change the declared type) when deciding what is shared, so the four operations share one `Mode`; the default stays on each `invoke`.
- Allocate the names of the shared types of one class: no two shared keys may be declared under one simple name (the decision above says what the second one becomes). `inlineParameterClassName` has to answer from the same table.
- The same code runs for the class of the client (`ClientRenderer.kt:121-132`), for operations on `/`.

## Proof

- Failing test first: golden `ClientSpec` cases for the reproducer and the values-differ variant; the second asserts that `put` is typed with the enum that has `c` and `d`.
- Runtime: MockEngine on the generated API: `get()` requests `p?mode=live`, `put()` requests `p`, `put(mode = P.Mode.Draft)` requests `p?mode=draft`.
- Integration tests: not checked for `github.json`, `openai.yaml`, `youtrack.json`; they compile, so they do not have two shared groups of one name.

## Affected documents

- atlassian.com:jira [ae2b609d3d04e763ffcb]: `/rest/api/3/workflow/transitions/{transitionId}/properties`, query parameter `workflowMode`, `enum [live, draft]`: `get` and `post` with `default: live`, `delete` and `put` without. `api/Rest.kt:21827` and `:21838`, two `enum class WorkflowMode` in `Properties`. Its only two errors (full run on 2026-11-23).

Total 1. A script scan of the census specs (per path, a query, header or cookie parameter with an inline enum, an inline array of an enum or an inline object, in two shapes that each occur in two or more operations; descriptions, examples and extensions ignored) finds no other document. The scan does not resolve parameters behind a `$ref` into `paths`. Verified by running: the reproducer, the three variants and the full document.
