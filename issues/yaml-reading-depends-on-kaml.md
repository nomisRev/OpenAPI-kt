# YAML is read through kaml, which is no longer maintained

**Status:** open. Decided 2026-11-19: the parser drops kaml and reads YAML with snakeyaml-engine-kmp directly, as its
own piece of work.
**Confirmed:** 2026-11-19, while fixing the loss of scalar quoting (`enum-and-default-values-stored-as-strings.md`).
**Stage:** parse
**Impact:** every YAML document. Not about the corpus, which is JSON only.
**Source spec valid:** not about the spec.

## What is wrong

- kaml (`com.charleskorn.kaml` 0.104.0) is no longer maintained. The engine it is built on, snakeyaml-engine-kmp
  (`it.krzeminski:snakeyaml-engine-kmp` 4.0.1), is.
- kaml drops what the generator needs from a scalar: its style (plain, quoted, block) and its tag
  (`YamlNodeReader.readScalarOrNull`, `YamlInput`). The parser recovers both with a second, events-only parse of the
  same text with snakeyaml-engine-kmp, looked up by line and column (`parser/.../YamlScalarStyles.kt`). Reading from
  the engine directly makes that second pass unnecessary.
- Someone who decodes the parser's serializers with their own kaml `Yaml` instance, and not `OpenAPI.Yaml`, gets no
  scalar styles: a quoted `'1'` is the number 1 again.
- A YAML document over 3 MB fails to parse, in kaml and in the second pass: the engine's default code point limit
  applies and `OpenAPI.Yaml` sets none.

## Related, found at the same time

- Two parser tests fail on JS, with or without the quoting fix: `JsonValuePreservationTest` "boolean and number enum
  members…" and "yaml plain scalars of the core schema…". JS prints `1.0` as `1`.
- The comment in `integration-tests/example-roundtrip/.../RawSpec.kt` still says the parser stores examples as
  strings and that kaml drops quoting.
- Root `x-` extensions of the document are dropped, in JSON and YAML (`root-extensions-dropped.md`).

## Correct final API

Proposed 2026-11-19, not started: YAML text -> snakeyaml-engine-kmp `Composer` nodes -> `JsonElement` -> the existing
JSON decode path. Two findings from that proposal:

- The `Composer` refuses more than 50 aliases to maps or lists per document (`maxAliasesForCollections`). kaml never
  hits that limit, so it must be raised together with the 3 MB code point limit.
- A plain YAML number must keep its text on the way to `JsonElement`: `version: 1.10` must not become `1.1`.

`OpenAPI.fromYaml` and `Schema.fromYaml` keep their signatures; the YAML text is read from
snakeyaml-engine-kmp events or nodes into the same model, on every target the parser has (jvm, js, native), with the
scalar style and tag available where a JSON value is produced, and with a code point limit that fits real documents.
