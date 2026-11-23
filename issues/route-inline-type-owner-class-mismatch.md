# Inline operation types are named after the raw path, not after the class the path was rendered as

**Status:** open
**Confirmed:** census 2026-11-14 (branch openapi-3.2-streaming)
**Stage:** compile
**Impact:** 6 of 1,547 documents (nexmo.com:verify, nexmo.com:sms, openbankingproject.ch, nexmo.com:messages-olympus, smart-me.com, nordigen.com). Only messages-olympus also has excluded errors (5 `conflicting declarations`).
**Source spec valid:** yes — enum path parameters, the path `/`, trailing slashes and paths differing by case are all legal (OAS 3.0.3 §4.7.8 Paths Object, §4.7.12 Parameter Object).



## Trailing slash, `Root` and the enum path parameter fixed on 2026-11-23 (`54dcbb9d`)

Decided by the project owner, closing the open decision on the copies per value.

- A path that ends in a slash, and `/`: the reference names the class the tree has (`Company.Post.Body`, `Api.Post.Body`); the `pathClassNames` entry is trusted (`NamingContext.toClassName`, `TypeMapping.kt`). With `/orders` next to `/orders/` the slash stays a class.
- An enum path parameter: the types of its operations are declared once, in an `object` holder named after the parameter without `Path`, at the place of its step (`V1.Service.Post.Body`, `Format.Post.Body.Type`, `V2.PaymentService.PaymentProduct.Post.Body`), and every value step refers to them (`PathTypeOwners.kt`). The sealed `Response` and `RequestType` of the operation are in the holder too: every nested type of an operation is named through one owner. A holder name taken by a sibling step, an operation of the parent or the root class is numbered (`Service2`) with a warning. For a union parameter with an enum case (`oneOf[enum[me, all], integer]`) the step of the other case refers to the holder as well.

Proved by `TrailingSlashPathOwnerSpec` and `ExpandedPathParameterTypesSpec` (goldens `client/trailing-slash-path-owner`, `client/expanded-path-parameter-types`) and their MockEngine tests: one body value is built once and sent through two value steps. Three existing goldens moved their enums into the holder (`enum-typed-parameters/Meters.kt`, `json-primitive-enum/Sends.kt`, `mixed-enum-parameter/Sms.kt`). The committed GitHub client changes in `Orgs.kt`, `User.kt` and `Users.kt` (2,592 lines removed, 885 added): the types of its package operations were declared once per package type.

magento.com, nexmo.com:sms and nexmo.com:verify compile. openbankingproject.ch has no `PaymentServicePath` left and fails on `issues/several-media-types-inline-body-not-declared.md`; remove.bg on `issues/form-body-inline-types-missing-next-to-json.md`; nordigen.com on `issues/multipart-field-required-nullable.md`.

Left open: a pointer reference into an operation with several enum values is still a copy, and one into its response body still throws "declared by several operations", although there is now one class; a first-segment holder (`Format`) is a top-level class of the client package and is not checked against a model of that name when both packages are one; the warning for a numbered holder is emitted even when the holder has no types and is not generated.

## Digit-leading segment fixed on 2026-11-23 (`b28a93b2`)

Decided by the project owner: a first step that starts with a digit is declared as `_20100401`, the name its member and the references already use (`toPathClassName`, `PathParamUtils.kt`). A digit-leading step below another keeps its back-ticked name, because `_2` is the member of its parent there and a nested class of that name would conflict; the references now use the declared name. Proved by `DigitLeadingPathSegmentSpec` (golden `client/digit-leading-path-segment`) and `DigitLeadingPathSegmentRuntimeTest`. twilio.com:api compiles; twitter.com:current has no unresolved `_2` left and fails on `issues/inline-enum-list-default-qualifier.md`. The other variants of this report (trailing slash, expanded enum path value, `Root`) are open.

## Status on 2026-11-22

Still reproduces in the census of 2026-11-22 (`exploration/build/census-2026-11-22-exact`, commit `5e51e36d`), in three of the four original variants and in one new one.

What the earlier fix missed: commit `956639e0` added `RenderConfig.pathClassNames` (`RenderConfig.kt:101-113`), the real classes by (path template, method), and `NamingContext.toClassName` consults it (`TypeMapping.kt:79-81`). That fixed the sibling-suffix variant (`Folder2`) only. Each other variant escapes the lookup at a different line, see "Root cause". `issues/README.md` already records the `Slash` case of magento.com as left open by `dfc4cf2d`/`956639e0`.

| variant | 2026-11-22 | documents that fail on it now |
|---|---|---|
| suffix (`Folder2`) | fixed by `956639e0`: the reproducer compiles, with a warning for the renamed path | none |
| fixed value (expanded enum path parameter) | still fails | openbankingproject.ch [8770f51323b0ffb06158], nexmo.com:sms [bcfcb4ef5ade4419f405], nexmo.com:verify [2671bf329d55eec20c0b] |
| `Slash` (trailing slash without a sibling) | still fails | magento.com [34738c96ee9fb71d2a3d] |
| `Root` (path `/`) | still fails, on the reproducer and on the control `<scratchpad>/repro/names-a/check-root-two-media.json`; no document of the census is attributed to it | none |
| digit-leading segment (new) | fails | twilio.com:api [f0e54236ad942ccb7854], twitter.com:current [4c9053fecb61e923cb65] |

The four original reproducer files are gone with their scratchpad. They were rebuilt from the table and the JSON under "Minimal reproducer" and run on 2026-11-22: `fixed`, `root` and `slash` give the errors quoted there, `suffix` compiles.

Corrections to the first report:

- nexmo.com:messages-olympus [9072255cb991c6d55be2] was listed under `Root`. Its message does contain `Root` (`invoke(body: Root.Post.Body.MMS)`), but the path `/` is not its cause: a case of an overloaded body that is itself a union is declared as `Post.MMS` and referenced through the unremapped context name. The reduced spec of that defect is on `/query` and fails the same way (`unresolved reference 'Body'`), and a remap would replace the whole name. It is a different defect, reported separately as `issues/overloaded-body-union-case-not-remapped.md`. (That the path plays no part for this document is inferred from the reduced spec failing on another path.)
- nordigen.com [e7bb45654e2703c425cc] no longer shows the `Slash` error; its only error is `issues/multipart-field-required-nullable.md`. Why the document stopped showing it while the rebuilt `slash` reproducer still fails was not investigated.
- smart-me.com [e3426242c60b04dcddba] no longer fails on the suffix variant; it now fails on `issues/form-body-inline-types-missing-next-to-json.md`.
- `issues/form-inline-enum-under-expanded-path-enum-not-declared.md` is the fixed-value variant of this report, through the form-field call site.

The line references under "Root cause" are the current ones.

## Symptom

A type declared inside an operation (form field enum, inline JSON body, union case) is referenced through a class chain that does not exist:

```
nexmo verify   : unresolved reference 'FormatPath'          cmd: Control.FormatPath.Post.Body.Cmd
openbanking    : unresolved reference 'PaymentServicePath'  body: V1.PaymentServicePath.PaymentProductPath.Post.Body
nexmo messages : unresolved reference 'Root'                invoke(body: Root.Post.Body.MMS)
nordigen       : unresolved reference 'Slash'               type: Creditors.Slash.Post.Body.Type?
smart-me       : unresolved reference 'Settings'            folderType: Folder.Settings.IdPath.Post.Body.FolderType?
```

plus the cascades `unresolved reference 'value' on receiver of type 'Any'` and `cannot infer type for type parameter 'T'` (`setBody` of an unresolved type).

Seen on 2026-11-22:

```
magento        : unresolved reference 'Slash'               body: Company.Slash.Post.Body? = null
openbanking    : unresolved reference 'PaymentServicePath'  body: V1.PaymentServicePath.PaymentProductPath.Post.Body
nexmo sms      : unresolved reference 'FormatPath'          messageClass: FormatPath.Post.Body.MessageClass?
nexmo verify   : unresolved reference 'FormatPath'          cmd: Control.FormatPath.Post.Body.Cmd
twilio api     : unresolved reference '_20100401'           _20100401.Accounts.AccountSidPath.….Post.Body.<Enum>
twitter        : unresolved reference '_2'                  (wrong for a second reason too, see issues/inline-enum-list-default-qualifier.md)
```

## Minimal reproducer

Four variants, same operation (a form body with one inline enum field), under `/private/tmp/claude-501/-Users-simonvergauwen-Developer-OpenAPI-kt/a0df68b9-ccc6-4d18-981e-753c6b12368d/scratchpad/repro/`:

| file | path | rendered class | reference emitted |
|---|---|---|---|
| `route-inline-type-owner-fixed.json` | `/verify/{format}`, `format` enum `[json, xml]` | `Verify.Json.Post`, `Verify.Xml.Post` | `Verify.FormatPath.Post.Body.Type` |
| `route-inline-type-owner-root.json` | `/` | `T.Post` (the API class) | `Root.Post.Body.Type` |
| `route-inline-type-owner-slash.json` | `/creditors/` | `Creditors.Post` | `Creditors.Slash.Post.Body.Type` |
| `route-inline-type-owner-suffix.json` | `/folder/{id}` + `/Folder/settings` | `Folder2.Settings.Post` | `Folder.Settings.Post.Body.Type` |

```json
{"openapi":"3.0.3","info":{"title":"t","version":"1"},"paths":{"/verify/{format}":{
  "parameters":[{"name":"format","in":"path","required":true,"schema":{"type":"string","enum":["json","xml"]}}],
  "post":{"requestBody":{"required":true,"content":{"application/x-www-form-urlencoded":{"schema":{"type":"object","properties":{"type":{"type":"string","enum":["a","b"]}}}}}},
          "responses":{"204":{"description":"ok"}}}}}}
```

Observed for `fixed` (the other three are analogous, each exits kotlinc with 1):

```kotlin
public class Verify { public class Json { public class Post {
  public suspend operator fun invoke(type: Verify.FormatPath.Post.Body.Type? = null) { ... }
  public object Body { public enum class Type ... }   // the type is here: Verify.Json.Post.Body.Type
}}}
Verify.kt:30:55: error: unresolved reference 'FormatPath'.
Verify.kt:35:35: error: unresolved reference 'value' on receiver of type 'Any'.
```

## Variants found on 2026-11-22

All run on 2026-11-22; for each, all phases pass, `diagnostics: []`, `compile exit 1`. Specs under `<scratchpad>/repro/names-a/` and `<scratchpad>/repro/names-b/`.

### Trailing slash, body with two media types (magento.com)

`path-class-trailing-slash.json`

```json
{"openapi":"3.0.3","info":{"title":"t","version":"1"},"paths":{"/company/":{"post":{"requestBody":{"content":{"application/json":{"schema":{"type":"object","properties":{"a":{"type":"string"}}}},"application/xml":{"schema":{"type":"object","properties":{"a":{"type":"string"}}}}}},"responses":{"204":{"description":"ok"}}}}}}
```

```kotlin
public class Company { public class Post {
  public suspend operator fun invoke(body: Company.Slash.Post.Body? = null, requestType: RequestType) { ... }
  public data class Body(...)                         // the type is here: Company.Post.Body
}}
api/Company.kt:23:54: error: unresolved reference 'Slash'.
api/Company.kt:25:15: error: cannot infer type for type parameter 'T'. Specify it explicitly.
api/Company.kt:25:15: error: candidate 'fun <T, R> T.let(block: (T) -> R): R' is inapplicable because of a receiver type mismatch.
```

Controls: the same body on `/company` compiles (`plain-two-media-body.json`); with one media type on `/company/` it compiles; with `/company` and `/company/` both present it compiles (`check-slash-with-sibling.json`: the slash is then a real node `Company.Slash`). The original `slash` reproducer (one form body with an inline enum field) still fails too.

### Expanded enum path parameter, body with two media types (openbankingproject.ch)

`path-class-expanded-enum-parameter.json`

```json
{"openapi":"3.0.3","info":{"title":"t","version":"1"},"paths":{"/v1/{service}":{"post":{"parameters":[{"name":"service","in":"path","required":true,"schema":{"type":"string","enum":["payments","bulk"]}}],"requestBody":{"required":true,"content":{"application/json":{"schema":{"type":"object","properties":{"a":{"type":"string"}}}},"application/xml":{"schema":{"type":"object","properties":{"a":{"type":"string"}}}}}},"responses":{"204":{"description":"ok"}}}}}}
```

```kotlin
public class V1 { public class Payments { public class Post {
  public suspend operator fun invoke(body: V1.ServicePath.Post.Body, requestType: RequestType) { ... }
  public data class Body(...)                         // V1.Payments.Post.Body; the same again in V1.Bulk.Post
}}}
api/V1.kt:30:51: error: unresolved reference 'ServicePath'.
api/V1.kt:33:11: error: cannot infer type for type parameter 'T'. Specify it explicitly.
api/V1.kt:63:51: error: unresolved reference 'ServicePath'.
api/V1.kt:66:11: error: cannot infer type for type parameter 'T'. Specify it explicitly.
```

With one media type this spec compiles.

### Expanded enum path parameter as the first segment, form field (nexmo.com:sms, nexmo.com:verify)

`route-inline-type-owner-fixed-value.json`. The same as the `fixed` reproducer above without the literal segment in front.

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},
 "paths":{"/{format}":{"post":{
   "parameters":[{"name":"format","in":"path","required":true,"schema":{"type":"string","enum":["json","xml"]}}],
   "requestBody":{"required":true,"content":{"application/x-www-form-urlencoded":{"schema":{"type":"object","properties":{"type":{"type":"string","enum":["text","binary"]}}}}}},
   "responses":{"200":{"description":"ok"}}}}}}
```

```kotlin
public class Json { public class Post {
  public suspend operator fun invoke(type: FormatPath.Post.Body.Type? = null) { ... }
  public object Body { public enum class Type ... }   // Json.Post.Body.Type
}}
api/Json.kt:23:46: error: unresolved reference 'FormatPath'.
api/Json.kt:28:33: error: unresolved reference 'value' on receiver of type 'Any'.
api/Xml.kt:23:46: error: unresolved reference 'FormatPath'.
api/Xml.kt:28:33: error: unresolved reference 'value' on receiver of type 'Any'.
```

Control: the same spec with `application/json` compiles (`route-inline-type-owner-fixed-value.control-json-body.json`).

### Path segment that starts with a digit (twilio.com:api, twitter.com:current) — new

`path-class-digit-leading-segment.json`

```json
{"openapi":"3.0.3","info":{"title":"t","version":"1"},"paths":{"/2010-04-01/Apps":{"post":{"requestBody":{"content":{"application/x-www-form-urlencoded":{"schema":{"type":"object","properties":{"Method":{"type":"string","enum":["GET","POST"]}}}}}},"responses":{"204":{"description":"ok"}}}}}}
```

```kotlin
public class `20100401` { public class Apps { public class Post {
  public suspend operator fun invoke(method: _20100401.Apps.Post.Body.Method? = null) { ... }
  public object Body { public enum class Method ... } // `20100401`.Apps.Post.Body.Method
}}}
api/20100401.kt:31:50: error: unresolved reference '_20100401'.
```

Only the first name of the chain is wrong. Control: `check-digit-two-media.json` (`/2/company`, JSON + XML inline body) fails the same way through the body call site: `unresolved reference '_2'`.

### `Root` with two media types — control

`check-root-two-media.json`: the body of the trailing-slash variant on the path `/`.

```
api/T.kt:50:46: error: unresolved reference 'Root'.        invoke(body: Root.Post.Body? = null, requestType: RequestType)
api/T.kt:52:15: error: cannot infer type for type parameter 'T'. Specify it explicitly.
```

So the `Root` variant is real, although the one document listed under it has another cause.

## What the spec says

Nothing special: these are ordinary paths. The class tree is our own naming decision, so every reference must follow it.

## Root cause

Traced. `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/TypeMapping.kt:76-104` turns a `NamingContext.Path` into a `ClassName` on its own: `root.segments.flatMap(PathSegment::toSteps).map { it.segment.routeSegmentSimpleName() }` (line 77), replaced by the `pathClassNames` entry when there is one of the same size (lines 79-80, since `956639e0`), `.ifEmpty { listOf("Root") }` (line 81) + method + `Body`/`Response`. The rendered tree is named elsewhere and differs in five ways:

- an enum path parameter is expanded into `PathSegment.FixedValue` nodes (`expandFiniteEnumPathSegmentAt`, `typed/.../routes/Route.kt:417-447`, called from `Route.kt:50-52`), classes `Json`/`Xml`, while the context still holds `Parameter("format")` -> `FormatPath`. The body model is built before the expansion, under `NamingContext.path(segments, method).nest(RouteBody)` (`typed/.../routes/RequestBody.kt:94,119,143`); `replacePathSegment` (`Route.kt:513-528`) replaces `segments[index]` and leaves every model's context as it was. `RenderConfig.kt:108` keys `pathClassNames` by the expanded route (`pathClassKey()` of a `FixedValue` is its wire value: `v1/payments`), while `TypeMapping.kt:79` looks up the context's key (`v1/{service}`): no entry, and line 81 falls back to `routeSegmentSimpleName()` of the parameter. (The key mismatch is read from `pathClassKey()` and `replacePathSegment`, not observed at runtime.)
- `/` has no segments: operations live on the API class, `Root` does not exist;
- a trailing-slash segment is a node of its own only next to the same path without it (`typed/.../ApiTree.kt:71-72`, `resourceSegments()` drops empty literals unless two paths share the rest; `navigationName` = `slash`, `PathParamUtils.kt:26-27`; since ca63f057); otherwise there is no `Slash` class. The route keeps the empty literal in `segments`, so `segmentNames` is `[Company, Slash]` while `pathClassNames` holds `[Company]`: the size check on `TypeMapping.kt:80` rejects the real classes because they are one shorter, and line 81 falls back to the names with `Slash`. (That line 80 is the rejecting step is read, not stepped through.)
- siblings with one Kotlin name are suffixed (`uniqueNames()`, `PathParamUtils.kt:146-190`, since c6c9a76d): `Folder2`, but the context says `Folder`. This is the one difference `pathClassNames` repairs;
- a segment that starts with a digit has two namers. The declaration uses `PathNodeName.simpleName` = `routeSegmentSimpleName()` (`PathParamUtils.kt:9-15`: `"2010-04-01".pathNameSource().toPascalCase()` = `20100401`), passed to `TypeSpec.classBuilder(className.simpleName)` (`ClientRenderer.kt:143`); KotlinPoet writes a name that starts with a digit in back-ticks. The reference goes through `className()` (`TypeMapping.kt:121-124`), which maps every name through `sanitizeSimpleName` (`TypeMapping.kt:126-129`: `_` prefix for a leading digit), so the same segment is `_20100401`. This happens whether or not `pathClassNames` has an entry, because the looked-up names are sanitised too.

Call sites that know the real `methodClassName` remap (`InlineParameterScope.kt:79-96` for query/header parameters, `methodClassName.nestedClass("Body")` at `ClientRendererOperations.kt:853` and `:867`), which is why most operations compile. The ones that use `toTypeName(config)` unremapped leak the raw name: form and multipart fields (`ClientRendererOperations.kt:882,894`), JSON/XML bodies when `usesNestedBodyType` is false (`ClientRendererOperations.kt:855,869`; `ClientRendererOperations.kt:249` and `:299` pass `false` for every operation with more than one body media type; openbanking, magento), and list defaults (`CollectionRenderer.kt:45`). The declaration is under the real method class (`ClientRendererRequestBody.kt:640-657`, `ownerClassName.nestedClass("Body")`). With one media type the body is `methodClassName.nestedClass("Body")` and compiles.

The form body of nexmo.com:sms and nexmo.com:verify is a `$ref` and still gets a path context; that is the first half of `issues/form-body-inline-types-missing-next-to-json.md` (`RequestBody.kt:143`). With the component's name (`NewMessage.MessageClass`) these two documents would not hit this defect at all.

The suffix and `Slash` variants exist only since c6c9a76d and ca63f057 (earlier those paths were dropped or merged), so those two are new on this branch; whether smart-me/nordigen compiled before is unknown (not in the Oct 31 pilot).

## Correct final API

The reference is the class the type is declared in:

```kotlin
public suspend operator fun invoke(type: Verify.Json.Post.Body.Type? = null)   // in Verify.Json.Post
public suspend operator fun invoke(type: Verify.Xml.Post.Body.Type? = null)    // in Verify.Xml.Post
```

Wire behaviour is unchanged (`type=a`). Preferable for the enum-path case: one shared `Verify.<...>.Body.Type` instead of a copy per fixed value, as shared inline parameters are hoisted to the path class.

## Fix slice

- Renderer: one source of truth for "class of (path, method)". Either build a map from `NamingContext.Path` (segments + method) to the rendered method `ClassName` while walking the tree and have `NamingContext.toClassName` consult it, or thread `methodClassName` to every use and remap as `inlineParameterTypeName` does. The map is safer: the remaining unremapped call sites are found by the compiler, not by the corpus.
- Open decision: with fixed-value expansion the same model is emitted once per value (`Json.Post.Body`, `Xml.Post.Body`); either keep the copies (simple remap) or hoist to the parent node.
- Per variant, from the notes of 2026-11-22 (none implemented):
  - `Slash`: `TypeMapping.kt:79-81`, trust the `pathClassNames` entry when present (drop or correct the size comparison, which counts segments the tree does not have nodes for).
  - fixed value: either rewrite the contexts when a route is expanded (`Route.kt:513`), or make the `pathClassNames` lookup per rendered route rather than per context key (the remap to `methodClassName` that `ClientRendererOperations.kt:852-856` already does for a nested body).
  - digit-leading segment: name the node's class and the reference with the same function. Open decision: a class `_20100401` (no back-ticks, also legal on Kotlin/JS and Native; the client's member is already `val _20100401`) with the reference unchanged, or keep `` `20100401` `` and reference it as declared.

## Proof

- Failing tests first: four golden `ClientSpec` cases from the reproducers, each compiled; assert the parameter type's canonical name is the declared class.
- Integration tests: `github.json` has 1 operation with an enum path parameter and an inline body and 1 operation on `/`, and compiles, so those go through remapped call sites; no form field enum under such a path, no suffixed sibling, no trailing slash with an inline form type. Not covered.

## Affected documents

On 2026-11-14: nexmo.com:verify [2671bf329d55eec20c0b] (fixed value), nexmo.com:sms [bcfcb4ef5ade4419f405] (fixed value), openbankingproject.ch [8770f51323b0ffb06158] (fixed value, JSON body), nexmo.com:messages-olympus [9072255cb991c6d55be2] (`Root`), smart-me.com [e3426242c60b04dcddba] (`Folder2` suffix), nordigen.com [e7bb45654e2703c425cc] (`Slash`). Total 6.

On 2026-11-22, each verified in its generated source and spec:

- nexmo.com:sms [bcfcb4ef5ade4419f405] (fixed value): `/{format}` POST, `format` enum `[json, xml]`, form body `$ref NewMessage`. `Json.kt:64` `messageClass: FormatPath.Post.Body.MessageClass?`; the enum is declared at `Json.Post.Body.MessageClass` (`Json.kt:212`). Every error of the document is `FormatPath` or its `value` cascade.
- nexmo.com:verify [2671bf329d55eec20c0b] (fixed value): `/{format}`, `/check/{format}`, `/control/{format}`, `/psd2/{format}` POST with `$ref` form bodies. `Control.kt:57` `cmd: Control.FormatPath.Post.Body.Cmd`. All 44 errors are `FormatPath` or the `value` cascade.
- openbankingproject.ch [8770f51323b0ffb06158] (fixed value): `POST /v1/{payment-service}/{payment-product}`, both parameters enums; body `#/components/requestBodies/paymentInitiation` with `application/json` (inline `oneOf`), `application/xml` (inline `oneOf`) and `multipart/form-data`. 27 `unresolved reference 'PaymentServicePath'` and 27 `cannot infer type` cascades on `setBody(body)`; 54 of 54 errors.
- magento.com [34738c96ee9fb71d2a3d] (`Slash`): `POST /V1/company/`, `POST /V1/company/role/`, `POST /V1/shipment/`, each with an inline object body under `application/json` and `application/xml` and no sibling path without the slash. 6 `unresolved reference 'Slash'` and 30 cascades; 36 of 36 errors. (`/V1/orders/` has a sibling `/V1/orders`, so its `Slash` class exists.)
- twilio.com:api [f0e54236ad942ccb7854] (digit-leading segment): every path starts with `/2010-04-01`; form bodies with inline enum fields (`SmsFallbackMethod`, `VoiceMethod`, …). 71 of 71 errors are `unresolved reference '_20100401'`. The root class is `` `20100401` `` (`20100401.kt:149`) and the client's member is ``val _20100401: `20100401` ``.
- twitter.com:current [4c9053fecb61e923cb65] (digit-leading segment): `/2/…` -> class `` `2` ``, references `_2.…`. There the reference is wrong for a second reason (the missing `Get`, `issues/inline-enum-list-default-qualifier.md`), so fixing this alone does not make it compile.

Total 6. No longer on this report: nexmo.com:messages-olympus (other cause, see "Status on 2026-11-22"), smart-me.com (suffix variant fixed), nordigen.com.
