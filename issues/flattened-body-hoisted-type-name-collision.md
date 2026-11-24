# The inline type of a flattened body property is hoisted into the operation class under a name already used there

Found 2026-11-22 (census `exploration/build/census-2026-11-22-exact`, at `5e51e36d`).

**Status:** fixed in `44614f9f` (2026-11-24): a hoisted type whose name is taken is `BodyDelete`, `BodyResponse`, `BodyBody`; amazonaws.com:s3 and wiremock.org:admin compile

## Built on 2026-11-24 (`44614f9f`)

Decided by the owner on 2026-11-24: option 1 of "Correct final API". The type of a flattened body property whose hoisted name is taken in the operation class gets the prefix its argument gets: `invoke(delete: Delete, bodyDelete: BodyDelete)`, `invoke(response: BodyResponse? = null): Response`, `invoke(body: BodyBody? = null)`. Two body properties with one type name are numbered like their arguments; no type is dropped. A warning when a type is renamed.

Built, in `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/ClientRendererRequestBody.kt`:

- `Route.flattenedBodyTypeNames` allocates the name of every hoisted type. Taken beforehand (`reservedOperationTypeNames`): the inline types of the operation's parameters, `Body`, `Response` when the operation declares one, and for an operation with a method per response media type the `<MediaType>Response` names and the shared status cases. A type whose name is taken is `Body` + its name; a name that is then still taken (by an earlier hoisted type) gets the first free number from 2. The `distinctBy { it.typeSpec.name }` that dropped a type is gone; what is left is `distinctBy` the class name of the context, which is one type.
- `buildFlattenedBodyPublicTypes` renders each type under that name; `publicTypeRemaps` follows from the type specs as before, so arguments, the internal `Body`, serializer references and the `admits…` helpers follow (`admitsMappings_Post_BodyResponse_Delay_Lognormal`, `Mappings.Post.BodyResponse.Delay.Lognormal.Type.serializer()`: checked in the golden and by decoding at runtime).
- `GenerationDiagnostics.kt`, `renamedBodyTypeDiagnostics`: `POST /bucket: the type of request body property 'Delete' is generated as 'BodyDelete': the class of the operation declares another type of that name, so the request body's prefix is added.`

Two things that differ from what the report assumed:

- Variant 4 (`foo-bar` / `foo_bar`) no longer drops a type: since the property names of a class are told apart (`fooBar`, `foo_bar`), the types are `FooBar` and `Foo_bar`, and the spec compiles. The numbering is reached by another pair: properties `bodyBody` and `body` are `BodyBody` and `BodyBody2`.
- The type of a parameter that the operations of a path share is declared in the class of the path, not of the operation. Its name counts as taken too: amazonaws.com:s3 has five such operations (`PUT /{Bucket}#tagging`, `#ownershipControls`, `/{Bucket}/{Key}#tagging`, `#legal-hold`, `#retention`), which compiled before as `invoke(tagging: BucketPath.….Tagging, bodyTagging: Tagging)` and are now `invoke(tagging: Tagging, bodyTagging: BodyTagging)`, as `#delete` is. Chosen without asking, for one rule in one document; `inlineModelScope` already counts the shared names as names of the operation class. To be confirmed.

Proof (the golden was generated before the fix first: two `Response` in `Mappings.Post`, two `Delete` in `Bucket.Post`, two `Body` in `Mail.Post`; the warning test failed):

- `FlattenedBodyTypeNameSpec`, golden `client/flattened-body-type-name`: `/mappings`, `/bucket`, `/mail` (the three reduced specs), `/tagged` (a shared parameter type), `/numbered`, `/pair`, and `/plain`, where nothing is taken and `Delete` and `Response` keep their names. Its second test asserts the five warnings.
- `FlattenedBodyTypeNameRuntimeTest` (MockEngine): `bucket.post(delete = Bucket.Post.Delete.True, bodyDelete = Bucket.Post.BodyDelete(quiet = true))` requests `?delete=true` with the body `{"Delete":{"Quiet":true}}`; `mappings.post(response = BodyResponse(delay = Uniform(…)))` sends `{"response":{"delay":{"lower":3,"type":"uniform"}}}` and decodes the `201` body into `Mappings.Post.Response`; `BodyResponse` with a `Lognormal` delay decodes through its helpers; `/mail`, `/numbered`, `/pair` and `/tagged` send each type under its property.
- No other golden changed. The integration clients are regenerated without a change.
- amazonaws.com:s3 [1eed5a530ab5251aee4b] and wiremock.org:admin [69ebc25f44cdc0ee5887], generated and compiled on 2026-11-24: `compile exit 0`; six and two warnings for renamed types.

Not checked, as before: the other name sources of the operation class against each other (the standalone types of `OperationInlineModelScope`, the cases of an overloaded body, the form `Body` namespace).

Stage: compile. 2 of 1,547 documents fail on it (wiremock.org:admin, amazonaws.com:s3); for both it is the only cause of their errors. When a single inline JSON body is flattened into arguments, the inline type of each body property is moved out of `Body` into the operation class under its own simple name. Nothing compares that name with what the operation class already declares: the `Response` type, the `Body` class, and the inline types of parameters. `issues/flattened-body-field-vs-parameter-name.md` and `issues/parameter-kotlin-name-collisions.md` (both fixed in `8858c973`) renamed the colliding *arguments* (`delete` / `bodyDelete`); the *types* of those arguments were not part of that fix. The source documents are valid.

## Reproducer

Three reduced specs, one per name the operation class reserves. All re-run with `run.sh` on 2026-11-22.

### 1. Body property `response` next to an inline response (wiremock.org:admin)

`<scratchpad>/repro/conflicts/flattened-body-type-vs-response-class.json`

```json
{
  "openapi": "3.0.3",
  "info": { "title": "Hoist", "version": "1" },
  "paths": {
    "/mappings": {
      "post": {
        "requestBody": { "content": { "application/json": { "schema": {
          "type": "object",
          "properties": {
            "response": { "type": "object", "properties": {
              "delay": { "oneOf": [
                { "type": "object", "properties": { "median": { "type": "number" }, "type": { "type": "string", "enum": ["lognormal"] } } },
                { "type": "object", "properties": { "lower": { "type": "integer" }, "type": { "type": "string", "enum": ["uniform"] } } }
              ] }
            } }
          }
        } } } },
        "responses": { "201": { "description": "ok", "content": { "application/json": { "schema": {
          "type": "object",
          "properties": { "id": { "type": "string" } }
        } } } } }
      }
    }
  }
}
```

Observed: all phases pass, `diagnostics: []`, `compile exit 1`.

```kotlin
public class Post internal constructor(private val __client: HttpClient) {
  public suspend operator fun invoke(response: Response? = null): Response { ... setBody(Body(response = response)) ... }

  @Serializable
  public data class Response(public val delay: Delay? = null) {   // the body property's type, hoisted
    @Serializable(with = Delay.Serializer::class)
    public sealed interface Delay { ... }
  }

  @Serializable
  internal data class Body(public val response: Response? = null)

  @Serializable
  public data class Response(public val id: String? = null)       // the operation's response
}
```

```
api/Mappings.kt:64:23: error: conflicting declarations:
api/Mappings.kt:187:23: error: conflicting declarations:
api/Mappings.kt:207:68: error: unresolved reference 'Delay'.
api/Mappings.kt:222:68: error: unresolved reference 'Delay'.
```

The two `unresolved reference` errors are a consequence: the `admits...` helpers name `Mappings.Post.Response.Delay.Lognormal.Type`, and `Post.Response` resolves to the other class of that name. This is wiremock's `unresolved reference 'DelayDistribution'`.

### 2. Query parameter `delete` with an inline enum next to body property `Delete` (amazonaws.com:s3)

`<scratchpad>/repro/conflicts/flattened-body-type-vs-parameter-type.json`

```json
{
  "openapi": "3.0.3",
  "info": { "title": "Hoist", "version": "1" },
  "paths": {
    "/bucket": {
      "post": {
        "parameters": [
          { "name": "delete", "in": "query", "required": true, "schema": { "type": "string", "enum": ["true"] } }
        ],
        "requestBody": { "required": true, "content": { "application/json": { "schema": {
          "type": "object",
          "required": ["Delete"],
          "properties": {
            "Delete": { "type": "object", "properties": { "Quiet": { "type": "boolean" } } }
          }
        } } } },
        "responses": { "204": { "description": "ok" } }
      }
    }
  }
}
```

Observed: all phases pass, `compile exit 1`, and one warning, which is about the argument only:

```
POST /bucket: request body property 'Delete' is generated as argument 'bodyDelete': a parameter has the same Kotlin name, so the request body's prefix is added.
```

```kotlin
public suspend operator fun invoke(delete: Delete, bodyDelete: Delete) {
  val response = __client.post("bucket") {
    this.url.encodedParameters.append("delete", delete.value.encodeURLParameter())
    contentType(ContentType.Application.Json)
    setBody(Body(delete = bodyDelete))
  }
  ...
}

@Serializable
public enum class Delete(public val `value`: String) { @SerialName("true") True("true") }   // the parameter's type

@Serializable
public data class Delete(@SerialName("Quiet") public val quiet: Boolean? = null)              // the body property's type

@Serializable
internal data class Body(@SerialName("Delete") public val delete: Delete)
```

```
api/Bucket.kt:28:60: error: unresolved reference 'value' on receiver of type 'Bucket.Post.Delete'.
api/Bucket.kt:36:23: error: conflicting declarations:
api/Bucket.kt:46:23: error: conflicting declarations:
```

With the document's own parameter schema (`type: boolean, enum: [true]`, `<scratchpad>/repro/names-b/inline-parameter-type-vs-body-property-type.json`) the enum has a custom serializer and the run gives the document's eight messages: the two `conflicting declarations` plus `unresolved reference 'value'` (twice), `'Serializer'`, `annotation argument must be a compile-time constant`, `'entries'`, `'value'`. All follow from `Delete` resolving to the data class.

### 3. Body property `body` (not in the census)

`<scratchpad>/repro/conflicts/flattened-body-type-vs-body-class.json`. Found by trying the third name the operation class reserves.

```json
{
  "openapi": "3.0.3",
  "info": { "title": "Hoist", "version": "1" },
  "paths": {
    "/mail": {
      "post": {
        "requestBody": { "content": { "application/json": { "schema": {
          "type": "object",
          "properties": {
            "body": { "type": "object", "properties": { "text": { "type": "string" } } }
          }
        } } } },
        "responses": { "204": { "description": "ok" } }
      }
    }
  }
}
```

Observed: all phases pass, `diagnostics: []`, `compile exit 1`.

```kotlin
public suspend operator fun invoke(body: Body? = null) { ... setBody(Body(body = body)) ... }

@Serializable
public data class Body(public val text: String? = null)        // the property's type, hoisted

@Serializable
internal data class Body(public val body: Body? = null)        // the request body
```

```
api/Mail.kt:28:40: error: 'public' function exposes its 'internal' parameter type 'Body'.
api/Mail.kt:38:23: error: conflicting declarations:
api/Mail.kt:45:25: error: conflicting declarations:
```

### 4. Two hoisted types with one simple name: the second is dropped without a diagnostic

Body properties `foo-bar` = `{a: string}` and `foo_bar` = `{b: integer}`, both inline objects (same skeleton as spec 3). Run on 2026-11-22:

```kotlin
public suspend operator fun invoke(fooBar: FooBar? = null, fooBar2: FooBar? = null) {
  ... setBody(Body(fooBar = fooBar, fooBar = fooBar2)) ...
}

@Serializable
public data class FooBar(public val a: String? = null)   // the only FooBar; the type {b: integer} is not declared anywhere
```

The only diagnostic is the warning about the argument `fooBar2`. Both arguments have the type of the first property. This spec does not compile either, but on other errors: `Body` declares `fooBar` twice, both with `@SerialName("foo-bar")` (`argument already passed for this parameter`, `duplicate serial name`, `conflicting declarations`). Those are the property-name collision of `issues/property-kotlin-name-collisions.md` inside the internal `Body`; I did not trace them. Once they are fixed the dropped type would compile and send `{a}` where the document says `{b}`.

## What the spec says

A request body's property names are unrelated to parameter names (OAS 3.0.3 §4.7.10 Operation Object: `parameters` and `requestBody` are separate fields) and to the names the generator chooses for its own classes (`Response`, `Body`). `response`, `Delete` and `body` are ordinary property names. All four documents above are valid.

## Root cause

Traced by reading; each variant reproduced by a run.

- `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/ClientRendererRequestBody.kt:454-488`, `buildFlattenedBodyPublicTypes`: for every property of a flattened inline body it renders the property's inline type with `ownerClassName = methodClassName` and `nameOverride = nestedClassName.simpleName` (lines 465-470; 479-484 for `additionalProperties`). `Post.Body.Response` becomes `Post.Response`.
- `flattenedBodyRendering` (same file, lines 247-254) maps the original class name to `methodClassName.nestedClass(<that simple name>)`.
- Neither looks at what else the operation class declares. `addOperationInlineTypes` (`ClientRendererOperations.kt:135-147`) adds, into the same class and without comparing names: the inline parameter types (lines 136-140, named `inline.simpleName` = `name.toPascalCase()`, `InlineParameterScope.kt:11-17`), the cases of an overloaded body (141-143), these hoisted types (144), the standalone types of `OperationInlineModelScope` (145) and the `Body` class (146). `addOperationResponseType` (`ClientRendererOperations.kt:149-176`) then adds `Response`.
- `ClientRendererRequestBody.kt:487`: `.distinctBy { it.typeSpec.name }` keeps the first of two hoisted types with one simple name and drops the other without a diagnostic (variant 4).

`operationArguments` (`OperationArguments.kt`) tells the two *arguments* apart (`delete`, `bodyDelete`); nothing does the same for the type names.

Not checked: the other name sources of `addOperationInlineTypes` against each other (`directInlineTypeSpecs`, `methodTypeSpecs`, the form `Body` namespace, per-media-type response types such as `JsonResponse`).

## Correct final API

Both types exist under distinct names, each argument has its own type, and no type is dropped. The parameter's type and the generator's `Response` keep their names; the body property's type is the one that moves.

Open decision: where the type of a body property goes when its hoisted name is taken.

1. Rename it with the prefix the argument already gets: `invoke(delete: Delete, bodyDelete: BodyDelete)`, `invoke(response: BodyResponse? = null): Response`, `invoke(body: BodyBody? = null)`. One rule for argument and type; the name `BodyBody` is the cost.
2. Leave it nested in its owner: `invoke(delete: Delete, bodyDelete: Body.Delete)`. `Body` is `internal` when the body is flattened, so this needs `Body` (or a namespace of that name) to be public; for variant 3 the type would be `Body.Body`.
3. Never hoist: every inline type of a body property is `Body.X`, colliding or not. Uniform, and it changes the name of every hoisted type generated today.

Open decision: two body properties whose inline types have one simple name (`foo-bar` / `foo_bar`): number the second like its argument (`FooBar2`), or fail with a diagnostic. Dropping it silently is not an option.

Wire behaviour: unchanged in every case (`?delete=true`, body `{"Delete": {"Quiet": true}}`, body `{"response": {...}}`); `@SerialName` carries the JSON keys.

## Fix slice

- Renderer: `buildFlattenedBodyPublicTypes` receives the set of simple names the operation class already declares (inline parameter types, `Response` and the per-media-type response names, `Body`, `RequestType`, earlier hoisted types) and picks a free name by the chosen rule, or does not hoist. `publicTypeRemaps` (`ClientRendererRequestBody.kt:247-254`) follows from the type specs, so the references follow.
- Replace `distinctBy` at `:487` by the same allocation, and emit a warning when a type is renamed, like the one for the argument.
- The `admits...` helpers are generated from the context name (`Mappings.Post.Response.Delay...`); check that they follow the remap once the type is renamed. Not traced.

## Proof

- Failing test first: golden `ClientSpec` cases for the three reduced specs and the `foo-bar` / `foo_bar` pair, asserting two distinct type names and the argument types.
- Runtime: MockEngine test on the generated API of spec 2: the request has `?delete=true` and the body `{"Delete":{"Quiet":true}}`; of spec 1: the body `{"response":{"delay":{...}}}` is sent and the `201` body decodes into the response type.
- Integration tests: not checked whether `github.json`, `openai.yaml` or `youtrack.json` contain a flattened body property named `response`, `body` or like an inline parameter.

## Affected documents

- wiremock.org:admin [69ebc25f44cdc0ee5887]: `POST /__admin/mappings` and `PUT /__admin/mappings/{stubMappingId}` have an inline body with a property `response` and an inline response. `api/Admin.kt:432` (`Post.Response`, hoisted body type) against `:633` (`Post.Response`, the response); `:1785` against `:1984` (`sealed interface Response`) for the PUT. The 4 `unresolved reference 'DelayDistribution'` (`Admin.kt:4162..4440`, in the `admits` helpers) follow from it. These 8 are all of the document's errors.
- amazonaws.com:s3 [1eed5a530ab5251aee4b]: `POST /{Bucket}#delete` has query parameter `delete` (`type: boolean, enum: [true]`) and body property `Delete` (inline object). `api/BucketPath.kt:4804` `enum class Delete` against `:4831` `data class Delete`, both in `BucketPath.HashDelete.Post`. The document has 8 errors and all 8 are this operation.

Total 2. Variants 3 and 4 were not seen in the census.
