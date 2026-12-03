# A required, nullable property with a document default gets the Kotlin default `null`

**Status:** fixed. Generated constructors use the declared literal, including a declared null. The serializer still requires the key on input. The regression test reproduced the previous null initializer and checks construction, explicit null, and missing-key decoding under both tested JSON configurations. [Regression test](../renderer/src/jvmTest/kotlin/io/github/nomisrev/render/OptionalPropertyEncodingTest.kt)

## Original investigation

**Stage:** wire
**Impact:** openai `integration-tests/openai/src/main/kotlin/io/openai/model/Response.kt:37` (`temperature`) and `:40`
(`topP`), both in a response model, where the default is not sent. No hit in github or youtrack. One reviewer counted
6 in openai, my grep (`@Required` followed by `? = null`) finds these 2. The review counted 28 in the census of
2026-11-25. The wire effect needs a request model of this shape; none of the three clients has one.
**Source spec valid:** yes: `required`, `nullable: true` (or `type: [T, "null"]`) and `default` are independent
keywords (OAS 3.0.3 §4.7.24, JSON Schema 2020-12 validation §9.2).

## Symptom

`renderer/src/jvmTest/resources/kotlinTestData/object/nullability/Nullability.kt:16-18`:

```kotlin
public val requiredNullableNoDefault: String?,
@Required
public val requiredNullableWithDefault: String? = null,   // the document says "hello"
```

Writing `default: "hello"` in the document turns a mandatory argument into one that defaults to `null`. A caller who
leaves the argument out sends `"requiredNullableWithDefault": null` (`@Required` properties are always encoded), a
value the document did not name as the default. The same property without `nullable` is `= "hello"`
(`object/defaults/Defaults.kt`).

## Minimal reproducer

The document of the golden (`renderer/src/jvmTest/kotlin/io/github/nomisrev/render/ObjectSpec.kt:114`), reduced:

```json
{"type": "object", "required": ["requiredNullableWithDefault"], "properties": {
  "requiredNullableWithDefault": {"type": "string", "nullable": true, "default": "hello"}}}
```

It generates the two lines above. Real document: `openai.yaml` `ModelResponseProperties.temperature`,
`anyOf: [{type: number, default: 1}, {type: 'null'}]`, required in `Response`:

```kotlin
@Required
public val temperature: Double? = null,
```

## What the spec says

OAS 3.0.3 §4.7.24, `default`: "The default value represents what would be assumed by the consumer of the input as
the value of the schema if one is not provided." `null` is a permitted value here, not the assumed one.

## Root cause

`renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/ObjectRenderer.kt:372-373` (function `renderProperty`):

```kotlin
property.model.isNullable && literalDefault != null && property.model.unionForDefault(config) == null ->
    defaultValue(CodeBlock.of("null"))
```

The literal is computed (`:330`) and thrown away; `@Required` is still added because `literalDefault != null`
(`:358`). The `unionForDefault` clause was added by `219b68e4` (2026-11-30): a nullable union with a default already
falls through to the literal branch at `:374`. Every other nullable model takes the `null` branch.

## The API we want

```kotlin
@Required
public val requiredNullableWithDefault: String? = "hello",
```

The rule of the non-nullable case, with the nullable type. A document default of `null` itself stays `= null`.
The other option is no Kotlin default at all (the caller must choose); it is stricter than the non-nullable case
and I do not recommend it. Recommendation: the document's literal. To decide.

## How to prove the fix

- Failing test first: in `OptionalPropertyEncodingTest` (its spec has `requiredNullableWithDefault` with
  `type: ["string", "null"], default: "hello"`, `OptionalPropertyEncodingSpec.kt:23`), build the model without the
  argument and assert `"requiredNullableWithDefault":"hello"` under Ktor's `DefaultJson` and `Json {}`. The existing
  test passes `null` explicitly (`:40`) and does not see the bug.
- Goldens `object/nullability` and `object/optional-encoding` change to the literal.
- Integration clients: openai `Response.temperature` and `topP` become `Double? = 1.0`; no other diff expected.
- Census: no change in pass counts; the 28 properties the review counted change their default.
