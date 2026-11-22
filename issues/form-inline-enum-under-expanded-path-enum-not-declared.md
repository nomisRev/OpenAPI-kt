# An inline enum form field under a path whose enum parameter is expanded refers to a class that is never generated

**Status:** open. Found 2026-11-19 while testing enums of mixed JSON values.
**Confirmed:** 2026-11-19 by the subagent that found it, with a plain `type: string` path enum; not reproduced
again since, and no golden pins it (the golden that hit it was changed to put the form body on another path).
**Stage:** compile
**Impact:** not counted in the corpus.
**Source spec valid:** yes.

## Status on 2026-11-22

Still reproduces (run on 2026-11-22, see "Minimal reproducer"). This report is the "fixed value" variant of `issues/route-inline-type-owner-class-mismatch.md`, reached through the form-field call site; the root cause below is that report's. Commit `956639e0` fixed the renamed-sibling variant of that report only and does not reach this one.

Documents that fail on it now, counted under the owner-class report: nexmo.com:sms [bcfcb4ef5ade4419f405] and nexmo.com:verify [2671bf329d55eec20c0b] (form fields with an inline enum under `/{format}`, `format` enum `[json, xml]`). openbankingproject.ch [8770f51323b0ffb06158] is the same cause through the JSON/XML body call site.

Open decision: keep this report as a pointer or close it as a duplicate of the owner-class report.

## Symptom

A path parameter that is an enum is generated as one class per member (`sms.fast`, `sms._1`). When an operation on
that path has a form body with an inline enum field, the generated code refers to the enum as
`Sms.ModePath.Post.Body.Flag`, while the class is declared under each member class (`Sms.Fast.Post.Body.Flag`):
`Unresolved reference`.

## Minimal reproducer

`<scratchpad>/repro/names-b/route-inline-type-owner-fixed-value.json`

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},
 "paths":{"/{format}":{"post":{
   "parameters":[{"name":"format","in":"path","required":true,"schema":{"type":"string","enum":["json","xml"]}}],
   "requestBody":{"required":true,"content":{"application/x-www-form-urlencoded":{"schema":{"type":"object","properties":{"type":{"type":"string","enum":["text","binary"]}}}}}},
   "responses":{"200":{"description":"ok"}}}}}}
```

Observed (run on 2026-11-22): all phases pass, `diagnostics: []`, `compile exit 1`.

```
api/Json.kt:23:46: error: unresolved reference 'FormatPath'.
api/Json.kt:28:33: error: unresolved reference 'value' on receiver of type 'Any'.
api/Xml.kt:23:46: error: unresolved reference 'FormatPath'.
api/Xml.kt:28:33: error: unresolved reference 'value' on receiver of type 'Any'.
```

Generated: `invoke(type: FormatPath.Post.Body.Type? = null)` in `Json.Post` and in `Xml.Post`; the enum is declared as `Json.Post.Body.Type` and `Xml.Post.Body.Type`. Control: the same spec with `application/json` compiles (`route-inline-type-owner-fixed-value.control-json-body.json`).

## Root cause

Traced by reading; the behaviour is verified by running. It is the expanded-enum ("fixed value") variant of `issues/route-inline-type-owner-class-mismatch.md`:

1. `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/routes/Route.kt:50-52` expands a path parameter that is a closed enum into one route per value after the route was built: `expandFiniteEnumPathSegmentAt` (`Route.kt:417-447`) calls `replacePathSegment` (`Route.kt:513-528`), which replaces `Route.segments[index]` by `PathSegment.FixedValue` and removes the path parameter. It does not touch the `NamingContext.Path(segments, method)` already stored in the models of the body, which still holds `PathSegment.Parameter("format")`.
2. `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/TypeMapping.kt:76-104` (`NamingContext.toClassName`) names a path context from its own segments: `Parameter` -> `FormatPath`. The lookup added by `956639e0`, `config.pathClassNames[root.segments.pathClassKey() to root.method.value]` (`TypeMapping.kt:79`), misses: the map is filled from the expanded routes (`RenderConfig.kt:101-113`, key `json` / `xml`), the context asks with `{format}`.
3. Form and multipart fields use that name unremapped: `ClientRendererOperations.kt:880-896` (`formData.type.toTypeName(config)`). The declaration is under the real method class: `ClientRendererRequestBody.kt:640-657` (`ownerClassName.nestedClass("Body")`). Query/header parameters are remapped (`InlineParameterScope.kt:79-96`) and a JSON body is `methodClassName.nestedClass("Body")`, which is why the control compiles.

## Correct final API

The one proposed in `issues/route-inline-type-owner-class-mismatch.md`: the reference is the class the type is declared in, `Json.Post.Body.Type` in `Json.Post` and `Xml.Post.Body.Type` in `Xml.Post` (or one shared type for both values, the open decision of that report). Wire unchanged.
