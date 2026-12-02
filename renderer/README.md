# Module OpenAPI Kotlin Renderer

JVM-only renderer that turns the transformed `ApiTree` / `Model` graph into KotlinPoet source files.

The main entry points live in [`Generate.kt`](./src/jvmMain/kotlin/io/github/nomisrev/openapi/Generate.kt):

- `OpenAPI.generate(...)`
- `OpenAPI.generateWithDiagnostics(...)`
- `ApiTree.render(...)`
- `ApiTree.generateClient(...)`

The renderer does not work directly on raw OpenAPI JSON shapes. It renders the normalized model graph produced by the parser + typed layers. That matters for a few cases:

- read/write splits can produce `Read` / `Write` model variants
- discriminated `allOf` inheritance arrives as `Model.DiscriminatedObject`
- discriminated `oneOf` / `anyOf` cases may already have referenced branches inlined, discriminator fields stripped, and a single remaining object payload hoisted
- named top-level collections are already normalized into a single-field wrapper model

## Wide object models

For JVM output, an object becomes a builder-backed class when its data-class methods would exceed
255 JVM parameter slots. Construct it with `Model { property = value }` and copy it with
`model.copy { property = value }`. Getters retain their Kotlin types. Required fields without a
default must be assigned, including required nullable fields. The wire object stays flat.

To select the builder earlier, set `RenderConfig(maxDataClassJvmSlots = 240)` or configure Gradle:

```kotlin
openApi {
    maxDataClassJvmSlots.set(240)
}
```

The ceiling is inclusive and accepts 1 through 255. An explicit ceiling applies to all selected
targets. With the setting unset, only target sets containing JVM use the automatic cutoff.
Changing it can affect constructor calls, copying and destructuring in the generated API.

## Wide operation methods

The receiver, suspend continuation, parameter types and Kotlin default-argument masks determine
whether an operation fits the JVM's 255-slot limit. Above the limit, construct the request with a
typed lambda, for example `api.tasks.get { addressCity = "New York" }`. Builder properties use the
same defaults and wire encoders as ordinary arguments. Leaving an optional query argument unset
omits its key, even when the schema declares a default. Explicitly assigning the schema default
sends it. Assign required arguments before sending.

Set `openApi { maxOperationJvmSlots.set(240) }` in Gradle or
`RenderConfig(maxOperationJvmSlots = 240)` to switch earlier. The inclusive ceiling accepts
1 through 255 and applies across the selected targets when explicit. With the setting unset,
the automatic cutoff applies when JVM is a target. For a method with multiple overloads, a wide
overload takes its own request type, for example `post(Post.Request().apply { token = "abc" })`,
so Kotlin can resolve the call.

## Rendering Pipeline

1. Parse OpenAPI into `ApiTree`.
2. Filter request-body variants that are unsupported for code generation.
3. Generate model files from `ApiTree.models`.
4. Generate client files from the route tree.
5. Emit shared serialization helpers when unions or `additionalProperties` serializers need them.

## Decision Tree

```text
OpenAPI schema (after normalization into renderer models)
├─ Normalized as `Model.Union` (`oneOf` / `anyOf`)?
│  ├─ Has discriminator?
│  │  └─ Render a sealed interface with nested cases
│  │     ├─ Object / enum / unit case -> nested subtype directly
│  │     └─ Primitive / collection / union case
│  │        -> nested wrapper value class around `value`
│  │     └─ Reference case
│  │        -> rare fallback, typically only when normalization could not inline the branch
│  └─ No discriminator
│     ├─ Exactly `enum + string`?
│     │  └─ Render the "open enum" pattern:
│     │     sealed interface + enum subtype + raw string value class + custom serializer
│     └─ Otherwise
│        └─ Render a sealed interface + custom serializer
│           ├─ `anyOf` with object-only cases and unique keys
│           │  -> dispatch by key presence first
│           └─ fallback
│              -> try cases in deserialization-priority order
├─ Normalized as `Model.DiscriminatedObject`?
│  └─ Render a sealed interface for the base type
│     ├─ shared properties present on every subtype with the same rendered type
│     │  -> abstract properties on the interface
│     └─ each subtype
│        -> nested object model (same rules as `Model.Object` below)
├─ Normalized as `Model.Enum`?
│  └─ Render `enum class`
│     ├─ raw wire values that are not valid Kotlin identifiers
│     │  -> keep `@SerialName`
│     └─ if any wire value differs from the Kotlin entry name
│        -> add `value: String` to every enum entry
├─ Normalized as `Model.Object`?
│  └─ Render an object model
│     ├─ no remaining properties, and the schema never had properties stripped
│     │  -> `data object`
│     ├─ no remaining properties, but read/write filtering stripped them away
│     │  -> plain `class()`
│     ├─ transparent wrapper with one property and no `additionalProperties`
│     │  -> `@JvmInline value class`
│     ├─ widest data-class method exceeds the configured slot ceiling
│     │  -> immutable class with a builder and flat serializer
│     └─ otherwise
│        -> `data class`
│     + `additionalProperties: true`
│       -> `additional: JsonObject?` + custom serializer
│     + `additionalProperties: <schema>`
│       -> `additional: Map<String, T>?` + custom serializer
├─ Normalized as `Model.Collection`?
│  ├─ Inline position (property / parameter / response body)
│  │  -> `List<T>`
│  │  -> `JsonArray` when `items` is free-form JSON
│  └─ Named top-level collection schema
│     -> already normalized into a single-field wrapper object
│     -> renders like a one-property object, usually `@JvmInline value class Name(val items: List<T>)`
└─ Leaf scalar / special model
   ├─ `string` + `format: date` -> `LocalDate`
   ├─ `string` + `format: date-time` -> `Instant`
   ├─ `string` + `format: uuid` -> `Uuid`
   ├─ `string` + binary/byte format -> `ByteArray`
   ├─ plain `string` -> `String`
   ├─ `integer` / `number` / `boolean` -> Kotlin primitive
   ├─ free-form schema `{}` -> `JsonElement`
   ├─ reference -> generated class name for that context
   └─ empty-body / explicit unit model -> `Unit`
```

## Object Rules

- Property names are converted to Kotlin parameter names. When the wire name changes, the renderer adds `@SerialName`.
- Optional properties render as nullable constructor parameters with `= null`.
- Required nullable properties stay nullable without a default, except when an OpenAPI default exists; then the constructor still defaults to `null` so callers can omit the field.
- Descriptions become KDoc.
- Nested inline object, enum, and union models are emitted as nested Kotlin types inside the owning class/interface.
- When the same component name exists in both read and write contexts, the renderer appends `Read` / `Write` to the generated class name.

## Discriminated Union Assumptions

- The typed layer is responsible for choosing the discriminator literal for a discriminated case.
- Tag-only discriminator fields are expected to be removed from case payloads before rendering, so generated subtype constructors do not expose the discriminator property.
- Referenced discriminated cases are usually already inlined, which is why discriminated unions now render shallow nested cases instead of wrapper classes around standalone component models.

## Union Deserialization Order

Non-discriminated unions are intentionally not tried in declaration order. The serializer prefers more specific shapes first:

1. Objects without `additionalProperties`, with higher-property-count objects first
2. Objects with typed `additionalProperties`
3. Objects with free-form `additionalProperties`
4. Discriminated objects
5. Nested unions
6. Enums
7. Collections
8. References
9. Primitive numeric / boolean / unit cases
10. `Uuid`, `LocalDate`, `Instant`, `ByteArray`
11. Plain `String`
12. Free-form JSON

The implementation lives in:

- [`UnionRenderer.kt`](./src/jvmMain/kotlin/io/github/nomisrev/openapi/UnionRenderer.kt)
- [`RenderedUnionCase.kt`](./src/jvmMain/kotlin/io/github/nomisrev/openapi/RenderedUnionCase.kt)
- [`UnionRendererSerialization.kt`](./src/jvmMain/kotlin/io/github/nomisrev/openapi/UnionRendererSerialization.kt)
- [`AnyOfUniqueKeyDispatch.kt`](./src/jvmMain/kotlin/io/github/nomisrev/openapi/AnyOfUniqueKeyDispatch.kt)
