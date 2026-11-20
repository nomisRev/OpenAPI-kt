# Design: correct a document with an OpenAPI Overlay before generating

**Status:** proposal (2026-11-20, branch openapi-3.2-streaming). Nothing is built.
**Asked for by:** `null-type-schema-crash.md` (vercel.com), `query-array-nullable-items-refused.md` (unicourt.com),
`design-deterministic-union-deserializers.md` (github.com issue events, and every "cases admit the same values"
warning).

## Why

The generator stays faithful to the document: it does not repair a schema that admits no value, narrow a nullable
type, or guess a tag from a schema's name. Those decisions told the author to "correct the document" — but most
users do not own the document they generate from. Today the only way to change it is a copy edited by hand, which
is lost at the next update of the upstream file, or an `OpenApiPreprocessor` written in Kotlin against the parsed
model, which the Gradle plugin does not expose beyond `excludedPaths`.

An overlay is a small file, kept next to the build, that lists the changes and is applied again on every run.

## The format: the OpenAPI Overlay Specification

Not our own format. The OpenAPI Initiative publishes one (1.0.0 in October 2024; 1.1 added a `copy` action; the
"latest" page is titled 1.2.0, whose changes I have not read). Other tools read and write the same files (Speakeasy,
libopenapi, Redocly, Bump), so a user's overlay is not tied to this generator.

```yaml
overlay: 1.0.0
info: { title: Corrections for the Vercel API, version: 1.0.0 }
actions:
  - target: <JSONPath, RFC 9535>      # every node it selects
    update: <value>                   # merged into the node: objects key by key, arrays appended, scalars replaced
  - target: <JSONPath>
    remove: true
```

Actions apply in order, each to the result of the one before.

## The two cases that asked for it

**vercel.com**: 17 schemas say `type: "null"` next to a `oneOf` that has no null branch, so no value is valid, and
the document is refused (`null-type-schema-crash.md`). What the author meant is a nullable `oneOf`:

```yaml
actions:
  - target: $..[?(@.type == 'null' && @.oneOf)].oneOf
    update: [{ type: 'null' }]        # appended to each of the 17 arrays
  - target: $..[?(@.type == 'null' && @.oneOf)].type
    remove: true
```

**github.com**: `assigned-issue-event` and `unassigned-issue-event` have the same shape, and nothing in the schema
says that `event` is `"assigned"` in one and `"unassigned"` in the other. The generator warns and reads one fixed
case. With an overlay the union is decided by `event`, with no change to the generator:

```yaml
actions:
  - target: $.components.schemas['assigned-issue-event'].properties.event
    update: { enum: [assigned] }
  - target: $.components.schemas['unassigned-issue-event'].properties.event
    update: { enum: [unassigned] }
```

## Proposal

1. **Where it applies: on the JSON tree, before decoding.** `OpenAPI.fromJson(text, overlays)` parses to
   `JsonElement`, applies the actions, then decodes as today. The typed layer and the renderer do not know that an
   overlay exists. An overlay therefore also reaches what the parser cannot represent (a keyword it rejects), which
   an `OpenApiPreprocessor` cannot.
2. **YAML documents need the tree too.** kaml decodes YAML straight into the model. The postponed kaml replacement
   (`yaml-reading-depends-on-kaml.md`: YAML -> nodes -> `JsonElement` -> the JSON decode path) gives exactly this
   tree. Until then: overlays for JSON documents only, with a clear error for a YAML one — or the overlay work waits
   for the kaml replacement. Overlay files themselves are small and can be read with kaml as they are.
3. **JSONPath: our own implementation of RFC 9535, in common code.** No multiplatform library exists that I know of,
   and `parser` and `typed` are multiplatform. The RFC is small (names, wildcards, indexes and slices, descendants,
   filters with comparisons and five functions) and has a public compliance test suite, which becomes our test
   suite. A new module `overlay` (depends on kotlinx-serialization-json only), so the parser does not grow.
4. **Gradle:** `overlayFiles.from("vercel.overlay.yaml")` on the extension, an input of the task, applied in the
   order given.
5. **No silent drops.** The specification says an action whose target selects nothing succeeds. For us that is the
   likely sign of an overlay that went stale after the upstream document changed, so it is a warning that names the
   action; a `strictOverlays` setting makes it an error. Removing or updating the root, or a `target` that is not
   valid JSONPath, is an error.
6. **Warnings point to the overlay.** Where a warning today ends with "give each case a required property with its
   own `enum` or `const` value, or declare a `discriminator`", it adds "in the document or in an overlay", with the
   JSONPath of the schema it is about. That needs the location of a schema to reach the diagnostics, which I have not
   checked is available everywhere.
7. **`OpenApiPreprocessor` stays** for what is code, not data (`excludedPaths`, user transformers). Overlays run
   first.

Not proposed: resolving the overlay's `extends` (the document is the one the build names), remote overlay files,
generating an overlay from our warnings, and our own action types.

## Slices

1. `overlay` module: JSONPath (RFC 9535 compliance suite) and the `update` / `remove` actions on a `JsonElement`,
   with the specification's own examples as tests.
2. `OpenAPI.fromJson(text, overlays)`, the Gradle property, the warning for a target that selects nothing. Proof on
   the final API: vercel.com generates with the overlay above (it is refused today), and a golden with the GitHub
   pair that is decided by `event`.
3. YAML documents, with or after the kaml replacement.
4. Warnings name the JSONPath and mention the overlay.
5. `copy` (1.1), once someone needs it.

## To decide

- The standard format, as proposed, or something smaller of our own (I advise against it).
- JSON documents first with an error for YAML, or wait for the kaml replacement so both work from the start.
- A target that selects nothing: a warning by default (proposed), or an error by default.
- Our own JSONPath in a new module (proposed), or a JVM library in the Gradle plugin only, which leaves the
  multiplatform library without overlays.

Sources: [Overlay Specification 1.0.0](https://spec.openapis.org/overlay/v1.0.0),
[latest](https://spec.openapis.org/overlay/latest),
[upgrading 1.0 to 1.1](https://learn.openapis.org/upgrading/overlay-v1.0-to-v1.1.html).
