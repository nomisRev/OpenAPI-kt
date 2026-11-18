# An inline nullable response or request body is generated as not nullable

**Status:** open, found 2026-11-18 while reading the generated code for graph's
`anyOf: [{$ref: X}, {type: object, nullable: true}]`.
**Confirmed:** 2026-11-18 at `899894dd`, by generating clients for small documents with the census worker and reading
the renderer. No runtime test yet.
**Stage:** renderer (wrong output: the client compiles, and a `null` body fails to decode)
**Impact:** JSON response bodies that are an inline `oneOf`/`anyOf` admitting `null`: 718 in 2 documents
(microsoft.com:graph 717, unicourt.com 1). Inline nullable objects as a response body and inline nullable request
bodies are not counted.
**Source spec valid:** yes.

## Symptom

```yaml
responses:
  '200':
    content:
      application/json:
        schema:
          nullable: true
          oneOf: [{ $ref: '#/components/schemas/User' }, { type: string }]
```

```kotlin
public suspend operator fun invoke(): Response {   // should be Response?
  val response = __client.get("pet")
  if (response.status.value != 200) throw ResponseException(response, "")
  return response.body()
}
```

The same for an inline `{type: object, nullable: true, properties: ...}` and for
`anyOf: [{$ref: User}, {type: object, nullable: true}]`. These shapes are nullable today: `{type: string, nullable:
true}` (`String?`), a `$ref` to a nullable object or union component (`NUser?`, `NPet?`),
`anyOf: [{$ref: User}, {nullable: true}]` (`User?`), and the same inline union as array items
(`List<Get.Response?>`).

A required inline nullable object as a request body is spread into parameters (`invoke(id: String? = null)` sends
`Body(id = id)`), so `null` cannot be sent. A `$ref` to a nullable component is `invoke(body: NUser?)`.

## Root cause

The model is nullable; the renderer names the nested class without reading it.

- `Route.invokeReturnType` (`renderer/.../ClientRendererResponses.kt:257-275`): a model with a path naming context
  is not `isSingleDirectModelResponse()`, so the return type is `methodClassName.nestedClass("Response")`, a
  non-null class name. `separateMethodDirectReturnType` (same file, `:312-325`) does the same per content type.
- `Route.Body.toInvokeParameterSpecs` (`renderer/.../ClientRendererOperations.kt:851-856`): with a nested body type
  the parameter is `methodClassName.nestedClass("Body")`, nullable only when the body is not required.

## Correct final API

`invoke(): Response?`, decoded with `response.body<Response?>()`, for every inline response model that admits `null`;
an inline nullable request body takes `body: Body?`.

## Not checked

The per-status sealed response classes (`buildDataResponseTypeSpec`, `buildInlineResponseCaseTypeSpec`), and whether
`response.body<Response?>()` reads a JSON `null` with Ktor's content negotiation.
