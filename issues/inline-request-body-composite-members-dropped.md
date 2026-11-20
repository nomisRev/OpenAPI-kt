# An inline `type: object` request body loses its `allOf` / `oneOf` / `anyOf` members

**Status:** fixed in `16e9a9d7` (decided 2026-11-19): `allOf` is merged with the keywords next to it and the merged
object is flattened into the operation's parameters; `required`-only branches constrain the object, with the existing
warning; real branches without `properties` next to them are the union body (an overload per branch); real branches
with `properties` next to them are still the object of those properties, now with a warning that names the operation
and says the branches are not generated, until `union-sibling-properties-dropped` is fixed.
**Confirmed:** 2026-11-17, code trace (branch openapi-3.2-streaming); found with `allof-sibling-properties-dropped`
**Stage:** typed (silent wrong output)
**Impact:** 150 request bodies in 28 documents (counted 2026-11-19 with a `python3 -I` script over the pinned
snapshot: an inline schema with `type: object` and `allOf`, `oneOf` or `anyOf`, under a media type that is neither
multipart nor form-urlencoded):

| Next to `type: object` | Bodies | Documents | Before | After |
| --- | --- | --- | --- | --- |
| `allOf` | 19 | 5: digitalocean.com 8, zoom.us 5, linode.com 4, appcenter.ms 1, wiremock.org:admin 1 | the members' properties were missing; without `properties` next to it the body was `JsonElement` | the merged object |
| `oneOf` / `anyOf` of `required`-only branches, with `properties` | 76 | 21: the 20 GitHub documents (4 each, 3 in ghes-2.18 to ghes-3.0), here.com:tracking 2 | the object, no warning | the same object, with the warning that the constraint is not enforced |
| `oneOf` / `anyOf` of real branches, with `properties` | 40 | the 20 GitHub documents, 2 each (`check-runs` create and update) | the object, no warning | the same object, with a warning |
| `oneOf` / `anyOf` of real branches, no `properties` | 15 | 4: portfoliooptimizer.io 7, zoom.us 5, here.com:tracking 2, mist.com 1 | `JsonElement` | the union body |

The 20 GitHub documents are github.com, api.github.com, api.github.com.2022-11-28, ghec, ghec.2022-11-28, ghes-2.18 to
ghes-2.22, ghes-3.0 to ghes-3.8 and github.ae. gerermesaffaires.com, named here before the count, has no such body.
**Source spec valid:** yes

## Root cause

`normalizedInlineRequestBodySchema` (`typed/.../routes/RequestBody.kt`, removed by the fix) copied an inline request-body schema
with `type: object` and an `allOf`, `oneOf` or `anyOf` without those keywords and without its `discriminator`, and
modelled what was left: the keywords next to them. Its comment: "Client operations are not ready to expose typed object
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

## Decided

- `allOf`: merged with the keywords next to it, as everywhere else since `allof-sibling-properties-dropped`, and the
  merged object is flattened into the operation's parameters. `allOf: [{$ref: X}]` with nothing but annotations next to
  it is a body of type `X`.
- `oneOf` / `anyOf` of `required`-only branches: the object, through `hasOnlyConstraintBranches` like a component.
- `oneOf` / `anyOf` of real branches without `properties` next to it: the union, as the same schema without
  `type: object` already was.
- `oneOf` / `anyOf` of real branches with `properties` next to it: the object and a warning
  (`withoutBranchesNextToProperties`). The union would lose the properties next to it
  (`union-sibling-properties-dropped`): GitHub's `check-runs` would be two cases of `status` only.

## Proof

- typed `InlineRequestBodyCompositeSpec` (7 tests, all failing before the fix); `RouteSpec` "typed object request body
  without top-level properties" now expects the union.
- renderer golden `client/inline-body-composite` and `InlineRequestBodyCompositeRuntimeTest` with the default `Json`
  and `MockEngine`: `post(label, tags, devices)` sends the properties of `Firewall` and its own; before the fix the
  golden was `post(devices)` and the `oneOf` body was `body: JsonElement`.
- Re-checked with `--filter`, before and after, all 28 documents: none changes its status or file count.
  portfoliooptimizer.io compiles with typed overloads; appcenter.ms, mist.com and wiremock.org:admin fail to compile on
  the same errors as before (26, 34 and 4); digitalocean.com, linode.com and zoom.us still stop in typed and
  here.com:tracking in `diagnostics`, each on the same earlier failure. New warnings: 6 per GitHub document (5 in
  ghes-2.18 to ghes-3.0), 2 in here.com:tracking; they equal the counts above.
- Census, locally, before and after on the pinned snapshot (`exploration/build/census-2026-11-19-before` and
  `-after`): no document changes its phase or file count; 1,378 generate and compile. The only differences are 9
  compile timeouts of the first run that pass in the second with the same files (the machine slept during the first),
  and the new warnings in the 21 documents above.
- The same function also read an inline body with a typed `additionalProperties` and no `properties` as a map, whatever
  composite was next to it. It now does so only without a composite. No corpus document has that shape.

## Left open

- The inline body of an `allOf` has the description of its member (the internal `Body` class of the golden says
  "A firewall.").
- A media type that is multipart or form-urlencoded never had the normalization and is unchanged.
