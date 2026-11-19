# A union that reaches itself without an object in between fails to initialize its serializer

**Status:** fixed in `998f06b5`. The element descriptor of a case that reaches the union again is deferred: it is
`deferredDescriptor { ListSerializer(Tree.serializer()).descriptor }`, a descriptor that calls the lambda when it is
first read, generated into `AttemptDeserialize.kt` only when a model has such a union. Every other case, and every
union without such a case, keeps the descriptor it had. Proven by the `client/union-recursive` runtime test
(`UnionRecursiveRuntimeTest`, 10 tests, all but the object control failed on the client generated before the fix) and
by `UnionDecisionArraysRuntimeTest.aUnionWithAnArrayOfItselfDecodesNestedValues` (`Tree`, `Forest`), with the default
`Json`. The integration clients (GitHub, OpenAI, YouTrack) do not change: none has such a union.
**Confirmed:** 2026-11-19 at `6a28a676`, with the `Tree` and `Forest` of the `client/union-decision-arrays` golden,
which compiled and were not run.
**Stage:** runtime (the client compiles; the first use of the union's serializer throws)
**Impact:** 0 documents reach it today. 1 document in the corpus has such a union: vercel.com,
`EdgeConfigItemValue: oneOf [string, number, boolean, object, array of EdgeConfigItemValue]`, which fails earlier, in
`typed` (`null-type-schema-crash.md`). Counted over the 1,547 OpenAPI 3 documents of
`exploration/build/preferred-census/specs` with a script, so an approximation: a component union that reaches itself
through `$ref`s, unions, `items` and `additionalProperties` without a schema with `properties` or `allOf` in between.
**Source spec valid:** yes.

## Symptom

```json
"Tree": { "oneOf": [{ "type": "string" }, { "type": "array", "items": { "$ref": "#/components/schemas/Tree" } }] }
```

```kotlin
public object Serializer : KSerializer<Tree> {
  override val descriptor: SerialDescriptor = buildSerialDescriptor("...Tree", PolymorphicKind.SEALED) {
    element("CaseString", String.serializer().descriptor)
    element("CaseTreeList", ListSerializer(Tree.serializer()).descriptor)
  }
  ...
}
```

```
Json.decodeFromString(Tree.serializer(), "\"a\"")
java.lang.ExceptionInInitializerError
Caused by: java.lang.NullPointerException: Parameter specified as non-null is null:
  method kotlinx.serialization.internal.ArrayListClassDesc.<init>, parameter elementDesc
```

Every later use of the class is a `NoClassDefFoundError`. Any operation that returns or sends the union, and any
model that has it, fails the same way.

## Reproducer

`renderer/src/jvmTest/resources/kotlinTestData/client/union-recursive` (`UnionRecursiveSpec`), each shape with its
own test in `UnionRecursiveRuntimeTest`. Failed before the fix:

- an array of itself (`Tree`; `AnyTree`, the same as `anyOf`; `Expr`, the untagged case of a union with a
  discriminator), and an array of itself or `null` (`MaybeTree`, `NullPointerException` on `descriptor.isNullable`);
- a map of itself (`Dict`, `LinkedHashMapClassDesc.<init>`, parameter `valueDesc`);
- two unions that are arrays of each other (`Ping`, `Pong`);
- a union case that is another union, which is an array of the first (`Outer`, `Inner`);
- an inline union case that is an array of its parent (`Nested`, `ClassSerialDescriptorBuilder.element`, parameter
  `descriptor`);
- a union with an array of a recursive union (`Holder`, an array of `Tree`): it fails through `Tree`.

Did not fail: `NodeOrText: oneOf [string, Node]`, `Node: { children: array of NodeOrText }`. The cycle goes through an
object, whose plugin-generated serializer reads its element descriptors lazily.

## Root cause

The descriptor of a union with a custom serializer (structural and tagged unions, `buildDescriptorProperty` in
`UnionRendererSerialization.kt`) is built in the initializer of the `Serializer` object, from the descriptor of each
case. `ListSerializer`, `MapSerializer`, `.nullable` and another such union all read the descriptor of what they wrap
when they are created. A case that reaches the union again reads `Tree.Serializer.descriptor` while `Tree.Serializer`
is being initialized, when the field is still `null`. A union with a native discriminator is a plugin-generated
sealed serializer, whose descriptor is lazy, and is not affected.

## Fix

A case whose descriptor is built from the union's own (`Model.Union.caseReachesItself`, `UnionRecursion.kt`) gets a
deferred element descriptor:

```kotlin
element("CaseTreeList", deferredDescriptor { ListSerializer(Tree.serializer()).descriptor })
```

```kotlin
@OptIn(ExperimentalSerializationApi::class, SealedSerializationApi::class)
internal fun deferredDescriptor(original: () -> SerialDescriptor): SerialDescriptor = object : SerialDescriptor {
  private val descriptor: SerialDescriptor by lazy(original)
  override val serialName: String get() = descriptor.serialName
  // kind, isNullable, isInline, annotations, elementsCount and the element functions delegate the same way
  override fun toString(): String = descriptor.toString()
}
```

The same shape as kotlinx's internal `defer` (used for `JsonElement`). Implementing `SerialDescriptor` needs the
opt-in to `SealedSerializationApi` (kotlinx.serialization 1.8 or later); the helper only delegates. Equality and hash
are the object's own: a union's descriptor compares and hashes its elements by serial name and kind only, so that
changes nothing.

A case reaches the union when it gets back to it through arrays, maps, nullable wrappers, references and other unions
with a custom serializer. The walk stops at an object, a discriminated hierarchy, an enum and a union with a native
discriminator (plugin serializers, lazy). It over-approximates: every case on a cycle is deferred in every union on
it, though one deferred case per cycle would do (`Outer.CaseInner` and `Inner.CaseOuterList` both are), and a union
counts as reached by its class name as well as its context. A union that only refers to a recursive union (`Holder`)
keeps its eager descriptor.

The helper is added to the models' `AttemptDeserialize.kt` when a model is, or declares inside it, such a union
(`Model.hasUnionReachingItself`). The client package's copy of the helpers, for the inline unions of operations, never
has it: an inline schema of an operation is named by no `$ref`, so it is on no cycle.

## Proof

- `UnionRecursiveRuntimeTest`: each shape decodes and encodes nested values with the default `Json`, through an
  operation for `Tree`, and its descriptor's elements, their elements, `toString()` and `hashCode()` can be read; the
  tests touch the unions first in different ways (decode, encode, descriptor), since a class initializes once per JVM.
- `UnionDecisionArraysRuntimeTest.aUnionWithAnArrayOfItselfDecodesNestedValues`: `Tree` and `Forest` of the slice 4
  golden, which were compile-checked only.
- The goldens of non-recursive unions do not change; `client/union-decision-arrays` changes in `Tree`, `Forest` and
  its `AttemptDeserialize.kt`.
