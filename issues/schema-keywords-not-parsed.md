# Six JSON Schema keywords are not read: `unevaluatedProperties`, `patternProperties`, `propertyNames`, `dependentRequired`, `contains`, `prefixItems`

**Status:** open. Listed on 2026-12-03 while comparing the `allOf` merge with oasdiff, which merges all six.
**Confirmed:** by reading `parser/…/Schema.kt` (no such properties); not run. Whether a document that uses one is reported is not checked.
**Stage:** parser, then typed
**Impact:** of 1,547 documents one schema uses one of them (`propertyNames`, vercel.com), counted by key name over the raw documents of `exploration/build/census-2026-11-25` with `properties`, examples and defaults skipped; a rough count. All six are OpenAPI 3.1 only (JSON Schema 2020-12), and the corpus is mostly 3.0.
**Source spec valid:** yes, in OpenAPI 3.1.

| Keyword | Says | In the generated code |
| --- | --- | --- |
| `unevaluatedProperties` | `false`: no property but those of this schema and of everything it composes (`allOf`, `$ref`). The keyword for "closed, but extendable" that `additionalProperties: false` is misused for ([allof-closed-object-merge-loses-closedness](allof-closed-object-merge-loses-closedness.md)) | closes the merged object; a schema types the extra properties, as `additionalProperties` does |
| `patternProperties` | a schema per property-name pattern | a map next to the declared properties; keys that match are no "additional" properties |
| `propertyNames` | a schema every property name satisfies | the key type of a map (an enum of names) or a constraint |
| `dependentRequired` | property `a` present requires `b` | a constraint; no type expresses it |
| `contains` (`minContains`, `maxContains`) | an array has an item that matches | a constraint |
| `prefixItems` | a schema per position, `items` for the rest | a tuple; today the array is typed by `items` alone |

`prefixItems` and `patternProperties` change the generated type, so a document that uses them gets a type that is
wrong or too wide. The others constrain.

oasdiff's rules for merging them in an `allOf`, as a reference (`flatten/allof/merge_allof.go`):
`unevaluatedProperties` and `propertyNames` are merged as schemas, `patternProperties` per pattern,
`dependentRequired` as a union per key, `prefixItems` per position, `contains` only when equal.

## Proof

Per keyword: a parser test that it is read, and a typed test of the model, or of a warning that names the keyword
where it is not generated. None of the six may be dropped without one.
