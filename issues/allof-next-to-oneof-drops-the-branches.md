# `oneOf` / `anyOf` next to `allOf` is not generated

**Status:** fixed in `6d1f6a1d` (2026-11-21). Found 2026-11-21 while checking `union-sibling-properties-dropped`.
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

## Fix

The `allOf` members are keywords next to the union, by the rule of `union-sibling-properties-dropped`: each case is
`allOf: [<the allOf members and the keywords next to them>, <the branch>]`, and their properties are members of the
sealed interface.

```kotlin
public sealed interface CalculateRatesRequestBody {
  public val rateOptions: RateRequestBody?
  public data class ShipmentIdRequest(override val rateOptions: RateRequestBody? = null, val shipmentId: SeId) : CalculateRatesRequestBody
  public data class ShipmentRequest(override val rateOptions: RateRequestBody? = null, val shipment: AddressValidatingShipment) : CalculateRatesRequestBody
}
```

- `required: [shipment_id, shipment]` names one property of each branch: each case requires its own.
- An `allOf` whose members declare no properties stays the `allOf`, now with a warning that the union next to it is
  not generated (0 in the corpus).
- Branches that only constrain (`anyOf: [{required: [a]}, {required: [b]}]`) leave the object of the `allOf`.

Proof: four typed tests (`UnionSiblingPropertiesSpec`), `Rates` in the golden `client/union-sibling-properties` with a
runtime test. Corpus: the three schemas of shipengine.com are the only ones with the shape; run alone it generates the
three unions and compiles. The integration clients do not change.
