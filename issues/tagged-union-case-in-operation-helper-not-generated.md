# A tagged case of a union declared in an operation extends `model.TaggedCaseSerializer`, which is generated only with the models' helpers

Found 2026-11-23 (census `exploration/build/census-2026-11-22-fixes`, at `065d42f1`; re-run at `8383c7f1`).

**Status:** fixed in `8472dc06`: the helpers of the models are generated whenever a union anywhere in the document has a tagged case (`additionalFiles`, `Generate.kt`); the helper stays in the model package. Proved by `OperationTaggedCaseHelperSpec` (goldens `client/operation-tagged-case-helper/api` and `/model`; every generated declaration that a generated file imports is declared) and `OperationTaggedCaseHelperRuntimeTest`; linode.com compiles. Left open: no warning for a case without the discriminator property; with one package for models and client, a document that needs both helper files gets two `SerializationSupport` files in one package (read in the code, not run).

Stage: compile. 1 of 1,547 documents (linode.com; it stopped in typed until `0af4488f`). An inline union with a discriminator, in a response or request body, whose cases partly lack the discriminator property: the cases without the property are declared in the operation with a serializer that writes and checks their tag, `object Serializer : TaggedCaseSerializer<B>(...)`. The class is imported from the model package. It is part of the model package's `SerializationSupport.kt`, which is generated only when a component schema needs the union helpers. When none does, the helper is nowhere: `unresolved reference 'TaggedCaseSerializer'`. The document does not follow the rule for discriminators and is readable; the generator reads it.

`issues/discriminated-subtype-serializer-without-tag.md` (fixed in `8a45c189`) introduced the helper for the cases of a discriminated base, which are always models; this is the case in the client package that was not covered.

## Reproducer

`<scratchpad>/repro/exposed/inline-discriminated-union-tagged-case-helper-missing.json`

```json
{"openapi":"3.0.1","info":{"title":"t","version":"1"},
 "paths":{"/p":{"get":{"responses":{"200":{"description":"ok","content":{"application/json":{"schema":
   {"type":"object","properties":{"data":{"discriminator":{"propertyName":"type"},
     "oneOf":[{"$ref":"#/components/schemas/A"},{"$ref":"#/components/schemas/B"}]}}}}}}}}}},
 "components":{"schemas":{
   "A":{"type":"object","properties":{"type":{"type":"string","enum":["x","y"]},"a":{"type":"string"}}},
   "B":{"type":"object","properties":{"b":{"type":"integer"}}}}}}
```

Observed (run 2026-11-23): all phases pass, `diagnostics: []`, `compile exit 1`. Files: `api/P.kt`, `api/T.kt`, `api/SerializationSupport.kt`, `model/Admits.kt`; no `model/SerializationSupport.kt`. In `api/P.kt`:

```kotlin
import io.github.nomisrev.openapi.generated.model.TaggedCaseSerializer
...
    public data class Response(public val `data`: Data? = null) {
      @Serializable(with = Data.Serializer::class)
      public sealed interface Data {
        @Serializable
        public data class A(public val type: Type? = null, public val a: String? = null) : Data { enum class Type { X, Y } }

        @OptIn(ExperimentalSerializationApi::class)
        @KeepGeneratedSerializer
        @Serializable(with = B.Serializer::class)
        public data class B(public val b: Long? = null) : Data {
          public object Serializer : TaggedCaseSerializer<B>(B.generatedSerializer(), "type", "B")
        }

        public object Serializer : KSerializer<Data> { ... "x", "y" -> A ... "B" -> B ... }
      }
    }
```

```
api/P.kt:3:51: error: unresolved reference 'TaggedCaseSerializer'.
api/P.kt:82:30: error: argument type mismatch: actual type is 'KClass<P.Get.Response.Data.B.Serializer>', but 'KClass<out KSerializer<*>>' was expected.
api/P.kt:87:38: error: unresolved reference 'TaggedCaseSerializer'.
```

The second message is the cascade of the third: the supertype of `B.Serializer` is unresolved.

Variants, run on 2026-11-23:

- `<scratchpad>/repro/exposed/tagged-direct-response.json`: the union is the response schema itself. The same three errors (`P.Get.Response.B.Serializer`).
- `<scratchpad>/repro/exposed/tagged-control-component.json`: the union is a component `U` and the response is `$ref U`. Compiles: `model/SerializationSupport.kt` is generated and has `TaggedCaseSerializer`.
- Neither case has the property `type` (the first spec tried): compiles, the union is `@JsonClassDiscriminator("type")` with `@SerialName("A")` / `@SerialName("B")`, and warns twice with `optional-discriminator`. A tagged case exists only when some cases have the property and some do not.

## What the spec says

A `discriminator` next to `oneOf` names "the property in the payload that will hold the discriminator value" (OAS 3.0.1 §4.7.25 Discriminator Object), and "the discriminator field MUST be a required field" (§4.7.24.2 Composition and Inheritance). `B` does not define `type`, and `A` does not require it and restricts it to `x` and `y`, which are not schema names. The document breaks the rule and can be read: without a `mapping` the tag of a case is its schema name.

By the project's rule this is accepted with a warning. The reproducer reports none (`diagnostics: []`); the variant where no case has the property reports `optional-discriminator`. Why the mixed shape has no warning was not traced.

## Root cause

Traced by reading; the control matches it.

1. `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/RenderedUnionCase.kt:218-223`, `taggedCaseOrNull`: a case of a union dispatched by `UnionDispatch.TaggedCustom` that is not a top-level model, has no property for the tag and has one tag gets a `DiscriminatorTag`. The cases of an inline union are copies under the operation, so `B` qualifies.
2. `ObjectRenderer.kt:484-492`, `taggedCaseSerializerTypeSpec`: the case's serializer extends `ClassName(config.modelPackage.toPackageName(), TaggedCaseSerializerName)`: always the model package, also for a class of the client package.
3. `Generate.kt:98-106`, `additionalFiles`: the model package's `SerializationSupport.kt` is generated only `if (needsSerializationUtils)`, which is `models.any(Model::requiresSerializationUtils)` (`:99`): component schemas only. `discriminated` (`:101-102`) does look at the unions of the operations (`unions()`), but it only chooses what the file contains; it does not cause the file.
4. `ClientRenderer.kt:74-76`: the client package gets its own copy of the helpers for its inline unions, `generateSerializationUtils(config.copy(modelPackage = config.apiPackage))`, with the default `discriminated = false` (`SerializationUtilsRenderer.kt:38-42`, `:52-55`): no `TaggedCaseSerializer` in it, and the reference of step 2 would not point at it anyway.

So the helper exists only when some component schema needs the union helpers. In linode.com none does, and in the reproducer `A` and `B` are plain objects.

## Correct final API

The generated types are as observed; the helper they extend exists.

```kotlin
// api/P.kt, unchanged
public data class B(public val b: Long? = null) : Data {
  public object Serializer : TaggedCaseSerializer<B>(B.generatedSerializer(), "type", "B")
}
```

Wire: `{"data":{"type":"B","b":1}}` decodes to `Response(data = Data.B(b = 1))`, and `Data.B(b = 1)` is written as `{"type":"B","b":1}`.

Open decision: where the helper of a client-package case lives. (1) In the model package, as the reference says today: the models' `SerializationSupport.kt` is then generated whenever an operation has a tagged case, also when no model needs it. (2) In the client package's copy of the helpers, which the client package already has for its inline unions; the reference of step 2 then follows the package of the class.

Not decided here, seen in the reproducer: the tags of `A` are its enum values `x` and `y` and the tag of `B` is its schema name, and a payload without `type` is tried against both cases. Whether a case whose discriminator property is an enum is selected by those values is a question for `issues/discriminator-without-mapping-ignored.md`.

## Fix slice

- Renderer: one answer to "which package has `TaggedCaseSerializer` for this class" used by `taggedCaseSerializerTypeSpec` and by the code that decides the files (`additionalFiles`, `generateClientFiles`), so that the reference and the declaration cannot disagree.
- `clientNeedsSerializationUtils()` (`ClientRenderer.kt:27-30`) or `needsSerializationUtils` (`Generate.kt:99`) includes "an operation declares a tagged case", depending on the decision.
- The warning for a case without the discriminator property in the mixed shape.

## Proof

- Failing test first: golden `ClientSpec` case for the reproducer and the direct-response variant; a test over the generated files that every imported helper is declared in one of them.
- Runtime: MockEngine on the generated API: `200 {"data":{"type":"B","b":1}}` decodes to `Data.B`, `200 {"data":{"type":"x","a":"s"}}` to `Data.A`; encoding `Data.B(1)` writes the tag.
- Integration tests: not checked for `github.json`, `openai.yaml`, `youtrack.json`. YouTrack has discriminated bases, which are models and generate the models' file.

## Affected documents

- linode.com [329eee6b9a8b6aca780c]: `GET /tags/{label}`, `200`, `data[].data` = `oneOf [Linode, Domain, Volume, NodeBalancer]` with `discriminator: {propertyName: type}`. `Linode` and `Domain` have a property `type`, `Volume` and `NodeBalancer` do not: `api/Tags.kt:557` and `:607` extend `TaggedCaseSerializer`, imported at `:6`; the run has `api/SerializationSupport.kt` and no `model/SerializationSupport.kt`. Its only 5 errors (2 unresolved supertypes, the import, 2 cascades; full run on 2026-11-23).

Total 1. The census was not scanned for the shape; linode.com is the only document with this message in the census at `065d42f1`. Verified by running: the reproducer, the three variants and the full document.
