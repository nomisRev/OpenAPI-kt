# `$ref` is resolved by component name, not as a JSON Pointer

**Status:** open; a `$ref` on the way of a pointer is followed since `35b3475a` (2026-11-25)
**Confirmed:** census 2026-11-14 (branch openapi-3.2-streaming)
**Stage:** typed
**Impact:** 26 of 1,547 documents fail on it (21 as `Schema <pointer> not found in [...]`, 5 as `Reference #/... does not point to a component in #/components/<section>/`); 1 more (enode.io) contains such references but fails in parse first. Every census document that has a `$ref` other than `#/components/<section>/<name>` fails.
**Source spec valid:** mixed — 25 valid (any JSON Pointer into the document is a legal reference target), 1 invalid (rumble.run points a schema `$ref` at a Response Object).

## Decided and built on 2026-11-25 (`35b3475a`): a `$ref` on the way of a pointer is followed

Decision of the owner: follow it. A JSON Pointer is evaluated against the document (RFC 6901) and a Reference Object
stands for its target (OAS 3.0.3 §4.7.23), so when a step of the pointer lands on `{"$ref": …}` and the pointer goes
on, the walk continues in the target, also when that target is itself reached by a pointer. The resolved type lives
where the document defines it.

Built (`OpenAPI.at`, `typed/.../registry/JsonPointer.kt`):

- A step that stands on a local `$ref` with tokens left to go continues in the target of that `$ref`. The target is
  evaluated the same way, so a `$ref` on its own way, and a target that is a `$ref` again, are followed too. The
  object at the end of the pointer is not followed there: a pointer to a `$ref` is that `$ref`, as before. A `$ref`
  into another document is not followed.
- The walk returns, next to the object it found, the tokens of that object where the document defines it
  (`PointerTarget.Found.tokens`): the way up to a `$ref` that was followed is replaced by the way to its target.
  `resolvePointer`, `finalPointerTokens` and `pointerRootOrNull` use these tokens, so the existing "resolved in
  place" rules decide by the place of the final target: the class of that target is the type of the reference, or
  the target is modelled where the reference stands when it has no class of its own.
- A way that leads back to itself fails: `Schema reference #/components/schemas/Loop/properties/a/properties/x at …
  does not resolve: #/components/schemas/Loop/properties/a is a reference to
  #/components/schemas/Loop/properties/a/properties/x, which is followed to find 'properties' and leads back to
  itself.`

Tests: three in the typed `JsonPointerReferenceSpec` (through the `$ref` of a response body; through a property that
is a `$ref`, and through a target that is reached by such a pointer; the cycle), all failing before.
`JsonPointerThroughReferenceSpec` (golden `client/json-pointer-through-reference`) and
`JsonPointerThroughReferenceRuntimeTest`: `Branding.logo.square` is `Branding.Logo.Full`, `GET /logos` and
`GET /far` return `Branding.Logo`, and in an `allOf` (the shape of dnd5eapi.co) `Monster.Special.damage` is
`List<Monster.Actions.Damage>`. The integration clients are regenerated without a change.

The two documents, generated and compiled without a census on 2026-11-25:

- codat.io:sync-for-commerce [f2241f987ecc68b32e34]: `compile exit 0`. `Branding.Button.default` and `.hover` and
  `Branding.Logo.square` are `Logo.Full`. Two warnings, both about `nullable` next to a `$ref`.
- dnd5eapi.co [a2e0c95949a21ce9db43]: its pointers resolve; it now stops in typed on another cause:
  `Conflicting concrete route 'GET /api/monsters'` (one with the query parameter `challenge_rating` and one without;
  presumably a path with an enum path parameter that is expanded to `monsters` next to the path `/api/monsters`).
  Not reduced, and no report covers it yet.

Looked at and not changed, the point "a response body that is a JSON Pointer target still splits equal schemas per
media type" (seen 2026-11-25, `issues/response-media-type-methods.md`): it is not this rule. Whether two response
media types give one Kotlin type is decided in the renderer (`kotlinTypeKey`, `ContentTypeStrategy.kt`) by comparing
the models, and a body that is a target carries its media type and `isTarget` in its naming context
(`NamingContext.ResponseBody`), so that it is a class of its own which a reference never shares with a case of
another result; the equal body of the other media type has another context and compares as different. Making them
one type needs the comparison to leave that context out and the class of the pointed body
(`ResponseBodyClassNames.kt`, which finds it by the model the operation reads) to be the shared `Response`; that is
a change of the sharing of response bodies, with its own proof, and no document that was run has the shape.

Still open: a pointer through a `$ref` into another document; a `$ref` on the way that carries sibling keywords
(OAS 3.1) continues in its target without them.

## Status on 2026-11-23

codat.io:accounting [b9bd8fafae2703b4c19c] stops in parse on an invalid `type` keyword (`issues/schema-type-keyword-not-a-string-or-array.md`). With that one schema repaired by hand (`<scratchpad>/repro/exposed/full/codat-itemtype-patched.json`, run at `8383c7f1`) it stops in typed on the first of the undecided shapes below, a final target that is an inline `allOf` member: `Schema reference #/components/schemas/ModifiedDates/allOf/0 at #/components/schemas/BankStatementAccount/properties/modifiedDate points to a schema that generates a type, but not one of its own inside #/components/schemas/ModifiedDates (it is merged into another type, or it is the item of a component that is a list): not supported yet.` The document has 25 references of the form `.../allOf/0`.

Of the other documents the list below names as not reduced: linode.com is `issues/tagged-union-case-in-operation-helper-not-generated.md`, the KYC API [3c0f694afc91bc4ac5f6] is `issues/path-parameter-enum-empty-value-empty-class-name.md`, and opensuse.org:obs, which reaches compile since `be5b5967`, is `issues/path-parameter-inline-type-declared-in-own-step-referenced-in-last.md`. None of the three is a reference defect.

## Decided and partly fixed on 2026-11-22 (`c8679ea2`)

Decided by the project owner, replacing the hoisting preferred on 2026-11-16 and decisions 1 to 4 there: the document is not rewritten. A reference is transparent: it is what its target generates, where the target stands, and the same Kotlin type is used at the target and at every reference ("it reflects the actual document, and reusing a type the document explicitly shares is convenient from Kotlin").

Done in `c8679ea2`: the pointer is walked through the typed model (`registry/JsonPointer.kt`), not through raw JSON. Primitive targets; targets inside a component schema that generate a class (`Office.address` is `User.Address`, a `Model.Reference` to the target's naming context, found by a discovery pass over the root component); parameters, responses and request bodies inside `paths` and components; recursion (the nexmo shape and a pointer to an ancestor); the diagnostics for a dangling pointer and a target of the wrong kind. Proved by `JsonPointerReferenceSpec` in typed (27 tests), `JsonPointerReferenceSpec` in the renderer (golden `client/json-pointer-reference`) and `JsonPointerReferenceRuntimeTest`.

Of the 27 documents, run one by one with the change: 5 compile; 2 generate and fail to compile on other causes (vtex.local:Profile-System on `issues/property-name-equals-nested-class-name.md`, `{fieldName}`; linode.com on an import of `TaggedCaseSerializer` that is not generated, not reduced yet); 20 stop with the new message.

Still to do, decided the same day:

- A response body inside `paths` that generates a type (shape B1): when it is the target of a reference it becomes a body class of its own in the operation that has it (`Response.OkBody`, with `Ok(value: OkBody)`), and the reference uses `Users.Id.Get.Response.OkBody`; with one response it is `Users.Id.Get.Response`.
- `definitions` / `$defs` (shape A2): a definition is a class nested in the schema that holds it, named after its key (`User.Address`), numbered when a property's class has that name; a definition nothing refers to generates nothing. The parser has to keep both keywords.

Done in `0af4488f`: both rules above. A pointed response body is named through `NamingContext.Nested.ResponseBody`; the renderer maps it to the class the operation declares (`ResponseBodyClassNames.kt`). `definitions` and `$defs` are kept by the parser (`Schema.definitions`, `Schema.defs`) and held by `Model.Object.definitions`. Proved by `SchemaDefinitionsTest` in the parser, 13 more tests in the typed `JsonPointerReferenceSpec`, `JsonPointerResponseBodySpec` and `JsonPointerDefinitionsSpec` in the renderer (goldens `client/json-pointer-response-body`, `client/json-pointer-definitions`) and their MockEngine runtime tests.

The 35 documents that have a pointer reference or a `definitions` keyword, generated and compiled one by one at `0af4488f`:

- 19 compile, among them the four codat.io documents, exlibrisgroup.com:tasklists and surevoip.co.uk.
- 2 generate and fail to compile on other causes: vtex.local:Profile-System (`issues/property-name-equals-nested-class-name.md`, `{fieldName}`) and linode.com (an import of `TaggedCaseSerializer` that is not generated; not reduced).
- 1 fails while files are written: [3c0f694afc91bc4ac5f6] (KYC API), `NoSuchElementException: Char sequence is empty` in KotlinPoet, an empty name; it stopped in typed before and is not reduced.
- 1 stops in parse where it stopped in typed: codat.io:accounting [b9bd8fafae2703b4c19c], whose `Item.definitions.itemType` is `{ "type": { description, enum, type } }`: `Schema.Type can only be a string or an array`.
- 11 stop in typed: a request body inside `paths` (digitalocean.com, fulfillment.com, enode.io, opensuse.org:obs), the two undecided shapes below, a pointer that walks through a `$ref` ([f2241f987ecc68b32e34]; a `$ref` on the way is not followed), a schema `$ref` to a Response (rumble.run, rev.ai), and one on `issues/form-urlencoded-non-object-body.md`.
- microsoft.com:graph generates its 1,464 files in 1.5 GB as before.

Decided 2026-11-22 and done in `be5b5967`: the operation that has the body is generated as before; what refers to it is modelled where the reference stands (an operation whose body is the reference is flattened into the same arguments; a response or a property gets a class of its own). Where the owner declares a public class (`body: Body`, the `Item` of an array body, a property type it hoists) and the reference has the same shape, the reference is that class. Typed records the uses (`ApiTree.requestBodyUses`); the renderer decides share or copy (`RequestBodyClassNames.kt`). Proved by five more tests in the typed `JsonPointerReferenceSpec`, `JsonPointerRequestBodySpec` (golden `client/json-pointer-request-body`) and `JsonPointerRequestBodyRuntimeTest`. fulfillment.com and opensuse.org:obs generate and fail to compile on other causes (fulfillment.com on an `admits` function that is not generated for a reference into a response body inside a union, from `0af4488f`; opensuse.org:obs on the inline enum of a path parameter in a renamed path class). digitalocean.com stops on an inline `allOf` member as target, enode.io on a parameter schema inside `paths` that generates an enum.

Two defects of these commits, found on fulfillment.com and fixed in `cb98e0f1`: a union called the check of a class a pointer reference names and the check was not generated (`checkedModels()` resolved a reference among component schemas only; seven of eight shapes), and a case that is a class of a request body was read with the serializer of a `Post.Body` no one declares. Proved by `UnionAdmitsSpec`, `UnionAdmitsPointerReferenceSpec` (golden `client/union-admits-pointer-reference`; every check that is called is generated) and `UnionAdmitsPointerReferenceRuntimeTest`. fulfillment.com compiles.

Fixed in `7b3d0a5a`: the decision of a union did not resolve a pointer reference either, so a case that is one was the fallback and was never asked; `{"zzz":1}` failed with the case's `Encountered an unknown key 'zzz'` where the union should refuse it. One resolver (`ModelReferences`, `UnionDecisionAnalysis.kt`) now serves the decision and `checkedModels()`. Proved by `UnionDecisionPointerReferenceSpec` in typed (the decision with pointers equals the decision with components), `UnionDecisionPointerReferenceSpec` in the renderer (golden `client/union-decision-pointer-reference`) and its runtime test.

Open, seen and not tested: `Model.Reference.referencedObjectOrNull` (`transformers/Union.kt`) returns `null` for a nested context, so a union with sibling properties does not pass them on to a case that is a pointer reference.

The decision as it was put: a request body inside `paths` that generates a type. A single inline object body is flattened into arguments and its `Body` class is internal, so there is no public class to share. Options: do not flatten a body that is a target (`invoke(body: Body)`); keep the flattened overload and add one taking a public `Body`; keep failing.

Interpreted, not decided: a body with only a nested target keeps its case, so the reference is `Projects.Get.Response.Ok.Owner`, a class nested in a case of another operation's result.

Fails as an exception and not as a diagnostic, untested: a reference into an operation that is expanded per enum path value, into an operation the renderer drops, or into a body the operation declares no class for.

Decided 2026-11-23 and done in `cae13524`: a target that generates a type without a class of its own to share (an inline `allOf` member, the item of a list component, a definition in a schema that is no object, a schema inside a response, parameter or request body component, a parameter schema inside `paths`) is modelled where the reference stands, under the name of that place. Where the owner declares one public class and the shapes are equal, the reference is that class: the enum of a query or header parameter (`Users.Get.Sort`), the class a path class shares between two methods, the class of a list-typed path step. A closed enum path parameter has no class (it is one step per value) and is a copy. Proved by eight more tests in the typed `JsonPointerReferenceSpec`, `JsonPointerCopiedSchemaSpec` (golden `client/json-pointer-copied-schema`) and `JsonPointerCopiedSchemaRuntimeTest`, each shape also as a union case.

Documents at `cae13524`: nexmo.com:subaccounts and conjur.local compile. digitalocean.com passes typed and stops in render: its `GET /v2/volumes` is not generated (a query parameter that is a pointer reference to an enum inside a response body has no supported serialization), and a reference into the body of that operation then throws `declares no type of its own`. enode.io stops on a schema `$ref` to a Parameter Object (`…/parameters/1` where `…/parameters/1/schema` is meant: the document is wrong; with that one reference corrected it compiles). dnd5eapi.co and [f2241f987ecc68b32e34] stop on a `$ref` on the way of the pointer.

Open after this: a `$ref` on the way of a pointer is not followed; a parameter whose schema is a pointer reference to a type declared elsewhere has no supported serialization, so its operation is left out; a reference into the body of an operation that is not generated throws in render where it should be a diagnostic; a union case next to a pointer case is named `CaseElse` where the same document with the schema in place names it after its property (`Union.kt`, `isNonReferenceCaseInRefPattern`).

Done in `f20a77b9`, three leftovers: a reference into a response body with no class to share (the operation is not generated, or declares no class for that body) threw in the renderer and is now a copy, the response side using the mechanism of the request side (`ApiTree.responseBodyUses`; the renderer shares or keeps the copy); a reference into an operation under an enum path step is the class its holder declares (`V1.Service.Post.Body`, `.Response.OkBody`); a parameter whose schema is a pointer to a type is sent as the schema in place, and a path parameter that points to a closed enum is a step per value (`closedEnumOrNull`, `Route.kt`). Proved by `JsonPointerUnsharedResponseSpec`, `JsonPointerPathHolderSpec`, `JsonPointerParameterSpec` and their MockEngine tests. digitalocean.com, fulfillment.com, exlibrisgroup.com:tasklists, surevoip.co.uk, linode.com and nexmo.com:subaccounts generate and compile; no operation of digitalocean.com is left out.

Sharing now needs an equal shape on the response side too: a request body that points at a response body with `readOnly` properties is a copy without them. A body that points to a schema holding it stays a reference to itself.

Open: several responses of one operation, or several media types of one request body, that point at different request bodies or parameters are recorded under one key, so the last one wins and the others stay copies; `NamingContext.describe()` prints `ResponseBody(status=200, mediaType=application/json, isTarget=false)` raw in warnings; seen in a golden and not run: a 404 with two media types is read as `response.body<Response.NotFound>()`, where `NotFound` is the wrapper of `NotFoundBody` and has no serializer (the same document without references generates the same).

The shapes as they were put, before the decision:

Not decided, each stops with the full message:

- A final target that is an inline `allOf` member or the item of a component that is a list: it generates no class of its own.
- A schema inside a response or parameter component that generates a type (`#/components/responses/X/content/application~1json/schema`, 7 references in nexmo): every operation that uses the component declares its own class.

Not verified: a pointer as a member of a tagged or discriminated union, as the `items` of a union case, and as a discriminator `mapping` value (`Union.kt`); a whole path item by pointer. Every use models its target again and each root once more per context; not measured on linode.com (323 references).

## Status on 2026-11-22

Still reproduces: every reduced spec fails at typed with the messages below (run on 2026-11-22), and the census of 2026-11-22 (`exploration/build/census-2026-11-22-exact`, commit `5e51e36d`) has 27 documents in the two message families. No fix was attempted; the prototype of 2026-11-16 was not merged and the five decisions listed there are not taken.

Documents that fail on it now: 26 on the pointer cause (21 as `Schema ... not found`, 5 as `Reference ... does not point to a component`), all valid, and 1 on shape X (rumble.run [233407eceea9cf4868b3], the document is wrong; shape X also has `issues/schema-ref-to-response-component.md`). The list is under "Affected documents".

New since the first report:

- enode.io [6b310704012b29b07d4b] is new in this family: it used to stop in parse and now reaches typed (17 schema references into `paths`, 8 Parameter references into `paths`). So the count of 26 is the same number as on 2026-11-14 but not the same set: then it was 25 valid documents plus rumble.run, with enode.io masked.
- All references of the 27 documents were checked again by script (`<scratchpad>/repro/typed/refs.py`): read as RFC 6901 pointers with percent-decoding, 0 are dangling.
- Shapes A2 (`definitions`) and A3 (a schema inside another component) have reduced specs now, see "Minimal reproducer". For A2 the target is dropped by the parser before typed sees it, see "Why each kind is not found".
- rev.ai [a2633525beb721d497b9] contains shape X three times (`#/components/responses/CaptionSrt`, `CaptionVtt`, `TranscriptText`, used as the schema of `text/plain` etc.). It stops earlier on the pointer cause; that X is its next failure is inferred.

The line references under "Root cause" are the current ones (at `c366f1b5`).

## Symptom

Two messages, one cause:

```
java.lang.IllegalStateException: Schema User/properties/id not found in [User].
	at io.github.nomisrev.openapi.registry.Registry$ScopeImpl.peek(Registry.kt:95)

java.lang.IllegalArgumentException: Reference #/paths/~1users/get/parameters/0 does not point to a component in #/components/parameters/.
	at io.github.nomisrev.openapi.registry.ComponentReferenceKt.resolveComponent(ComponentReference.kt:26)
```

The first message is misleading on top of being a failure: the "schema name" is the reference with its first 21 characters cut off, whatever they were (`d%7D/get/responses/200/content/application~1json/schema`, `s/StatusMessage`).

Pointer shapes found in the 27 documents (a document can use several):

| Target of the `$ref` | Documents | Examples |
|---|---|---|
| A1. inside a component schema: `#/components/schemas/X/properties/p`, `.../items`, `.../allOf/0`, `.../oneOf/0` | 12 | vtex.local:Profile-System, cpy.re:peertube, linode.com, nexmo.com:conversation, twinehealth.com |
| A2. inside a component schema under `definitions`: `#/components/schemas/X/definitions/y` | 7 | all codat.io documents |
| A3. a schema inside another component: `#/components/parameters/X/schema`, `#/components/responses/X/content/application~1json/schema` | 5 | codat.io:assess, nexmo.com:subaccounts |
| B1. a schema inside `paths`: `#/paths/~1a/get/responses/200/content/application~1json/schema[/properties/p]` | 11 | fulfillment.com, eos.local, exlibrisgroup.com:tasklists, digitalocean.com |
| B2. a Response Object inside `paths`: `#/paths/~1a/get/responses/401` | 6 | opensuse.org:obs, brex.io, rev.ai |
| B3. a Parameter Object inside `paths`: `#/paths/~1a/get/parameters/0`, `#/paths/~1a/parameters/0` | 7 | codat.io:sync-for-expenses, surevoip.co.uk |
| B4. headers, links, a whole path item inside `paths` | 2 | digitalocean.com, surevoip.co.uk |
| percent-encoded tokens (`%7B` for `{`, `%20`) in any of the above | 12 | conjur.local, rev.ai, opensuse.org:obs |
| X. schema `$ref` to `#/components/responses/Name` (wrong section) | 2 | rumble.run (fails on it), rev.ai |

No reference in the corpus is dangling: all of them resolve when read as RFC 6901 pointers with percent-decoding.

## Minimal reproducer

Four specs in the scratchpad `repro/` directory.

`ref-json-pointer-schema-property.json` (A1):

```json
{
  "openapi": "3.0.3",
  "info": { "title": "t", "version": "1" },
  "paths": {
    "/users/{id}": {
      "get": {
        "operationId": "getUser",
        "parameters": [
          { "name": "id", "in": "path", "required": true, "schema": { "$ref": "#/components/schemas/User/properties/id" } }
        ],
        "responses": {
          "200": { "description": "ok", "content": { "application/json": { "schema": { "$ref": "#/components/schemas/User" } } } }
        }
      }
    }
  },
  "components": {
    "schemas": {
      "User": {
        "type": "object",
        "properties": { "id": { "type": "integer", "format": "int64" }, "name": { "type": "string" } }
      }
    }
  }
}
```

```
worker exit=1 phases: [{"phase":"parse","status":"pass"},{"phase":"typed","status":"fail","exception":"java.lang.IllegalStateException","message":"Schema User/properties/id not found in [User]."}]
	at io.github.nomisrev.openapi.registry.Registry$ScopeImpl.peek(Registry.kt:95)
	at io.github.nomisrev.openapi.registry.Registry$ScopeImpl.resolve(Registry.kt:114)
no sources emitted
```

`ref-json-pointer-schema-in-paths.json` (B1, with a percent-encoded `{id}`): `GET /me` declares
`"schema": { "$ref": "#/paths/~1users~1%7Bid%7D/get/responses/200/content/application~1json/schema" }`.

```
"message":"Schema d%7D/get/responses/200/content/application~1json/schema not found in []."
	at io.github.nomisrev.openapi.registry.Registry$ScopeImpl.peek(Registry.kt:95)
```

`ref-json-pointer-response-in-paths.json` (B2 + B3): `GET /groups` declares
`"parameters": [ { "$ref": "#/paths/~1users/get/parameters/0" } ]` and `"401": { "$ref": "#/paths/~1users/get/responses/401" }`.

```
"message":"Reference #/paths/~1users/get/parameters/0 does not point to a component in #/components/parameters/."
	at io.github.nomisrev.openapi.registry.ComponentReferenceKt.resolveComponent(ComponentReference.kt:26)
	at io.github.nomisrev.openapi.routes.SchemaContextKt.resolve(SchemaContext.kt:124)
	at io.github.nomisrev.openapi.routes.SchemaContextKt.withMissingPathParameters(SchemaContext.kt:108)
```

`ref-schema-to-response-component.json` (X, the rumble.run shape): a schema `$ref` of `#/components/responses/StatusMessage`, where both `components.responses.StatusMessage` and `components.schemas.StatusMessage` exist.

```
"message":"Schema s/StatusMessage not found in [StatusMessage]."
```

Run on 2026-11-22, the six specs of `<scratchpad>/repro/typed/ref-pointer-*.json` (one per kind; all `worker exit 1`, phase typed, `no sources`):

| Spec | Shape | Reference | Observed message |
| --- | --- | --- | --- |
| `ref-pointer-into-schema.json` | A1 | `#/components/schemas/User/properties/id` | `Schema User/properties/id not found in [User].` |
| `ref-pointer-definitions.json` (3.1.0) | A2 | `#/components/schemas/User/definitions/address` | `Schema User/definitions/address not found in [User].` |
| `ref-pointer-into-component.json` | A3 | `#/components/parameters/companyId/schema` | `Schema rs/companyId/schema not found in [].` |
| `ref-pointer-paths-schema.json` | B1 | `#/paths/~1users~1%7Bid%7D/get/responses/200/content/application~1json/schema` | `Schema d%7D/get/responses/200/content/application~1json/schema not found in [].` |
| `ref-pointer-paths-response.json` | B2 | `#/paths/~1users/get/responses/401` | `Reference #/paths/~1users/get/responses/401 does not point to a component in #/components/responses/.` |
| `ref-pointer-paths-parameter.json` | B3 | `#/paths/~1users/get/parameters/0` | `Reference #/paths/~1users/get/parameters/0 does not point to a component in #/components/parameters/.` |

The schema messages are thrown at `Registry.kt:268` (`peek`), the other two at `ComponentReference.kt:26`, called from `Return.kt:75` and `SchemaContext.kt:155`.

The two shapes that had no reduced spec before. A2, the codat.io shape, in a 3.1.0 document:

```json
"components": { "schemas": { "User": {
  "type": "object",
  "properties": { "address": { "$ref": "#/components/schemas/User/definitions/address" } },
  "definitions": { "address": { "type": "object", "properties": { "city": { "type": "string" } } } }
} } }
```

A3, a schema inside a parameter component, referenced from a response schema:

```json
"schema": { "type": "object", "properties": { "companyId": { "$ref": "#/components/parameters/companyId/schema" } } }
...
"components": { "parameters": { "companyId": { "name": "companyId", "in": "query", "schema": { "type": "string", "format": "uuid" } } } }
```

## What the spec says

- OAS 3.0.3 §4.7.23 Reference Object (https://spec.openapis.org/oas/v3.0.3.html#reference-object): "The Reference Object is defined by JSON Reference and follows the same structure, behavior and rules." A JSON Reference's fragment is a JSON Pointer (RFC 6901) into the document; nothing restricts it to `#/components/...`. The Components Object only says its entries are reusable, not that they are the only targets. OAS 3.1.0 §4.8.23 says the same with `$ref` as a URI.
- RFC 6901 §6 (https://www.rfc-editor.org/rfc/rfc6901#section-6): in the URI fragment representation a pointer is percent-encoded, so `%7B` must be decoded to `{` before `~1` → `/` and `~0` → `~` are applied. `#/paths/~1users~1%7Bid%7D/get` addresses the path `/users/{id}`.
- OAS 3.1.0 §4.8.24 Schema Object: schemas are JSON Schema 2020-12, where `$ref` may point to any subschema. `definitions` is not a 2020-12 keyword (`$defs` is), but an unknown keyword's value is still addressable by pointer, so the codat.io references are resolvable. They are all in 3.1.0 documents.
- X (rumble.run): the `$ref` sits where a Schema Object is expected and its target is a Response Object (`{"description": "Summary of operation results"}`). A reference must resolve to the type expected at its location, so this is an authoring error; `components.schemas.StatusMessage` exists and is clearly what was meant. I did not find a sentence in 3.0.3 that states the type rule in so many words; treat "invalid" as the reading of §4.7.23 plus the Components Object's typed maps, not as a quoted rule.

Where the non-component pointers come from is a guess: the `#/paths/...` targets look like the output of a bundler that inlines the first occurrence of an external or repeated object and points later occurrences at it. Hand-written specs produce A1 (linode.com, peertube).

## Root cause

Traced. There is no pointer resolution anywhere in `typed/`; every reference is turned into a map key by string surgery.

Schemas:

- `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/registry/Registry.kt:357` — `fun String.schemaName() = drop("#/components/schemas/".length)`. It drops 21 characters without checking the prefix.
- `Registry.kt:264-268` — `peek` looks that string up in `openAPI.components.schemas` and fails with `Schema $name not found`.
- `Registry.kt:303` — `NamingContext.Reference(ref.schemaName(), ...)`: the same string becomes the generated type's name, so naming also assumes one path segment.
- The same assumption is repeated at `Registry.kt:337`, `routes/RequestBody.kt:118`, and in `transformers/Union.kt`, `transformers/AllOf.kt`, `transformers/DiscriminatedObject.kt` and `registry/Predicates.kt`. On 2026-11-22 the lines with `schemaName()` or a literal `#/components/schemas/` are `Union.kt:196,581,594,902,1083,1095,1225,1328,1331`, `AllOf.kt:163,165`, `DiscriminatedObject.kt:50,62,87,97,117,122,131,138,139,151,157,170,190,203,358,417,430,509,510,721,788`, `Predicates.kt:184,199,203`. The notes of 2026-11-22 count 37 call sites of `schemaName()`; a search of `typed/src/commonMain` finds 36 lines in five files, the definition included.

Other objects:

- `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/registry/ComponentReference.kt:25-26` — `resolveComponent` requires the prefix `#/components/$section/` and then looks the remainder up in that section's map. Callers: `routes/Return.kt:75` (responses), `routes/SchemaContext.kt:155` (parameters), `routes/RequestBody.kt:242` (request bodies), `routes/Route.kt:65` (path items).

What makes the fix more than a lookup:

- The typed layer only has the decoded `OpenAPI` model. The parser decodes with `ignoreUnknownKeys = true` (`parser/src/commonMain/kotlin/io/github/nomisrev/openapi/parser/OpenAPI.kt:82`) and `Schema` has no `$defs` / `definitions` field (searched `parser/src/commonMain`: no match), so the targets of A2 no longer exist after parsing.
- A pointer target has no component name, and the name currently is the identity of the generated type.

### Why each kind is not found

Traced, read in the code at `c366f1b5`. No pointer is evaluated anywhere; no token is percent-decoded or `~1`-unescaped.

| Shape | What happens to the reference | Where the target is |
|---|---|---|
| A1 `#/components/schemas/X/properties/p` | `schemaName()` gives `X/properties/p`, looked up as one key of `components.schemas` (`Registry.kt:264-268`) | in the model, under `X`; never walked |
| A2 `#/components/schemas/X/definitions/y` | the same: key `X/definitions/y` | not in the model: the parser dropped `definitions` (`OpenAPI.kt:82`, no field on `Schema`). Typed cannot resolve this one whatever it does; codat.io needs the parser to keep or hoist it |
| A3 `#/components/parameters/X/schema`, `#/components/responses/X/content/…/schema` | 21 characters are cut from a reference that does not start with `#/components/schemas/`: `rs/X/schema`, `…` | in the model, in another section; `peek` only knows `components.schemas` |
| B1 `#/paths/~1a/get/responses/200/content/…/schema` | the same cut: `d%7D/get/responses/…`, whatever the 21 characters were | in the model, under `paths`; tokens would need `%7B` → `{` and `~1` → `/` first |
| B2, B3, B4 a Response, Parameter, header, link or path item inside `paths` | `require(ref.startsWith("#/components/$section/"))` fails (`ComponentReference.kt:25-26`) | in the model, under `paths` |
| X `#/components/responses/Name` where a schema is expected | cut like A3: `s/Name`, reported as a missing schema | a Response Object: the document is wrong |

For X the message is the defect on our side: it names neither the reference nor where it is used.

## Correct final API

A reference is transparent: the generated code is the same as if the target had been a named component, and the same Kotlin type is used at the target's own location and at every reference to it.

For reproducer A1, `#/components/schemas/User/properties/id` is `User.id`:

```kotlin
// GET /users/{id}
public suspend operator fun invoke(id: Long): User
```

and for an object-valued target (linode's `#/components/schemas/EntityTransfer/properties/entities`) the type is the one already generated for that property of `EntityTransfer` (its nested class), not a second copy named after the referencing site.

For B1, `GET /me` returns the same type as `GET /users/{id}` (the inline response class generated for the target operation). For B2/B3, `GET /groups` gets the `limit` query parameter and the same `401` case type as `GET /users`. Wire behaviour is identical to the inlined document.

For X, no guessing (`components.schemas.StatusMessage` must not be substituted silently). Fail with a diagnostic that names both ends: `Schema reference #/components/responses/StatusMessage at #/paths/~1tags/post/responses/200/content/application~1json/schema points to a Response Object, not a schema.`

The same applies to a pointer that does not resolve: a diagnostic with the reference and the location of the `$ref`, never a truncated name next to a dump of every component key.

## Fix slice

- parser: give the typed layer something a pointer can be evaluated against. Two options:
  1. keep the raw `JsonObject` of the document on `OpenAPI` (or hand it to `Registry`), evaluate RFC 6901 pointers (with percent-decoding) on it and decode the target with the serializer of the expected type (`Schema`, `Response`, `Parameter`, `RequestBody`, `PathItem`, `Header`). Covers A2 and every other keyword the model does not keep.
  2. walk the typed model along the pointer. No second representation, but needs a hand-written step per keyword and cannot reach `definitions` / unknown keywords without also modelling `$defs`.
  Option 1 is the smaller and more complete change; it is an open decision. (The investigation of 2026-11-16 below prefers a third: hoist pointer targets into components in the parser, which also covers `definitions`.)
- typed, `ComponentReference.kt`: `resolveComponent` becomes "resolve pointer, expect type A", keeping the alias-chain and cycle handling. `#/components/<section>/<name>` stays the fast path.
- typed, `Registry.kt`: `peek(ref)` resolves any local pointer. Naming is the open design decision: derive the `NamingContext` from the target location (`#/components/schemas/User/properties/id` → `Reference(User)` nested with the property; `#/paths/.../responses/200/content/.../schema` → the path/method response context used at `Return.kt:46`) so that target and references share one generated type. The `schemaName()` call sites listed above need a "is this a plain component reference" check instead of a blind `drop`.
- typed: recursion. `Registry.kt:124` (2026-11-14; the code is now in `resolve`, `Registry.kt:329` and following, line not re-located) detects recursive schemas by `NamingContext`; a pointer into a schema that is currently being expanded (nexmo `#/components/schemas/channel/properties/from/oneOf/0`) must be recognised the same way.
- Diagnostics for X and for unresolvable pointers.
- enode.io [6b310704012b29b07d4b] will only show up here once its parse failure (another cluster) is fixed. (It has: on 2026-11-22 it fails here.)
- X, from the notes of 2026-11-22: rumble.run is readable by a guess only. `components.schemas.StatusMessage` exists and is `{"type": "object"}`, so the guess would give `JsonObject`; decoding the Response Object as a schema would give an empty schema with a description, any JSON (what a lenient tool produces: inferred, not run). In rev.ai the targets hold `description` and `x-content` and no schema of those names exists. Open decision (decision 5 below, not taken): fail naming both ends, or generate with the schema as unknown (`JsonElement` for rumble.run, the raw body for rev.ai's text types) and a warning. The generator cannot know the intended type.

## Proof

Failing tests to write first:

1. typed: one test per reproducer (A1, B1 with `%7B`, B2+B3) asserting that the route resolves and that the model at the reference equals the model at the target. Today they throw at `Registry.kt:95` / `ComponentReference.kt:26`.
2. typed: an A2 test (`"$ref": "#/components/schemas/X/definitions/y"` in a 3.1.0 document) to pin the parser decision.
3. typed: X asserts the diagnostic text.
4. renderer: a golden `ClientSpec` case (`client/ref-json-pointer`) showing that no duplicate type is generated for an object-valued target, and that it compiles.
5. Corpus: the 26 keys below should leave these two families.

Integration-tests coverage: none. `github.json` (9,514 references) and `youtrack.json` (743) contain only `#/components/<section>/<name>` references; `openai.yaml` likewise (its multi-line `$ref: >-` entries are plain component references). They would not catch a regression.

## Investigation 2026-11-16 (at `5cee6c05`, not fixed)

Re-verified: all reproducers still fail at typed; 27 documents now (enode.io reaches typed since the parse fixes).
More sites than listed above assume `#/components/<section>/<name>`: `schemaName()` callers in Registry.kt, AllOf.kt,
Union.kt, Predicates.kt, DiscriminatedObject.kt; literal `#/components/schemas/` prefixes in Union.kt,
DiscriminatedObject.kt, Webhooks.kt; `substringAfterLast('/')` in Webhooks.kt and StreamResolution.kt. No component
name is percent-decoded or `~`-unescaped. A schema's `$ref` name is also its identity (`Reference.toModel()` rebuilds
from `ReferenceOr.schema(name)`), so pointers cannot be resolved in `peek` alone.

Prototyped (in a throwaway worktree, saved as `scratchpad/ref-pointer/PointerHoisting.kt` and `prototype.diff`):
hoist every local pointer that is not `#/components/<section>/<name>` into a component in the parser, before decoding
(the target and every `$ref` to it become one component, as a bundler would), RFC 6901 decoding, section from the
`$ref`'s location, data subtrees (`example`, `default`, `enum`, `const`, `x-*`) skipped except under `properties` and
`responses`. 12 of 17 checked documents reach emit; conjur, peertube and dnd5eapi stop at other errors; surevoip needs
a `pathItems` kind; rumble.run is a schema `$ref` to a Response (should be an error naming both ends). The disk filled
during the run, so the other 10 documents and every compile step were not checked.

Decisions needed before implementing:
1. Hoist every target, or only those that generate a type (objects, enums, unions), inlining primitives (avoids
   `UserId`-style value classes). Investigator: the latter.
2. Hoist in the parser (covers `definitions`, YAML; `toJson()` no longer equals the input) or keep the raw JSON on
   `OpenAPI` and resolve in typed. Investigator: the parser.
3. Share one type between the pointer's target and its uses (renames today's nested classes, only in documents that
   fail today) or generate the target twice. Investigator: share.
4. Names: PascalCased pointer tokens with a deterministic numeric suffix and a diagnostic per rename
   (`TransferEntities`, `UsersIdGetResponses200…` for path targets), or operationId-based names for path targets.
5. A schema `$ref` to a Response/Parameter (rumble.run): fail with a message naming both ends, or accept with a
   warning when a same-named schema exists.

## Affected documents

### On 2026-11-22

27 documents checked; first message from the census; pointer shapes counted by script. Verified per document: the reference named in the census message exists in the spec and its pointer resolves to an object of the expected kind. Not verified per document: what the next failure is after this one.

`Schema ... not found`, pointer cause (21):

| Document | References that are not `#/components/<section>/<name>` (count, shape) |
| --- | --- |
| vtex.local:Profile-System [02204817aafb791f57d4] | 14 into a schema's `properties` |
| conjur.local [121777971409f0c67574] | 23 schema in `paths` (percent-encoded), 19 Response in `paths` |
| fulfillment.com [13c7bc831088130e0e25] | 29 schema in `paths` |
| cpy.re:peertube [2f4c975ba6843b78308f] | 34 into `properties` (the target is itself a `$ref`) |
| linode.com [329eee6b9a8b6aca780c] | 323 into `properties` |
| codat.io:assess [67ef826e05de75ea7c48] (3.1) | 45 `definitions`, 16 `properties`, 2 `#/components/parameters/companyId/schema` |
| nexmo.com:application [69c5cada7486c86eb181] | 6 into `properties` |
| enode.io [6b310704012b29b07d4b] (new) | 17 schema in `paths`, 8 Parameter in `paths` |
| codat.io:bank-feeds [6dc860d09b652f00052a] (3.1) | 20 `definitions`, 2 parameter schema |
| nexmo.com:conversation [6e56f719e51b22864c82] | 5 `.../properties/from/oneOf/0` |
| eos.local [729640d5239b477d7c2e] | 12 schema in `paths`, nested `properties` |
| nexmo.com:subaccounts [88555501d92c2529273b] | 1 `#/components/responses/X/content/application~1json/schema` |
| codat.io:commerce [8b250766ea0dafe5910f] (3.1) | 31 `definitions`, 19 `allOf/N/properties`, 1 `properties` |
| dnd5eapi.co [a2e0c95949a21ce9db43] | 3 schema in `paths`, 2 `Monster/allOf/3/properties/actions/items` |
| nexmo.com:application.v2 [ab5d5c773c2c9da8fe21] | 6 into a response component's schema, 15 Response in `paths` |
| surevoip.co.uk [b65f0d02f305613a4e37] | 14 schema in `paths`, 3 Parameter in `paths`, 2 whole path items (`#/paths/~1ip-address`) |
| codat.io:accounting [b9bd8fafae2703b4c19c] (3.1) | 175 `definitions`, 25 `allOf/0`, 7 `properties`, 2 parameter schema, 2 Parameter in `paths` |
| codat.io:banking [bbad480f593ce1fc2ba5] (3.1) | 8 `definitions` |
| exlibrisgroup.com:tasklists [c1f147d2631964b75216] | 16 schema in `paths` |
| twinehealth.com [df937794d077822c747f] | 11 into `properties` |
| digitalocean.com [f98034cdf05682c61474] | 1508 Response, 553 headers, 396 schema, 330 Parameter, 4 links, 6 examples, all in `paths` |

`Reference ... does not point to a component`, pointer cause (5):

| Document | References that are not `#/components/<section>/<name>` |
| --- | --- |
| brex.io [3c0f694afc91bc4ac5f6] | 72 Response in `paths`, 13 schema in `paths` |
| opensuse.org:obs [2b172818deef551c832c] | 112 Response, 120 schema (media type key with `;%20charset`), 101 Parameter in `paths` |
| rev.ai [a2633525beb721d497b9] | 6 Response in `paths`; also 3 schema `$ref`s to `#/components/responses/…` (shape X, will show once this one is fixed) |
| codat.io:sync-for-expenses [de45456e96ccc209edac] (3.1) | 21 Parameter at path-item level, 5 `properties`, 2 `definitions` |
| codat.io:sync-for-commerce [f2241f987ecc68b32e34] (3.1) | 20 Parameter in `paths`, 14 `properties`, 3 schema in `paths`, 6 `definitions` |

`Schema ... not found`, shape X (1): rumble.run [233407eceea9cf4868b3]. 2 uses, for example `PATCH /org/assets/bulk/tags` 200 `application/json` schema `{"$ref": "#/components/responses/StatusMessage"}`; the target is `{"description": "Summary of operation results"}`. All other 267 references of the document are plain components.

All seven codat.io documents use `definitions`, so none of them is fixed by resolution in typed alone.

### On 2026-11-14

Fail in typed (26):

- `Schema ... not found` (21): vtex.local:Profile-System [02204817aafb791f57d4], conjur.local [121777971409f0c67574], fulfillment.com [13c7bc831088130e0e25], rumble.run [233407eceea9cf4868b3] (X, invalid), cpy.re:peertube [2f4c975ba6843b78308f], linode.com [329eee6b9a8b6aca780c], codat.io:assess [67ef826e05de75ea7c48], nexmo.com:application [69c5cada7486c86eb181], codat.io:bank-feeds [6dc860d09b652f00052a], nexmo.com:conversation [6e56f719e51b22864c82], eos.local [729640d5239b477d7c2e], nexmo.com:subaccounts [88555501d92c2529273b], codat.io:commerce [8b250766ea0dafe5910f], dnd5eapi.co [a2e0c95949a21ce9db43], nexmo.com:application.v2 [ab5d5c773c2c9da8fe21], surevoip.co.uk [b65f0d02f305613a4e37], codat.io:accounting [b9bd8fafae2703b4c19c], codat.io:banking [bbad480f593ce1fc2ba5], exlibrisgroup.com:tasklists [c1f147d2631964b75216], twinehealth.com [df937794d077822c747f], digitalocean.com [f98034cdf05682c61474]
- `Reference ... does not point to a component` (5): opensuse.org:obs [2b172818deef551c832c], brex.io [3c0f694afc91bc4ac5f6], rev.ai [a2633525beb721d497b9] (responses); codat.io:sync-for-expenses [de45456e96ccc209edac], codat.io:sync-for-commerce [f2241f987ecc68b32e34] (parameters)

Masked by a parse failure (1): enode.io [6b310704012b29b07d4b].

Most of these documents use several pointer shapes, so fixing only one of the two code paths moves a document from one message to the other. Regenerate the classification with `python3 <scratchpad>/c3/refs.py` (writes `<scratchpad>/c3/refs.json`).
