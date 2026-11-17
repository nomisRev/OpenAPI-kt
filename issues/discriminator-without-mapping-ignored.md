# A discriminator without `mapping` on an `allOf` base generates no hierarchy

**Status:** fixed in `b0f88b5f` and `db1b4fb2` (decided 2026-11-17, see "Decided design"). A base with `properties`, a discriminator
without a mapping, no `oneOf`/`anyOf` and at least one subtype is a sealed hierarchy: every subtype is a case under its
schema name and the base itself is `Default`. Re-checked with `--filter`, before and after: windows.net:graphrbac (54
files, was 59; `DirectoryObject` with 5 cases and `Default`), bitbucket.org (93, was 151; `Object` with 110 cases),
flat.io (81, was 83), britbox.co.uk (166, was 167), betfair.com (21, was 26) and beezup.com (784, was 783; all 8
cases confirmed by the base's enum) compile as before; nexmo.com:reports generates the same 128 files and fails on the
same one error (`enum-default-not-in-enum`): `report_request` is only reached through an inline `oneOf`;
vmware.local:vrni stops in typed before and after on `Bad Content-Type format: expiry`, so its mixed hierarchy is
covered by tests only. No existing golden and no integration client changed. beezup.com has 35 more warnings: the
existing string-default warning, once per case.
**Stage:** typed (silently: no error)
**Impact:** about 11 bases in 8 documents (rough count: a base with `properties` and a `discriminator` without
`mapping`, no `oneOf`/`anyOf`, and component schemas that `allOf` it), e.g. `object` with 68 subtypes in
[5710cf787f18…], `report_request` (9) in [08b5ce21c4b3…], `DirectoryObject` (5) in [a0c6d8ff2d05…],
`channelCatalogMarketplaceProperty` and `channelCatalogMarketplaceSetting` (4 each) in [6d8bcb5b2ea8…]
**Source spec valid:** yes — the implicit mapping: the tag is the schema name of a schema that extends the base

## What happens (by reading)

`registry/Predicates.kt` `isObjectWithDiscriminator` requires a non-empty `mapping`, so `DiscriminatedObjectPlugin`
does not take the base, and `discriminatedSubtypeOrNull` finds no discriminated ancestor for its subtypes. The base is
then an ordinary object and each subtype an ordinary `allOf` merge: no sealed interface, and a response typed as the
base decodes every subtype as the base, dropping its own properties.

## Decided design

- Only a base without a mapping changes. A base with a mapping, also one that lists only some subtypes, is as before:
  an unlisted subtype is a case whose schema name is its tag, written and checked (the implicit mapping of the
  specification), and an unknown tag fails.
- A base without a mapping and without subtypes stays a plain object (19 in appcenter.ms and britbox.co.uk).
- A case's tag is confirmed by a single-value `enum` or `const` of the discriminator property in the subtype, or by the
  base's `enum` of it listing the schema name (62 of the 208 subtypes in the corpus). Its serializer writes and checks
  the tag, and the class has no property for it. The case is named by its schema, also when the tag differs.
- A case whose tag is not confirmed keeps the discriminator as an ordinary property and checks nothing: an operation
  typed as the subtype decodes what it decoded as a flat class (britbox `ItemDetail` receives `"type": "movie"`). A
  multi-value `enum` redeclared in the subtype is the type of that property, not a set of tags (bitbucket
  `pipeline_selector`, flat.io `UserDetails`).
- The base selects by the confirmed tags, then by the schema names of the other cases, and `Default` for any other tag
  or none. `Default` has the base's properties, the discriminator among them, and its `additionalProperties`.
- Since `db1b4fb2` an extension on the subtype confirms its tag too: the first of the setting
  `discriminatorValueExtensions` (`RenderConfig` and the Gradle extension; `x-ms-discriminator-value` by default) that
  the subtype's schema object or an inline `allOf` member of it carries, after the property's single value (which wins,
  with a warning, when they differ) and before the base's enum. graphrbac's `ADGroup` is selected by `Group` and
  `AppRoleAssignment` by its name (re-checked with `--filter`: compiles, 54 files); its interface no longer has
  `objectType`, as two cases have no property for it.
- Two cases that confirm one tag: neither is selected by it, with a warning. A confirmed tag that is another case's
  schema name selects the confirmed one, with a warning.

```kotlin
public sealed interface DirectoryObject {
  public val objectId: String?
  public data class Default(override val objectId: String? = null, public val objectType: String, ...) : DirectoryObject
  public data class User(override val objectId: String? = null, public val objectType: String, ...) : DirectoryObject
  public object Serializer : JsonContentPolymorphicSerializer<DirectoryObject>(DirectoryObject::class) {
    override fun selectDeserializer(element: JsonElement) = when (element.discriminatorValue("objectType")) {
      "ADGroup" -> ADGroup.serializer()
      "User" -> User.serializer()
      else -> Default.serializer()
    }
  }
}
```

## Left open

- What decodes differently than as flat classes: a value typed as the base whose tag is a subtype's name is decoded as
  that subtype, so it fails where it lacks a property the subtype requires; and an operation typed as a case with a
  confirmed tag rejects another tag or none.
- The default of `discriminatorValueExtensions` is meant to become empty, with the census passing
  `x-ms-discriminator-value` explicitly (`DefaultDiscriminatorValueExtensions`).
- appcenter.ms writes its 67 schemas with the extension as `allOf` of an inline copy of the base, not a `$ref`: they
  stay plain objects (re-checked with `--filter`: its sources and diagnostics are unchanged). An extension on an inline
  member that has a discriminator of its own is the inlined parent's tag and is not read.
- The Gradle plugin has no tests; the setting was checked with a scratch build (default, a custom name, empty).
- Content predicates as a step between the schema names and `Default`: with `design-deterministic-union-deserializers`.
- Two subtypes whose names differ only by case are two nested classes of one name (the same as in a mapped hierarchy).
- A mapped base's `Default` lacks its free-form properties (`selfCase` takes the abstract properties); a subtype of a
  mapped base literally named `Default` gets the base's name as its tag (`discriminatorValue`).
- Seen on the way: vmware.local:vrni fails in typed on a response content key `expiry`
  (`malformed-media-type-key-crash`); `getSuperTypeOrNull` in `transformers/AllOf.kt` has no caller.

## Proof

Reproduce first (typed spec and a golden of the reproducer), then the five documents above with `--filter`.
