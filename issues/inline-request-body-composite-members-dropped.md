# An inline `type: object` request body loses its `allOf` / `oneOf` / `anyOf` members

**Status:** open, not yet decided
**Confirmed:** 2026-11-17, code trace (branch openapi-3.2-streaming); found with `allof-sibling-properties-dropped`
**Stage:** typed (silent wrong output)
**Impact:** not counted. linode.com and gerermesaffaires.com write most of their request bodies this way; about 22
GitHub documents have the `check-runs` bodies (`oneOf` / `anyOf` of `required`-only branches, where dropping them only
loses the "one of" constraint).
**Source spec valid:** yes

## Root cause

`normalizedInlineRequestBodySchema` (`typed/.../routes/RequestBody.kt:229-241`) copies an inline request-body schema
with `type: object` and an `allOf`, `oneOf` or `anyOf` without those keywords and without its `discriminator`, and
models what is left: the keywords next to them. Its comment: "Client operations are not ready to expose typed object
composites as request-body unions yet".

For `oneOf` / `anyOf` that is the stated limitation. For `allOf` it is the opposite of
`allof-sibling-properties-dropped`: the properties the members declare are not part of the body, without a diagnostic.

```yaml
requestBody:
  content:
    application/json:
      schema:
        type: object
        allOf: [{ $ref: '#/components/schemas/Firewall' }]
        required: [label]
        properties: { devices: { type: object } }
# generated: a body with `devices` only; none of Firewall's properties can be sent
```

## To decide

- `allOf`: merge the members with the keywords next to them, as everywhere else since
  `allof-sibling-properties-dropped`, and flatten the merged object into the operation's parameters.
- `oneOf` / `anyOf` with real branches: a union body; until then, a warning that the branches are not generated.

## Proof

A typed spec and a golden with an inline body `type: object` + `allOf: [$ref]` + `required`, and a runtime test that
the member's properties are sent.
