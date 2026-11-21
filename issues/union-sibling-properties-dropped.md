# `properties` next to `oneOf` / `anyOf` are dropped when the branches are real schemas

**Status:** fixed (decided 2026-11-20): `76d31040` each case has the properties declared next to the union; `95376761`
inline request bodies are the union; `d1a91cef` those properties are members of the sealed interface and their inline
types are declared once; `31efa42c` an object without the tag is the case that does not require it; `06ce8dda`
`required` alone next to a union is applied; `6d1f6a1d` the `allOf` next to a union; `348dd001` cases that are `$ref`s.
A union of unique tags needs the tag: decided, see below.
**Confirmed:** 2026-11-17, code trace and the generated wealthreader.com client (branch openapi-3.2-streaming); found
with `allof-sibling-properties-dropped`
**Stage:** typed (silent wrong output)
**Impact:** 148 schemas have `properties` next to `oneOf` (28) or `anyOf` (120). 99 have only `required` /
`minProperties` branches and are handled (`hasOnlyConstraintBranches`: the object is generated, with a warning that
"at least one of" is not enforced). 49 have real branches; most are GitHub request bodies (`check-runs`, 40 in 20 documents), which are
generated as the object of the properties with a warning since `16e9a9d7`
(`inline-request-body-composite-members-dropped`): fixing this issue lets them be the union. Confirmed on a component: wealthreader.com
`entity-data` [499e4994bdbdf52b6994]; snyk.io `results/items` has the shape but was not generated.
**Source spec valid:** yes: a value validates against the keywords next to `oneOf` and against one branch.

## Symptom

```yaml
entity-data:
  required: [success, user_information, statistics]
  properties: { payload: {}, statistics: {}, success: {} }
  anyOf:
    - properties: { portfolios: {} }
    - properties: { accounts: {} }
    - properties: { cards: {} }
    - properties: { properties: {} }
```

is generated as a sealed interface of `One(portfolios)`, `Two(accounts)`, `Three(cards)`, `Four(properties)`.
`payload`, `statistics` and `success` are in no case.

## Root cause

`OneOfPlugin` / `AnyOfPlugin` pass only the branches to `buildOneOf` / `buildAnyOf` (`transformers/Union.kt:34-72`),
which read the branches, the discriminator, the description and the title.

## Decided (2026-11-20)

The keywords of a schema all apply, so each object branch is modelled as `allOf: [<properties and required next to
the union>, <the branch>]`.

- A branch that already declares them stays what it is, a `$ref` included (vercel.com, atlassian.com). A branch that
  is no object is not touched: `properties` say nothing about a string.
- A `$ref` branch that gains properties is a class of its own, nested in the union and named after the `$ref`
  (rebilly.com `ReadyToPay.ReadyToPayAmount`): a referenced class cannot carry them.
- Inline branches that are the same object afterwards are one case; when one is left, the union is that object
  (wealthreader.com `transactions`, whose branches restate properties and add nothing).
- Inline branches without a name of their own (`One`, `Two`) are named by the values of an enum property that tells
  them apart: GitHub's check runs are `Completed` and `QueuedOrInProgress`.
- `additionalProperties` next to the union is not carried into the branches: `false` there (atlassian.com
  `CustomContextVariable`) would forbid what the branches declare.
- A branch whose declarations cannot be merged with the properties is generated without them, with a warning. No
  corpus document has one.
- Inline request bodies are the union too (`95376761`): an overload per case, or one sealed type when the body
  declares a discriminator. The object of the properties with its warning
  (`inline-request-body-composite-members-dropped`) is gone.

```kotlin
// snyk.io results: `issue` and `fixed` are declared next to oneOf: [{projects}, {project}]
public sealed interface Result {
  public data class ForProjects(val issue: String, val fixed: Boolean? = null, val projects: List<String>) : Result
  public data class ForProject(val issue: String, val fixed: Boolean? = null, val project: String) : Result
}

// GitHub create check run: `conclusion` is required of a completed one
post(Post.Body.Completed(name = "build", headSha = sha, status = Status.Completed, conclusion = Conclusion.Success))
```

## Proof

Typed `UnionSiblingPropertiesSpec` (10 tests) and the two check-runs tests of `InlineRequestBodyCompositeSpec` and
`RouteSpec`, which pinned the object and now expect the union. Renderer golden `client/union-sibling-properties`
with `UnionSiblingPropertiesRuntimeTest` (7 tests, default `Json` and Ktor's `json()`, `MockEngine`), and the
check-runs bodies in `client/inline-body-composite` with two send tests.

## Corpus (recounted 2026-11-20, 1,548 documents)

49 schemas in 26 documents have `properties` next to a `oneOf` / `anyOf` of real branches:

| Shape | Schemas | Where | Now |
| --- | ---: | --- | --- |
| branches narrow a property declared next to them | 43 | GitHub check-runs bodies (42 in 21 documents), webflow.com | cases with all properties; the body is the union |
| branches add their own properties | 3 | snyk.io `results` (2), wealthreader.com `entity-data` | cases with both |
| `$ref` branches, properties are extra | 1 | rebilly.com `ReadyToPay` | a class per case with both |
| branches already declare them | 3 | vercel.com (2), atlassian.com | unchanged |
| branches restate them and add nothing | 1 | wealthreader.com `transactions` | the object |

Census: no document changes outcome. Generated sources change in 22 documents: the 20 github.com documents that
generate (each loses its two warnings and compiles with the union bodies), wealthreader.com (`entity-data` gains
`payload`, `statistics` and `success`; five schemas they refer to are generated now, 11 to 16 files) and webflow.com
(`PatchTransistionExecutionId` gains `error`, `output` and `startTime`). snyk.io, rebilly.com and vercel.com stop
earlier in typed, atlassian.com on a parameter, so their schemas are covered by the tests only. The integration
client of github.com changes in `Repos.kt` (the two check-runs operations).

The full run for `76d31040` was on the version before two corrections the run itself showed (the case names of
webflow.com, the `additionalProperties` of atlassian.com); the six documents with such schemas were run again after
them, and the full run for `95376761` includes both.

## Members of the sealed interface (`d1a91cef`, decided 2026-11-20)

A property every case has with the type declared next to the union is a member of the sealed interface, which each
case overrides (`Model.Object.inherited`). Its inline type is named after the union and declared once, by the union.

```kotlin
public sealed interface Result {
  public val issue: String
  public val detail: Detail?
  public data class ForProjects(override val issue: String, override val detail: Detail? = null, val projects: List<String>) : Result
  public data class ForProject(override val issue: String, override val detail: Detail? = null, val project: String) : Result
  public data class Detail(val url: String? = null)
}
```

- Required by some cases and optional in others (`conclusion` of a check run): nullable on the interface, not in the
  cases that require it.
- Narrowed by a branch (`status` of a check run, an enum of its own per case): not a member; it stays on the cases
  (decided).
- Only properties declared next to the union, not every property the cases happen to share (decided).
- Only where every case is an object of the union. A case that is a `$ref` is a class of its own.
- A nullable property that only some cases require is not inherited: its Kotlin type differs between them.
- A request body that is an overload per case (no discriminator) has no sealed interface; its shared types are
  declared once by the operation (`Patch.Output`). A body with a discriminator is the sealed type, with the members.

Proof: four more typed tests, three more runtime tests that read the members without a `when`, the goldens above.
GitHub's two check-runs operations declare `Output`, `Actions` and `Conclusion` once each. Census: no document
changes outcome or warnings; the same 22 documents change.

## A case that does not require the tag (`31efa42c`)

A union with a discriminator whose tags do not each select one case decides by the tag. An object without the
property is now one of the cases that do not require it (`ByKey(tag -> ByTag, otherwise = those cases)`): GitHub's
check runs require `status` of a completed run only, and OpenAI declares the `type` of an input message and of an item
reference optional, so an input item without `type` is a message (by `role`) or an item reference (by `id`). A tag no
case has is still no case. Proof: a typed `UnionDecisionSpec` test, `Run` in the golden `client/union-decision-tagged`
with a runtime test; one existing golden changes the same way (`union/discriminated-tagged-custom-nested-union-case`).

## `required` without `properties` next to a union (`06ce8dda`)

Required of each case that declares the property. A name only another branch declares is left alone, and so is a
branch that requires it already. Proof: three typed tests, `Statement` in the golden with a runtime test.

Census for both (2026-11-21, one run): no change in outcome, warnings or generated sources. No document that
generates has either shape: gerermesaffaires.com and telnyx.com stop earlier, and shipengine.com's schemas also have
an `allOf`, which is generated without the `oneOf` (`allof-next-to-oneof-drops-the-branches.md`, found here). The
integration clients change for the tag only: github.com `Repos.kt`, openai `InputItem.kt` and `ItemResource.kt`.

## `allOf` next to the union (`6d1f6a1d`)

The members of an `allOf` next to `oneOf` / `anyOf` are keywords next to the union as `properties` are: each case has
their properties, and they are members of the sealed interface. See `allof-next-to-oneof-drops-the-branches.md`.

## Decided: a union of unique tags needs the tag (2026-11-21)

A union whose tags each select one case is kotlinx.serialization's own polymorphism, which reads the tag first: a case
that does not list the tag in `required` is still not read without it. It fails with kotlinx's error, nothing is
dropped. Kept as it is.

- 47 of the 95 unions with a `discriminator` in the corpus (about 11 documents: spotify.com, exavault.com,
  json2video.com, ably.net, doqs.dev, ...) have a case that does not require the tag, mostly because `required` was
  left out. OAS 3.0 and 3.1 expect the tag to be present.
- Reading such an object needs a default case, which is what OAS 3.2 `discriminator.defaultMapping` declares. Both are
  designed together: `discriminator-default-mapping-oas32.md`.

## A case that is a `$ref` (`348dd001`)

A case that is a `$ref` to an object wraps the class of the `$ref`. It inherits the properties that class declares
with the type declared next to the union (`Model.Union.Case.inherited`), and reads them from the class it wraps:

```kotlin
public sealed interface Notice {
  public val id: String
  public val sent: Boolean?
  public value class CaseEmail(public val value: Email) : Notice {
    override val id: String get() = value.id
    override val sent: Boolean? get() = value.sent
  }
  public value class CaseSms(public val value: Sms) : Notice {
    override val id: String get() = value.id
    override val sent: Boolean get() = value.sent
  }
}
```

Only a property of the same named type in each class (a primitive, a `$ref`, a list of them): an inline object or
enum is a type of each class (`Email.Detail`, `Sms.Detail`), which the union cannot declare once, so it is no member.

Proof: three typed tests, `Notice` in the golden with a runtime test. Census 2026-11-21 (full run, with `6d1f6a1d`):
only shipengine.com changes, by its three `allOf` unions and three warnings less; no union in the corpus has `$ref`
cases that share a property declared next to it (atlassian.com shares only the tag, which is not a property of the
cases). The integration clients do not change.

## Open

Nothing.
