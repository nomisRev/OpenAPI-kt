# The inline type of `additionalProperties` is referenced by its context name when its owner is rendered under another name

Found 2026-11-22 (census `exploration/build/census-2026-11-22-exact`, at `5e51e36d`).

**Status:** fixed in `ee92aadd`: the property, both serializer calls and the admits check (`AdmitsRenderer.kt`, `objectAdmits`, a third site found by the request-body twin) get the remap of the owner. Proved by `AdditionalPropertiesRenamedOwnerSpec` (golden `client/additional-properties-renamed-owner`: array item, response case, `oneOf` body case) and `AdditionalPropertiesRenamedOwnerRuntimeTest`. appcenter.ms goes from 26 errors to 2, both `issues/inline-array-body-flattened-as-object.md`. Left open: `serializerClassName` applies the two remaps in the other order than `renderProperty`; no case where that differs is known.

Stage: compile. 1 of 1,547 documents (appcenter.ms, at 2 operations; all its errors but one). An inline object with `properties` and a typed `additionalProperties` gets a nested class `AdditionalProperties`. When the owner is rendered under a name other than its context name (the item of a response array, named after its properties; a response case such as `Ok`), the nested class is declared under the new name, but the `additional` property and the custom serializer still name it under the old one. The source document is valid. `issues/discriminated-case-additional-properties-not-inherited.md` is about something else.

## Reproducer

Both re-run with `run.sh` on 2026-11-22. In both: all phases pass, `diagnostics: []`, `compile exit 1`.

### The owner is the item of a response array

`<scratchpad>/repro/bodies/additional-properties-renamed-owner-item.json`

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},
 "paths":{"/query":{"post":{"responses":{"200":{"description":"ok","content":{"application/json":{"schema":{
   "type":"array","items":{
     "type":"object",
     "properties":{"x":{"type":"string"}},
     "additionalProperties":{"type":"object","properties":{"a":{"type":"string"}}}}}}}}}}}}}
```

```kotlin
public suspend operator fun invoke(): List<X>

@KeepGeneratedSerializer
@Serializable(with = X.Serializer::class)
public data class X(
  public val x: String? = null,
  public val additional: Map<String, Post.Response.AdditionalProperties>? = null,
) {
  @Serializable
  public data class AdditionalProperties(public val a: String? = null)

  public object Serializer : KSerializer<X> {
    override fun serialize(encoder: Encoder, `value`: X) {
      ...
      value.additional?.forEach {
        content[it.key] = json.encodeToJsonElement(Post.Response.AdditionalProperties.serializer(), it.value)
      }
      ...
    }
    override fun deserialize(decoder: Decoder): X {
      ...
      val additional = (element - knownNames)
        .mapValues { json.decodeFromJsonElement(Post.Response.AdditionalProperties.serializer(), it.value) }
        .ifEmpty { null }
      ...
    }
  }
}
```

```
api/Query.kt:44:42: error: serializer was not found for type '??? (Unresolved qualified name: Post.Response.AdditionalProperties)'. To use a context serializer as the fallback, explicitly annotate type or property with '@Contextual'.
api/Query.kt:44:47: error: unresolved reference 'Response'.
api/Query.kt:65:37: error: argument type mismatch: actual type is '() -> Unit', but '(String, ??? (Unresolved qualified name: Post.Response.AdditionalProperties)) -> Unit' was expected.
api/Query.kt:66:24: error: unresolved reference 'key'.
api/Query.kt:66:36: error: cannot infer type for type parameter 'T'. Specify it explicitly.
api/Query.kt:66:61: error: unresolved reference 'Response'.
```

(first 6 of 12 or more; the rest are the same references at `:66`, `:77`, `:78`.)

### The owner is a response case

`<scratchpad>/repro/bodies/additional-properties-renamed-owner-case.json`

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},
 "paths":{"/query":{"post":{"responses":{
   "200":{"description":"ok","content":{"application/json":{"schema":{
     "type":"object",
     "properties":{"x":{"type":"string"}},
     "additionalProperties":{"type":"object","properties":{"a":{"type":"string"}}}}}}},
   "default":{"description":"e","content":{"application/json":{"schema":{
     "type":"object","properties":{"m":{"type":"string"}}}}}}}}}}}
```

```kotlin
public sealed interface Response {
  @KeepGeneratedSerializer
  @Serializable(with = Ok.Serializer::class)
  public data class Ok(
    public val x: String? = null,
    public val additional: Map<String, Response.AdditionalProperties>? = null,
  ) : Response {
    @Serializable
    public data class AdditionalProperties(public val a: String? = null)
    ...
  }
  ...
}
```

```
api/Query.kt:46:44: error: serializer was not found for type '??? (Unresolved qualified name: Response.AdditionalProperties)'. To use a context serializer as the fallback, explicitly annotate type or property with '@Contextual'.
api/Query.kt:46:53: error: unresolved reference 'AdditionalProperties'.
api/Query.kt:67:39: error: argument type mismatch: actual type is '() -> Unit', but '(String, ??? (Unresolved qualified name: Response.AdditionalProperties)) -> Unit' was expected.
api/Query.kt:68:26: error: unresolved reference 'key'.
api/Query.kt:68:38: error: cannot infer type for type parameter 'T'. Specify it explicitly.
api/Query.kt:68:67: error: unresolved reference 'AdditionalProperties'.
```

Control (re-run 2026-11-22, `compile exit 0`): the same object as the only response is `invoke(): Response` with `data class Response(..., additional: Map<String, AdditionalProperties>? = null)` and `AdditionalProperties` nested in it; there the names agree.

## What the spec says

`properties` together with `additionalProperties: <schema>` is a plain Schema Object (OAS 3.0.3 §4.7.24): the named properties are typed by `properties`, every other key by the `additionalProperties` schema.

## Root cause

Traced.

- `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/ObjectRenderer.kt:391-392`, `renderAdditionalProperty`: `val valueType = ap.value.toTypeName(config)`, the raw context name (`...Response.AdditionalProperties`).
- Properties go through `renderProperty` (`:314-318`), which applies `remapTypeNames(externalTypeNames)` and `remapNestedClassName(originalClassName, effectiveClassName)` when the class is rendered under `classNameOverride`. The additional-properties type gets neither, and the serializer uses `additionalPropertyKind.valueType.serializerCode(config)` without the class names (`:516`, `:559`).
- The nested class itself is declared under the effective class (`:165-184`, `childClassNameOverride`).

So declaration and reference disagree whenever `effectiveClassName != className`: a hoisted array item (`collectionItemSimpleName`, `OperationInlineModelScope.kt:356`) or a response case (`buildInlineResponseCaseTypeSpec`, `ClientRendererResponses.kt:542`).

Inferred, not run: request bodies whose owner is renamed fail the same way; the code path is the same `toTypeSpec`.

## Correct final API

```kotlin
public data class X(
  public val x: String? = null,
  public val additional: Map<String, AdditionalProperties>? = null,   // X.AdditionalProperties
) {
  @Serializable public data class AdditionalProperties(public val a: String? = null)
}

public sealed interface Response {
  public data class Ok(
    public val x: String? = null,
    public val additional: Map<String, AdditionalProperties>? = null, // Response.Ok.AdditionalProperties
  ) : Response { ... }
}
```

Wire: `{"x":"1","k":{"a":"v"}}` decodes to `x = "1"`, `additional = mapOf("k" to AdditionalProperties(a = "v"))` and encodes back to the same object.

## Fix slice

- Renderer: `renderAdditionalProperty` applies to the value type the two remappings `renderProperty` applies (`externalTypeNames`, then `originalClassName` -> `effectiveClassName`), and the two `serializerCode` calls (`ObjectRenderer.kt:516`, `:559`) use the remapped type.

## Proof

- Failing test first: `ObjectSpec` / `ClientSpec` golden cases for both reduced specs.
- Runtime: MockEngine test on the generated API: the `200` body `[{"x":"1","k":{"a":"v"}}]` decodes into `List<X>` with `additional["k"]?.a == "v"`; a round trip through the serializer returns the same JSON.
- A request-body twin (the inferred case) as a third golden.
- Integration tests: not checked for `github.json`, `openai.yaml`, `youtrack.json`.

## Affected documents

- appcenter.ms [c85f37a5cdb6fcd7bb91]: `GET /v0.1/apps/{owner_name}/{app_name}/branches`, 200 = array of an object with 2 properties and `additionalProperties` = inline object: item class `ConfiguredAndLastBuild` with `additional: Map<String, Response.AdditionalProperties>` (`V01.kt:7367`; the class is nested at `:7374`). `GET .../branches/{branch}/config`, 200 = `allOf` of such an object next to a `default`: case `Ok` (`V01.kt:7644`, class at `:7651`). All its errors but one (`:25830`, cause `issues/inline-array-body-flattened-as-object.md`) are these two sites and their serializers (`:7426-7439`, `:7876-7889`). `POST` / `PUT` on the same path compile: there the type is `data class Response`.

Total 1. Verified by running: both reduced specs.
