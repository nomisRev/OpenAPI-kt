# A schema `$ref` that points at `#/components/responses/<name>` fails with a message that names neither end

Found 2026-11-22 (census `exploration/build/census-2026-11-22-exact`, at `5e51e36d`).

**Status:** open

Stage: typed. 1 of 1,547 documents fails on it (rumble.run); 1 more contains the same mistake and stops earlier (rev.ai). The document is wrong: a reference where a Schema Object is expected resolves to a Response Object. The defect on our side is the failure itself and its message, `Schema s/StatusMessage not found in [StatusMessage].`: the "schema name" is the reference with its first 21 characters cut off, and the message says neither which reference it was nor where it is used. This is shape X of `issues/ref-json-pointer-not-resolved.md` (open), whose decision 5 is not taken; this report isolates it because it is the one shape in that report where the document, not the generator, is wrong.

## Reproducer

`<scratchpad>/repro/typed/ref-schema-to-response-component.json`

```json
{
  "openapi": "3.0.3",
  "info": { "title": "Repro", "version": "1" },
  "paths": {
    "/tags": { "post": { "responses": { "200": { "description": "ok", "content": { "application/json": {
      "schema": { "$ref": "#/components/responses/StatusMessage" }
    } } } } } }
  },
  "components": {
    "responses": { "StatusMessage": { "description": "Summary of operation results" } },
    "schemas": { "StatusMessage": { "type": "object" } }
  }
}
```

Observed (re-run 2026-11-22): `worker exit 1`, parse passes, typed fails, no sources.

```
java.lang.IllegalStateException: Schema s/StatusMessage not found in [StatusMessage].
```

## What the spec says

A Reference Object replaces the object it stands for, so its target must be of the type expected at its location; the `schema` of a Media Type Object is a Schema Object (OAS 3.0.3 §4.7.14, §4.7.23), and `components.responses` holds Response Objects (§4.7.7). `issues/ref-json-pointer-not-resolved.md` notes that 3.0.3 has no single sentence stating the type rule; "invalid" is the reading of those sections together. The target here, `{"description": "Summary of operation results"}`, has none of the fields of a schema.

## Root cause

Traced. Same code as the pointer cause.

- `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/registry/Registry.kt:357`: `fun String.schemaName() = drop("#/components/schemas/".length)`. It drops 21 characters without checking the prefix, so `#/components/responses/StatusMessage` becomes `s/StatusMessage`.
- `Registry.kt:264-268` (`peek`): the name is looked up in `components.schemas` and, when missing, reported as `Schema $name not found in ${openAPI.components.schemas.keys}`.

## Correct final API

The generator never reports a truncated name. What it does instead is undecided.

Open decision (decision 5 of `issues/ref-json-pointer-not-resolved.md`): a schema `$ref` whose target is not a Schema Object.

1. Fail, naming both ends: `Schema reference #/components/responses/StatusMessage at #/paths/~1tags/post/responses/200/content/application~1json/schema points to a Response Object, not a schema.` No guessing; the document cannot be generated until it is corrected or overlaid.
2. Accept with a warning and treat the schema as unknown: `JsonElement` for a JSON media type, the raw body for text media types. The client generates; the type says nothing about the content.
3. Accept with a warning and substitute the schema of the same name when one exists (`components.schemas.StatusMessage`), else option 1 or 2. For rumble.run that schema is `{"type": "object"}`, so the result is a free-form JSON object; for rev.ai no schema of those names exists.

Option 1 is what the pointer report proposes ("no guessing"). Options 2 and 3 keep the document in the supported set, as readable-but-wrong input with a warning.

```kotlin
// option 2 or 3 on the reduced spec
public suspend operator fun invoke(): JsonElement      // option 3 for rumble.run: JsonObject
```

Wire: decoding only; the `200` body is returned as the JSON it is.

Not run: what other tools do with such a reference. The notes infer that a lenient tool decodes the Response Object as a schema, that is an empty schema with a description, so any JSON.

## Fix slice

- Typed, `Registry.kt`: resolve the reference where the pointer resolution of `issues/ref-json-pointer-not-resolved.md` is done, with a check of the kind of object the pointer reaches. `schemaName()` must not be applied to a reference that does not start with `#/components/schemas/`.
- Whatever the decision, the message or warning names the reference and the location that uses it.

## Proof

- Failing test first: a typed test with the reproducer asserting the chosen behaviour (the exact error message for option 1; the model and one warning for options 2 and 3). A twin without `components.schemas.StatusMessage` for option 3.
- For options 2 and 3: renderer golden, and a MockEngine test decoding `{"updated": 3}`.
- Integration tests cannot cover it: their specs are valid.

## Affected documents

- rumble.run [233407eceea9cf4868b3]: 2 uses, for example `PATCH /org/assets/bulk/tags` 200 `application/json` schema `{"$ref": "#/components/responses/StatusMessage"}`. The target is `{"description": "Summary of operation results"}`; `components.schemas.StatusMessage` exists and is `{"type": "object"}`. The other 267 references of the document are plain component references. Fails on this.
- rev.ai [a2633525beb721d497b9]: the same mistake 3 times (`#/components/responses/CaptionSrt`, `CaptionVtt`, `TranscriptText`, used as the schema of `text/plain` and similar; the targets hold `description` and `x-content`, and no schema of those names exists; `x-content` holds `{type: string}`). It stops earlier on the pointer cause (`Reference ... does not point to a component`); that this is its next failure is inferred, not run.

Total 1 failing, 1 more with the construct. Verified by running: the reduced spec.
