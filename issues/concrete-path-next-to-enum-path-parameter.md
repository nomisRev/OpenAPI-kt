# A concrete path next to a path whose enum parameter has that segment as a member stops the document

**Status:** fixed by option 1 (found 2026-11-25). An explicit operation takes precedence over an enum expansion with the same HTTP method and path.
**Confirmed:** dnd5eapi.co [a2e0c95949a21ce9db43], census 2026-11-25 (branch openapi-3.2-streaming, at `3a7859d2`)
**Stage:** typed (`IllegalArgumentException: Conflicting concrete route 'GET /api/monsters'`)
**Impact:** 1 document of the census of 2026-11-25. Until `35b3475a` it stopped earlier, on its JSON Pointer
references; those resolve now, and this is its only cause left (see "The real document").
**Source spec valid:** yes

## What the document does

Two paths that, after the generator expands an enum, are one route. No reference into `paths` is involved.

```
/api/{endpoint}   get   endpoint: enum [ability-scores, …, monsters, …, spells, …]   (24 members, no query parameter)
/api/monsters     get   query challenge_rating
/api/spells       get   query level, school
```

`/api/{endpoint}` lists a resource; two of the resources have a path of their own that adds filters. The description
of `/api/{endpoint}` says so: "Currently only the `/spells` and `/monsters` endpoints support filtering with query
parameters."

## Is the document valid

Yes. OAS 3.0.3, Paths Object: "When matching URLs, concrete (non-templated) paths would be matched before their
templated counterparts." `/api/monsters` is the concrete path, `/api/{endpoint}` the templated one, and the two
templates are not "the same hierarchy with different templated names", which is what the specification forbids. A
request for `/api/monsters` is the operation of the concrete path; the member `monsters` of the enum never reaches
the templated operation.

## Minimal reproducer

`<scratchpad>/f5/concrete-next-to-enum.json`

```json
{ "openapi": "3.0.1", "info": { "title": "Repro", "version": "1" },
  "paths": {
    "/api/{endpoint}": { "get": {
      "parameters": [{ "name": "endpoint", "in": "path", "required": true,
        "schema": { "type": "string", "enum": ["classes", "monsters"] } }],
      "responses": { "200": { "description": "OK", "content": { "application/json": { "schema": { "type": "string" } } } } } } },
    "/api/monsters": { "get": {
      "parameters": [{ "name": "challenge_rating", "in": "query", "schema": { "type": "array", "items": { "type": "number" } } }],
      "responses": { "200": { "description": "OK", "content": { "application/json": { "schema": { "type": "string" } } } } } } }
  } }
```
```
worker exit 1 ; typed: fail, java.lang.IllegalArgumentException: Conflicting concrete route 'GET /api/monsters':
parameters=[], body=null, returns=default=null, responses=[200:[application/json:String][]], deprecated=false;
parameters=[query:challenge_rating:List<Double>], body=null, returns=default=null, responses=[200:[application/json:String][]], deprecated=false
```

Control, the same document without the query parameter (`<scratchpad>/f5/same-shape.json`): `compile exit 0`, one
`api.monsters.get()` and one `api.classes.get()`. Two routes of one method and path that are equal are kept once.

## Original cause

- `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/routes/Route.kt:51-53` and `:481-492`
  (`expandFiniteEnumPathSegments`): every route with a path parameter that is a closed enum becomes a route per
  member, with a `PathSegment.FixedValue` in place of the parameter. `/api/{endpoint}` becomes `GET /api/classes`
  and `GET /api/monsters`. The expansion looks at its own path only: it does not know that `/api/monsters` is a path
  of the document.
- `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/ApiTree.kt:344-366` (`validatedConcreteRoutes`, called
  from `buildTree`, `ApiTree.kt:62`): routes are grouped by method and path. Routes of one group that are equal,
  documentation aside (`normalizedForConcreteCollision`, `ApiTree.kt:400`), are kept once, the first in the order of
  the document; routes that differ throw `Conflicting concrete route`. Here they differ by the query parameter.
- The throw is deliberate and pinned: `ApiTreeSpec`, "toApiTree rejects conflicting explicit literal and unrolled
  enum literal routes" (`typed/src/commonTest/kotlin/io/github/nomisrev/ApiTreeSpec.kt:514`), written with the
  expansion in `252c451d` (2026-03-20). So this is a rule that was chosen, not an oversight, and changing it is a
  decision.

## The real document

dnd5eapi.co has exactly this, twice: `monsters` and `spells` are members of the enum of `/api/{endpoint}` and paths
of their own with query parameters. With those two members taken out of the enum by hand
(`<scratchpad>/f5/edited/dnd-without-two-members.json`) the document generates and compiles (`compile exit 0`): it
has no other cause.

## Options

1. The concrete path wins, as the specification says URLs are matched. A member of an expanded enum whose route has
   the method and path of a route the document writes as a concrete path is not generated from the template:
   `api.monsters.get(challengeRating)` is the operation of `/api/monsters`, the other 22 members stay steps of
   `/api/{endpoint}`. The document writes both, so the dropped route is a warning (`GET /api/{endpoint}: the member
   'monsters' is the path '/api/monsters' of the document, which is matched first; its operation is generated.`).
   Needs `validatedConcreteRoutes` (or the expansion) to know which route came from a template; today both are
   plain routes with a `FixedValue` or a `Literal` segment, which `normalizedForCompatibility` makes equal. The
   pinned test changes from "rejects" to "the concrete path wins".
   To settle with it: two templates whose enums share a member (`/a/{x}/c` and `/a/{y}/c`, both with `b`) have no
   concrete path to prefer and would stay an error; and for two equal routes the documentation and `operationId`
   of the concrete path should be the ones kept, not those of the first in the document as today.
2. As it is: the document stops, by the rule the test pins. dnd5eapi.co is then a document for an overlay that
   removes `monsters` and `spells` from the enum (`design-openapi-overlays.md`); the message could say so.
3. Both operations on one step, as overloads or as two methods. Not truthful: the templated operation is never the
   one a request for `/api/monsters` reaches.

## Resolution

The generator collects explicit operations before expanding enum path parameters. It skips each expansion
that lands on an explicit operation with the same method and path, and warns with the original template
and the concrete path. Conflicting expansions without an explicit operation still go through the existing
collision check.

The explicit operation supports both calls because its query parameter is optional.

```kotlin
api.monsters.get()
api.monsters.get(challengeRating = listOf(2.0))
```
