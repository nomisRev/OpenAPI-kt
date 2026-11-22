# The default of an array parameter with inline enum items names the enum under the wrong class

**Status:** open
**Confirmed:** census 2026-11-14 (branch openapi-3.2-streaming)
**Stage:** compile
**Impact:** 2 of 1,547 documents (art19.com, anchore.io); neither has excluded errors. A third since `e1cbf0e7`:
twitter.com:current, whose first path segment `/2` is the class `` `2` `` while the default names its enum under
`_2` (`_2.DmConversations.With.ParticipantIdPath.DmEvents.EventTypes.MessageCreate`, 9 errors)
**Source spec valid:** yes — `default` on an array schema whose `items` is an inline enum (OAS 3.0.3 §4.7.24)

## Status on 2026-11-22

Still reproduces, on the reduced spec and in the census of 2026-11-22 (`exploration/build/census-2026-11-22-exact`, commit `5e51e36d`). No fix was attempted.

Documents that fail on it now: anchore.io [f390adab417855459aae] (its only error), art19.com [81a0d9abd056f6140cf9] (all 8 errors), shutterstock.com [78f9beaa8179a6b4b749] (2 of its 4 errors; the other 2 are `issues/form-body-inline-types-missing-next-to-json.md`), twitter.com:current [4c9053fecb61e923cb65] (9 errors).

New since the first report:

- shutterstock.com is a fourth document.
- twitter.com:current: the message says `_2` only because the first wrong name in the chain is reported. With a path that does not start with a digit the same default would fail on `EventTypes`. The `_2` spelling itself is the digit-leading variant of `issues/route-inline-type-owner-class-mismatch.md`; both must be fixed before the document compiles.
- art19.com does not declare an array default. It declares a scalar (`"default": "created_at"` on `type: array`), which is silently turned into a one-element list. See "Second finding" below; for art19 the source spec is not valid.

The reproducer file named below is gone with its scratchpad; the same spec is `<scratchpad>/repro/names-a/list-default-qualifier.json` and gives the same output on 2026-11-22. The line references under "Root cause" are the current ones.

## Symptom

```
ClassificationInclusions.kt:43:59: error: unresolved reference 'Sort'.
    sort: List<Sort>? = listOf(ClassificationInclusions.Sort.CreatedAt),
Summaries.kt:29:93: error: unresolved reference 'ImageStatus'.
    imageStatus: List<ImageStatus>? = listOf(Imagetags.ImageStatus.Active)
```

The parameter type is right (`Get.Sort`, declared in the operation class); only the default expression is wrong.

## Minimal reproducer

`/private/tmp/claude-501/-Users-simonvergauwen-Developer-OpenAPI-kt/a0df68b9-ccc6-4d18-981e-753c6b12368d/scratchpad/repro/inline-enum-list-default-qualifier.json`

```json
{"openapi":"3.0.3","info":{"title":"t","version":"1"},"paths":{"/inclusions":{"get":{
  "parameters":[{"in":"query","name":"sort","schema":{"type":"array","default":["created_at"],
     "items":{"type":"string","enum":["created_at","id"]}}}],
  "responses":{"204":{"description":"ok"}}}}}}
```

Observed:

```kotlin
public suspend operator fun invoke(sort: List<Sort>? = listOf(Inclusions.Sort.CreatedAt)) {   // enum is Inclusions.Get.Sort
Inclusions.kt:20:78: error: unresolved reference 'Sort'.
```

## Second finding: a scalar `default` on an array silently becomes a one-element list

Found on 2026-11-22 in art19.com (8 operations, `sort` = array of enum with `"default": "created_at"`). `<scratchpad>/repro/names-a/list-default-scalar.json`:

```json
{"openapi":"3.0.3","info":{"title":"t","version":"1"},"paths":{"/inclusions":{"get":{"parameters":[{"in":"query","name":"sort","schema":{"type":"array","default":"created_at","items":{"type":"string","enum":["created_at","id"]}}}],"responses":{"204":{"description":"ok"}}}}}}
```

Observed (run on 2026-11-22): all phases pass, `diagnostics: []`, and the output of the array form:

```kotlin
public suspend operator fun invoke(sort: List<Sort>? = listOf(Inclusions.Sort.CreatedAt)) {
Inclusions.kt:20:78: error: unresolved reference 'Sort'.
```

Traced by reading, consistent with the run: `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/transformers/Collection.kt:145`, `is JsonPrimitive -> Default.Value(listOf(default.content))`, without a warning. Once the qualifier is fixed this compiles and sends `sort=created_at` by default, for a default the document did not declare as a list.

Not valid: OAS 3.0.3 Schema Object, `default`: "Unlike JSON Schema, the value MUST conform to the defined type for the Schema Object defined at the same level", and a string is not an array. Readable-but-sloppy input: accept with a warning. Open decision: read the scalar as a one-element list (what happens now, then with a warning) or ignore it.

Control: a default on `items` is not lifted to the list. `<scratchpad>/repro/names-a/list-item-default.json` (`"items":{"type":"string","default":"created_at","enum":[...]}`, as shutterstock.com `/v2/images/search`) gives `invoke(sort: List<Sort>? = null)` and compiles.

## What the spec says

`default` is the value the server assumes when the parameter is absent; rendering it as the Kotlin default is our choice and must then type-check.

## Root cause

Traced. `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/ClientRendererOperations.kt:821-830` (`Route.Input.toParameterSpec`): a scalar inline enum parameter builds its default from `resolvedInlineParameterClassName` (line 822; the remapped class, `InlineParameterScope.kt:59-74`: the method class, or the path class when shared); everything else falls to `publicModel.defaultLiteral(config)` (line 829). For a collection that goes through `ObjectRenderer.kt:672` (`toListLiteral(inner, config)`) and ends in `CollectionRenderer.kt:45`:

```kotlin
is Model.Enum -> CodeBlock.of("%T.%L", context.toClassName(config), entryNames().nameOf(raw))
```

`context.toClassName` is the raw path context (`<Path>.<param>`, `TypeMapping.kt:76-104`), without the method class the type was moved to: a `RouteParam` adds only its own name (`TypeMapping.kt:96-100`). The type of the same parameter goes through `inlineParameterTypeName` (`InlineParameterScope.kt:77-96`), which remaps. Same family as `route-inline-type-owner-class-mismatch.md`: a path-context name used without the renderer's remap.

## Correct final API

```kotlin
public suspend operator fun invoke(sort: List<Sort>? = listOf(Sort.CreatedAt))
```

Open design point (applies to all parameter defaults): a Kotlin default equal to the spec default makes the client always send `sort=created_at`, where the spec only says the server assumes it. The most accurate client leaves the parameter out (`= null`) and documents the default in KDoc.

## Fix slice

- Renderer: pass the remapped enum class into the list literal (`toListLiteral` / `collectionEntryLiteral` take a class-name override), or resolve all path-context names through one mapping (see the owner-class report).
- Typed: warn when the `default` of an array schema is a scalar (`Collection.kt:145`), see "Second finding".

## Proof

- Failing test first: golden `ClientSpec` case of the reproducer, compiled.
- Integration tests: no array parameter with a default and inline enum items in `github.json` / `youtrack.json` (script). Not covered.

## Affected documents

On 2026-11-14: art19.com [81a0d9abd056f6140cf9], anchore.io [f390adab417855459aae]. Total 2.

On 2026-11-22, each verified in its generated source and spec:

- anchore.io [f390adab417855459aae]: `GET /summaries/imagetags`, `image_status` = array, `default: ["active"]`, items enum. `listOf(Imagetags.ImageStatus.Active)`, the enum is `Summaries.Imagetags.Get.ImageStatus`. Its only error.
- art19.com [81a0d9abd056f6140cf9]: 8 operations, `sort` = array of enum with a scalar default (`"default": "created_at"`). All 8 errors. See "Second finding".
- shutterstock.com [78f9beaa8179a6b4b749]: `GET /v2/cv/similar/images` and `/videos`, `license` array with `default: ["commercial"]` (`V2.kt:2198` and `2279`: `listOf(Images.License.Commercial)`). 2 of its 4 errors.
- twitter.com:current [4c9053fecb61e923cb65]: `event_types` on three `dm_events` operations, 9 errors (3 entries x 3). The qualifier is `_2.DmConversations.With.ParticipantIdPath.DmEvents.EventTypes`; the enum is in `` `2`.….DmEvents.Get.EventTypes ``.

Total 4.
