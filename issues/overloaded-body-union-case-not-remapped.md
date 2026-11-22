# A case of an overloaded body that is itself a union is declared as `<Method>.<Case>` and referenced as `<Method>.Body.<Case>`

Found 2026-11-22 (census `exploration/build/census-2026-11-22-exact`, at `5e51e36d`).

**Status:** fixed in `4a435e0a`: `directOverloadedBodyCandidateOrNull` registers the remap for a union case too. Proved by `OverloadedUnionBodySpec` (golden `client/overloaded-union-body`) and `OverloadedUnionBodyRuntimeTest`; nexmo.com:messages-olympus compiles (re-checked with `--filter`). Left open: a discriminated object as a case of an overloaded body has neither a declaration nor a remap, and was not tested.

Stage: compile. 1 of 1,547 documents (nexmo.com:messages-olympus); all 8 of its errors are this. An inline `oneOf` body gets one `invoke` overload per case. A case that is an inline object is declared in the operation class and referenced there. A case that is itself an inline union is declared in the same place, but the overload still names it by its context name under `Body`, which does not exist. The source document is valid. `issues/route-inline-type-owner-class-mismatch.md` (open) lists messages-olympus under `unresolved reference 'Root'` and attributes it to the path `/`; for this document that is the wrong cause.

## Reproducer

`<scratchpad>/repro/bodies/overloaded-union-case-not-remapped.json`

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},
 "paths":{"/query":{"post":{
   "responses":{"200":{"description":"ok"}},
   "requestBody":{"required":true,"content":{"application/json":{"schema":{"oneOf":[
     {"title":"SMS","oneOf":[
       {"type":"object","required":["a"],"properties":{"a":{"type":"string"}}}]},
     {"title":"MMS","oneOf":[
       {"type":"object","required":["b"],"properties":{"b":{"type":"string"}}},
       {"type":"object","required":["c"],"properties":{"c":{"type":"string"}}}]}]}}}}}}}}
```

Observed (re-run 2026-11-22): all phases pass, `diagnostics: []`, `compile exit 1`.

```kotlin
public class Post internal constructor(private val __client: HttpClient) {
  public suspend operator fun invoke(body: SMS) { ... setBody(body) ... }

  public suspend operator fun invoke(body: Post.Body.MMS) {
    val response = __client.post("query") {
      contentType(ContentType.Application.Json)
      setBody(body)
    }
    if (response.status.value != 200) throw ResponseException(response, "")
  }

  @Serializable
  public data class SMS(public val a: String)

  @Serializable(with = MMS.Serializer::class)
  public sealed interface MMS {
    @Serializable public data class B(public val b: String) : MMS
    @Serializable public data class C(public val c: String) : MMS
    public object Serializer : KSerializer<MMS> { ... }
  }
}
```

```
api/Query.kt:45:51: error: unresolved reference 'Body'.
api/Query.kt:48:9: error: cannot infer type for type parameter 'T'. Specify it explicitly.
```

There is no `Post.Body`. `SMS` works because a one-branch `oneOf` is an object.

## What the spec says

`oneOf` branches are Schema Objects and may themselves use `oneOf` (OAS 3.0.3 §4.7.24). The body is one of `{"a":...}`, `{"b":...}`, `{"c":...}`.

## Root cause

Traced.

- Declaration: `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/ClientRendererRequestBody.kt:667-685`, `directInlineTypeSpecs`: every case of the `OverloadedBody` that is a `ContextHolder`, a union included, is rendered with `ownerClassName = methodClassName` and its simple name: `Post.MMS`.
- Reference: `distinctCaseSignatures` (same file, `:687-697`): `inlineModelScope.remap(case.model.toTypeName(config))`. The remap from the context name `<Path>.Post.Body.MMS` to `Post.MMS` is registered by `directOverloadedBodyCandidateOrNull` (`renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/OperationInlineModelScope.kt:229-252`) for `Model.Object` and `Model.Enum` only; `else -> null` at `:250`. A union case has no candidate, so its raw context name is emitted.

`Root` in the nexmo message comes from `TypeMapping.kt:81` (`toClassName`: `ifEmpty { listOf("Root") }`) for the path `/`. It is not the cause: the reduced spec is on `/query` and fails the same way, and a remap replaces the whole name. Inferred from the reduced spec failing on another path; not tested whether `/` alone still fails for other constructs.

## Correct final API

```kotlin
public suspend operator fun invoke(body: SMS)
public suspend operator fun invoke(body: MMS)     // Post.MMS, the sealed interface declared once in the operation

@Serializable public data class SMS(public val a: String)
@Serializable(with = MMS.Serializer::class) public sealed interface MMS { data class B(...) : MMS; data class C(...) : MMS }
```

Wire: `Content-Type: application/json`; `invoke(SMS(a = "x"))` sends `{"a":"x"}`, `invoke(MMS.B(b = "x"))` sends `{"b":"x"}`.

## Fix slice

- Renderer: `directOverloadedBodyCandidateOrNull` registers a union case (`Model.Union`, and `Model.DiscriminatedObject` if `directInlineTypeSpecs` declares it) as it registers objects and enums, so the reference is remapped to where `directInlineTypeSpecs` declares the type.
- Check the names inside the union (`MMS.B`, the serializer's descriptor name, the `admits...` helpers) once the reference compiles; in the observed output the descriptor name is already `...Query.Post.MMS`. Not traced further.
- `issues/route-inline-type-owner-class-mismatch.md` should drop messages-olympus from its `Root` list when this is fixed (not edited here).

## Proof

- Failing test first: golden `ClientSpec` case of the reproducer.
- Runtime: MockEngine test on the generated API: `invoke(Post.MMS.C(c = "x"))` sends `{"c":"x"}`.
- Integration tests: not checked whether `github.json`, `openai.yaml` or `youtrack.json` have an inline `oneOf` body with a case that is itself an inline union.

## Affected documents

- nexmo.com:messages-olympus [9072255cb991c6d55be2]: `POST /`, `application/json` = `oneOf` of five titled `oneOf`s (SMS, MMS, WhatsApp, Messenger, Viber). `invoke(body: SMS)` compiles; the four others are `invoke(body: Root.Post.Body.MMS)` etc. (`MessagesAPI.kt:125, 141, 157, 173`). `MMS`, `WhatsApp`, `Messenger`, `Viber` are declared as sealed interfaces directly in `Post` (`:227, :349, :602, :860`). All 8 errors are this.

Total 1. Verified by running: the reduced spec. The document verified by source and spec.
