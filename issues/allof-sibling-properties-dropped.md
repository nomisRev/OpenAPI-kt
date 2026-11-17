# Keywords next to `allOf` are dropped: a subtype is generated with its base's properties only

**Status:** the merge is fixed in `53414b10` (point 1 of "Correct final API", decided 2026-11-17): the keywords next
to `allOf` are one more member, a named component keeps its own description and title (also a plain
`allOf: [{$ref: X}]` alias), a contradicting redeclaration is the schema's own with a warning, and keywords that
cannot be merged at all (`items` next to object members) are ignored with a warning. Open: the subtype relationship
(point 2). Re-checked with `--filter`, before and after: windows.net:graphrbac compiles, 59 files (was 57), `User` has
its 14 properties; figshare.com compiles, 100 files (was 98); shipengine.com and plaid.com compile with the required
properties non-null; sendgrid.com, influxdata.com and appcenter.ms fail to compile on the same errors as before;
personio.de, rebilly.com, gov.bc.ca:news and linode.com still stop in typed on the same earlier failures (personio on
two contradicting `allOf` members). No integration client and no existing golden changed. New warnings: sendgrid.com 2
(`last_event_time`, `events`); shipengine.com 34, the closed-object warning of `e4b1f0db` for `additionalProperties:
false` next to `allOf`, which calls those keywords "an allOf member".
**Confirmed:** 2026-11-17, code trace at `5c8b6fac` and the generated sources of windows.net:graphrbac, plaid.com and
shipengine.com (branch openapi-3.2-streaming)
**Stage:** typed (silent wrong output: the client compiles)
**Impact:** `properties` next to `allOf`: 256 schemas in 12 documents, 847 properties (appcenter.ms 292, figshare.com
131, gov.bc.ca:news 126, apple.com:sirikit-cloud-media 94, windows.net:graphrbac 92, rebilly.com 55, sendgrid.com 23,
just-eat.co.uk 17, personio.de:personnel 6, influxdata.com 4, linode.com 4, shipengine.com 3). About 50 of the schemas
(sirikit 33, just-eat 17; 108 properties) are mapped discriminated subtypes, which already merge them
(`declaredNextTo`), which leaves about 206 schemas and 739 properties. `required` next to `allOf` without `properties`:
189 schemas, 167 of which name a property no member requires, so it is generated optional (gerermesaffaires.com 38,
appcenter.ms 37, shipengine.com 24, linode.com 13, codat.io:accounting 13, plaid.com 11, box.com 11).
`additionalProperties` alone: 72 schemas, none of which changes generated code today. Other keywords: `enum` 26 (one
document), `type: string` 9, `oneOf` 3, `discriminator` 14. Counted with
`python3 -I` scripts over the pinned snapshot; "mapped discriminated subtype" is a heuristic of the script.
**Source spec valid:** yes. The keywords of a schema object all apply; `allOf` is one of them. The shape is what
AutoRest and other generators write for inheritance (`class User : DirectoryObject`).

## Symptom

windows.net:graphrbac [a0c6d8ff2d054156a9e7]:

```json
"User": {
  "allOf": [{ "$ref": "#/components/schemas/DirectoryObject" }],
  "description": "Active Directory user information.",
  "type": "object",
  "properties": { "accountEnabled": {}, "displayName": {}, "givenName": {}, "mail": {}, "...": "11 in total" }
}
```

```kotlin
/** Represents an Azure Active Directory object. */   // DirectoryObject's description
public data class User(
  public val deletionTimestamp: Instant? = null,
  public val objectId: String? = null,
  public val objectType: String,
  public val additional: Map<String, JsonElement>? = null,
)                                                      // none of User's 11 properties
```

shipengine.com `create_warehouse_request_body` is `allOf: [warehouse]` with `required: [name, origin_address]` and is
generated with `name: String? = null` and `originAddress: OriginAddress? = null`. plaid.com `Cause` requires `item_id`
next to its `allOf` and gets `itemId: ItemId? = null`.

## Root cause

`AllOfPlugin` (`pipeline/plugins/composite/AllOfPlugin.kt:26-31`) passes only `schema.allOf` to
`ResolvedSchema.allOf`, and `resolveAllOf` (`transformers/AllOf.kt:44-79`) reads nothing else:

- a named component with a single `$ref` member is `singleBranch`: the target's schema under the component's name;
- an inline schema whose other members only restate the `$ref` is that `$ref` (`restatedRefOrNull`);
- otherwise the members are merged with `Schema.merge`.

The two places that do read such keywords: `declaredNextTo` (`transformers/DiscriminatedObject.kt:243-262`) for the
subtypes of a mapped discriminator (`properties`, `required`, `additionalProperties`), and `ReferenceSiblings.shape`
(`registry/ReferenceSiblings.kt`) for the keywords next to a `$ref`.

## Correct final API

1. The keywords next to `allOf` that say what a value looks like (`properties`, `required`, `additionalProperties`,
   `items`, `enum`: the `$ref`-sibling set without composites) are one more `allOf` member. With them, a single `$ref`
   member is no alias and no restated `$ref`; keywords that only restate the target leave it a reference, and
   annotations (`description`, `nullable`, `default`, `deprecated`, `readOnly`, ...) change nothing in how it resolves.
   A named component's own `description` and `title` win over its base's. Where a property declared next to `allOf`
   contradicts a member's declaration of it (personio.de `CostCenters.value`, `array` against `object`; sendgrid.com
   `last_event_time`, `string` against `integer`), the schema's own declaration wins, with a warning: such a document
   generates today and must not stop.

   ```kotlin
   /** Active Directory user information. */
   public data class User(
     public val deletionTimestamp: Instant? = null,
     public val objectId: String? = null,
     public val objectType: String,
     public val accountEnabled: Boolean? = null,
     public val displayName: String? = null,
     // ... the other 9
     public val additional: Map<String, JsonElement>? = null,
   )
   ```

2. A named schema with one `$ref` base and properties of its own is a subtype of that base. A base without a
   discriminator is generated as an interface with its properties, which its subtypes implement, whether or not the base
   is also used as a value: a value typed as the base decodes to a class that is not exposed, a function named as the
   base constructs one, and the base's serializer writes a generated subtype with the subtype's own serializer (a class
   written by the caller is written with the base's properties).

   ```kotlin
   @Serializable(with = UserBase.Serializer::class)
   public interface UserBase {
     public val givenName: String?
     public val surname: String?
   }

   public data class UserCreateParameters(
     override val givenName: String? = null,
     override val surname: String? = null,
     public val accountEnabled: Boolean,
     public val displayName: String,
   ) : UserBase
   ```

   A base with a discriminator is a sealed hierarchy: with a mapping today, without one in
   `discriminator-without-mapping-ignored` (graphrbac's `DirectoryObject` and its five subtypes).

## Left out, reported separately

- `oneOf`, `anyOf` or `discriminator` next to `allOf` (17 schemas in one document).
- An inline request body with `type: object` loses its `allOf` members instead: `normalizedInlineRequestBodySchema`
  (`routes/RequestBody.kt:230-241`) removes `allOf`, `oneOf` and `anyOf` and keeps the keywords next to them.
- `properties` next to `oneOf` / `anyOf` on a component are dropped (wealthreader.com `entity-data`: a sealed interface
  of four cases without `payload`, `statistics` and `success`); 49 schemas have real union branches, most of them
  GitHub request bodies that the normalization above covers.

## Proof

- typed `AllOfSiblingsSpec`: `properties`, `required`, `additionalProperties`, `items`, `enum` next to a single `$ref`,
  to several members and on an inline property; annotation-only and restating keywords stay the reference; the
  component's own description; a contradicting redeclaration warns and takes the schema's own; `nullable: true` next to
  an inline `allOf` that merges. `RecursiveAllOfSpec`: a property next to `allOf` that refers to the schema itself.
- renderer golden `client/allof-siblings` and a runtime test with the default `Json` and `MockEngine`.
- Re-check windows.net:graphrbac, shipengine.com, plaid.com, figshare.com, personio.de, sendgrid.com, rebilly.com,
  gov.bc.ca:news, appcenter.ms, linode.com, influxdata.com with `--filter`.
