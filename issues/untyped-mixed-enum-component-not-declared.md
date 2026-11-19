# A component that is an untyped enum of mixed JSON types is referenced and never declared

**Status:** fixed in `328e175a`: a component enum that cannot be a Kotlin enum (no `type` and members of different JSON types, or a member that is an array or an object) keeps its component identity and is declared as the value class a component of the same schema without `enum` is: `Loose: {enum: ["a", 1]}` is `value class Loose(val value: JsonElement)` (as `Free: {}`), `TS: {type: string, enum: ["a", ["x"]]}` is `value class TS(val value: String)` (as `Text: {type: string}`). Every `$ref` to it refers to that class: properties (optional, required, nullable), array items, map values, union cases, request and response bodies. A query parameter that is a `$ref` to `Loose` is `JsonPrimitive?`, as for any free-form component (it was refused before the fix); a header that is a `$ref` to `TS` is `String?`, as it was. The warning "it is not generated as a Kotlin enum" is recorded once for the component, as before. An enum whose only member is `null` keeps its own route: a `$ref` to it is resolved where it is used and declares nothing (`OnlyNullEnumSpec`). The planned follow-up is done in `b493178e`, for a document read from JSON (read from YAML, or of an unknown format, `Loose` stays the value class around `JsonElement` with a warning, as the YAML reading drops quoting): `Loose` is no longer a value class around `JsonElement` but a closed enum whose constants carry their JSON value, `enum class Loose(val value: JsonPrimitive) { A(JsonPrimitive("a")), `1`(JsonPrimitive(1)) }`, so it only holds `"a"` or `1` and any other value is a `SerializationException`; a query, path or cookie parameter of it is `Loose` (sent as `a` / `1`), a path parameter one class per member; in `U: oneOf [Loose, integer]` the members of `Loose` (`"a"`, `1`) are `CaseLoose` and any other integer is `CaseLong`; the warning for `Loose` is gone (`TS` keeps its value class and warning). The golden also covers the OpenAPI 3.0 spelling (`nullable: true` next to `allOf: [{$ref}]`, golden `client/mixed-enum-component-oas30`) and path and cookie parameters that `$ref` `Loose` and `TS`.
**Confirmed:** 2026-11-18 at `95613ec7`, by generating a client for the document below with the census worker and
reading the sources. Not compiled: the missing class is visible in the sources.
**Stage:** compile (the generated client refers to a class that no file declares)
**Impact:** 0 documents in the corpus have such a component (counted: a component schema with `enum`, no `type`, and
members of more than one JSON type other than `null`). An inline enum of this shape is kept as JSON (`JsonElement`), with a
warning.
**Source spec valid:** yes.

## Symptom

```json
"Loose": { "enum": ["a", 1] },
"U": { "oneOf": [{ "$ref": "#/components/schemas/Loose" }, { "type": "integer" }] },
"Holder": { "type": "object", "properties": { "loose": { "$ref": "#/components/schemas/Loose" } } }
```

```kotlin
public data class Holder(public val loose: Loose? = null)                // no file declares Loose
public value class CaseLoose(public val `value`: Loose) : U
... CaseLoose(json.decodeFromJsonElement(Loose.serializer(), value))
```

`model/` holds `Holder.kt` and `U.kt` only.

## Root cause

`toClosedEnum` handles an enum that cannot be a Kotlin enum by transforming it again as an anonymous schema
(`typed/.../transformers/Enum.kt:53`, `ResolvedSchema.Value(name, underlying)`), which drops that it was a named
component (`ResolvedSchema.Reference`). The component's own model becomes `Model.FreeFormJson`, for which the
renderer writes no file (`renderer/.../Generate.kt:101-117`), while every `$ref` to it stays `Model.Reference("Loose")`
and renders as the class `Loose`. A reference that goes through the primitive or fallback transformer is wrapped in a
named value class (`Object.kt:168`, `Primitive.kt:17-24`); this path skips that.

The same happens for a typed enum with a member that is no primitive (`{type: string, enum: ["a", ["x"]]}` as a
component). The inline forms are fine: they are `JsonElement` (property) and `CaseJsonElement` (union case), with the
warning "it is not generated as a Kotlin enum; its values are kept as JSON".

## Correct final API

The component is declared, as the value class the type its `enum` is dropped to gives a component:

```kotlin
@Serializable @JvmInline
public value class Loose(public val `value`: JsonElement)   // {"enum": ["a", 1]}

@Serializable @JvmInline
public value class TS(public val `value`: String)          // {"type": "string", "enum": ["a", ["x"]]}

public data class Holder(
    public val loose: Loose? = null,
    public val requiredLoose: Loose,
    public val nullableLoose: Optional<Loose> = Optional.Absent,   // anyOf [Loose, null]
    public val list: List<Loose>? = null,
    public val map: Map<String, Loose>? = null,
    public val u: U? = null,                                       // oneOf [Loose, integer]
    public val ts: TS? = null,
)
public suspend operator fun invoke(body: Loose, q: JsonPrimitive? = null, xTs: String? = null): Loose
```

`TS` wraps `String`, not `JsonElement`: a value is valid only if it is a string *and* one of the members, so `["x"]`
can never be sent or received, and the declared type is exactly what the schema admits. It is what the inline form is
(`String`, "the declared type is used").

In `U: oneOf [Loose, integer]` the deserializer sees through the value class as for any free-form component: an
integer (`1`) is `CaseLong`, anything else (`"a"`, `1.5`, `["x"]`) is `CaseLoose`. `1` is also a member of `Loose`;
the integer case is the more specific one.

Golden `client/mixed-enum-component`, runtime test `UnrepresentableEnumComponentRuntimeTest`, typed spec
`UnrepresentableEnumComponentSpec`.
