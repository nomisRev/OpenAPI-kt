# An entry of `additional` silently overrides a declared property on the wire

**Status:** the encoder now rejects a declared wire name in either kind of `additional` holder, including when
the declared property is omitted. This applies under strict and lenient JSON. The nullable holder and the
non-JSON encoder/decoder diagnostics remain open. Found by the review of the generated code on 2026-11-30.
**Confirmed:** by reading the generator, the golden `object/additional-schema` and the committed github client; not
run.
**Stage:** wire (the override), call site (the nullable holder), runtime (the cast)
**Impact:** every class with open or typed `additionalProperties` next to properties: github
`integration-tests/github/src/main/kotlin/io/github/model/Integration.kt:133-161` (`Integration.Permissions`); the
review counted 11 such properties in github and 1 in openai, and in the census of 2026-11-25 1,334
`additional: JsonObject?` and about 195 typed maps.
**Source spec valid:** yes (OAS 3.0.3 §4.7.24, `additionalProperties`).

## Symptom

`kotlinTestData/object/additional-schema/AdditionalSchema.kt`:

```kotlin
public data class AdditionalSchema(
  public val name: String,
  public val additional: Map<String, String>? = null,
) {
  ...
      val json = (encoder as JsonEncoder).json
      val known = json.encodeToJsonElement(generatedSerializer(), value.copy(additional = null)) as JsonObject
      val content = mutableMapOf<String, JsonElement>()
      known.forEach { if (it.key != "additional") { content[it.key] = it.value } }
      value.additional?.forEach { content[it.key] = json.encodeToJsonElement(String.serializer(), it.value) }
```

Three things from this one template:

1. `AdditionalSchema(name = "a", additional = mapOf("name" to "b"))` sends `"name":"b"`. The map is written after the
   declared properties with no check against the declared names. Decoding can never produce that value (a declared
   key goes to its property), so encode and decode are not a round trip, and where the map's value type differs
   from the property's type the declared property goes out with the wrong type.
2. The holder is `Map<String, V>? = null`, and decoding turns no entries into `null` (`.ifEmpty { null }`).
   `X(additional = emptyMap())` and `X(additional = null)` are unequal, encode the same, and decode to the second.
3. `(encoder as JsonEncoder)` and `(decoder as JsonDecoder)` throw `ClassCastException` under any other format;
   the union serializers say why (`requireNotNull(decoder as? JsonDecoder) { "... only supported for Json" }`, by
   the review).

## Minimal reproducer

The document of the golden, reduced (not run):

```json
{"type": "object", "required": ["name"], "properties": {"name": {"type": "string"}},
 "additionalProperties": {"type": "string"}}
```

## What the spec says

JSON Schema core §10.3.2.3: `additionalProperties` applies only to the names that `properties` (and
`patternProperties`) do not match. A key that is declared is never an additional property.

## Root cause

`renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/ObjectRenderer.kt`:

- `serializerSerializeCode`, `:513-547`: `value.additional?.forEach { content[it.key] = ... }` at `:532` and `:538`,
  after the known keys, unconditionally. `serializerDeserializeCode` has `knownNames` (`:563`), the encoder does not.
- `renderAdditionalProperty`, `:415` (`.copy(nullable = true)`, default `null`) and
  `renderJsonObjectAdditionalProperty`, `:433`; `.ifEmpty { null }` at `:575` and `:586`.
- The casts at `:518` and `:556`.

## The API we want

```kotlin
public val additional: Map<String, String> = emptyMap(),      // JsonObject = JsonObject(emptyMap()) for any JSON
...
val json = requireNotNull(encoder as? JsonEncoder) { "AdditionalSchema.Serializer is only supported for Json" }.json
value.additional.forEach {
  require(it.key !in knownNames) { "AdditionalSchema.additional must not contain the declared property '${it.key}'" }
  ...
}
```

- A declared key in `additional` is refused on encode, with the key in the message. The other option is to skip
  it; that drops a caller's value silently, which the project avoids. Decision: refuse.
- A non-null holder with an empty default removes the second state and the `?.` at every use. It changes the type
  of every existing `additional` property (a breaking change of the generated API). Recommended. To decide.
- The `as?` form with a message: no decision needed.

`object-without-additional-properties-keyword-is-closed.md` plans an option that gives many more classes this
holder; this report is to be fixed first.

## How to prove the fix

- Failing tests first, on the golden `object/additional-schema` (a runtime test next to the existing ones for
  `additional`): encoding `AdditionalSchema("a", mapOf("name" to "b"))` fails with the message, or today's output
  `{"name":"b"}` is asserted wrong; `decode(encode(x)) == x` for `additional = emptyMap()`; decoding `{"name":"a"}`
  gives an empty map.
- Goldens: `object/additional-schema`, `additional-boolean`, `additional-complex`, `additional-serializer`,
  `optional-encoding-additional`, and the discriminated cases with `AdditionalPropertiesSerializer`.
- Integration clients: the 12 properties above change type; smoke tests that read `additional?.` are adjusted.
- Census: no document may stop compiling.
