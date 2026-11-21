# OAS 3.2 `discriminator.defaultMapping` is not read

**Status:** fixed (decided 2026-11-21): `5eb8c064` for `oneOf` / `anyOf` unions, `39b24778` for a discriminated base.
Found 2026-11-16 while fixing `discriminator-mapping-without-base-entry`.
**Stage:** parse (the keyword is not modelled)
**Impact:** 0 corpus documents (none is 3.2); this branch targets OpenAPI 3.2
**Source spec valid:** yes

## What the spec says

OAS 3.0 and 3.1: when the tag "does not match an implicit or explicit mapping, no schema can be determined and
validation SHOULD fail". OAS 3.2 adds `defaultMapping` to the Discriminator Object: the schema to use when the
discriminating property is absent or its value is not mapped (and with it the property may be optional).

## What happens

The parser has no `defaultMapping` (no match in `parser/src/commonMain`). A tag that no case selects fails to decode,
which is right for 3.0/3.1 and for a 3.2 document without `defaultMapping`
(`DiscriminatorWithoutBaseRuntimeTest.aTagTheMappingDoesNotSelectFailsToDecode`).

## Decided (2026-11-21)

The default is a case of the union without a tag: any tag that no mapping selects, and no tag, selects it. It keeps
the discriminating property, optional, with the tag it was read with, so that it is written back unchanged. The other
cases have no property for their tag: their serializer writes and checks it (`TaggedCaseSerializer`).

```kotlin
@Serializable(with = Pet.Serializer::class)
public sealed interface Pet {
  @Serializable(with = Cat.Serializer::class)
  public data class Cat(public val meows: Boolean? = null) : Pet {
    public object Serializer : TaggedCaseSerializer<Cat>(Cat.generatedSerializer(), "petType", "cat")
  }
  @Serializable
  public data class OtherPet(public val petType: String? = null, public val name: String? = null) : Pet
}
```

- `{"petType": "bird", "name": "x"}` is `OtherPet(petType = "bird", name = "x")`; `{"name": "x"}` is `OtherPet(name = "x")`.
- A default that is no branch of the `oneOf` is one more case; a single branch with a default is a union of the two.
- A default whose schema does not declare the property has it; one that requires it has it optional.

Proof: `DiscriminatorDefaultMappingSpec` (typed, 3 tests), a `UnionDecisionSpec` test (`Fallback(ByTag, default)`),
the golden `client/discriminator-default-mapping` with `DiscriminatorDefaultMappingRuntimeTest`. Census: nothing
changes (no document is 3.2). The integration clients do not change.

## A discriminated base (`39b24778`)

`Pet: {properties, discriminator: {mapping, defaultMapping}}` with `Cat: {allOf: [Pet, ...]}`. The default is the base
itself, which is its `Default` case with the properties of the base, or one of its children. Either keeps the
discriminator property, optional; `selectDeserializer` selects it for any tag the mapping does not select, and for
none.

```kotlin
public sealed interface Animal {
  public val name: String?
  public data class Default(public val species: String? = null, override val name: String? = null) : Animal
  public data class Feline(override val name: String? = null, public val meows: Boolean? = null) : Animal { ... }
}
```

A `defaultMapping` that is neither the base nor a schema that extends it is reported and ignored. A base without a
mapping has its own `Default` already: `defaultMapping` changes nothing there.

Proof: three more typed tests, `Animal` and `Vehicle` in the golden with runtime tests. Census: nothing changes, in
outcome, warnings or generated sources.

## A missing tag in 3.0 / 3.1 documents (decided 2026-11-21, `ed509d1c`)

A case of a union of unique tags that does not list the tag in `required` admits an object without it, while such a
union is kotlinx.serialization's polymorphism, which needs the tag. OpenAPI 3.0 and 3.1 expect the property to be
present, and 3.2 lets it be optional only with a `defaultMapping`: the generated code stays as it is, and each such
case is reported (category `optional-discriminator`), with what to change: require the property, or declare a
`defaultMapping`. The document, or an overlay, says which it is.

Census: 39 unions in 10 documents are reported (ably.net, exavault.com, spotify.com, json2video.com, ...); no
document changes outcome.
