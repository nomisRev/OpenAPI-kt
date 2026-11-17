# A discriminated case does not have the `additionalProperties` of its base

**Status:** fixed in `e4a85886`. A case's `additionalProperties` is the `allOf` merge of every level of its hierarchy,
from the base down, by the rules and with the warnings of a plain `allOf` (`allof-closed-object-merge-loses-closedness`);
`Default` has the base's own. No existing golden and no integration client changed.
**Confirmed:** 2026-11-17, typed tests (12 failing before the fix) and the `client/discriminated-additional-properties`
golden (branch openapi-3.2-streaming); found while preparing `discriminator-without-mapping-ignored`
**Stage:** typed (silent wrong output)
**Impact:** no document today: by a script over the snapshot, no mapped hierarchy has a case that inherits
`additionalProperties`. It is what the bases without a mapping need: windows.net:graphrbac `DirectoryObject`
(`{type: object}`, five subtypes that declare none) and bitbucket.org `object` (`true`).
**Source spec valid:** yes

## Symptom

```yaml
Pet:
  properties: { petType: { type: string }, name: { type: string } }
  additionalProperties: true
  discriminator: { propertyName: petType, mapping: { Pet: '#/components/schemas/Pet', cat: '#/components/schemas/Cat' } }
Cat:
  allOf: [{ $ref: '#/components/schemas/Pet' }, { properties: { huntingSkill: { type: string } } }]
```

`Pet.Cat` and `Pet.Default` were generated without the `additional` map that `Cat` has when `Pet` has no
discriminator, so the keys a response carries beyond the declared ones were dropped.

## What changes for a subtype that declares its own

By the rules of the plain merge: under a closed base (`false`) a subtype's `true` or schema no longer opens the case
(with the existing warning), and under a base schema a subtype's `true` is the base's schema. A subtype schema that
contradicts the base's (`{type: string}` under `{type: integer}`) is the subtype's own, with a warning, where a plain
`allOf` of the two fails. A closed subtype of a base without `additionalProperties` now gets the closed-object
warning a plain `allOf` gets; its code is unchanged.

## Left open

- An inline object schema as the base's `additionalProperties` is modelled once per case.
- The base's `additionalProperties` schema is not checked against the properties a subtype adds (neither is it in a
  plain `allOf`).
