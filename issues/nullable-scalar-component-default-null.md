# A nullable scalar component with `default: null` is a value class with `value: Long = null`

Found 2026-11-23 (census `exploration/build/census-2026-11-22-fixes`, at `065d42f1`; re-run at `8383c7f1`).

**Status:** open

Stage: compile. 1 of 1,547 documents (telnyx.com; it was stopped by an error diagnostic until `347f754e`). A component schema that is a nullable integer, number, string or boolean and declares `default: null` is generated as a value class around the scalar. The wrapped value is made non-null (the nullability belongs to the uses of the component), and it keeps the default `null`: `public val value: Long = null`. The document is valid.

## Reproducer

`<scratchpad>/repro/exposed/nullable-component-default-null.json`

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},
 "paths":{"/p":{"get":{"responses":{"200":{"description":"ok","content":{"application/json":{"schema":{"$ref":"#/components/schemas/W"}}}}}}}},
 "components":{"schemas":{"W":{"type":"integer","nullable":true,"default":null}}}}
```

Observed (run 2026-11-23): all phases pass, `diagnostics: []`, `compile exit 1`. The whole file `model/W.kt`:

```kotlin
@JvmInline
@Serializable
public value class W(
  @Required
  public val `value`: Long = null,
)
```

```
model/W.kt:12:30: error: null cannot be a value of a non-null type 'Long'.
```

Variants of `W`, run on 2026-11-23 (`<scratchpad>/repro/exposed/v-string.json`, `v-nodefault.json`, `v-default5.json`, `v-array.json`, `v-enum.json`):

| `W` | Generated | Compiles |
| --- | --- | --- |
| `type: string, nullable: true, default: null` | `value class W(@Required val value: String = null)` | no, the same error |
| `type: integer, nullable: true` (no default) | `value class W(val value: Long)` | yes |
| `type: integer, nullable: true, default: 5` | `value class W(@Required val value: Long = 5L)` | yes |
| `type: array, items: string, nullable: true, default: null` | `value class W(@Required val items: List<String>? = null)` | yes; here the wrapped value stays nullable |
| `type: string, enum: [a, b], nullable: true, default: null` | `enum class W` | yes |

## What the spec says

`nullable`: "Allows sending a `null` value for the defined schema." `default`: "Unlike JSON Schema, the value MUST conform to the defined type for the Schema Object defined at the same level." (OAS 3.0.0, Schema Object, fixed fields; the document declares 3.0.0.) `null` conforms to a nullable schema. The value on the wire is the bare number or `null`.

## Root cause

Traced by reading; the variants match it.

1. `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/transformers/Enum.kt:245-253`, `nullDefault(permitsNull)`: for a nullable schema `default: null` is `Model.Default.Null`; for a schema that is not nullable it is dropped with a warning. `W` is nullable, so its primitive model is `Model.Primitive.Int(default = Null, isNullable = true)`.
2. `typed/.../transformers/Primitive.kt:17-24`: a primitive that is a component (`ResolvedSchema.Reference`) is wrapped: `Model.Object.value(context = reference, property = inner, isScalarWrapper = true)`.
3. `typed/.../Model.kt:430-445`, `Model.Object.value`: the wrapped property is `property.with(description = null, isNullable = false)` (`:439`), and the object takes `property.isNullable` for itself (`:441`). The nullability moves from the value to the wrapper, and the default stays on the value. This is the decision that produces the output: a non-null property with the default `null`.
4. `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/ObjectRenderer.kt:718`: `Model.Default.Null -> CodeBlock.of("null")` is written as the default of the constructor parameter of the value class (`ObjectRenderer.kt:109-122`).

The array variant keeps `List<String>?` because the wrapper of a list is built elsewhere (`transformers/Collection.kt:70`); that path was not read further.

## Correct final API

Open decision: where the `null` of a nullable scalar component lives.

1. In the uses, as today without the default: `value class W(val value: Long)`, and a use is `W?`. The component's `default: null` then says nothing the wrapper can hold and is not a default of the wrapped value; whether a property `w: {$ref: W}` gets `= null` from it is the property's own optionality, as today.
2. In the wrapper: `value class W(val value: Long? = null)`, as the list variant is generated today. A use is `W`, and `W()` is the `null` value.

Under option 1:

```kotlin
@JvmInline
@Serializable
public value class W(public val `value`: Long)
```

Wire: `200 5` decodes to `W(5)`; `200 null` is the `null` of the operation's `W?`.

Open decision, the same question for a default that is not `null`: `default: 5` on the component is today the default of the wrapped value, `W()` is `W(5)`, with `@Required` so that it is always written. Whether a component's default belongs on its wrapper at all (rather than on the properties and parameters that refer to it) is not decided anywhere in `issues/`.

Not checked: what a property or a parameter that refers to such a component generates as its own default.

## Fix slice

- Typed: in `Model.Object.value`, do not keep `Model.Default.Null` on a value that is made non-null (option 1), or keep the value nullable (option 2); one rule for the scalar and the list wrapper.
- A guard in the renderer: a parameter whose type is not nullable never gets the default `null`.

## Proof

- Failing test first: a typed test that `W` has no property that is non-null with the default `Null`; a golden model case for the reproducer and the string variant.
- Round trip: decode `5` and `null` through an operation that returns `W`, and through a property `w: {$ref: W}` of an object.
- Integration tests: not checked for `github.json`, `openai.yaml`, `youtrack.json`; they compile, so they have no such component.

## Affected documents

- telnyx.com [fdcd6db9a4cde671c8fc]: `components.schemas.WebhookTimeoutSecs` = `{type: integer, nullable: true, default: null, minimum: 0, maximum: 30}`. `model/WebhookTimeoutSecs.kt:15`. Its only error (full run on 2026-11-23).

Total 1. A script scan of the census specs (a component schema of a scalar type without `enum` that is nullable and has `default: null`) finds no other document. Verified by running: the reproducer, the five variants and the full document.
