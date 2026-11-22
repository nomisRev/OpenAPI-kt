# An `allOf` that redeclares a property as a `$ref` to a union, next to a `$ref` to an object, aborts the document

Found 2026-11-22 (census `exploration/build/census-2026-11-22-exact`, at `5e51e36d`).

**Status:** open

Stage: typed. 1 of 1,547 documents (rebilly.com). Two members of an `allOf` declare the same property, one as a `$ref` to a plain object and the other as a `$ref` to a `oneOf`. The intersection of two `$ref`s is refused as soon as either target is a union, and the refusal ends the whole document. The document is valid and the intersection is satisfiable: every value of the union that fits the object is a value of both. This is the leftover named in `issues/README.md` under `allof-property-two-refs-rejected` ("two unions or recursive schemas are still rejected") and `discriminator-mapping-without-base-entry` ("rebilly.com stops on a discriminated `$ref` merged with another in an `allOf` property"); it had no report of its own. The README wording does not match today's message: neither schema has a discriminator, and only one is a union.

## Reproducer

`<scratchpad>/repro/typed/allof-property-ref-and-union-ref.json`

```json
{
  "openapi": "3.0.3",
  "info": { "title": "Repro", "version": "1" },
  "paths": {
    "/thing": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": { "$ref": "#/components/schemas/Transaction" } } } } } } }
  },
  "components": { "schemas": {
    "Transaction": { "allOf": [
      { "$ref": "#/components/schemas/Common" },
      { "properties": { "instrument": { "$ref": "#/components/schemas/Instrument" } } }
    ] },
    "Common": { "type": "object", "properties": { "instrument": { "$ref": "#/components/schemas/InstrumentReference" } } },
    "InstrumentReference": { "type": "object", "required": ["method"], "properties": { "method": { "type": "string" }, "id": { "type": "string" } } },
    "Instrument": { "type": "object", "oneOf": [ { "$ref": "#/components/schemas/Vaulted" }, { "$ref": "#/components/schemas/Cash" } ] },
    "Vaulted": { "type": "object", "required": ["method"], "properties": { "method": { "type": "string", "enum": ["card"] }, "id": { "type": "string" } } },
    "Cash": { "type": "object", "required": ["method"], "properties": { "method": { "type": "string", "enum": ["cash"] }, "receivedBy": { "type": "string" } } }
  } }
}
```

Observed (re-run 2026-11-22): `worker exit 1`, parse passes, typed fails, no sources.

```
java.lang.IllegalArgumentException: allOf members of 'Transaction' are incompatible: allOf members declare property 'instrument' incompatibly: InstrumentReference and Instrument do not extend one another, and one of them is a union (`oneOf`/`anyOf`) or has a discriminator; their intersection is not generated.
```

## What the spec says

`allOf` validates the value against every member (OAS 3.0.3 §4.7.24, JSON Schema validation). A property declared in two members must satisfy both declarations. Here `instrument` must be an `InstrumentReference` (an object with a required string `method`, optional `id`) and an `Instrument` (exactly one of `Vaulted`, `Cash`). Every `Vaulted` and every `Cash` has a required string `method`, so every `Instrument` is also an `InstrumentReference`: the intersection is `Instrument`. The document is valid and the schema is satisfiable.

In rebilly.com the same holds: every branch of `PaymentInstrument` is an object with a required `method` (an enum or `PaymentMethod`), two also have `paymentInstrumentId`; every value of `PaymentInstrument` whose `method` is a `PaymentMethod` is also an `InstrumentReference`.

## Root cause

Traced.

`typed/src/commonMain/kotlin/io/github/nomisrev/openapi/transformers/DiscriminatedObject.kt:716-734`, `ReferenceOr.Reference.intersect`: when the two targets are not equal and either is a union or has a discriminator, it throws `UngeneratedIntersection` (the test at `:729`, the throw at `:730-733`). The doc comment (`:706-714`) states the design for *two* unions ("Two unions are not merged (a branch that is in neither would be lost) ... both are rejected"). Here only one side is a union, and it is rejected by the same `any { ... }` test. The property name is added at `:534` / `:596`, and `transformers/AllOf.kt:98-103` (`mergeMembers`) turns the error into the document-wide `IllegalArgumentException`.

## Correct final API

The document generates, and `Transaction.instrument` accepts exactly the values the two declarations accept together.

Open decision: what the intersection of an object `$ref` and a union `$ref` is generated as.

1. The union, with a warning: `val instrument: Instrument? = null`. The object declaration of the other member is not enforced on the branches; the warning names both schemas and says so. Correct whenever every branch already satisfies the object (the reduced spec, and rebilly.com as far as the notes checked it). When a branch does not, the generated type accepts values the document rejects.
2. The object merged into each branch: an inline union whose cases are `InstrumentReference ∩ Vaulted` and `InstrumentReference ∩ Cash`. Exact, at the price of inline case types whose names appear nowhere in the document, reported as the existing object-object merge reports an inline result.
3. Option 1 when every branch can be shown to satisfy the object (each branch declares the object's required properties with a type the merge accepts), option 2 otherwise.

In all options two unions stay rejected, as designed.

```kotlin
// option 1, reduced spec
@Serializable
public data class Transaction(public val instrument: Instrument? = null)

@Serializable(with = Instrument.Serializer::class)
public sealed interface Instrument { /* Vaulted, Cash */ }
```

Wire: `{"instrument":{"method":"card","id":"1"}}` decodes to `Transaction(instrument = <the Vaulted case>)` and encodes back unchanged.

## Fix slice

- Typed: in `intersect` (`DiscriminatedObject.kt:729`), separate "both targets are unions, or one has a discriminator" (still rejected) from "exactly one is a union and the other a plain object", and return the result of the chosen option for the second.
- Emit the warning through the registry (`ctx.registry().warn`), naming the property, both `$ref`s and the owner.
- Update the two README rows when fixed (not edited here).

## Proof

- Failing test first: a typed test with the reproducer asserting that `Transaction.instrument` is the union `Instrument` (or the merged union, per the decision) and that one warning is reported; a twin with two union `$ref`s asserting that the refusal stays.
- Renderer golden for `Transaction`.
- Runtime: MockEngine test on the generated API: `GET /thing` answering `{"instrument":{"method":"cash","receivedBy":"x"}}` decodes into the `Cash` case.
- Integration tests: not checked for `github.json`, `openai.yaml`, `youtrack.json`.

## Affected documents

- rebilly.com [cbb9c24eff323ce81ded]: `Transaction = allOf: [{$ref: CommonTransaction}, {properties: {paymentInstrument: {$ref: PaymentInstrument}, ...}}]`. `CommonTransaction.paymentInstrument` is `{$ref: InstrumentReference}` = `{type: object, required: [method], properties: {method: {$ref: PaymentMethod}, paymentInstrumentId}}`. `PaymentInstrument` = `{type: object, oneOf: [VaultedInstrument, AlternativePaymentInstrument, CashInstrument, CheckInstrument]}`.

Total 1. Verified by running: the reduced spec. What rebilly.com hits after this failure is not known.
