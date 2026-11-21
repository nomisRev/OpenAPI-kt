# `oneOf` / `anyOf` next to `allOf` is not generated

**Status:** open, not yet decided. Found 2026-11-21 while checking `union-sibling-properties-dropped`.
**Confirmed:** generated shipengine.com client, census 2026-11-21 (branch openapi-3.2-streaming)
**Stage:** typed (silent wrong output)
**Impact:** 3 schemas in 1 of 1,548 documents (shipengine.com: `calculate_rates_request_body` and two like it). The
document generates and compiles.
**Source spec valid:** yes: a value validates against every `allOf` member and against one branch.

## Symptom

```json
"calculate_rates_request_body": {
  "type": "object",
  "additionalProperties": false,
  "required": ["shipment_id", "shipment"],
  "allOf": [{ "$ref": "#/components/schemas/rate_request_options" }],
  "oneOf": [
    { "$ref": "#/components/schemas/shipment_id_request" },
    { "$ref": "#/components/schemas/shipment_request" }
  ]
}
```

is generated as

```kotlin
public data class CalculateRatesRequestBody(
  public val rateOptions: RateRequestBody? = null,
)
```

`shipment_id` and `shipment`, which the branches declare, cannot be sent. No warning.

## Root cause

Not traced further than this: the `allOf` is modelled and the `oneOf` next to it is not read. `AllOfPlugin` and
`OneOfPlugin` each handle a schema with their keyword; a schema with both is the `allOf`.

## To decide

By the rule of `union-sibling-properties-dropped` the `allOf` members are keywords next to the union too: each case
is `allOf: [<the allOf members and the keywords next to them>, <the branch>]`. Here that is two cases, each with
`rate_options` and its own `shipment_id` or `shipment`.

The `required: [shipment_id, shipment]` of this schema names one property of each branch, so no value can satisfy it
as written; since `06ce8dda` a `required` next to a union applies only to the cases that declare the property.
