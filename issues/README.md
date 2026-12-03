# Open issues

Index of the reports in this directory, from the corpus census of 2026-11-14 on branch
`openapi-3.2-streaming` (after commit `025aef78`). Each report has a reduced reproducer, the spec
reference, the traced root cause, the generated API we want, and how to prove the fix.

## Stabilisation priorities for 2026-12-03

Start here for scheduling. The November tables below record what each census and review found at the time. The latest full census in this index is from 25 November at `cee8cd38` (1,496 of 1,548 compiled). Compilation alone missed seven JVM classes that failed to load and cannot detect a request sent to the wrong host. Counts below describe that snapshot.

| Priority | Work in suggested order | Why it belongs here and how to verify it |
| --- | --- | --- |
| P0 · Request destination | [Operation and path-item servers](operation-and-path-item-servers-dropped.md) passed the GitHub loopback test and the 84-document corpus check. Runtime regressions now cover [empty and dot path values](path-parameter-empty-or-dot-value-addresses-another-resource.md) and [colon in the first segment](path-first-segment-with-colon-read-as-url-scheme.md). | The GitHub upload operation targets a different host. An apparently valid call can also address the parent or collection. Capture the host and encoded path with a custom base URL, including an ordinary sibling operation. |
| P0 · Payload integrity | OpenAI file arrays, unions and repeated transcription fields passed the [multipart wire tests](multipart-array-or-union-part-sent-as-json-text.md). [Whole-body multipart without named parts](multipart-body-that-is-no-object-has-no-boundary.md) now produces a generation diagnostic. [File metadata](multipart-file-part-without-file-name-or-content-type.md) now passes loopback regression tests. [Binary-formatted strings in JSON](binary-format-in-a-json-model-is-an-array-of-numbers.md) now round-trip as text. | OpenAI exposes file inputs through these shapes. Capture an actual request and inspect the boundary, repeated parts, headers and bytes. Check JSON binary separately against the declared representation. |
| P0 · Silent schema loss | [Keywords beside allOf](allof-sibling-type-format-constraints-default-dropped.md), [required nullable defaults](required-nullable-property-default-becomes-null.md), [free-form additional properties](free-form-additional-properties-true-and-empty-schema-differ.md). | A successful build can expose the wrong type or value. Check the typed model, compile the caller fixture and round-trip representative JSON. Keep omission distinct from an explicitly supplied null. |
| P1 · Missing operations and results | Start with [streaming responses](streaming-responses-not-generated.md) and [diagnostics for omitted operations](warnings-mostly-noise-and-missing-where-needed.md). Follow with [security schemes](security-schemes-generate-nothing.md), [response headers](response-headers-not-modelled.md) and [buffered bodies](bodies-always-buffered.md). | Seven OpenAI methods expose an event as a single value. The November diagnostics included 869 omitted operations across 47 documents. Exercise consumption of two events, authentication on an operation that requires it, and pagination via a declared header. |
| P1 · Runtime configuration | Treat [client injection](client-cannot-be-built-from-an-http-client.md), [configurable JSON](json-instance-not-configurable.md), [discriminator settings](native-discriminated-union-tag-depends-on-json-settings.md), [converter requirements](structured-body-without-a-converter-fails-when-called.md) and [decode failures](decode-failure-and-undeclared-status-lose-the-response.md) together. | Before settling constructor or result signatures, call the same generated operation with the default and caller-configured clients. Assert the tag, declared error case and response information available on failure. |
| P1 · Supported schema and transport shapes | Triage [missing schema keywords](schema-keywords-not-parsed.md) by changes to admitted JSON. Exercise [media ranges](media-type-range-with-suffix-sent-verbatim.md), [numeric enum spelling](number-enum-sent-with-a-decimal-point.md) and [integer formats on numbers](number-with-integer-format-is-a-double.md) with a concrete wire expectation. | Promote a reproduced wrong request or lossy decode to P0. A valid input rejected with a precise diagnostic is a feature gap. Keep these visible even when the corpus has few examples. |
| P2 · Kotlin API consistency | Prioritize [named primitives across parameters and models](named-primitive-is-a-value-class-in-models-and-bare-in-parameters.md), [shared union components](union-case-component-copied-into-every-union.md), [enum shapes](enum-shape-depends-on-spelling.md) and [response case shapes](response-case-two-shapes.md) before argument ordering, spelling and KDoc. | Use a compiled caller that passes a value from a response into another operation and handles its result exhaustively. Compare the generated call before and after each public API decision. |
| P3 · Maintenance and polish | [Compiler warnings](generated-code-has-compiler-warnings.md), [large source files](one-file-per-first-path-segment-grows-without-bound.md), [eager path construction](path-steps-construct-their-whole-subtree.md) and [redundant generated text](small-redundancies-in-generated-text.md). | Raise priority for a reproducible build failure or measured runtime cost. File size and allocation counts alone do not establish caller impact. |

**Status corrections for scheduling.** Large model and operation slot limits have fixes in `7091b290` and `22e760ee`. Keep class loading in regression checks. Single usable server defaults, server template escaping, and method-specific Accept headers landed in `267e83d4`, `9df3df3a`, `49b80e8b` and `ab7b47de`. Optional query defaults changed in `d6301621`; check other parameter locations separately. The documented `expectSuccess` requirement (`01d9a769`) is a configuration constraint. Operation-specific servers passed the typed, renderer and GitHub routing checks. All 84 previously compiling affected documents generated, compiled and loaded.

**Deferred decisions.** Keep [redirect handling](declared-redirect-responses-unreachable.md), [recursive schema intersections](allof-of-two-recursive-schemas-refused.md) and repairs for malformed source documents at their recorded priority. For reports marked suspected, reproduce the observation before designing an API around it.

**Release evidence.** Refresh the census against one recorded revision and compare outcomes per document. Pair it with class loading, compiled caller fixtures and runtime assertions for changed behavior. Track generated operations and error diagnostics alongside document counts so an omitted operation cannot improve the apparent pass rate.

## Census result

1,547 OpenAPI 3 documents (API Guru preferred versions, index pinned on 2026-11-01), run through
parse → typed → render → emit → compile. Evidence is under `exploration/build/census-2026-11-14/`
(ignored by Git).

| Outcome | Documents |
| --- | ---: |
| Generates and compiles | 445 |
| Generates, fails to compile | 555 |
| Fails in typed transformation | 380 |
| Fails at emit | 98 |
| Fails at render | 53 |
| Passes every phase, emits no files | 11 |
| Fails to parse | 5 |

Read these numbers with three caveats:

- **"Compiles" is not "correct".** At least 12 of the 445 contain operations whose body was removed
  after an error diagnostic the harness does not check, and several reports below describe clients
  that compile and send the wrong request.
- **One failure per document.** The census records the first failure only, so fixing a family
  exposes the next one. All 209 `UnknownStatusCode` documents also fail on server names.
- **"Duplicate generated files" is a harness check.** The Gradle plugin has no such check: it writes
  every file and the last one wins.

## Fixed since the census

| Report | Commits | Left open |
| --- | --- | --- |
| [untyped-mixed-enum-component-not-declared](untyped-mixed-enum-component-not-declared.md) | `328e175a` | the members are not enforced: a closed enum whose constants carry their JSON value is a planned follow-up |
| [query-parameter-named-url-shadows-request-builder](query-parameter-named-url-shadows-request-builder.md) | `273df770` | nothing |
| [query-array-nullable-items-refused](query-array-nullable-items-refused.md) | `438a4595` | an array of nullable items as a union case of a parameter is neither reported nor tested |
| [enum-and-default-values-stored-as-strings](enum-and-default-values-stored-as-strings.md) | `5854454c`, `5d203102`, `1b89168f`, `f39eb298`, `87aac23f`, `01f1fe46`, `fde99b78`, `0b4ce2f2`, `b493178e`, `61f94a5a` | a number or boolean `default` or member of a `type: string` schema is accepted silently as text |
| [enum-structured-members-fail-parse](enum-structured-members-fail-parse.md) | `1b89168f` | nothing |
| [default-or-enum-value-not-of-declared-type](default-or-enum-value-not-of-declared-type.md) | `f39eb298` (partly) | values that cannot be read as the declared type still abort the document (12) |
| [operation-parameter-shadows-path-parameter](operation-parameter-shadows-path-parameter.md) | `68db4e01` | nothing; the GitHub integration client compiles again |
| [untyped-schema-parameters-and-form-fields-refused](untyped-schema-parameters-and-form-fields-refused.md) | `02be578d`, `3fb0ba0b` | a free-form object as a form field, arrays and maps of free-form objects, a free-form object path parameter |
| [composite-path-segments](composite-path-segments.md) | `f9555f8b`, `fd203506`, `eb97be6c` | Google resource names are sent with `%2F`; a name repeated in one segment (`{a}-{a}`); `?` in a path key is sent as written; `{insight_id:}` |
| [optional-nullable-property-cannot-send-explicit-null](optional-nullable-property-cannot-send-explicit-null.md) | `cae01e33`, `909e08bc` | a required nullable property is dropped under `explicitNulls = false` |
| [path-literal-segment-not-a-kotlin-identifier](path-literal-segment-not-a-kotlin-identifier.md) | `eae909af` | signed literals `+1` / `-1` share the name `_1` and are numbered |
| [parameter-kotlin-name-collisions](parameter-kotlin-name-collisions.md), [flattened-body-field-vs-parameter-name](flattened-body-field-vs-parameter-name.md), [parameter-named-client-shadows-http-client](parameter-named-client-shadows-http-client.md) | `8858c973` | query names that differ only by case are sent under one name (Ktor's parameters ignore case); a path parameter named `{client}` |
| [enum-values-with-one-kotlin-name-silently-dropped](enum-values-with-one-kotlin-name-silently-dropped.md), [enum-entry-name-illegal-characters](enum-entry-name-illegal-characters.md), [enum-empty-identifier](enum-empty-identifier.md) | `bf24fce5` | defaults on optional model properties are not covered by a golden |
| [dollar-in-path-literal-interpolated](dollar-in-path-literal-interpolated.md), [keyword-path-parameter-unescaped-at-use-sites](keyword-path-parameter-unescaped-at-use-sites.md) | `bb15dd58` | parameter names `_` / empty |
| [union-case-name-collisions](union-case-name-collisions.md) | `11ac049c` | a `required`-only branch next to `$ref` branches still becomes a free-form JSON case |
| [shared-error-case-inline-type-wrong-owner](shared-error-case-inline-type-wrong-owner.md) | `a8e070fa` | none known |
| [duplicate-model-ref-with-readonly-sibling](duplicate-model-ref-with-readonly-sibling.md) | `040871b9` | the renderer still has no guard against two files with one name |
| [shared-path-parameter-constraint-false-conflict](shared-path-parameter-constraint-false-conflict.md) | `4315b888` | constraints are not enforced anywhere yet; when they are, each operation checks its own declaration |
| [shared-path-parameter-different-types](shared-path-parameter-different-types.md), [nullable-path-parameter](nullable-path-parameter.md) | `dfc4cf2d`, `956639e0` | a type without a word of its own (inline enum, union) is numbered; an inline type below the `slash` node of a trailing slash is still referenced under the wrong class (magento.com, `Company.Slash.Post.Body`) |
| [response-media-type-without-schema](response-media-type-without-schema.md) | `3e55150c`, and the two commits after `e0a84a6c` | malformed media type keys on responses still abort the document (`malformed-media-type-key-crash`) |
| [unregistered-status-codes-share-one-response-case](unregistered-status-codes-share-one-response-case.md) | `0862fee5` | the multi-content-type and error-dispatch shapes are covered by a golden only |
| [server-case-names-collide](server-case-names-collide.md), [server-case-name-not-identifier](server-case-name-not-identifier.md), [server-empty-description-empty-case-name](server-empty-description-empty-case-name.md) | `796be767` | names over 200 characters are not shortened |
| [path-literal-segment-loses-navigation-property](path-literal-segment-loses-navigation-property.md) | `3b80f367` | a digit- or separator-only parameter next to a literal of that name (`{1}`, `1`) fails a new check instead of compiling |
| [context-variants-of-one-schema-share-a-class-name](context-variants-of-one-schema-share-a-class-name.md) | `300d9589` | two component schemas with one Kotlin name now fail with an error instead of one file replacing the other (5 documents, `schema-names-map-to-one-kotlin-class`); apple.com:sirikit-cloud-media and influxdata.com fail to compile on errors the duplicate hid |
| [schema-names-map-to-one-kotlin-class](schema-names-map-to-one-kotlin-class.md), [schema-names-differ-by-case](schema-names-differ-by-case.md) | `6faa2a6d` | an implicit discriminator over two schemas with one Kotlin name; `OBRate102`-style numbers after a digit; declaration order decides who keeps a name |
| [ref-sibling-keywords-discarded-oas31](ref-sibling-keywords-discarded-oas31.md) | `c4ef6f6f` | `description`, `deprecated`, `default` next to a `$ref` change nothing until properties get KDoc and `@Deprecated`; 3.0 documents get the same reading, with warnings |
| [webhooks-and-unreferenced-schemas-generate-nothing](webhooks-and-unreferenced-schemas-generate-nothing.md) | `83961659` | unreferenced component schemas are reported, not generated; inline webhook payloads, `x-webhooks` and callbacks are not generated |
| [render-with-diagnostics-throws-on-parameter-errors](render-with-diagnostics-throws-on-parameter-errors.md) | `84ab0bcd` | an `Error` still fails the Gradle task (no opt-in to skip the operation); the census counts such documents as `diagnostics` failures, so 5 former passes are now refused |
| [allof-property-two-refs-rejected](allof-property-two-refs-rejected.md) | `7e2f5586` | two unions or recursive schemas are still rejected; a closed object merged with an open one loses `additionalProperties: false`; merging unions drops failing branches silently; nexmo.com:reports stops on `enum-default-not-in-enum` |
| [allof-additional-properties-implies-object](allof-additional-properties-implies-object.md) | `fc10b47d` | `properties` or `items` next to another type are still rejected (they are read as shape intent); the error names no schema on the union path |
| [allof-closed-object-merge-loses-closedness](allof-closed-object-merge-loses-closedness.md) | `e4b1f0db` | the warning names no owning schema; absent and `false` additionalProperties generate alike |
| [allof-union-merge-drops-branches-silently](allof-union-merge-drops-branches-silently.md) | `cfba4c52` | the warning names no owning schema |
| [recursive-allof-ref-stack-overflow](recursive-allof-ref-stack-overflow.md) | `4da55e34` | cyclic `allOf` inheritance still overflows; atlassian.com:jira stops on a refused query parameter |
| [discriminator-mapping-without-base-entry](discriminator-mapping-without-base-entry.md) | `e1cbf0e7`, `c291f8a5` | microsoft.com:graph runs out of the census's 1 GB heap at render; rebilly.com stops on a discriminated `$ref` merged with another in an `allOf` property; an operation typed as a case decoded without the tag (`discriminated-subtype-serializer-without-tag`, fixed) |
| [client-name-from-info-title-not-an-identifier](client-name-from-info-title-not-an-identifier.md) | `8272a0cc`, `0fc8ae5c`, `d758ac59` | no length cap on a name from a long title; `generateOpenApi` leaves the files of an earlier run, so a renamed client keeps its old root class next to the new one |
| [discriminated-subtype-serializer-without-tag](discriminated-subtype-serializer-without-tag.md) | `8a45c189` | microsoft.com:graph was not re-run |
| [discriminator-schema-mapped-under-several-tags](discriminator-schema-mapped-under-several-tags.md) | `73cb10c5` | an inline object property of a base that lists itself is generated inside its case (`discriminated-base-inline-property-class-in-case`, latent) |
| [schema-extensions-dropped](schema-extensions-dropped.md) | `9277166f` | nothing reads a schema's extensions yet; nested schemas are compared with theirs; the document root still drops its own (`root-extensions-dropped`) |
| [allof-sibling-properties-dropped](allof-sibling-properties-dropped.md) | `53414b10` | `oneOf` / `anyOf` / `discriminator` next to `allOf`; `declaredNextTo` still reads three keywords for discriminated cases; a `oneOf` / `anyOf: [{$ref: X}]` alias and the inline type of an `allOf` carry the base's description; shipengine.com gets 34 closed-object warnings worded for an `allOf` member |
| [discriminated-case-additional-properties-not-inherited](discriminated-case-additional-properties-not-inherited.md) | `e4a85886` | an inline object schema as the base's `additionalProperties` is modelled once per case |
| [union-free-form-object-branch-accepts-any-json](union-free-form-object-branch-accepts-any-json.md) | `6edef826`, `da0ddef8` | only union branches; a `{type: object}` property or body stays `JsonElement`. `da0ddef8`: an object of any JSON values is `JsonObject`, not `Map<String, JsonElement>` |
| [discriminator-without-mapping-ignored](discriminator-without-mapping-ignored.md) | `b0f88b5f`, `db1b4fb2` | the default of `discriminatorValueExtensions` should become empty; a value whose tag names a subtype must have that subtype's required properties; appcenter.ms copies its bases inline; vmware.local:vrni was not reached (it stops on a content key `expiry`) |
| [recursive-union-descriptor-crash](recursive-union-descriptor-crash.md) | `998f06b5` | the client package's copy of the helpers never has `deferredDescriptor` (an inline union of an operation is on no cycle, no `$ref` names it); found 2026-11-19; the 1 corpus document with such a union (vercel.com) fails earlier, in `typed` |
| [inline-request-body-composite-members-dropped](inline-request-body-composite-members-dropped.md) | `16e9a9d7` | the inline body of an `allOf` has its member's description; digitalocean.com, linode.com and zoom.us stop earlier in typed, so their 17 `allOf` bodies were not generated |
| [union-sibling-properties-dropped](union-sibling-properties-dropped.md) | `76d31040`, `95376761`, `d1a91cef`, `31efa42c`, `06ce8dda`, `6d1f6a1d`, `348dd001` | a union of unique tags (kotlinx's polymorphism) needs the tag (decided, see `discriminator-default-mapping-oas32`); snyk.io, rebilly.com and vercel.com stop earlier in typed |
| [null-type-schema-crash](null-type-schema-crash.md) | `48ee0043` | vercel.com still stops in typed, now on the precise error for `type: "null"` next to a `oneOf` without a null branch (17 schemas; not repaired, by decision); `allOf` next to `type: "null"` is not checked; `{enum: [null]}` is still `JsonElement?` |

A second census after these commits (`exploration/build/census-2026-11-14b/`, taken before `01f1fe46` and
`fde99b78`): 457 generate and compile (was 445), 541 fail to compile (was 555), 387 fail in typed (was 380), none
fails to parse (was 5). The typed count rose because the five documents that used to fail parsing now stop at
other reported issues, and because of two regressions that `01f1fe46` and `fde99b78` then fixed; the four
documents involved were re-checked individually and are back at their earlier stage or better.

A third census after `68db4e01` and `02be578d` (`exploration/build/census-2026-11-14c/`): 468 generate and compile,
538 fail to compile, 385 fail in typed, 99 fail at emit, 46 fail at render. Two of the 468 and one render failure
were re-checked individually: the run recorded them one stage too early because the generator was rebuilt while it
ran. No document stops earlier than in the second census.

A fourth census after `f9555f8b`, `cae01e33` and `909e08bc` (`exploration/build/census-2026-11-14d/`): 550 generate
and compile, 457 fail to compile, 385 fail in typed, 99 fail at emit, 45 fail at render. 82 documents newly compile,
none stops earlier than before. The one compile error that names the new `Optional` type (alertersystem.com) comes
from two properties, `@id` and `id`, sharing one Kotlin name (`property-kotlin-name-collisions`).

A sixth census after `0862fee5` and `796be767` (`exploration/build/census-2026-11-14f/`; the fifth, `…e`, after the
chained path navigation, matched the fourth): 759 generate and compile, 250 fail to compile, 385 fail in typed, 97
fail at emit, 45 fail at render. 209 documents newly compile, none stops earlier than before. The largest remaining
compile families: `name contains illegal characters: :` (119 documents, literal path segments such as
`entities:search`) and `conflicting declarations` (92).

A seventh census after `3e55150c` (`exploration/build/census-2026-11-14g/`): 932 generate and compile, 301 fail to
compile, 160 fail in typed, 97 fail at emit, 46 fail at render. 174 documents went from typed to compiling and 51
from typed to a compile failure. One document regressed (plaid.com, a request content key `examples` that is no media
type); it is fixed and compiles again when re-checked alone. The largest remaining failures before compile:
`Duplicate generated files` (95, emit), `Conflicting shared path parameter node` (65, typed), refused parameters
(36, render).

An eighth census after the five commits above (`exploration/build/census-2026-11-15a/`): 1,128 generate and compile,
108 fail to compile, 159 fail in typed, 95 fail at emit, 46 fail at render. 196 documents newly compile, none stops
earlier than before. Largest remaining groups: `Duplicate generated files` (95, emit), `Conflicting shared path
parameter node` (65, typed), an unresolved inline type under a per-media-type response class such as
`PdfResponse.BadRequest.ErrorDescription` (43 apisetu.gov.in documents, compile; reached since `3e55150c`), refused
parameters (36, render), unresolved `$ref` pointers (22, typed), recursive `allOf` (20, typed).

After `a8e070fa` the 43 apisetu.gov.in documents compile (re-checked with `--filter apisetu.gov.in`, the other 138
apisetu documents unchanged), which makes 1,171 by that count; no full census was run for it.

A ninth census after `a8e070fa` and `040871b9` (`exploration/build/census-2026-11-15c/`): 1,238 generate and
compile, 61 fail to compile, 159 fail in typed, 30 fail at emit, 46 fail at render. 110 documents newly compile (45
compile -> pass, 65 emit -> pass), none stops earlier than before. The 30 left at emit are the other three
duplicate-file causes: Read/Write variants under one class name, the root client class against a path class, and two
schemas with one Kotlin name.

A tenth census after `4315b888`, `dfc4cf2d` and `956639e0` (`exploration/build/census-2026-11-15e/`): 1,286 generate
and compile, 68 fail to compile, 94 fail in typed, 34 fail at emit, 52 fail at render. No document stops earlier than
before. Of the 65 documents that stopped on a conflicting path parameter, 43 compile; the other 22 now reach a later
failure (12 compile, 4 duplicate files, 6 refused parameters). 5 more compile through the nullable path parameter fix.

An eleventh census after `1be3a8ed` (`exploration/build/census-2026-11-15f/`): 1,292 generate and compile, 62 fail to
compile, 94 fail in typed, 34 fail at emit, 52 fail at render. 7 documents with an enum parameter inside a composite
segment newly compile (it is a step per value now). One stopped earlier: gitea.io, where the value `patch` of
`/pulls/{index}.{diffType}` got the name of the `PATCH` operation of its parent. `dadbcc06` names such a step with its
separator (`dotPatch`); re-checked with `--filter`: gitea.io and googleapis.com:contentwarehouse compile, which makes
1,294 by that count, and amazonaws.com:s3 gets past the clash to another error.

Not reported yet, seen in that census:

- Fixed in `5ff2e4f4` (decided 2026-11-15): a path step after a slash with the name of an operation of its parent
  (`/standards/get` next to `GET /standards`) is one member with that operation, `api.standards.get()` and
  `api.standards.get.post()`, neither renamed. amazonaws.com:securityhub, amazonaws.com:guardduty and tokenjay.app
  compile (re-checked with `--filter`), which makes 1,297 by that count. Not covered: the same clash on the root
  client class, and a type nested in the operation with the name of one nested in the step (left as two members).
- Fixed in `8272a0cc`: the root client class is named from a title with `:` (8 documents).
- A form body that is a `$ref` to a schema with inline enum fields refers to `Post.Body.<Enum>` (6 documents).
- discourse.local and formapi.io: a generated class name longer than a file name can be (`…And…And….class`,
  permission denied). Fixed 2026-11-22: the items of an array are named from their place when the joined names of
  their properties are 90 characters or more; both compile.
- microsoft.com:graph: generating needs 1.5 GB (15 s) and compiling its 61 MB more than 4 GB (4 minutes with 24 GB),
  so the census, with 1 GB and 120 s, reported it as out of memory at render. With `--retry-heap 16g` it generates and
  fails to compile on one class: the response body of `/drives/{id}/items/{id}/workbook/worksheets/{id}/charts/{id}/image(width=…,height=…,fittingMode=…)`
  is 20 classes deep, and its
  `…$Status2XXBody$Companion.class` is 259 bytes (30 more class files are 225 bytes or longer). The body of a range is
  `Status2XX.Body` since 2026-11-22, 9 bytes less, and Graph then fails on the next one: the case of an inline union
  body, `…$Points$MicrosoftGraphItemAtIndex$IndexPath$Get$Response$Status2XX$Body$CasemicrosoftGraphWorkbookChartPoint.class`,
  258 bytes. Open: no limit on the depth of the classes of a path; shorter names do not settle it. docusign.net and gsmtasks.com, which timed out compiling, compile with the retry.

A twelfth census after `dadbcc06`, `5ff2e4f4` and `8272a0cc` (`exploration/build/census-2026-11-15g/`): 1,322 generate
and compile, 49 fail to compile, 94 fail in typed, 28 fail at emit, 41 fail at render. 30 documents newly compile, none
stops earlier than before: 13 from compile (the `:` root class names and the operation-named steps), 6 from emit (the
root class with the name of a path class, see `client-root-class-collides-with-path-class.md`), and 11 from render
(`simpleNames must not contain empty items`: documents without a title, whose root class is now `Api`).

A thirteenth census after `3b80f367` and `300d9589`, the first on GitHub Actions (`.github/workflows/census.yml`, run
43744071184 at `2c665cb1`, 16 shards, 31 minutes, 360 seconds per process; the snapshot it downloaded has the same
index hash and spec bytes as the 2026-11-01 one, so it compares one-to-one): 1,345 generate and compile, 47 fail to
compile, 94 fail in typed, none fail at emit (was 28), 46 fail at render, 4 time out. None stops earlier than in the
twelfth census. 19 documents went from emit to compiling, 3 from a compile failure (keycloak.local and xtrf.eu: the
private state names; googleapis.com:compute only because Linux file names are case-sensitive, its case-only pair is
fixed in `6faa2a6d`), 1 from a timeout (gsmtasks.com), 5 from emit to render on the new error for two schemas with one class name, which `6faa2a6d`
fixes (re-checked with `--filter`: 4 of them compile). Largest remaining groups: refused parameters and other render
errors (46), recursive `allOf` (20, typed), an unresolved `Body` of a request with several media types (14, compile),
conflicting declarations (11, compile). The 4 timeouts are amazonaws.com:quicksight, docusign.net and two github.com:ghec
versions, which compile locally.

A fourteenth census after `83961659` and `84ab0bcd` (run 43839785549 at `8a23566a`; compared with run 43830034336 at
`7bf24f56`, which already had `6faa2a6d` and `c4ef6f6f`): 1,348 generate and compile, 54 fail to compile or time out,
94 fail in typed, 46 fail in the new `diagnostics` phase, none at render (was 41), 5 generate no files (was 11). The 41
render failures stop one phase later, with their warnings. Five documents that compiled with an operation whose body
was dropped are now refused, as intended: salesloft.com, apacta.com, fungenerators.com:barcode,
digitallocker.gov.in:authpartner, mineskin.org. 9 newly compile through the webhook models. docusign.net timed out
compiling with the same 469 files (one of the known CI timeouts).

A fifteenth census after `7e2f5586` (run 43844407605 at `ccf7f728`): 1,352 generate and compile, 52 fail to compile or
time out, 92 fail in typed, 46 in `diagnostics`. beezup.com compiles; nexmo.com:reports reaches compile and stops on a
default outside its enum. googleapis.com:displayvideo timed out compiling with the same 372 files and diagnostics, and
compiles when re-checked with `--filter`; the github documents that timed out in the fourteenth compile in this one.
linqr.app compiles since `fc10b47d` (re-checked with `--filter`, after this census).

A sixteenth census after `fc10b47d` (run 43851070607): 1,352 generate and compile, 53 fail to compile or time out, 91 fail in typed, 46 in `diagnostics`. linqr.app compiles; the two github.com:ghec documents timed out compiling with the same 415 files (CI timing), and googleapis.com:displayvideo compiles again. The commits after it (`e4b1f0db`, `cfba4c52`, `4da55e34`) were re-checked with `--filter` only: the local disk was too full for a census.

A seventeenth census after `e4b1f0db`, `cfba4c52` and `4da55e34` (run 43880463367 at `30ece36e`): 1,371 generate and
compile, 49 fail to compile, 5 compile not run, 4 time out, 71 fail in typed, 47 in `diagnostics`. All 20 documents of
the recursive `allOf` family left typed: 19 compile (18 amazonaws.com, among them dynamodb, glue, sagemaker and ssm, and
dataflowkit.com), and atlassian.com:jira stops in `diagnostics` on a refused query parameter. amazonaws.com:quicksight
compiles again. github.com:api.github.com.2022-11-28 timed out compiling with the same 387 files that compiled in the
sixteenth (CI timing, like docusign.net and the two github.com:ghec documents). None stops earlier. The census predates
`0fc8ae5c` and `d758ac59`, which change no name of a document that does not set `clientName`: the 17 documents of
`client-name-from-info-title-not-an-identifier` were re-checked with `--filter` after `0fc8ae5c` and compile, and no
compile log of the census has a server class declared twice (the case `d758ac59` renames).

An eighteenth census after `e1cbf0e7`, `c291f8a5`, `8a45c189` and `73cb10c5` (run 44064073462 at `5c8b6fac`; shard 4
failed once on a Maven Central rate limit and was re-run): 1,375 generate and compile, 49 fail to compile, 5 compile not
run, 3 time out, 67 fail in typed, 1 at render, 47 in `diagnostics`. Four of the five documents of
`discriminator-mapping-without-base-entry` left typed: viator.com and just-eat.co.uk compile, twitter.com:current stops
at compile on its 9 `inline-enum-list-default-qualifier` errors (`_2`), and microsoft.com:graph runs out of the 1 GB
heap at render; rebilly.com still stops in typed. apple.com:sirikit-cloud-media compiles (60 files, was 41 with
unresolved case classes) since `73cb10c5`. github.com:api.github.com.2022-11-28 compiles again with the same 387 files
(CI timing); docusign.net and the two github.com:ghec documents still time out. None stops earlier, and no other
document changed its file or diagnostic count.

Not reported yet, found 2026-11-16: `allOf: [{$ref: X}, {readOnly: true}]` on a property does not leave it out of the write model (the merge drops `readOnly`); pinned in `RecursiveAllOfSpec` as "not resolved as the `$ref`" only.

The tables below still carry the counts of the first census.

## Open on 2026-11-22: every failing document by root cause

A census at `c366f1b5` (`exploration/build/census-2026-11-22-open`, with `--retry-heap 16g --retry-timeout 600`):

| Outcome | Documents |
| --- | ---: |
| Generates and compiles | 1,382 |
| Generates, fails to compile | 47 |
| Stopped by an error diagnostic (a shape with no supported serialization) | 46 |
| Fails in typed transformation | 67 |
| Passes every phase, emits no files (no operations; warned) | 5 |
| Not fetched (microsoft.com:graph-beta, larger than 64 MB) | 1 |

Against the census at `5e51e36d`: discourse.local and formapi.io compile (`0adf436d`, `95d89dcb`), docusign.net and
gsmtasks.com compile on the retry, and microsoft.com:graph generates 1,464 files and fails to compile on a class-file
name of 258 bytes (parked). No other document changed its outcome or its file count.

A census at `49a36263` on 2026-11-23 (`exploration/build/census-2026-11-23`, full table in `results-full.jsonl`):

| Outcome | At `c366f1b5` | At `065d42f1` | At `49a36263` |
| --- | ---: | ---: | ---: |
| Generates and compiles | 1,382 | 1,451 | 1,481 |
| Generates, fails to compile | 47 | 38 | 14 |
| Stopped by an error diagnostic | 46 | 0 | 0 |
| Fails in typed transformation | 67 | 51 | 45 |
| Fails in parse | 0 | 1 | 1 |
| Fails while files are written | 0 | 1 | 1 |
| Passes every phase, emits no files | 5 | 5 | 5 |
| Not fetched | 1 | 1 | 1 |

Against `065d42f1`: 24 documents went from failing to compile to compiling and 6 from typed to compiling; no document
that compiled stopped compiling. The 14 that fail to compile: amazonaws.com:s3 and wiremock.org:admin
(`flattened-body-hoisted-type-name-collision`), anchore.io, art19.com, shutterstock.com and twitter.com:current
(`inline-enum-list-default-qualifier`), brainbi.net, orthanc-server.com and rapidapi.com:idealspot-geodata
(`parameter-name-empty-or-not-an-identifier`), atlassian.com:jira, nordigen.com, telnyx.com, vtex.local:VTEX_TEMPLATE
(one report each) and microsoft.com:graph (class-file name, parked). The 45 in typed are documents with a fault of
their own, except rebilly.com.

A census at `065d42f1`, after the fixes of the day (`exploration/build/census-2026-11-22-fixes`; the full table is
`results-full.jsonl`, because a later run with `--filter` replaces `results.jsonl`):

| Outcome | At `c366f1b5` | At `065d42f1` |
| --- | ---: | ---: |
| Generates and compiles | 1,382 | 1,451 |
| Generates, fails to compile | 47 | 38 |
| Stopped by an error diagnostic | 46 | 0 |
| Fails in typed transformation | 67 | 51 |
| Fails in parse | 0 | 1 |
| Fails while files are written | 0 | 1 |
| Passes every phase, emits no files | 5 | 5 |
| Not fetched | 1 | 1 |

No document that compiled stopped compiling. Of the 46 that an error diagnostic stopped, 41 compile and 5 fail to
compile on causes that were hidden behind it (atlassian.com:jira, box.com, gerermesaffaires.com, here.com:tracking,
telnyx.com; not reduced yet). Of the 16 that left typed, 12 compile, 2 fail to compile (linode.com,
vtex.local:Profile-System), codat.io:accounting stops in parse and one (KYC API) fails while files are written.
The tables below carry the counts of the census at `c366f1b5`, with the fixes noted per row.

Decided 2026-11-23 and done in `eb36cee9`: an operation with several request media types has a method per media type
(`json(body)`, `xml(body)`, `form(...)`, `multipart(...)`), never a `RequestType` argument. The committed GitHub and
OpenAI clients change in six files (`Markdown.kt`: `textPlain(body)`, `textXMarkdown(body)`).

The nine documents that the fixes of 2026-11-22 let get further, each reduced on 2026-11-23 at `8383c7f1` (all valid
unless said otherwise):

| Report | Cause | Document |
| --- | --- | --- |
| [shared-inline-parameter-types-of-one-name-declared-twice](shared-inline-parameter-types-of-one-name-declared-twice.md) (new) | Two inline parameter enums of one name, each shared by two operations, are both declared in the path class; the sharing key included the default. Fixed in `5effa13a`: one type for operations that differ in the default only, the first of two groups that differ keeps the path class; atlassian.com:jira compiles | atlassian.com:jira |
| [nullable-scalar-component-default-null](nullable-scalar-component-default-null.md) (new) | A nullable scalar component with `default: null` was a wrapper with `value: Long = null`. Fixed in `d27cadfb`: `value class W(val value: Long)`, the `null` lives in the uses; telnyx.com compiles | telnyx.com |
| [tagged-union-case-in-operation-helper-not-generated](tagged-union-case-in-operation-helper-not-generated.md) (new) | A tagged union case in an operation extends `TaggedCaseSerializer`, which was generated only when a component needs the helpers file. Fixed in `8472dc06` | linode.com (compiles) |
| [path-parameter-enum-empty-value-empty-class-name](path-parameter-enum-empty-value-empty-class-name.md) (new) | A path parameter enum with the member `""` became a class with the empty name; KotlinPoet threw while files were written. Fixed in `73b3cc7c`: the step `empty`, with a warning; brex.io compiles | brex.io |
| [path-parameter-inline-type-declared-in-own-step-referenced-in-last](path-parameter-inline-type-declared-in-own-step-referenced-in-last.md) (new) | The inline enum of a path parameter is declared in its own step class and was referred to under the last step's class. Fixed in `adeb0571` | opensuse.org:obs (compiles) |
| [schema-type-keyword-not-a-string-or-array](schema-type-keyword-not-a-string-or-array.md) (new) | A `type` keyword that is an object fails the whole document in parse, without a location; the document is invalid | codat.io:accounting |
| [property-name-equals-nested-class-name](property-name-equals-nested-class-name.md) | `$template` and its inline enum get one name | box.com |
| [several-media-types-inline-body-not-declared](several-media-types-inline-body-not-declared.md) | An inline union body next to another media type has no declared `Body` | here.com:tracking, gerermesaffaires.com |
| [form-body-inline-types-missing-next-to-json](form-body-inline-types-missing-next-to-json.md) | The inline types of a multipart body next to JSON are not declared | gerermesaffaires.com |

Every one of the 160 failing documents was then reduced to a root cause: a reduced spec that reproduces, the place in
the generator, and whether a report existed. Each report below has a `Status on 2026-11-22` section or is new. Counts
are documents that show the cause; a document can show several.

### Compiles and is wrong (found by the investigation, none visible in the census)

| Report | What goes wrong | Docs |
| --- | --- | ---: |
| [response-map-of-inline-object-typed-as-sealed-response](response-map-of-inline-object-typed-as-sealed-response.md) (new) | A list of an inline union, or a map of an inline object, next to a second response was `Ok(value: List<Response>)` with `Response` the sealed interface itself. Fixed in `8a0b8a95`: the element is declared as `Item` / `Value` | 0 (was 3: slack.com, iqualify.com, maif.local:otoroshi) |
| [response-array-of-arrays-loses-a-level](response-array-of-arrays-loses-a-level.md) (new) | An array of arrays of an inline object returned `List<A>`; `[[…]]` failed to decode. Fixed in `b99bb900` on the response side; the request side is untraced | 1 (vtex.local:Logistics-API, which also fails to compile) |
| [two-inline-bodies-of-different-media-types-share-one-class](two-inline-bodies-of-different-media-types-share-one-class.md) (new) | JSON `{a}` next to XML `{b}` was one `Body` with `a`; the other schema was dropped without a diagnostic. Fixed in `5787705c`: `JsonBody` and `XmlBody` | 0 |
| [enum-default-not-in-enum](enum-default-not-in-enum.md) | `default: "no"` where the member is `" no"` was matched by name: the client sent `%20no` by default (ticketmaster.com:discovery `includeTest`). Fixed in `a9f9fe6b`: a default that is no member is ignored with a warning | 1 seen |
| [inline-enum-list-default-qualifier](inline-enum-list-default-qualifier.md) | A scalar `default` on an array becomes a one-element list without a warning (art19.com). Fixed in `cf018e02`: the reading stays, with a warning | 1 seen |
| [request-type-enum-merges-bodies-of-different-kinds](request-type-enum-merges-bodies-of-different-kinds.md) (new) | A form body and a multipart body with the same fields shared one `invoke`; `requestType` was not read and the form was always sent. Fixed in `dc260879`: a method per media type | not counted |

### Fails to compile (46, and microsoft.com:graph)

| Report | Cause | Docs |
| --- | --- | ---: |
| [inline-array-body-flattened-as-object](inline-array-body-flattened-as-object.md) | A body that is an array of inline objects was flattened as one object. Fixed in `1bed842a`: `invoke(body: List<Item>)`; all 8 compile | 0 (was 8) |
| [route-inline-type-owner-class-mismatch](route-inline-type-owner-class-mismatch.md) | A type was declared under one class and referred to under another: a trailing slash, an enum path parameter, a digit-leading segment. Fixed in `b28a93b2` and `54dcbb9d` (the types of an enum path step are declared once, in a holder named after the parameter); magento.com, nexmo.com:sms, nexmo.com:verify and twilio.com:api compile | 0 (was 6) |
| [property-name-equals-nested-class-name](property-name-equals-nested-class-name.md) | A property named `"0"` or `@context` and its inline type got one name. Fixed in `b28a93b2`: `Context`, `OpeningHours0`; all seven compile except mist.com, which fails on another cause | 0 (was 6, then 7 with box.com) |
| [property-kotlin-name-collisions](property-kotlin-name-collisions.md) | `@id` and `id`, `caller-name` and `caller_name` became one property. Fixed in `73efacb2`: names allocated per class (`atId`, `caller_name`, `xAxis2`) with a warning; trello.com, nexmo.com:number-insight and meshery.local compile | 0 (was 5) |
| [form-body-inline-types-missing-next-to-json](form-body-inline-types-missing-next-to-json.md) | Inline types of a form body next to a JSON body were not declared. Fixed in `5787705c`: equal types declared once, different ones named after their media type | 0 (was 5) |
| [inline-enum-list-default-qualifier](inline-enum-list-default-qualifier.md) | Fixed in `c33fd966`: a list default names its inline enum in the class that declares it; anchore.io, art19.com, shutterstock.com and twitter.com:current compile | 0 (was 4) |
| [enum-default-not-in-enum](enum-default-not-in-enum.md) | A default that is not a member became an invented entry name. Fixed in `a9f9fe6b`; contract-p.fit, ticketmaster.com:discovery and nexmo.com:reports compile. A list default with an entry that is no member is ignored whole with a warning since `e8e463bf` | 0 (was 3) |
| [parameter-name-empty-or-not-an-identifier](parameter-name-empty-or-not-an-identifier.md) | Parameter names `""`, `...` (valid, must be sent) and a path parameter with `:`. Fixed in `137983e3`: `query0`, sent as declared, and `insightId`; brainbi.net, orthanc-server.com and rapidapi.com:idealspot-geodata compile | 0 (was 3) |
| [flattened-body-hoisted-type-name-collision](flattened-body-hoisted-type-name-collision.md) (new) | The inline type of a flattened body property is moved into the operation class under a name already used there (`Response`, a parameter's type, `Body`). Fixed in `44614f9f`: it gets the prefix of the body (`BodyDelete`), with a warning; amazonaws.com:s3 and wiremock.org:admin compile | 0 (was 2) |
| [request-body-array-item-with-several-media-types-not-declared](request-body-array-item-with-several-media-types-not-declared.md) (new) | `List<Post.Body>` with no `Body` declared. Fixed in `1bed842a`; docker.com:engine compiles | 0 (was 2) |
| [several-media-types-inline-body-not-declared](several-media-types-inline-body-not-declared.md) (new) | With several media types, an inline or union body that is not the default one was not declared. Fixed in `eb36cee9` and `5787705c` | 0 (was 2, then 4) |
| [response-collection-inline-element-not-declared](response-collection-inline-element-not-declared.md) (new) | A response that is a map of an inline type or a list of an inline union referred to an undeclared `Response`. Fixed in `8a0b8a95`; tisane.ai compiles, mist.com fails on other causes | 0 (was 2) |
| [overloaded-body-union-case-not-remapped](overloaded-body-union-case-not-remapped.md) (new) | A union case of an overloaded body was declared as `Post.MMS` and referred to as `Post.Body.MMS`. Fixed in `4a435e0a`; nexmo.com:messages-olympus compiles | 0 (was 1) |
| [additional-properties-type-under-renamed-owner](additional-properties-type-under-renamed-owner.md) (new) | The inline type of `additionalProperties` kept its owner's raw name. Fixed in `ee92aadd`; appcenter.ms still fails on its array body | 0 (was 1) |
| [server-variable-enum-names](server-variable-enum-names.md) | Fixed in `a774df39`: a server variable default outside its enum is a warning and the variable has no default; vtex.local:VTEX_TEMPLATE compiles | 0 (was 1) |
| [binary-and-multipart-body-jvm-clash](binary-and-multipart-body-jvm-clash.md) | Fixed in `4503a795`: bodies with one JVM signature are a method per media type; sakari.io compiles | 0 (was 1) |
| [trace-operation-has-no-ktor-function](trace-operation-has-no-ktor-function.md) | Fixed in `fadda8e8`: sent through `request` with `HttpMethod.Trace`; httpbin.org compiles | 0 (was 1) |
| [multipart-field-required-nullable](multipart-field-required-nullable.md) | Fixed in `cba2d453`: a `null` multipart field is left out, as in a form body; nordigen.com compiles | 0 (was 1) |
| microsoft.com:graph | A class-file name of 258 bytes; moving operation classes by `operationId` was discussed and parked on 2026-11-22 | 1 |

### Fails in typed (67)

| Report | Document or generator | Docs |
| --- | --- | ---: |
| [ref-json-pointer-not-resolved](ref-json-pointer-not-resolved.md) | Generator: every reference resolves by hand as a JSON Pointer. Fixed in `c8679ea2`, `0af4488f`, `be5b5967`, `cae13524` and `f20a77b9`: resolved in place (`User.Address`, `Response.OkBody`, definitions as nested classes), a copy where there is no one class to share. Still stopping: a `$ref` on the way of a pointer (2), a schema `$ref` to another kind of object (rumble.run, rev.ai, enode.io) | 5 (was 26) |
| [allof-property-ref-next-to-union-ref-rejected](allof-property-ref-next-to-union-ref-rejected.md) (new) | Generator: the document is valid and satisfiable (rebilly.com) | 1 |
| [malformed-media-type-key-crash](malformed-media-type-key-crash.md) | Document; all but loket.nl readable | 12 |
| [form-urlencoded-non-object-body](form-urlencoded-non-object-body.md) | 4 valid (stripe.com, notion.com), 6 undefined by the specification | 10 |
| [default-or-enum-value-not-of-declared-type](default-or-enum-value-not-of-declared-type.md) | Document; readable. The three `enum` documents want three different readings | 13 |
| [allof-property-contradictory-types](allof-property-contradictory-types.md) | Document; readable as an override | 2 |
| [default-array-on-scalar](default-array-on-scalar.md) (new) | Document; readable | 1 |
| [schema-ref-to-response-component](schema-ref-to-response-component.md) (new) | Document (rumble.run) | 1 |
| [null-type-schema-crash](null-type-schema-crash.md) | Document; refused by decision (vercel.com) | 1 |

### Stopped by an error diagnostic (46)

Nothing new: every one is a shape the generator refuses on purpose.

- Exploded `form` query parameters that are arrays of objects or objects with nested members: about 20 amazonaws.com
  documents (the AWS query protocol, which OpenAPI cannot describe), seldon.local, gerermesaffaires.com, telnyx.com,
  vocadb.net, box.com, atlassian.com:jira, mastodon.local
  ([query-parameter-nested-objects-refused](query-parameter-nested-objects-refused.md)); unions in them: openaq.local,
  pandascore.co, here.com:tracking.
- `deepObject` with arrays, open objects or unions, 6
  ([deepobject-parameter-open-or-nested-object-refused](deepobject-parameter-open-or-nested-object-refused.md)).
- Form fields that are binary or objects without an encoding, 6
  ([form-field-binary-refused](form-field-binary-refused.md),
  [form-field-object-without-encoding-refused](form-field-object-without-encoding-refused.md)).
- Parameters with `content: application/json`, 4 ([parameter-content-json-refused](parameter-content-json-refused.md)).
- An object or nested array in a path or header, 3 (jellyfin.local, gambitcomm.local:mimic, cloudmersive.com:ocr).

Decided and done on 2026-11-22 (`347f754e`): such an operation is left out whole and reported as a warning and in the KDoc of
the client class; the Gradle task succeeds and writes the other operations. These documents no longer stop here.

## Where the work stands on 2026-11-30

At the time this replaced "Where the work stands on 2026-11-24" below as the place to start; that section
and the reports it names keep the detail of each decision and fix.

**State.** Branch `openapi-3.2-streaming`, last work on 2026-11-25, last code commit `eb560327`. Nothing is pushed.
The last census (2026-11-25, at `cee8cd38`, next section): 1,496 of 1,548 documents compile and none fails to
compile. Three fixes came after that census and are covered by tests and single documents only: `963439a3` (a
method of several response media types is named after all of them), `d1dbc72b` (`property0`), `eb560327` (scalar
defaults of dates and UUIDs).

**Done on 2026-11-24 and 2026-11-25.** Every decision of the list of 2026-11-24 except 1 is built: `generateOpenApi`
empties its output directory; a `null` multipart field is left out; server variable and list defaults that the
document gets wrong are a warning; the `null` of a nullable component lives in its uses; one enum for parameters
that differ in the default only; `BodyDelete`; `query0` / `path0` / `field0` / `property0` and `insightId`; the step
`empty`; a `$ref` on the way of a pointer is followed; the methods of several response media types (no split where
the type is one, `jsonAcceptingPdf` where request and response both give a choice, `videoMp4OrImageWebp` for a
group); a status that is no success status with several media types has a case per type. Known issues the owner
accepted and that are not built: a media type named like a member of `Any`, `empty2` and `slash2`.

**Waiting for an answer of the owner.**

- Chosen without asking, to confirm or veto: a parameter type shared in the class of a path counts as taken for
   `BodyDelete` (five more operations of s3 say `BodyTagging`); `$` and `*` as property names are `property0` and
   the inline type under such a property is `Property0`; only success responses decide the split and fill
   `Accept`; the cases of a status that is no success status keep the name of the first media type of their group
   (`JsonNotFound`); when the first server has a variable without a usable default, the client has no default
   server.

**Work that needs no answer.**

- Resolved after this handoff: the explicit operation wins over the matching enum expansion, with a warning
  ([dnd5eapi.co route conflict](concrete-path-next-to-enum-path-parameter.md)).
- A census, to cover the three fixes named under "State".
- Resolved after this handoff: a binary body under `multipart/*` is sent as a multipart form with one `file` part.
- Resolved after this handoff: array items that reference different component types get distinct Kotlin types.
  Media types whose items reference the same component still share one type.
- Resolved after this handoff: success media-type methods with equal inline payloads share the response model
  referenced by a JSON Pointer. Each method still requests its own representation.
- Union defaults that select one supported scalar case are generated. Ambiguous and unsupported defaults still produce a warning.
- Verified the required-date default with a constructor-source assertion: it fails on `59d9bc44` (no initializer)
  and passes with the fix from `eb560327` on this branch.
- Closed the XML, YAML and CBOR codec follow-up. The [runtime dispatch test](../renderer/src/jvmTest/kotlin/io/github/nomisrev/render/ResponseStatusMediaTypeCasesRuntimeTest.kt)
  checks that the same operation and HTTP status yield distinct Kotlin result cases according to the response
  `Content-Type`. Ktor and the configured converter handle payload decoding.

**Lower priority, by the decision of 2026-11-24.** The 44 documents that fail in typed: for each shape of fault the
report is to say how an overlay or a transformer of the document solves it (item 1 of the list below; rebilly.com
and two documents with an unreadable primitive default are among them). Parked: microsoft.com:graph (its compile
now times out) and the capitalisation of `Casemicrosoft…`.

- Undeclared path parameters such as `GET /bare/{--}`: document how an overlay or transformer adds the missing
  required path parameter using its wire name (`--`) and the endpoint’s schema. Track the warning and the related
  `PathSegmentSpec` diagnostic check with this case. [Issue notes](parameter-name-empty-or-not-an-identifier.md)

## Review of the generated code, 2026-11-30

A review of the Kotlin the generator writes: the three committed clients under `integration-tests/`, the goldens of the
renderer, and the 1,496 clients of the census of 2026-11-25. It asked three things of the generated code: is it right
against the document, is it type-safe, is it idiomatic Kotlin. Nothing was changed; this section and the 56 reports it
names are the result. Each report has the reduced document, the generated code, the cause in the generator, the options
with a recommendation where the owner has to choose, and the test that proves a fix.

How to read the "Checked" column: **read** means the generator and the generated code were read and nothing was run;
**run** means something was executed (a class loaded, a census log counted); **suspected** means the report rests on
the behaviour of Ktor or kotlinx.serialization that nobody observed. Counts over the corpus are from the census output
of 2026-11-25 and are attributed in each report.

What the review found right, so it is not looked for again: percent-encoding of path and query values and no double
encoding; every `style` / `explode` form of query and header parameters; optional, required and `null` handling of
parameters; path-level against operation-level parameters; base path joining; the dispatch of unions by primitive, key
and tag against their documents, and encoding as the inverse of decoding; nullable unions; `deferredDescriptor`; the
combined `anyOf` shape; `@Required` properties with a default under `encodeDefaults = false`; no `Any`, `!!`,
`@Suppress`, unchecked cast, `TODO`, wildcard or unused import in any census client.

### Decided earlier, not built

| Report | Checked | What |
| --- | --- | --- |
| [streaming-responses-not-generated](streaming-responses-not-generated.md) | read | the renderer never reads `ReturnType.streams`: the 7 `text/event-stream` methods of the OpenAI client return one event from `response.body()`; a response with only `itemSchema` is a `Unit` operation without a diagnostic. The shape was decided on 2026-11-02 |
| [json-instance-not-configurable](json-instance-not-configurable.md) | read | the constructor installs Ktor's `json()`; there is no `Json` parameter; JSON multipart parts use `Json.Default`. Decided on 2026-11-02: one setting on the constructor, overridable per call |
| [object-without-additional-properties-keyword-is-closed](object-without-additional-properties-keyword-is-closed.md) | read | decided on 2026-11-30: a global option of the generator decides whether an object without the keyword keeps undeclared keys; closed by default, as generated today. To build after `additional-holder-entry-overrides-a-declared-property` |

### Wrong on the wire

| Report | Checked | What |
| --- | --- | --- |
| [multipart-array-or-union-part-sent-as-json-text](multipart-array-or-union-part-sent-as-json-text.md) | fixed and run | OpenAI image edits send raw files in order. Transcriptions send scalar and enum wire values and repeated strings as individual parts. |
| [multipart-file-part-without-file-name-or-content-type](multipart-file-part-without-file-name-or-content-type.md) | fixed | generated multipart file methods accept a filename and per-file media type |
| [operation-and-path-item-servers-dropped](operation-and-path-item-servers-dropped.md) | read | GitHub's release asset upload goes to the base URL, not to `uploads.github.com` |
| [number-enum-sent-with-a-decimal-point](number-enum-sent-with-a-decimal-point.md) | read | `type: number, enum: [1, 0]` is sent as `debug=1.0` |
| [number-with-integer-format-is-a-double](number-with-integer-format-is-a-double.md) | read | `type: number, format: int32` is `Double`; its default goes out as `size=25.0` |
| [required-nullable-property-default-becomes-null](required-nullable-property-default-becomes-null.md) | read | `default: X` on a required nullable property is `= null` (2 in the OpenAI client; nullable unions are exempt since `219b68e4`) |
| [media-type-range-with-suffix-sent-verbatim](media-type-range-with-suffix-sent-verbatim.md) | read | `application/*+json` is sent as written and takes the name `json` from `application/json` |
| [additional-holder-entry-overrides-a-declared-property](additional-holder-entry-overrides-a-declared-property.md) | read | fixed: encoding rejects a declared key in `additional`; the nullable holder and unchecked `as JsonEncoder` remain |
| [cookie-parameter-values-percent-encoded](cookie-parameter-values-percent-encoded.md) | read | Ktor's `cookie()` encodes `=`, `/`, `+`; no census document has a cookie parameter |
| [path-parameter-empty-or-dot-value-addresses-another-resource](path-parameter-empty-or-dot-value-addresses-another-resource.md) | read | `id("")` requests the collection, `id("..")` sends a dot segment |
| [accept-header-for-a-single-non-json-response](accept-header-for-a-single-non-json-response.md) | suspected | a single typed media type that is no JSON sets no `Accept`; the header was not captured |
| [native-discriminated-union-tag-depends-on-json-settings](native-discriminated-union-tag-depends-on-json-settings.md) | read (kotlinx 1.11.0 sources; the clients pin 1.10.0) | a union with `@JsonClassDiscriminator` takes its tag from the caller's `Json`; it matters once `Json` is configurable |
| [multipart-range-binary-body-invents-a-part-name](multipart-range-binary-body-invents-a-part-name.md) | suspected | a second opinion on `de70a92c`: the `file` part under the range `multipart/*`, and `null` sends a form without parts |

### Fails at runtime

| Report | Checked | What |
| --- | --- | --- |
| [class-with-too-many-parameters-fails-to-load](class-with-too-many-parameters-fails-to-load.md) | run (census classes loaded in jshell) | more than about 250 properties or parameters: compiles, then `ClassFormatError`; 7 classes in 4 documents the census counts as passes |
| [binary-format-in-a-json-model-is-an-array-of-numbers](binary-format-in-a-json-model-is-an-array-of-numbers.md) | fixed | JSON models and union cases preserve binary-formatted strings as text |
| [structured-body-without-a-converter-fails-when-called](structured-body-without-a-converter-fails-when-called.md) | read | an object under XML, YAML, CBOR or `text/json` is `setBody(model)` without a converter and without a warning |
| [path-first-segment-with-colon-read-as-url-scheme](path-first-segment-with-colon-read-as-url-scheme.md) | read (Ktor sources) | `"v3:log"` is parsed as the scheme `v3`; 11 operations in 5 census documents |
| [client-cannot-be-built-from-an-http-client](client-cannot-be-built-from-an-http-client.md) | read | the `HttpClient` constructor is `internal`; `(baseUrl, block)` installs no ContentNegotiation |
| [expect-success-turns-declared-errors-into-exceptions](expect-success-turns-declared-errors-into-exceptions.md) | read | `expectSuccess = true` in the caller's block pre-empts every declared error case |
| [unknown-enum-member-fails-except-for-string-enums](unknown-enum-member-fails-except-for-string-enums.md) | read (kotlinx sources) | a member the document does not list fails the response; `coerceInputValues` helps some string enum properties only |
| [multipart-body-that-is-no-object-has-no-boundary](multipart-body-that-is-no-object-has-no-boundary.md) | read | an array, map or union under `multipart/form-data` is `setBody(value)` without a boundary |

### Type safety

| Report | Checked | What |
| --- | --- | --- |
| [security-schemes-generate-nothing](security-schemes-generate-nothing.md) | read | nothing is generated or reported; the parser has no model of a security scheme (`Components.kt:30` is commented out) |
| [response-headers-not-modelled](response-headers-not-modelled.md) | read | no declared response header reaches a result: GitHub's `Link` on 194 operations |
| [union-case-component-copied-into-every-union](union-case-component-copied-into-every-union.md) | read | a component that is a case of several unions is declared in each: `ComparisonFilter` 5 times, `StringCheck` 10 times in the OpenAI client |
| [serialization-helpers-public-and-emitted-per-package](serialization-helpers-public-and-emitted-per-package.md) | read | `UnionSerializationException` exists in `model` and in `api`, both public |
| [named-primitive-is-a-value-class-in-models-and-bare-in-parameters](named-primitive-is-a-value-class-in-models-and-bare-in-parameters.md) | read | `alert.number` is `AlertNumber`, `alertNumber(...)` takes `Long` |
| [discriminator-tag-has-three-shapes](discriminator-tag-has-three-shapes.md) | read | the tag of a case is absent, a free `String`, or an enum of one member |
| [free-form-additional-properties-true-and-empty-schema-differ](free-form-additional-properties-true-and-empty-schema-differ.md) | read | `additionalProperties: true` is `JsonElement`, `{}` is `JsonObject`; an inline closed empty object is `Unit` |
| [string-and-integer-formats-fall-back-to-string-and-long](string-and-integer-formats-fall-back-to-string-and-long.md) | read | `byte`, `time`, `duration`, `decimal` are `String`, `uint64` is `Long`; GitHub issue #60 |
| [optional-property-default-dropped](optional-property-default-dropped.md) | read | the `default` of an optional property appears nowhere in the model |
| [bodies-always-buffered](bodies-always-buffered.md) | read | binary bodies are `ByteArray` in both directions; the "unread" `HttpResponse` is already read |

### Idiom and call site

| Report | Checked | What |
| --- | --- | --- |
| [single-server-url-not-the-default-base-url](single-server-url-not-the-default-base-url.md) | read | the one server of a document is not the default of `baseUrl`; a relative server URL is written as it is |
| [parameter-default-sent-on-every-request](parameter-default-sent-on-every-request.md) | read | a parameter `default` is the Kotlin default and is sent, where an optional property does the opposite |
| [upper-snake-enum-entries-lose-their-underscores](upper-snake-enum-entries-lose-their-underscores.md) | read | `ON_TRACK` is `ONTRACK`, `CHECK_BOX` next to `CHECKBOX` is `CHECKBOX2` |
| [enum-shape-depends-on-spelling](enum-shape-depends-on-spelling.md) | read | `value` exists for some spellings only; `enum: [true, false]` is an enum class; an open enum has two unequal values for one wire value |
| [single-value-enum-required-without-a-default](single-value-enum-required-without-a-default.md) | read | a required enum of one member has to be spelled out by the caller |
| [emptied-read-write-variant-is-a-plain-class](emptied-read-write-variant-is-a-plain-class.md) | read | `class X()` with identity equality, 35 in the YouTrack client |
| [data-class-with-byte-array-compares-by-identity](data-class-with-byte-array-compares-by-identity.md) | read | a data class with a `ByteArray` property compares the array by identity |
| [flattened-body-arguments-required-after-defaulted](flattened-body-arguments-required-after-defaulted.md) | read | body fields are arguments in document order |
| [response-case-two-shapes](response-case-two-shapes.md) | read | an inline body is the case, any other body is wrapped in `Ok(value)`; a shared response is declared per operation (508 `NotFound` in the GitHub client) |
| [decode-failure-and-undeclared-status-lose-the-response](decode-failure-and-undeclared-status-lose-the-response.md) | read | an undeclared status throws `ResponseException(response, "")`; a decode failure has no response |
| [path-steps-construct-their-whole-subtree](path-steps-construct-their-whole-subtree.md) | read (nothing measured) | `repos.owner(o).repo(r)` builds 319 objects |
| [descriptions-not-written-as-kdoc](descriptions-not-written-as-kdoc.md) | read | only class descriptions are KDoc; a `%` is doubled |
| [generated-code-has-compiler-warnings](generated-code-has-compiler-warnings.md) | run (census compile logs counted) | 2,296 deprecation warnings in 80 documents, 732 missing opt-ins in 244, 618 redundant casts in 25 |
| [union-serializers-tied-to-json-and-internal-api](union-serializers-tied-to-json-and-internal-api.md) | read | `InternalSerializationApi`, unconditional `JsonEncoder` casts, public `Serializer` objects |
| [symbols-and-non-ascii-letters-in-names](symbols-and-non-ascii-letters-in-names.md) | run (census sources counted) | ``class `$Xgafv` `` with the argument `Xgafv`; non-ASCII letters are `_` in a property and dropped in its class |
| [one-file-per-first-path-segment-grows-without-bound](one-file-per-first-path-segment-grows-without-bound.md) | run (file sizes) | 10 census files over 2.5 MB; `Repos.kt` of the GitHub client has 24,480 lines |
| [warnings-mostly-noise-and-missing-where-needed](warnings-mostly-noise-and-missing-where-needed.md) | run (census diagnostics counted; most of the table is the review's) | about 71% of 15,409 warnings need no action and hide "operation is not generated" (869 in 47 documents) |

### Latent or cosmetic

| Report | Checked | What |
| --- | --- | --- |
| [server-url-template-not-escaped](server-url-template-not-escaped.md) | read (no census document has the shape) | a server variable is `$name` without braces, the URL text is not escaped |
| [property-named-companion-and-signed-number-members](property-named-companion-and-signed-number-members.md) | suspected (item 1) / read | a nested `Companion` next to the serializer's; `` `+1` `` members |
| [form-body-enums-in-a-public-serializable-object](form-body-enums-in-a-public-serializable-object.md) | read | form-only types carry serialization annotations nothing uses |
| [small-redundancies-in-generated-text](small-redundancies-in-generated-text.md) | read | seven redundancies of the emitted text |

### What the review did not cover

`HEAD` operations; reading XML; the goldens `inline-oneof-*`, `inline-anyof-*`, `freeformobject-union-branch` and most
`response-*`; `unions.json` of the census; microsoft.com:graph (no compiled classes). The three clients were not
compiled or called for this review, so every "read" above still needs its failing test.

## Census of 2026-11-25

At `cee8cd38` (`exploration/build/census-2026-11-25`): 1,496 of 1,548 documents compile (1,481 on 2026-11-23), and no
document fails to compile. Every document whose outcome changed got better; none got worse.

| Outcome | 2026-11-23 | 2026-11-25 |
| --- | ---: | ---: |
| compile | 1,481 | 1,496 |
| fail to compile | 14 | 0 |
| compile timed out | 0 | 1 (microsoft.com:graph, which failed before; parked) |
| fail in typed | 45 | 44 |
| fail while files are written | 1 | 0 |
| fail to parse | 1 | 1 (codat.io:accounting) |
| not fetched | 1 | 1 |
| generate no files | 5 | 5 |

Newly compiling: amazonaws.com:s3, anchore.io, art19.com, atlassian.com:jira, brainbi.net, brex.io,
codat.io:sync-for-commerce, nordigen.com, orthanc-server.com, rapidapi.com:idealspot-geodata, shutterstock.com,
telnyx.com, twitter.com:current, vtex.local:VTEX_TEMPLATE, wiremock.org:admin. The 44 that fail in typed are the
documents with a fault of their own (lower priority, decided 2026-11-24), rebilly.com, and dnd5eapi.co, which now
resolves its pointers and stops on `Conflicting concrete route 'GET /api/monsters'`: reduced on 2026-11-25 in
[concrete-path-next-to-enum-path-parameter](concrete-path-next-to-enum-path-parameter.md), a valid document, open
for a decision.

## Where the work stands on 2026-11-24

State at `a4e4bfb5` (nothing pushed). The census of 2026-11-23 is the last full one: 1,481 of 1,548 documents compile.
The design decisions of 2026-11-22 and 2026-11-23 are recorded in the reports named in the sections above and, as
preferences, in the memory of the assistant.

### Work that needs no decision

- Built on 2026-11-24 in `c33fd966`: [inline-enum-list-default-qualifier](inline-enum-list-default-qualifier.md), a list
  default names its enum in the class that declares it; anchore.io, art19.com, shutterstock.com and
  twitter.com:current compile. Its second finding (a scalar `default` on an array is a list of one entry, without a
  warning) is decided and built in `cf018e02`: the reading stays and a warning is added.
- Proved and fixed on 2026-11-24, [response-media-type-methods](response-media-type-methods.md):
  - `b01fc5f3`: a response `*/*` after `application/json` returned the JSON model from `any()`, not the bytes it
    declares.
  - `60659bdb`: a `404` with an inline object under two media types was read as `response.body<Response.NotFound>()`,
    the case without a serializer; it is built from the body it holds.
  - `ea9ed809`: two response media types with one method name are numbered (`textPlain`, `textPlain2`), with a warning.
  - `6a809da2`: the method of a response media type named like a member of `Any` was numbered (`hashCode2`,
    `toString2`). Taken out again on 2026-11-25 in `449f08bc` by the decision of the owner:
    [media-type-named-like-member-of-any](media-type-named-like-member-of-any.md) is a known issue that is not
    implemented (such a media type gives a method that hides a member of `Any` or does not compile; not in the
    corpus).
- Built on 2026-11-24 in `2b9ab244`: the three rules for the methods of several response media types (see "Third
  round" below).
- Seen on 2026-11-23 and not reduced or proved; each needs a failing test first:
  - a binary body under `multipart/*` is sent as raw bytes labelled `multipart/form-data`;
  - `normalizedForSharingKey` and `normalizedForCompatibility` drop the target of a reference, so two array bodies
    whose items differ in a `$ref` target only would share one `Item`.

### Decided on 2026-11-24, not built yet

Answers of the owner to the list below (the numbers are those of the list):

- 1: lower priority. Where a document is so wrong that parser, typed layer and generator have nothing correct to
  build, the report says how an overlay or a transformer of the document solves it; nothing is built for it now.
  The parked Graph and `Casemicrosoft…` questions (14) are treated the same way.
- 3 and 8: to be fixed. A name that is not an identifier gets a usable one, and the empty member of a path enum is a
  step like the others. The names were confirmed in the second round, and both are built, see below.
- 10: followed, if following is correct. It is: RFC 6901 evaluates a pointer against the document, and a Reference
  Object stands for its target (OAS 3.0.3 §4.7.23), which is how the tools that wrote these documents read it.
- 12: stays as it is; every refused operation is a warning in the build output.

Second round of answers on 2026-11-24:

- 11: a digit path segment below another step stays back-ticked (``Plain.`2```); union cases joined from their
  properties stay (`ItemsAndOk`); two shared groups of bodies stay as they are (not in the corpus). Open: the names
  of methods for several request and several response media types (`jsonJson`): decided in the third round below.

### Decided and built on 2026-11-24

The numbers are those of the list below.

- 6, [multipart-field-required-nullable](multipart-field-required-nullable.md), `cba2d453`: a `null` multipart field is
  left out, as in a form body; no switch. nordigen.com compiles. A nullable field sent as JSON no longer sends the
  part `null`.
- 7, [server-variable-enum-names](server-variable-enum-names.md), `a774df39`: a server variable default outside its enum
  is a warning and the variable has no default. vtex.local:VTEX_TEMPLATE compiles. When the first server has such a
  variable, the client has no default server (chosen without asking; not in the corpus).
- 9, [enum-default-not-in-enum](enum-default-not-in-enum.md), `e8e463bf`: a list default with an entry that is no member
  of its enum is ignored whole, with a warning. `EnumEntryNames.nameOf` fails for a value that is no member instead
  of inventing a name; no caller reaches that.
- 5, [nullable-scalar-component-default-null](nullable-scalar-component-default-null.md), `d27cadfb`: the `null` of a
  nullable scalar component lives in its uses (`value class W(val value: Long)`); the renderer refuses a default
  `null` on a type that is not nullable. telnyx.com compiles. An optional property that refers to it is
  `Optional<W> = Optional.Absent`, as before, not `W? = null`. The list wrapper
  (`value class L(val items: List<String>? = null)`) is left: changing it changes every nullable list component.
- 4, [shared-inline-parameter-types-of-one-name-declared-twice](shared-inline-parameter-types-of-one-name-declared-twice.md),
  `5effa13a`: one enum for the operations of a path that differ in the default only; the default is on each `invoke`. Of
  two shared groups that really differ (not in the corpus) the first keeps the class of the path, the operations of
  the later one declare their own. atlassian.com:jira compiles.
- 2, [flattened-body-hoisted-type-name-collision](flattened-body-hoisted-type-name-collision.md), `44614f9f`: the type of
  a flattened body property whose name is taken in the operation class gets the prefix its argument gets
  (`BodyDelete`, `BodyResponse`, `BodyBody`), then a number; a warning for each. amazonaws.com:s3 and
  wiremock.org:admin compile. The type of a parameter that the operations of a path share counts as taken too
  (five more operations of s3, which compiled before, now say `BodyTagging`): chosen without asking.
- 3, [parameter-name-empty-or-not-an-identifier](parameter-name-empty-or-not-an-identifier.md), `137983e3`: a parameter
  name without a letter or digit is `query0`, `header0`, `cookie0` (counted per location, past a number that is
  taken) and is sent under the name the document gives; such a path parameter is `path0`, named in the typed layer.
  `insight_id:` is `insightId` and `InsightIdPath`. A warning for each. brainbi.net, orthanc-server.com and
  rapidapi.com:idealspot-geodata compile.
- 3, continued on 2026-11-25, `1b65f311`: a form or multipart field without a letter or digit is `field0`, `field1`
  by the same rule; the warning for `{insight_id:}` says `insightId`; a warning about an operation of a path with a
  parameter that is `path0` quotes the path as the document writes it.
- 3, finished on 2026-11-25, `d1dbc72b`: a property of a class without a letter or digit is `property0`, `property1`
  by the same rule, serialized under the name of the document, with a warning; the warnings about the template of
  a path with a `path0` parameter, and those of the operation a union with an enum leaves, quote the path as the
  document writes it. An enum-typed `path0` is a step per member, as every enum. nic.at:domainfinder,
  lufthansa.com:public and contract-p.fit compile with the warning.
- 8, [path-parameter-enum-empty-value-empty-class-name](path-parameter-enum-empty-value-empty-class-name.md), `73b3cc7c`:
  the member `""` of a path enum is the step `empty` (class `Empty`), which requests the path with the empty
  segment, with a warning; a path node without a name is an error diagnostic. brex.io compiles; cpy.re:peertube
  still stops in typed on its form body.
- 8, continued on 2026-11-25, `1a1815d8`: next to a member the document names `empty`, the member `""` is `empty2`; a name
  of the document is never renamed by one the generator gives (`slash` of a trailing slash too). `empty2` for
  `GET c/` is a known issue the owner accepted; no corpus document has the pair. Accepted on 2026-11-25 as the
  same known issue ([path-literal-segment-not-a-kotlin-identifier](path-literal-segment-not-a-kotlin-identifier.md)):
  `/owners/` next to `/owners/slash` gives `slash` to the path the document wrote and `slash2` to the path that
  ends in a slash. No code change.
- Without a number, [enum-default-not-in-enum](enum-default-not-in-enum.md), `63bc0cad`: a list default of strings,
  integers, numbers or booleans with an entry that cannot be read as that type is ignored whole, with a warning (it
  was left out without one; a `null` in a list of strings was the text `"null"`). Not in a document that was run.
- Without a number, [enum-default-not-in-enum](enum-default-not-in-enum.md), `a72a849a`: a `null` entry in the list default
  of nullable items is an entry (`listOf(null, Active.Start)` for a `List<Active?>`); for items that are not
  nullable it stays no member. In a query the null item is left out, as every null item of a query is.
- Without a number, 2026-11-25, [enum-default-not-in-enum](enum-default-not-in-enum.md), `4109a0ec`: a list default of
  any item type is generated or ignored with a warning. Dates, date-times and UUIDs are generated; for objects,
  lists, maps and unions only the empty list is, and any other default is a warning. An object where an array is
  declared is ignored with a warning.
- Without a number, 2026-11-25, [enum-default-not-in-enum](enum-default-not-in-enum.md), `eb560327`: the default of
  one date, date-time or UUID is generated when it can be read (`LocalDate.parse("2020-01-31")`) and ignored with a
  warning when it cannot; a default on an object, a map, a binary value, a value of any type or a union, for which
  none is generated, is a warning. No default disappears without one. OpenAI has 30 new warnings (unions).
- Without a number (it needed no decision), [inline-enum-list-default-qualifier](inline-enum-list-default-qualifier.md),
  `c33fd966`: see "Work that needs no decision".

Third round, 2026-11-24, the methods of an operation with several response media types (built in `2b9ab244`,
[response-media-type-methods](response-media-type-methods.md), which also says what was chosen without asking):

1. Every response media type gives the same Kotlin type: no split. One method, and `Accept` lists every media type
   the document declares, in its order; the response is decoded by its `Content-Type`.
2. The types differ and the request has no choice (no body, or one media type): one method per response media type,
   named after it, as today (`get.json()`, `get.pdf()`).
3. The types differ and the request has several media types: the method is named after the request media type and
   pairs it with the same response media type when the response offers it, otherwise with the first one declared
   (`post.json(body)`); every other pairing is `post.jsonAcceptingPdf(body)`. This replaces `jsonJson`, `jsonXml`.

A method that is renamed because a document adds a media type is accepted: it is a breaking change of the API.

### Decisions that are open

1. The 45 documents that fail in typed with a fault of their own (all but rebilly.com). The rule is to accept what
   can be read, with a warning; each shape needs its reading confirmed:
   [malformed-media-type-key-crash](malformed-media-type-key-crash.md),
   [form-urlencoded-non-object-body](form-urlencoded-non-object-body.md),
   [default-or-enum-value-not-of-declared-type](default-or-enum-value-not-of-declared-type.md) (three enum documents
   want three readings), [allof-property-contradictory-types](allof-property-contradictory-types.md),
   [default-array-on-scalar](default-array-on-scalar.md),
   [schema-ref-to-response-component](schema-ref-to-response-component.md),
   [schema-type-keyword-not-a-string-or-array](schema-type-keyword-not-a-string-or-array.md),
   [null-type-schema-crash](null-type-schema-crash.md), and rebilly.com's
   [allof-property-ref-next-to-union-ref-rejected](allof-property-ref-next-to-union-ref-rejected.md).
2. Decided and built, see above
   ([flattened-body-hoisted-type-name-collision](flattened-body-hoisted-type-name-collision.md)). Open: whether the
   name of a parameter type that is shared in the class of the path counts as taken.
3. Decided and built, see above
   ([parameter-name-empty-or-not-an-identifier](parameter-name-empty-or-not-an-identifier.md)).
4. Decided and built, see above
   ([shared-inline-parameter-types-of-one-name-declared-twice](shared-inline-parameter-types-of-one-name-declared-twice.md)).
5. Decided and built, see above ([nullable-scalar-component-default-null](nullable-scalar-component-default-null.md)).
   Open: whether the wrapper of a nullable list component follows the same rule.
6. Decided and built, see above ([multipart-field-required-nullable](multipart-field-required-nullable.md)).
7. Decided and built, see above ([server-variable-enum-names](server-variable-enum-names.md)).
8. Decided and built, see above
   ([path-parameter-enum-empty-value-empty-class-name](path-parameter-enum-empty-value-empty-class-name.md)).
9. Decided and built, see above ([enum-default-not-in-enum](enum-default-not-in-enum.md)).
10. Decided and built on 2026-11-25 in `35b3475a` ([ref-json-pointer-not-resolved](ref-json-pointer-not-resolved.md)): a
    `$ref` on the way of a pointer is followed, and the type is the one the document defines at the end of the walk.
    codat.io:sync-for-commerce compiles; dnd5eapi.co now stops in typed on `Conflicting concrete route`, see 16.
11. Names: two shared groups of bodies (`JsonXmlBody` next to `CborYamlBody`); a digit path segment below another
    step (back-ticked `2`, or `Plain2`); the cases of a union of inline objects are still joined from their
    properties (`ItemsAndOk`). `jsonJson` is gone: decided in the third round and built in `2b9ab244`
    ([response-media-type-methods](response-media-type-methods.md)).
12. A document whose every operation is refused builds green with no files: an error, or as it is.
13. [response-media-type-methods](response-media-type-methods.md): the status that is no success status with several
    media types of different types is decided and fixed on 2026-11-25 in `5107fcbc` (a case per type, read by
    `Content-Type`, in every operation; one case where the types are equal; ranges and `default` too). Still open
    there: whether `Accept` lists media types only an error declares, a status one media type does not declare, the
    names `Response` / `JsonXmlResponse` of shared response types, and the methods that send no optional body
    (`json()`, `pdf()`). A name that hides a member of `Any` is no longer open: a known issue, not implemented
    ([media-type-named-like-member-of-any](media-type-named-like-member-of-any.md)).
14. Parked by the owner: microsoft.com:graph (class-file name of 258 bytes, operation classes by `operationId`) and
    the capitalisation of `Casemicrosoft…`. `generateOpenApi` empties its output directory since `2a74ce0c`.
15. Decided and built on 2026-11-25 in `963439a3` ([response-media-type-methods](response-media-type-methods.md)): one
    method after grouping is `invoke`, which is what was built already, and a method of several response media
    types is named after all of them, joined with `Or`: OpenAI `GET /videos/{video_id}/content` is
    `videoMp4OrImageWebp()` next to `json()`, and under rule 3 `jsonAcceptingVideoMp4OrImageWebp`. The names of
    types did not change. Open: whether the cases of a status that is no success status (`JsonNotFound` for a group)
    follow the same rule.

16. [concrete-path-next-to-enum-path-parameter](concrete-path-next-to-enum-path-parameter.md), 2026-11-25:
    `/api/monsters` next to `/api/{endpoint}` whose enum has the member `monsters` (dnd5eapi.co, a valid document;
    concrete paths are matched first) is refused as `Conflicting concrete route` when the two operations differ, by
    a rule a test pins since `252c451d`. Open: the concrete path wins with a warning for the member that is not
    generated, or as it is and an overlay for the document.

## Historical suggested order from the November census

Ordered by: silent wrong output first, then regressions from this branch, then documents unblocked.
Counts are documents affected; see each report for how they were counted.

### 1. Clients that compile and are wrong

| Report | What goes wrong | Docs |
| --- | --- | ---: |
| [enum-and-default-values-stored-as-strings](enum-and-default-values-stored-as-strings.md) | Integer/number/boolean enums encode as `"300"` and reject `300` | 103 have it, 28 pass today |
| [composite-path-segments](composite-path-segments.md) | `{id}.json`, `{a}.{b}`, `{name}:verb` treated as literals; braces sent on the wire | 303 have it |
| [operation-parameter-shadows-path-parameter](operation-parameter-shadows-path-parameter.md) | A body/query field named like a path parameter replaces it in the path (GitHub integration client) | 14 |
| [optional-nullable-property-cannot-send-explicit-null](optional-nullable-property-cannot-send-explicit-null.md) | An optional, nullable body property sends `null` or nothing depending on the caller's `Json`; `PATCH` cannot tell "clear" from "unchanged". Needs a design decision | not counted; 37 GitHub operations |
| [enum-values-with-one-kotlin-name-silently-dropped](enum-values-with-one-kotlin-name-silently-dropped.md) | `last_activity` / `-last_activity` collapse to one entry | 31 have it |
| [path-literal-segment-loses-navigation-property](path-literal-segment-loses-navigation-property.md) | Operations under a segment named `client` are unreachable | 13 |
| [context-variants-of-one-schema-share-a-class-name](context-variants-of-one-schema-share-a-class-name.md) | Read/Write variants overwrite each other | 18 |
| [duplicate-model-ref-with-readonly-sibling](duplicate-model-ref-with-readonly-sibling.md) | `$ref` + `readOnly` generates the target twice (YouTrack has 115) | 73 |
| [client-root-class-collides-with-path-class](client-root-class-collides-with-path-class.md) | Path class overwrites the client class | 9 |
| [schema-names-map-to-one-kotlin-class](schema-names-map-to-one-kotlin-class.md), [schema-names-differ-by-case](schema-names-differ-by-case.md) | Two schemas, one file | 5 |
| [dollar-in-path-literal-interpolated](dollar-in-path-literal-interpolated.md) | `/members/$count` becomes a string template | 3 fail, 5 blocked earlier |
| [ref-sibling-keywords-discarded-oas31](ref-sibling-keywords-discarded-oas31.md) | `required`, `description`, `default` beside `$ref` are lost | 30 of 36 OAS 3.1 docs |
| [webhooks-and-unreferenced-schemas-generate-nothing](webhooks-and-unreferenced-schemas-generate-nothing.md) | Webhook-only documents emit nothing, without a diagnostic | 11 |
| [render-with-diagnostics-throws-on-parameter-errors](render-with-diagnostics-throws-on-parameter-errors.md) | Parameter errors throw, form errors are returned; operations lose their body | 57 |
| [allof-union-merge-drops-branches-silently](allof-union-merge-drops-branches-silently.md) | An `allOf` of a union drops branches that fail to merge (also wrongly, for an unsupported intersection) without a diagnostic; all failing is free-form JSON; cancellation is swallowed. Found 2026-11-16 | 0 today (latent) |
| [allof-closed-object-merge-loses-closedness](allof-closed-object-merge-loses-closedness.md) | A closed object merged with an open one has the properties of both, without a warning; next to a typed `additionalProperties` the `false` is lost. Found 2026-11-16 | 4 |
| [allof-sibling-properties-dropped](allof-sibling-properties-dropped.md) | `properties`, `required` and other keywords next to `allOf` are dropped: a subtype has its base's properties only (graphrbac `User`: 3 of 14). Found 2026-11-17 | 12 with properties (847), 189 schemas with `required` |
| [inline-request-body-composite-members-dropped](inline-request-body-composite-members-dropped.md) | An inline `type: object` request body is generated without its `allOf` / `oneOf` / `anyOf` members. Found 2026-11-17, fixed in `16e9a9d7` | 150 bodies in 28 documents |
| [inline-nullable-body-not-nullable](inline-nullable-body-not-nullable.md) | An inline nullable response body is `Response`, not `Response?`: a `null` body fails to decode; an inline nullable request body cannot send `null` | 718 responses in 2 (graph 717); one-response operations fixed in `97c8da90` |

### 2. Regressions from this branch

| Report | Introduced by | Docs |
| --- | --- | ---: |
| [query-parameter-named-url-shadows-request-builder](query-parameter-named-url-shadows-request-builder.md) | `f43c8ec9` | 24 |
| [allof-property-two-refs-rejected](allof-property-two-refs-rejected.md) | `29766c84` | 2 |
| [allof-additional-properties-implies-object](allof-additional-properties-implies-object.md) | `0e374d2f` | 1 |

### 3. Largest blockers

| Report | Stage | Docs |
| --- | --- | ---: |
| [server-case-names-collide](server-case-names-collide.md) | compile | 269 |
| [response-media-type-without-schema](response-media-type-without-schema.md) | typed | 243 |
| [unregistered-status-codes-share-one-response-case](unregistered-status-codes-share-one-response-case.md) | compile | 209 |
| [path-literal-segment-not-a-kotlin-identifier](path-literal-segment-not-a-kotlin-identifier.md) | compile | ~93 |
| [flattened-body-field-vs-parameter-name](flattened-body-field-vs-parameter-name.md) | compile | 44 |
| [shared-path-parameter-constraint-false-conflict](shared-path-parameter-constraint-false-conflict.md) | typed | 31 |
| [parameter-kotlin-name-collisions](parameter-kotlin-name-collisions.md) | compile | 30 |
| [ref-json-pointer-not-resolved](ref-json-pointer-not-resolved.md) | typed | 26 |
| [shared-path-parameter-different-types](shared-path-parameter-different-types.md) | typed | 26 |
| [enum-entry-name-illegal-characters](enum-entry-name-illegal-characters.md) | compile | 26 |
| [query-parameter-nested-objects-refused](query-parameter-nested-objects-refused.md) | render | 25 |
| [untyped-schema-parameters-and-form-fields-refused](untyped-schema-parameters-and-form-fields-refused.md) | render | 24 |
| [recursive-allof-ref-stack-overflow](recursive-allof-ref-stack-overflow.md) | typed | 18 |
| [client-name-from-info-title-not-an-identifier](client-name-from-info-title-not-an-identifier.md) | render / compile | 17 |
| [union-case-name-collisions](union-case-name-collisions.md) | compile | 17 |
| [enum-empty-identifier](enum-empty-identifier.md) | compile | 16 |

### 4. Smaller generator bugs (valid specs)

- Typed:
  [discriminator-mapping-without-base-entry](discriminator-mapping-without-base-entry.md) (5),
  [discriminator-without-mapping-ignored](discriminator-without-mapping-ignored.md) (8),
  [discriminator-default-mapping-oas32](discriminator-default-mapping-oas32.md) (0; fixed in `5eb8c064` and `39b24778`;
  an optional tag in 3.0 / 3.1 is a warning since `ed509d1c`),
- Compile:
  [discriminated-base-inline-property-class-in-case](discriminated-base-inline-property-class-in-case.md) (0, latent).
  [form-urlencoded-non-object-body](form-urlencoded-non-object-body.md) (8, includes Stripe),
  [null-type-schema-crash](null-type-schema-crash.md) (1, fixed in `48ee0043`: vercel.com now stops on a precise
  error),
  [remote-references-not-supported](remote-references-not-supported.md) (0 in the corpus),
  [model-and-api-package-names-escaped-differently](model-and-api-package-names-escaped-differently.md) (0 in the
  corpus, depends on the configured packages).
- Parse:
  [yaml-reading-depends-on-kaml](yaml-reading-depends-on-kaml.md) (every YAML document; kaml is unmaintained),
  [enum-structured-members-fail-parse](enum-structured-members-fail-parse.md) (5),
  [root-extensions-dropped](root-extensions-dropped.md) (430, no effect on generated code today).
- Refused parameters and form fields:
  [deepobject-parameter-open-or-nested-object-refused](deepobject-parameter-open-or-nested-object-refused.md) (7),
  [parameter-content-json-refused](parameter-content-json-refused.md) (3),
  [parameter-union-with-enum-case-refused](parameter-union-with-enum-case-refused.md) (1),
  [form-field-object-without-encoding-refused](form-field-object-without-encoding-refused.md) (8),
  [form-field-union-of-scalars-refused](form-field-union-of-scalars-refused.md) (2),
  [stripe-deepobject-arrays](stripe-deepobject-arrays.md) (1, by design).
- Names and scoping:
  [media-type-named-like-member-of-any](media-type-named-like-member-of-any.md) (0; known issue, not implemented by
  the owner's decision of 2026-11-25),
  [route-inline-type-owner-class-mismatch](route-inline-type-owner-class-mismatch.md) (6),
  [server-case-name-not-identifier](server-case-name-not-identifier.md) (6),
  [property-name-equals-nested-class-name](property-name-equals-nested-class-name.md) (5),
  [keyword-path-parameter-unescaped-at-use-sites](keyword-path-parameter-unescaped-at-use-sites.md) (4),
  [parameter-named-client-shadows-http-client](parameter-named-client-shadows-http-client.md) (3),
  [property-kotlin-name-collisions](property-kotlin-name-collisions.md) (3),
  [path-segment-named-like-http-method](path-segment-named-like-http-method.md) (3),
  [shared-response-case-wrong-owner](shared-response-case-wrong-owner.md) (3),
  [server-empty-description-empty-case-name](server-empty-description-empty-case-name.md) (2),
  [server-variable-enum-names](server-variable-enum-names.md) (0, fixed in `bf24fce5` and `a774df39`),
  [inline-enum-list-default-qualifier](inline-enum-list-default-qualifier.md) (0, fixed in `c33fd966`),
  [inline-union-jsonobject-import](inline-union-jsonobject-import.md) (1).
- Bodies:
  [inline-array-body-flattened-as-object](inline-array-body-flattened-as-object.md) (5),
  [form-body-inline-types-missing-next-to-json](form-body-inline-types-missing-next-to-json.md) (4),
  [binary-and-multipart-body-jvm-clash](binary-and-multipart-body-jvm-clash.md) (1),
  [multipart-field-required-nullable](multipart-field-required-nullable.md) (0, fixed in `cba2d453`),
  [multipart-ref-enum-part-sent-as-json](multipart-ref-enum-part-sent-as-json.md) (not counted, runtime),
  [form-inline-enum-under-expanded-path-enum-not-declared](form-inline-enum-under-expanded-path-enum-not-declared.md)
  (not counted),
  [union-case-name-of-map-of-named-type](union-case-name-of-map-of-named-type.md) (1, a misleading name),
  [trace-operation-has-no-ktor-function](trace-operation-has-no-ktor-function.md) (1).
- Review of `allOf`, `oneOf` and `anyOf` (119 scenarios, 2026-11-21):
  [review-allof-oneof-anyof-2026-11-21](review-allof-oneof-anyof-2026-11-21.md) (19 findings, all fixed but one
  minor; among them [anyof-of-objects-read-as-oneof](anyof-of-objects-read-as-oneof.md)).
- Completing the union deserializers (decided 2026-11-22; with the findings of an independent review; slice 1, the
  checks, is in `9de4a448`, slice 2, asking the cases where the decision does not tell them apart, in `68468a17`, slice 3, a free-form case only when no other case admits the value and a key as no proof of its case, in `b26ee5ec`, slice 4, without `attemptDeserialize`, in `f55bc285`, a value two cases admit as the case it is written as in `5e51e36d`, and `errors`, `deserializationPriority` and the name `AttemptDeserialize.kt` deleted in `851fc673`): [design-union-admits-predicates](design-union-admits-predicates.md).
- Unions:
  [allof-next-to-oneof-drops-the-branches](allof-next-to-oneof-drops-the-branches.md) (1, fixed in `6d1f6a1d`).
- Gradle plugin:
  [gradle-task-keeps-files-it-no-longer-generates](gradle-task-keeps-files-it-no-longer-generates.md)
  (not counted; five stale files were in the integration clients).

### 5. Invalid or questionable source specs (what diagnostic should we give?)

[default-or-enum-value-not-of-declared-type](default-or-enum-value-not-of-declared-type.md) (11),
[malformed-media-type-key-crash](malformed-media-type-key-crash.md) (6),
[nullable-path-parameter](nullable-path-parameter.md) (5),
[allof-property-contradictory-types](allof-property-contradictory-types.md) (2),
[form-field-binary-refused](form-field-binary-refused.md) (2),
[parameter-name-empty-or-not-an-identifier](parameter-name-empty-or-not-an-identifier.md) (2),
[enum-default-not-in-enum](enum-default-not-in-enum.md) (1).

### Deferred

- Declared redirects remain open at low priority. Callers can set `followRedirects = false` to let the generated operation handle the redirect status. How a caller should retrieve `Location` from a bodyless response remains an open API question. [Redirect issue](declared-redirect-responses-unreachable.md)

## Checked and not an issue

- Response-code ranges (`4XX`, `5XX`) generate correct dispatch and are covered by tests. The note in
  `exploration/FINDINGS.md` that the typed layer rejects them is stale.
- Ignoring `Accept`, `Content-Type` and `Authorization` header parameters, and renaming a path whose
  Kotlin name is taken (`Xml2`), behave as intended on the examples checked.
- apptigent.com stopped compiling because Kotlin 2.4.20 rejects `:` in enum entry names that 2.4.10
  accepted; the generated source is unchanged. Covered by `enum-entry-name-illegal-characters`.

## Integration tests

`integration-tests/` (GitHub, OpenAI, YouTrack) generates and compiles each client and, since `8d373468`,
round-trips the specs' own examples through the generated models against a committed baseline (see
`integration-tests/README.md`). It still sends no requests, so it cannot catch a wrong URL or parameter. On this branch all three compile and pass their round-trip tests.
The three specs contain few of the constructs above: GitHub has the shadowed path parameter, the
context-variant duplicates and a schema-less request media type; YouTrack has `$ref` + `readOnly`;
OpenAI has integer enums, 3.1 `$ref` siblings and webhooks.
