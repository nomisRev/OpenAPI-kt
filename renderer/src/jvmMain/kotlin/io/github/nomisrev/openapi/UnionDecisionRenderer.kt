package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.joinToCode
import io.github.nomisrev.openapi.UnionDecision.Ambiguous
import io.github.nomisrev.openapi.UnionDecision.ByEnum
import io.github.nomisrev.openapi.UnionDecision.ByFirstElement
import io.github.nomisrev.openapi.UnionDecision.ByFormat
import io.github.nomisrev.openapi.UnionDecision.ByKey
import io.github.nomisrev.openapi.UnionDecision.ByKind
import io.github.nomisrev.openapi.UnionDecision.ByNumberShape
import io.github.nomisrev.openapi.UnionDecision.ByNullProperty
import io.github.nomisrev.openapi.UnionDecision.ByProperty
import io.github.nomisrev.openapi.UnionDecision.ByTag
import io.github.nomisrev.openapi.UnionDecision.Case
import io.github.nomisrev.openapi.UnionDecision.Fallback
import io.github.nomisrev.openapi.UnionDecision.MostSpecific

private val DecisionJsonElementType = ClassName("kotlinx.serialization.json", "JsonElement")
private val DecisionJsonDecoderType = ClassName("kotlinx.serialization.json", "JsonDecoder")
private val DecisionJsonObjectType = ClassName("kotlinx.serialization.json", "JsonObject")
private val DecisionJsonPrimitiveType = ClassName("kotlinx.serialization.json", "JsonPrimitive")
private val DecisionJsonArrayType = ClassName("kotlinx.serialization.json", "JsonArray")
private val DecisionJsonNullType = ClassName("kotlinx.serialization.json", "JsonNull")
private val DecisionIllegalArgumentExceptionType = ClassName("kotlin", "IllegalArgumentException")
private val IntOrNullMember = MemberName("kotlinx.serialization.json", "intOrNull")
private val LongOrNullMember = MemberName("kotlinx.serialization.json", "longOrNull")
private val FloatOrNullMember = MemberName("kotlinx.serialization.json", "floatOrNull")
private val DoubleOrNullMember = MemberName("kotlinx.serialization.json", "doubleOrNull")
private val BooleanOrNullMember = MemberName("kotlinx.serialization.json", "booleanOrNull")

/**
 * The body of a structural union's `deserialize` from its [Model.Union.decision]: checks on the decoded JSON value
 * select one case, which is decoded once with its serializer. Every union of a document has a decision (`toApiTree`);
 * one built by hand gets it from the same analysis here ([withComputedUnionDecisions]). One with a
 * native discriminator is kotlinx.serialization's own polymorphism and has no such body.
 *
 * The nodes are checks in a `when`: [ByKind] the kind of the value, [ByTag] the string value of the tag, [ByKey] the
 * presence of keys, [ByEnum] the value itself (the string, or the number or boolean as the enum's serializer reads it),
 * [ByNumberShape] whether the number is an `Int` or a `Long`, [Fallback] the fallback for every value its decision
 * selects nothing for, [Case] and [MostSpecific] the decoding of their case. [ByFormat] asks the check of each format
 * case in turn (the parser of its type), and takes the first that admits the string. A value that the decision
 * selects nothing for is a `UnionSerializationException` that says what was expected.
 *
 * No case is decoded to see whether it throws. Where a node does not tell its cases apart, they are asked whether
 * they admit the whole value (their `admitsX` checks, see `AdmitsRenderer.kt`, which accept exactly what their
 * serializers read), in a fixed order, and the first that does is decoded, once ([DecisionRenderer.ask]): a [ByEnum]
 * whose enum cases do not read exactly the values it lists (see [DecisionRenderer.enumCheckOrNull]), a [ByFormat]
 * that selects more than one case per format or that is not about the value itself, and an [Ambiguous] whose cases
 * do not read the value alike. An [Ambiguous] whose cases read it alike decodes its [Ambiguous.selected] case, and
 * the warning says which one is read. A value none of the asked cases admits is decoded as the case the decision
 * selects, so that the error is that case's own, or is a `UnionSerializationException` where it selects none.
 *
 * A check that is no proof of its case is followed by asking too. The presence of a key ([ByKey]) selects the case
 * that is asked first, and then the other cases of those keys are. A [Fallback] to a free-form case (any JSON, any
 * object, an array or a map of any JSON) is taken exactly when no other case admits the value: the case a check
 * selects is asked first, then the others the decision can select there. A kind and a tag are exact, and narrow the
 * cases that are asked to the ones they select. More than [InlineScope] cases are asked by one local function.
 *
 * [ByProperty] is a `when` over the property of the object (`when (val errors = value["errors"])`): an object without
 * it is its [ByProperty.absent], any other is decided by the checks of [ByProperty.value] on the property's value,
 * whose messages name the property. The selected case decodes the whole object. Not rendered (its cases are asked)
 * when a case does not declare the property as an object's property ([DecisionRenderer.rendersProperty]).
 * [ByNullProperty] is the check that the property is `null` (`value["app"] is JsonNull`), for the value only.
 *
 * [ByFirstElement] selects the array case that admits every element, the most specific of those that do; the case
 * decodes the whole array once. It is a `when` over the first element (`first`, and `firstOfFirst` for the first
 * element of that one), which is exact where the items exclude each other: an empty array is its
 * [ByFirstElement.empty], any other is decided by the checks of [ByFirstElement.element] on the first element. Their
 * messages say that they are about the first element, and carry the whole value.
 * - Elements that every case reads alike decide nothing and are skipped, when an array of only them selects one case
 *   ([DecisionRenderer.skipOrNull]): `null` where several items are nullable (`value.firstOrNull { it !is JsonNull }`),
 *   and an inner array of only such elements where the items are arrays. An array of only them is that case, an empty
 *   one [ByFirstElement.empty].
 * - Below the elements of the value, a check that the `otherwise` admits too is made on every element: a [ByEnum] (each
 *   enum case when `value.all { ... in setOf(...) }`), a [ByNumberShape] (the narrowest integer range every element is
 *   in), a [ByKey] whose key one case declares as optional (that case when `value.any { "key" in it }`), and a
 *   [Fallback] to items of any JSON value next to items of primitive kinds (those items when every element is of their
 *   kinds). An element of a nullable item may be `null`. Deeper elements, a [ByFormat], a [ByKey] that shares a case
 *   with a decision that is not one case, the [MostSpecific] of an object, a [ByProperty] and an [Ambiguous] ask
 *   their cases.
 * A [ByFirstElement] of a map ([ByFirstElement.ofMap]) is the same over the values of the object (`value.values`).
 * A [ByFirstElement] whose element asks its cases at its root, or whose cases are not arrays (a nested union), or
 * whose element would not let a case read a kind of element its items read ([DecisionRenderer.rendersFirstElement]),
 * asks its cases as a whole.
 */
@Suppress("LongParameterList")
internal fun Model.Union.decisionDeserializeCode(
    config: RenderConfig,
    originalClassName: ClassName,
    className: ClassName,
    declarationCases: List<Pair<Model.Union.Case, RenderedUnionCase>>,
    externalTypeNames: Map<ClassName, TypeName>,
): CodeBlock {
    // A union rendered without its tree ([withComputedUnionDecisions] decides those of a tree, and reports them).
    val decision = computedDecision(config.namedModels)
    val discriminator = (dispatch as? UnionDispatch.TaggedCustom)?.propertyName
    check(decision.nodes().flatMap { it.caseIndices() }.all { it in declarationCases.indices }) {
        "The decision of union ${className.canonicalName} names a case the union does not have."
    }
    val renderer = DecisionRenderer(config, originalClassName, className, declarationCases, externalTypeNames, discriminator)
    val caseKinds = declarationCases.map { [case, _] -> case.model.jsonTokenKinds(config) }
    val rootKinds = if (decision is ByKind) null else caseKinds.flatMapTo(mutableSetOf()) { it }.takeIf { it != AllTokenKinds }
    return renderer.deserializeCode(decision, rootKinds)
}

/**
 * The body of the check of a union with its own serializer (`admitsX`, see `AdmitsRenderer.kt`): the checks of
 * [decisionDeserializeCode], where each case that `deserialize` would decode is asked whether it admits the value,
 * and a value it would refuse is not admitted. So the check accepts exactly what the union's serializer reads.
 */
@Suppress("LongParameterList")
internal fun Model.Union.decisionAdmitsCode(
    config: RenderConfig,
    originalClassName: ClassName,
    className: ClassName,
    declarationCases: List<Pair<Model.Union.Case, RenderedUnionCase>>,
    externalTypeNames: Map<ClassName, TypeName>,
): CodeBlock {
    val decision = computedDecision(config.namedModels)
    val discriminator = (dispatch as? UnionDispatch.TaggedCustom)?.propertyName
    val renderer = DecisionRenderer(
        config, originalClassName, className, declarationCases, externalTypeNames, discriminator, admits = true,
    )
    val caseKinds = declarationCases.map { [case, _] -> case.model.jsonTokenKinds(config) }
    val rootKinds = if (decision is ByKind) null else caseKinds.flatMapTo(mutableSetOf()) { it }.takeIf { it != AllTokenKinds }
    return renderer.deserializeCode(decision, rootKinds)
}

/** An element of a `ByteArray`, as the items of an array. */
private val ByteItem: Model = Model.Primitive.Int(null, null, null, false, null)

private val AllTokenKinds: Set<JsonTokenKind> = JsonTokenKind.entries.toSet()

private fun UnionDecision.JsonKind.tokenKind(): JsonTokenKind = when (this) {
    UnionDecision.JsonKind.Object -> JsonTokenKind.Object
    UnionDecision.JsonKind.Array -> JsonTokenKind.Array
    UnionDecision.JsonKind.String -> JsonTokenKind.String
    UnionDecision.JsonKind.Number -> JsonTokenKind.Number
    UnionDecision.JsonKind.Boolean -> JsonTokenKind.Boolean
    UnionDecision.JsonKind.Null -> JsonTokenKind.Null
}

/** The cases a node names itself (not those of its children). */
private fun UnionDecision.caseIndices(): List<Int> = when (this) {
    is Case -> listOf(case)
    is Ambiguous -> cases
    is MostSpecific -> listOf(case.case) + among
    else -> emptyList()
}

/** The cases a decision can select, or tries where it is not rendered as its checks, in [Model.Union.cases] order. */
private fun UnionDecision.selectableCases(): List<Int> =
    nodes().flatMap {
        when (it) {
            is Case -> listOf(it.case)
            is Ambiguous -> it.cases
            else -> emptyList()
        }
    }.distinct().sorted().toList()

/** The cases a decision names: those it can select, and those a [MostSpecific] or an [Ambiguous] selects among. */
private fun UnionDecision.leafCases(): List<Int> =
    nodes().flatMap {
        when (it) {
            is Case -> listOf(it.case)
            is Ambiguous -> it.cases
            is MostSpecific -> it.among
            else -> emptyList()
        }
    }.distinct().sorted().toList()

/**
 * The cases [this] can select, in the order its checks ask: the most specific first (a member of an enum before any
 * string, an integer before any number, a format before any string, a key before the object without it, the selected
 * of cases that admit the same values before the others), and a fallback last. The order in which the cases are asked
 * whether they admit a value, where the decision is not rendered as its checks.
 */
private fun UnionDecision.candidates(): List<Int> =
    nodes().flatMap {
        when (it) {
            is Case -> listOf(it.case)
            is Ambiguous -> listOf(it.selected) + it.cases
            is MostSpecific -> listOf(it.case.case) + it.among
            else -> emptyList()
        }
    }.distinct().toList()

/** The cases that are asked for [this] when it is not rendered as its check at [at]. */
private fun UnionDecision.attemptedCases(at: Subject): List<Int> = if (at.isValue) selectableCases() else leafCases()

/**
 * Whether no case is selected by two different decisions of [this] and of the [ByKey]s that are its `otherwise`: an
 * object with one of the keys is then admitted by no case of another branch.
 */
private fun ByKey.selectsApart(): Boolean {
    val branches = mutableListOf<UnionDecision>()
    var current: ByKey? = this
    var last: UnionDecision? = null
    while (current != null) {
        branches += current.keys.values
        last = current.otherwise
        current = last as? ByKey
    }
    if (last != null) branches += last
    val leaves = branches.distinct().flatMap { it.leafCases() }
    return leaves.size == leaves.toSet().size
}

/**
 * The decisions of the keys of [this] (and of the [ByKey]s that are its `otherwise`) that select a case that another
 * branch selects too: a key one case declares as optional, whose case without it is in the `otherwise`. `null` when
 * such a decision is not one [Case], so that an array cannot be decided by the key on any element.
 */
private fun ByKey.sharedKeyDecisionsOrNull(): Set<UnionDecision>? {
    val keyDecisions = mutableListOf<UnionDecision>()
    var current: ByKey? = this
    var last: UnionDecision? = null
    while (current != null) {
        keyDecisions += current.keys.values
        last = current.otherwise
        current = last as? ByKey
    }
    val branches = (keyDecisions + listOfNotNull(last)).distinct()
    val shared = keyDecisions.distinct().filter { decision ->
        val leaves = decision.leafCases().toSet()
        branches.any { it != decision && it.leafCases().any(leaves::contains) }
    }
    return shared.toSet().takeIf { it.all { decision -> decision is Case } }
}

/** The integer decisions of [this] and of the [ByNumberShape]s that are its `otherwise`, and the last `otherwise`. */
private fun ByNumberShape.chain(): Pair<List<Pair<UnionDecision.IntegerRange, UnionDecision>>, UnionDecision?> {
    val integers = mutableListOf<Pair<UnionDecision.IntegerRange, UnionDecision>>()
    var current: ByNumberShape? = this
    var last: UnionDecision? = null
    while (current != null) {
        integers += current.range to current.integer
        last = current.otherwise
        current = last as? ByNumberShape
    }
    return integers to last
}

/** The kinds of a [Fallback]'s decision, by case, when each kind selects one case that reads every value of it. */
private fun Fallback.primitiveKindsOrNull(): Map<Int, List<JsonTokenKind>>? {
    val byKind = decision as? ByKind ?: return null
    val groups = linkedMapOf<Int, MutableList<JsonTokenKind>>()
    byKind.kinds.entries.sortedBy { it.key.tokenKind() }.forEach { [kind, decision] ->
        // A single array or object case is selected for every array or object, not only those it reads.
        if (kind == UnionDecision.JsonKind.Array || kind == UnionDecision.JsonKind.Object) return null
        groups.getOrPut((decision as? Case)?.case ?: return null) { mutableListOf() } += kind.tokenKind()
    }
    return groups
}

/**
 * The case and the keys of a [Fallback] whose decision is the keys of one object case (the keys it must have next to a
 * free-form object, see `selectingKeysOrNull` of the analysis): `anyOf: [Pet[], object[]]`.
 */
private fun Fallback.objectKeysOrNull(): Pair<Int, List<String>>? {
    val keys = (decision as? ByKind)?.kinds?.entries?.singleOrNull()
        ?.takeIf { it.key == UnionDecision.JsonKind.Object }?.value ?: decision
    if (keys !is ByKey || keys.otherwise != null) return null
    val case = keys.keys.values.distinct().singleOrNull() as? Case ?: return null
    return case.case to keys.keys.keys.toList()
}

/** What the elements of an array that decide nothing are: those every case reads alike. */
private class Skip(
    /** The case of an array of only such elements (that is not empty). */
    val case: Int,
    /** Whether the element named by the argument is one of them. */
    val skippable: (String) -> CodeBlock,
    /** `null`, `empty`, `empty or only null`, `null or empty`. */
    val description: String,
    /** Whether a `null` element is one of them (so that the element's decision has no branch for it). */
    val nulls: Boolean,
)

// ---------------------------------------------------------------------------------------------------------------------
// The cases a value can select.

/** The cases a value of [kind] can select, and whether it can select nothing, as the decision is rendered. */
private class Selection(val cases: Set<Int>, val nothing: Boolean)

/**
 * The selection of a value of [kind] at [at] (the value, or a first element). A node that [DecisionRenderer.rendersCheck]
 * does not render as its check asks its cases.
 */
private fun UnionDecision.selection(
    kind: JsonTokenKind,
    fallbackCases: List<Int>,
    at: Subject,
    renderer: DecisionRenderer,
): Selection {
    // Each of them is asked, and the cases of the enclosing fallbacks after them.
    if (!renderer.rendersCheck(this, kind, at)) return Selection((attemptedCases(at) + fallbackCases).toSet(), nothing = false)
    return when (this) {
        is Case -> Selection(setOf(case), nothing = false)
        is MostSpecific -> Selection(setOf(case.case), nothing = false)
        is ByKind -> kinds.entries.firstOrNull { it.key.tokenKind() == kind }?.value?.selection(kind, fallbackCases, at, renderer)
            ?: Selection(emptySet(), nothing = true)
        is ByTag ->
            if (kind != JsonTokenKind.Object) Selection(emptySet(), nothing = true)
            else Selection(tags.values.flatMapTo(mutableSetOf()) { it.selection(kind, fallbackCases, at, renderer).cases }, nothing = true)
        is ByKey ->
            if (kind != JsonTokenKind.Object) Selection(emptySet(), nothing = true)
            else {
                val branches = keys.values.map { it.selection(kind, fallbackCases, at, renderer) } +
                    listOf(otherwise?.selection(kind, fallbackCases, at, renderer) ?: Selection(emptySet(), nothing = true))
                Selection(branches.flatMapTo(mutableSetOf()) { it.cases }, branches.any { it.nothing })
            }
        is Fallback -> {
            val inner = decision.selection(kind, fallbackCases + fallback.selectableCases(), at, renderer)
            if (!inner.nothing) inner
            else {
                val outer = fallback.selection(kind, fallbackCases, at, renderer)
                Selection(inner.cases + outer.cases, outer.nothing)
            }
        }
        is ByEnum -> branchesSelection(values.values + otherwise, kind, fallbackCases, at, renderer)
        is ByNumberShape -> branchesSelection(listOf(integer, otherwise), kind, fallbackCases, at, renderer)
        is ByFormat -> branchesSelection(formats.values + otherwise, kind, fallbackCases, at, renderer)
        is ByFirstElement -> {
            val element = JsonTokenKind.entries.map { renderer.elementSelection(this, it, fallbackCases, at.next(ofMap = ofMap)) }
            val empty = empty.selection(collectionKind(), fallbackCases, at, renderer)
            Selection(element.flatMapTo(mutableSetOf()) { it.cases } + empty.cases, element.any { it.nothing })
        }
        is ByProperty ->
            if (kind != JsonTokenKind.Object) Selection(emptySet(), nothing = true)
            else {
                val property = at.property(property)
                val value = JsonTokenKind.entries.map { renderer.propertySelection(this, it, fallbackCases, property) }
                val absent = absent?.selection(kind, fallbackCases, at, renderer) ?: Selection(emptySet(), nothing = true)
                Selection(value.flatMapTo(mutableSetOf()) { it.cases } + absent.cases, value.any { it.nothing } || absent.nothing)
            }
        is ByNullProperty ->
            if (kind != JsonTokenKind.Object) Selection(emptySet(), nothing = true)
            else branchesSelection(listOf(isNull, otherwise), kind, fallbackCases, at, renderer)
        // The other cases admit the same values: they are deliberately not selected, which the warning says.
        is Ambiguous -> Selection(cases.toSet(), nothing = false)
    }
}

/** The cases of each branch, and nothing when a branch (a `null` one: none) selects nothing. */
private fun branchesSelection(
    branches: List<UnionDecision?>,
    kind: JsonTokenKind,
    fallbackCases: List<Int>,
    at: Subject,
    renderer: DecisionRenderer,
): Selection {
    val selections = branches.map { it?.selection(kind, fallbackCases, at, renderer) ?: Selection(emptySet(), nothing = true) }
    return Selection(selections.flatMapTo(mutableSetOf()) { it.cases }, selections.any { it.nothing })
}

// ---------------------------------------------------------------------------------------------------------------------
// The code.

/** What a node does for a value it selects nothing for: throw, or the fallback of an enclosing [Fallback]. */
private class Otherwise(
    /** The cases of the enclosing fallbacks, which a node that asks its cases can select after its own. */
    val fallbackCases: List<Int>,
    /**
     * The code for an object whose tag no case has, given the tags expected, where that is not [code]: next to one
     * case without a tag, see the rendering of a [Fallback].
     */
    val unknownTag: ((expected: String) -> CodeBlock)? = null,
    /**
     * The free-form case of an enclosing [Fallback], decoded: what a value is that no other case admits, also where
     * a check selected a case for it. `null` without one: such a value is then the selected case's own error.
     */
    val freeForm: (() -> CodeBlock)? = null,
    /** The code for such a value, given what the node expected. Ends with a newline. */
    val code: (expected: String) -> CodeBlock,
)

private val Throw = Otherwise(emptyList()) { expected ->
    CodeBlock.of("throw UnionSerializationException(value, %S)\n", expected)
}

/**
 * What the checks of a node look at: the decoded `value`, or a part of it that only selects the case (the case
 * decodes, and the errors carry, the whole `value`): the first element of an array, or a property of an object, below
 * the value or below another part.
 */
private class Subject private constructor(
    val steps: List<Step>,
    /** The variable: `value`, `first`, `firstOfFirst`, `errors`, `firstOfErrors`, `idOfOwner`. */
    val name: String,
    private val label: String?,
    /** What this is an element or a property of. */
    val parent: Subject?,
) {
    sealed interface Step {
        /** An element of an array, or with [ofMap] a value of an object that is a map. */
        data class Element(val ofMap: Boolean = false) : Step
        data class Property(val name: String) : Step
    }

    val isRoot: Boolean get() = steps.isEmpty()

    /** One value: the decoded value, or a property of it; not one of the elements of an array. */
    val isValue: Boolean get() = steps.none { it is Step.Element }

    /** An element of an array that is one value: a check can be made on every element of that array. */
    val isElementOfValue: Boolean get() = steps.lastOrNull() is Step.Element && parent?.isValue == true

    /**
     * The first element of this array, or the first that is not [skipped] (`null`, `empty`): the elements that decide
     * nothing.
     */
    fun next(skipped: String? = null, ofMap: Boolean = false): Subject {
        val element = (if (ofMap) "the first value" else "the first element") + skipped?.let { " that is not $it" }.orEmpty()
        return Subject(
            steps + Step.Element(ofMap),
            if (isRoot) "first" else "firstOf" + name.replaceFirstChar(Char::uppercase),
            if (label == null) element else "$element of $label",
            this,
        )
    }

    /** The property [property] of this object. */
    fun property(property: String): Subject {
        val identifier = property.toCamelCase().filter { it.isLetterOrDigit() && it.code < 128 }
            .let { if (it.isEmpty() || it.first().isDigit()) "property" + it else it }
        val own = if (isRoot) identifier else identifier + "Of" + name.replaceFirstChar(Char::uppercase)
        return Subject(
            steps + Step.Property(property),
            if (own in ReservedNames || !own.isValidParamName()) own + "Property" else own,
            if (label == null) "'$property'" else "'$property' of $label",
            this,
        )
    }

    /** `expected an object`, `expected the first element to be an object`, `expected 'errors' to be an array`. */
    fun expected(what: String): String = if (label == null) "expected $what" else "expected $label to be $what"

    fun expectedKeys(keys: String): String =
        if (label == null) "expected one of the keys $keys" else "expected $label to have one of the keys $keys"

    fun expectedKey(key: String): String =
        if (label == null) "expected the key '$key'" else "expected $label to have the key '$key'"

    fun expectedTag(property: String, tags: String): String =
        if (label == null) "expected '$property' to be one of $tags" else "expected '$property' of $label to be one of $tags"

    companion object {
        val Value: Subject = Subject(emptyList(), "value", null, null)

        /** The names of the generated `deserialize` that a property's variable may not shadow. */
        private val ReservedNames = setOf("value", "json", "decoder", "first", "it", "e", "admitted", "anyAdmits")
    }
}

private class DecisionRenderer(
    val config: RenderConfig,
    val originalClassName: ClassName,
    val className: ClassName,
    val cases: List<Pair<Model.Union.Case, RenderedUnionCase>>,
    val externalTypeNames: Map<ClassName, TypeName>,
    /**
     * The property of the union's declared or inferred discriminator ([UnionDispatch.TaggedCustom]): its tag at the
     * value is the text of any primitive (the tag `1` of an integer property), not only of a string.
     */
    val discriminator: String? = null,
    /**
     * Whether the code is the check of the union ([decisionAdmitsCode]) and not its `deserialize`: a case is asked
     * whether it admits the value where `deserialize` decodes it, and the value is not admitted where it throws.
     */
    val admits: Boolean = false,
) {
    /** What the root does for a value it selects nothing for. */
    private val reject: Otherwise = if (admits) Otherwise(emptyList()) { CodeBlock.of("false\n") } else Throw

    /**
     * [rootKinds]: the kinds the cases read, when the root is not a [ByKind] and they are not every kind: another
     * kind is rejected first, as today's token-kind dispatch does.
     */
    fun deserializeCode(decision: UnionDecision, rootKinds: Set<JsonTokenKind>?): CodeBlock {
        val builder = CodeBlock.builder()
        if (!admits) {
            builder
                .addStatement("val value = decoder.decodeSerializableValue(%T.serializer())", DecisionJsonElementType)
                .addStatement(
                    "val json = requireNotNull(decoder as? %T) { %S }.json",
                    DecisionJsonDecoderType,
                    "Complex unions currently only supported for Json",
                )
        }
        val known = rootKinds?.singleOrNull()
        val guard = rootKinds?.let { kindsGuard(it, Subject.Value, reject) }
        // A root of keys checks the kind in its own `when`; any other root before it.
        val keys = decision.keysRootOrNull()
        if (guard != null && keys == null) {
            builder.add("if (%L) ", guard.condition).add(if (admits) CodeBlock.of("return false\n") else guard.code)
        }
        val expression = expression(decision, known, reject, Subject.Value, guard.takeIf { keys != null })
        scopes.forEach { [scope, name] -> builder.add(scopeFunction(name, scope)) }
        return builder.add("return ").add(expression).build()
    }

    /**
     * The cases that are asked whether they admit the value where a check selects one of them, after the selected one:
     * below the presence of a key, which is no proof of its case, and next to a free-form case, which is taken only
     * when no other case admits the value. `null` where the checks are exact, and the selected case is decoded as it
     * is. A check that is exact narrows them to the cases it can select (a kind, a tag).
     */
    private var asked: List<Int>? = null

    private inline fun <T> asking(cases: List<Int>?, block: () -> T): T {
        val before = asked
        asked = cases
        try {
            return block()
        } finally {
            asked = before
        }
    }

    /** [block] with the cases that are asked narrowed to those [node] can select. */
    private inline fun <T> narrowed(node: UnionDecision, block: () -> T): T {
        val scope = asked ?: return block()
        val selectable = node.candidates().toSet()
        return asking(scope.filter { it in selectable }, block)
    }

    /** The local functions that ask more than [InlineScope] cases, by the cases they ask: one for all that ask them. */
    private val scopes = linkedMapOf<List<Int>, String>()

    private fun scopeName(scope: List<Int>): String = scopes.getOrPut(scope) {
        (if (admits) "anyAdmits" else "admitted") + if (scopes.isEmpty()) "" else "${scopes.size + 1}"
    }

    /**
     * `fun admitted(exact: Boolean): Union? = when { admitsA(value, json, exact) -> A; ...; else -> null }`: the first
     * of [scope] that admits the value, decoded; for the check of the union, whether any does.
     */
    private fun scopeFunction(name: String, scope: List<Int>): CodeBlock =
        if (admits) {
            CodeBlock.builder()
                .add("fun %L(): %T = ", name, com.squareup.kotlinpoet.BOOLEAN)
                .add(scope.map { caseAdmits(it) }.joinToCode(" || "))
                .add("\n")
                .build()
        } else {
            CodeBlock.builder()
                .add("fun %L(exact: %T): %T = ", name, com.squareup.kotlinpoet.BOOLEAN, className.copy(nullable = true))
                .add(whenOf(scope.map { Branch(caseAdmits(it, "exact"), decode(it)) }, CodeBlock.of("null\n")))
                .build()
        }

    /** A case that admits any JSON value, any object, or any array: the fallback of the cases that say more. */
    private fun Model.isFreeFormCase(): Boolean = when (this) {
        is Model.FreeFormJson -> true
        is Model.Reference -> config.resolve(this)?.isFreeFormCase() ?: true
        is Model.Object -> properties.isEmpty() && additionalProperties == Model.Object.AdditionalProperties.Allowed(true)
        is Model.Dictionary -> inner.isFreeFormCase()
        is Model.Collection -> inner.isFreeFormCase()
        else -> false
    }

    /** [case], which a check selected: decoded as it is, or where the check is no proof ([asked]) asked first. */
    private fun chosen(case: Int, otherwise: Otherwise): CodeBlock =
        if (asked != null) ask(listOf(case), pick = case, otherwise) else decode(case)

    /** The branch that rejects a value at [at] of another kind than [kinds]. */
    private fun kindsGuard(kinds: Set<JsonTokenKind>, at: Subject, otherwise: Otherwise): Branch {
        val sorted = kinds.sorted()
        return Branch(
            if (sorted.singleOrNull() == JsonTokenKind.Object) CodeBlock.of("%L !is %T", at.name, DecisionJsonObjectType)
            else CodeBlock.of("!(%L)", kindsCondition(sorted, at)),
            otherwise.code(at.expected(kindNames(sorted))),
        )
    }

    /** The [ByKey] that a root decision starts with: itself, or the decision of a [Fallback] at the root. */
    private fun UnionDecision.keysRootOrNull(): ByKey? = when (this) {
        is ByKey -> this
        is Fallback -> decision.keysRootOrNull()
        else -> null
    }

    /**
     * The expression that decodes `value` by [node], whose checks look at [at] of kind [kind] when known; ends with a
     * newline. [guard]: a first branch of the `when` of the root's [ByKey], or of an element's.
     */
    private fun expression(
        node: UnionDecision,
        kind: JsonTokenKind?,
        otherwise: Otherwise,
        at: Subject,
        guard: Branch? = null,
    ): CodeBlock {
        if (!at.isValue && !rendersCheck(node, kind, at)) return ask(node.candidates(), pick = null, otherwise)
        return when (node) {
            is Case -> chosen(node.case, otherwise)
            is MostSpecific -> select(node.case.case, node.among, otherwise)
            // Cases that read such a value alike: the selected one. Any other cases that admit the same values are
            // asked, the selected one first: they may not admit every value the analysis takes them to share.
            is Ambiguous if rendersCheck(node, kind, at) ->
                if (node.alike) chosen(node.selected, otherwise) else ask(node.candidates(), pick = node.selected, otherwise)
            is ByKind -> byKind(node, otherwise, at)
            is ByTag -> objectOnly(kind, otherwise, at) { byTag(node, otherwise, at) }
            // The presence of a key is no proof of its case: the case is asked first, and then the others.
            is ByKey -> asking(asked ?: node.candidates().filterNot { cases[it].first.model.isFreeFormCase() }) {
                byKey(node, kind, otherwise, at, guard)
            }
            is Fallback if node.fallback.candidates().all { cases[it].first.model.isFreeFormCase() } ->
                freeFormFallback(node, kind, otherwise, at, guard)
            is Fallback -> {
                val fallback = expression(node.fallback, kind, otherwise, at)
                val tags = node.decision as? ByTag
                val untagged = (node.fallback as? Case)?.case
                // A tag no case has, next to one case without a tag: that case when it admits the object (it may
                // declare the property itself), otherwise no case, which the union says with the tags it expects.
                // An object without the property is the case without a tag.
                val unknownTag: ((String) -> CodeBlock)? = if (tags == null || untagged == null || !at.isValue) null else { expected ->
                    whenOf(
                        listOf(
                            Branch(
                                CodeBlock.of("%S !in %L || %L", tags.property, at.name, caseAdmits(untagged)),
                                fallback,
                            )
                        ),
                        otherwise.code(expected),
                    )
                }
                val inner = Otherwise(node.fallback.selectableCases() + otherwise.fallbackCases, unknownTag, otherwise.freeForm) { fallback }
                expression(node.decision, kind, inner, at, guard)
            }
            is ByEnum -> enumCheckOrNull(node, kind, at)?.let {
                if (!at.isValue && node.otherwise != null) byEnumOfEveryElement(node, it, otherwise, at)
                else byEnum(node, it, otherwise, at)
            } ?: ask(node.candidates(), pick = null, otherwise)
            is ByNumberShape if rendersCheck(node, kind, at) -> byNumberShape(node, otherwise, at)
            is ByFormat if rendersCheck(node, kind, at) -> byFormat(node, otherwise, at)
            is ByFirstElement if rendersCheck(node, kind, at) -> byFirstElement(node, otherwise, at)
            is ByProperty if rendersCheck(node, kind, at) -> objectOnly(kind, otherwise, at) { byProperty(node, otherwise, at) }
            is ByNullProperty if rendersCheck(node, kind, at) ->
                objectOnly(kind, otherwise, at) { byNullProperty(node, otherwise, at) }
            is ByNumberShape, is ByFormat, is ByFirstElement, is ByProperty, is ByNullProperty, is Ambiguous ->
                ask(node.candidates(), pick = null, otherwise)
        }
    }

    /**
     * How many checks of a part of the value the node that is being rendered is below (a property, an element): a
     * case that such a check selects among several that read that part alike may not admit the whole value while
     * another does, so they are asked ([select]).
     */
    private var parts = 0

    private inline fun <T> belowPart(block: () -> T): T {
        parts++
        try {
            return block()
        } finally {
            parts--
        }
    }

    /**
     * The case [case], which is selected among [among] because they read the value alike: decoded as it is when the
     * whole value was looked at; below a check of a part of the value, each of them is asked, [case] first.
     */
    private fun select(case: Int, among: List<Int>, otherwise: Otherwise): CodeBlock =
        when {
            parts > 0 && among.any { it != case } -> ask(listOf(case) + among, pick = case, otherwise)
            else -> chosen(case, otherwise)
        }

    /**
     * [node], whose fallback is free-form: it is taken exactly when no other case admits the value. A case that a
     * check of the decision selects is asked first, then the others the decision can select; a value the decision
     * selects no case for is asked of them all the same. A tag no case has is the fallback as it is: a tag selects
     * only its own cases.
     */
    private fun freeFormFallback(node: Fallback, kind: JsonTokenKind?, otherwise: Otherwise, at: Subject, guard: Branch?): CodeBlock {
        val fallback = asking(null) { expression(node.fallback, kind, otherwise, at) }
        if (admits && fallback.toString() == "true\n") return fallback
        val fallbackCases = node.fallback.selectableCases() + otherwise.fallbackCases
        val typed = node.decision.candidates().filterNot { cases[it].first.model.isFreeFormCase() }
        val scope = asked?.let { outer -> outer + typed.filter { it !in outer } } ?: typed
        return asking(scope) { freeFormDecision(node.decision, fallback, fallbackCases, kind, at, guard) }
    }

    private fun freeFormDecision(
        decision: UnionDecision,
        fallback: CodeBlock,
        fallbackCases: List<Int>,
        kind: JsonTokenKind?,
        at: Subject,
        guard: Branch?,
    ): CodeBlock {
        val taken = Otherwise(fallbackCases, freeForm = { fallback }) { fallback }
        val unknownTag: ((String) -> CodeBlock)? = if (decision is ByTag) { _ -> fallback } else null
        val inner = Otherwise(fallbackCases, unknownTag, freeForm = { fallback }) { narrowed(decision) { ask(emptyList(), pick = null, taken) } }
        return expression(decision, kind, inner, at, guard)
    }

    /**
     * Asks each of [candidates] in turn whether it admits the whole value (its generated check, `admitsX`), and then
     * the other cases that are asked there ([asked]), and decodes the first that does, once. No case is decoded to see
     * whether it throws. Several cases are asked twice: first whether they admit the value exactly, as it is written,
     * and then whether they read it at all, so that a value two cases read is the case it is written as (`5` is the
     * integer, also where a lenient string reads it). A value none admits is decoded as [pick], the case the decision
     * selects, so that the error is that case's own, or is the free-form fallback next to one; without a pick it is
     * what [otherwise] does with it.
     */
    private fun ask(candidates: List<Int>, pick: Int?, otherwise: Otherwise): CodeBlock {
        val first = candidates.distinct()
        val scope = asked.orEmpty()
        val rest = scope.filter { it !in first }
        // A case that admits every value is the last one asked.
        val always = first.indexOfFirst { caseAdmits(it).toString() == "true" }
        val last = when {
            always >= 0 -> if (admits) CodeBlock.of("true\n") else decode(first[always])
            pick != null -> otherwise.freeForm?.invoke() ?: if (admits) CodeBlock.of("false\n") else decode(pick)
            else -> otherwise.code("expected a value that one of ${(first + rest).joinToString(", ", "[", "]") { cases[it].second.caseSimpleName }} admits")
        }
        val inline = (if (always < 0) first else first.take(always)).toMutableList()
        var function: String? = null
        if (always < 0 && rest.isNotEmpty()) {
            if (scope.size <= InlineScope) inline += rest else function = scopeName(scope)
        }
        fun branches(exact: String): List<Branch> =
            inline.map { Branch(caseAdmits(it, exact), if (admits) CodeBlock.of("true\n") else decode(it)) }
        if (admits) {
            val orElse = when {
                function == null -> last
                last.toString() == "false\n" -> CodeBlock.of("%L()\n", function)
                else -> CodeBlock.builder().add("%L() || ", function).add(last).build()
            }
            return whenOfDistinct(branches("exact"), orElse)
        }
        val passes = if (inline.size > 1 || function != null) listOf("true", "false") else listOf("false")
        // Asking a case and then decoding it all the same says nothing: its own error is what is reported.
        if (function == null) return whenOfDistinct(passes.flatMap(::branches), last)
        return passes.foldRight(last) { exact, orElse ->
            whenOfDistinct(branches(exact), CodeBlock.builder().add("%L(%L) ?: ", function, exact).add(orElse).build())
        }
    }

    /**
     * Whether [node] is rendered as its check for a value at [at] of [kind] (`null`: not known), not by asking its
     * cases ([ask]). For the value: every node but a [ByEnum] whose enum cases do not read exactly the values it
     * lists ([enumCheckOrNull]), a [ByNumberShape] of another kind than a number, a [ByFormat] of another kind than a
     * string or that selects several cases per format, a [ByFirstElement] that [rendersFirstElement] does not render, a
     * [ByProperty] that [rendersProperty] does not render, and an [Ambiguous]. A [ByFormat] only for the value itself:
     * its check is the check of the case. Below an element also not a check whose branches can select one case among
     * several that admit the element, where the first element then does not decide the array (`["red", "blue"]` next
     * to `Color` items), unless it is made on every element of the value (depth 1): a [ByEnum] or [ByNumberShape] with
     * an `otherwise` whose decisions are cases, a [ByKey] whose shared keys select one case, a [Fallback] to items of
     * any JSON value ([Fallback.primitiveKindsOrNull]). Never a [ByFormat] (whose check would be of the whole array)
     * or a [MostSpecific] (a skipped element, [skipOrNull]).
     */
    fun rendersCheck(node: UnionDecision, kind: JsonTokenKind?, at: Subject): Boolean = when (node) {
        is Case, is ByKind, is ByTag -> true
        is ByKey -> at.isValue || node.selectsApart() || (at.isElementOfValue && node.sharedKeyDecisionsOrNull() != null)
        is MostSpecific -> at.isValue
        is Fallback -> at.isValue ||
            (at.isElementOfValue && (node.primitiveKindsOrNull() != null || node.objectKeysOrNull() != null))
        is ByEnum -> enumCheckOrNull(node, kind, at) != null &&
            (at.isValue || node.otherwise == null || (at.isElementOfValue && node.values.values.all { it is Case }))
        is ByNumberShape -> kind == JsonTokenKind.Number &&
            (at.isValue || node.otherwise == null || (at.isElementOfValue && node.chain().first.all { it.second is Case }))
        is ByFormat ->
            at.isRoot && kind == JsonTokenKind.String && node.formats.values.all { it is Case || it is MostSpecific }
        is ByFirstElement -> kind == node.collectionKind() && rendersFirstElement(node, at)
        is ByProperty -> rendersProperty(node, at)
        // Below an element, an element with another value there would decide nothing, while a later one has `null`.
        is ByNullProperty -> at.isValue
        // Cases that admit the same values: the selected one, or each is asked. Below an element another element
        // may be what tells them apart, unless they read such a value alike ([Ambiguous.alike]).
        is Ambiguous -> at.isValue || node.alike
    }

    /**
     * Whether [node], for an array at [at], is rendered as a check of its first element: every case it names is an
     * array (so that its items are known), its element is rendered as a check at its root, and the element lets each
     * case read every kind of element its items read.
     */
    fun rendersFirstElement(node: ByFirstElement, at: Subject): Boolean {
        val element = at.next(ofMap = node.ofMap)
        val itemKinds = node.itemCases().associateWith { case ->
            modelAtOrNull(case, element)?.jsonTokenKinds(config) ?: return false
        }
        val known = if (node.element is ByKind) null else elementKinds(node, element)?.singleOrNull()
        if (!rendersCheck(node.element, known, element)) return false
        return itemKinds.filterValues { it != AllTokenKinds }.all { [case, kinds] ->
            kinds.all { kind -> case in elementSelection(node, kind, emptyList(), element).cases }
        }
    }

    /**
     * The kinds of first element ([element]) that the items of [node]'s cases read, which a check of another kind
     * rejects first; `null` when its element checks the kind itself or every kind is read.
     */
    private fun elementKinds(node: ByFirstElement, element: Subject): Set<JsonTokenKind>? {
        if (node.element is ByKind) return null
        val kinds = node.itemCases().flatMapTo(mutableSetOf()) { case ->
            modelAtOrNull(case, element)?.jsonTokenKinds(config) ?: AllTokenKinds
        }
        return kinds.takeIf { it != AllTokenKinds }
    }

    /** The selection of a first element ([element]) of [kind] by [node]: nothing for a kind no item reads. */
    fun elementSelection(node: ByFirstElement, kind: JsonTokenKind, fallbackCases: List<Int>, element: Subject): Selection {
        val kinds = elementKinds(node, element)
        if (kinds != null && kind !in kinds) return Selection(emptySet(), nothing = true)
        return node.element.selection(kind, fallbackCases, element, this)
    }

    /**
     * The model of case [case] at [at], unresolved: the case's model itself at the value, the items of an array (the
     * bytes of a `ByteArray`) for an element, the declared property of an object for a property. `null` when the case
     * has no such part.
     */
    private fun modelAtOrNull(case: Int, at: Subject): Model? {
        var model: Model = cases[case].first.model
        at.steps.forEach { step ->
            model = when (step) {
                // A map that is a component is a class around the map (`value class Texts(val values: Map<..>)`).
                is Subject.Step.Element -> when (val collection = model.resolved().let { resolved ->
                    (resolved as? Model.Object)?.takeIf { step.ofMap }?.transparentWrappedValueOrNull()?.resolved() ?: resolved
                }) {
                    is Model.Collection -> collection.inner.takeUnless { step.ofMap }
                    // `ByteArraySerializer()` reads an array of numbers.
                    is Model.ByteArray, is Model.RawResponse -> ByteItem.takeUnless { step.ofMap }
                    is Model.Dictionary -> collection.inner.takeIf { step.ofMap }
                    // A map that is a class of its own: an object of `additionalProperties` only.
                    is Model.Object ->
                        (collection.additionalProperties as? Model.Object.AdditionalProperties.Schema)?.value
                            ?.takeIf { step.ofMap && collection.properties.isEmpty() }
                    else -> null
                }
                is Subject.Step.Property -> (model.resolved() as? Model.Object)?.properties?.get(step.name)?.model
            } ?: return null
        }
        return model
    }

    /**
     * Whether [node], for an object at [at], is rendered as a check of its property: every case it names declares the
     * property, its value is rendered as a check at its root, and the value lets each case read every kind of value
     * its property reads. Below an element only a property every case
     * requires: an element without it would decide nothing, while a later element has it.
     */
    fun rendersProperty(node: ByProperty, at: Subject): Boolean {
        if (!at.isValue && node.absent != null) return false
        val property = at.property(node.property)
        val propertyKinds = node.leafCases().associateWith { case ->
            modelAtOrNull(case, property)?.jsonTokenKinds(config) ?: return false
        }
        val known = if (node.value is ByKind) null else propertyKinds(node, property)?.singleOrNull()
        if (!rendersCheck(node.value, known, property)) return false
        return propertyKinds.filterValues { it != AllTokenKinds }.all { [case, kinds] ->
            kinds.all { kind -> case in propertySelection(node, kind, emptyList(), property).cases }
        }
    }

    /**
     * The kinds of value that the property ([property]) of [node]'s cases reads, which a check of another kind rejects
     * first; `null` when its value checks the kind itself or every kind is read.
     */
    private fun propertyKinds(node: ByProperty, property: Subject): Set<JsonTokenKind>? {
        if (node.value is ByKind) return null
        val kinds = node.leafCases().flatMapTo(mutableSetOf()) { case ->
            modelAtOrNull(case, property)?.jsonTokenKinds(config) ?: AllTokenKinds
        }
        return kinds.takeIf { it != AllTokenKinds }
    }

    /** The selection of a property value ([property]) of [kind] by [node]: nothing for a kind no case reads. */
    fun propertySelection(node: ByProperty, kind: JsonTokenKind, fallbackCases: List<Int>, property: Subject): Selection {
        val kinds = propertyKinds(node, property)
        if (kinds != null && kind !in kinds) return Selection(emptySet(), nothing = true)
        return node.value.selection(kind, fallbackCases, property, this)
    }

    /**
     * A `when` over the property of the object at [at]: an object without it is [ByProperty.absent] (as is one with
     * `null` for it, when no case reads `null` there: an optional property reads it as absent), or what [otherwise]
     * does with the key expected; any other is decided by [ByProperty.value] on the value of the property, whose kind
     * is checked first when the value does not check it itself.
     */
    private fun byProperty(node: ByProperty, otherwise: Otherwise, at: Subject): CodeBlock {
        val property = at.property(node.property)
        val kinds = propertyKinds(node, property)
        val known = kinds?.singleOrNull()
        val guard = kinds?.let { kindsGuard(it, property, otherwise) }
        val decided = belowPart {
            when {
                guard == null -> expression(node.value, known, otherwise, property)
                node.value is ByKey -> expression(node.value, known, otherwise, property, guard)
                else -> whenOf(listOf(guard), expression(node.value, known, otherwise, property))
            }
        }
        val absent = node.absent?.let { belowPart { expression(it, JsonTokenKind.Object, otherwise, at) } }
            ?: otherwise.code(at.expectedKey(node.property))
        val nullIsAbsent = node.absent != null &&
            propertySelection(node, JsonTokenKind.Null, emptyList(), property).cases.isEmpty()
        return CodeBlock.builder()
            .add("when (val %L = %L[%S]) {\n", property.name, at.name, node.property)
            .indent()
            .apply {
                if (nullIsAbsent) add("null, %T -> ", DecisionJsonNullType) else add("null -> ")
            }
            .add(absent)
            .add("else -> ").add(decided)
            .unindent()
            .add("}\n")
            .build()
    }

    /**
     * Whether the property of the object at [at] is `null`: [ByNullProperty.isNull] then, among the cases that read
     * `null` there, and [ByNullProperty.otherwise] for any other value and for an object without the property.
     */
    private fun byNullProperty(node: ByNullProperty, otherwise: Otherwise, at: Subject): CodeBlock {
        // The next property of the same kind of check is a branch of the same `when`.
        val chain = generateSequence(node) { it.otherwise as? ByNullProperty }.toList()
        return belowPart {
            whenOf(
                chain.map {
                    Branch(
                        CodeBlock.of("%L[%S] is %T", at.name, it.property, DecisionJsonNullType),
                        expression(it.isNull, JsonTokenKind.Object, otherwise, at),
                    )
                },
                expression(chain.last().otherwise, JsonTokenKind.Object, otherwise, at),
            )
        }
    }

    /**
     * A `when` over the first element of the array at [at]: an empty array is [ByFirstElement.empty], any other is
     * decided by [ByFirstElement.element] on its first element, whose kind is checked first when the element does not
     * check it itself.
     */
    private fun byFirstElement(node: ByFirstElement, otherwise: Otherwise, at: Subject): CodeBlock {
        val emptyCase = (node.empty as? MostSpecific)?.case?.case
        // Below the value, a [Fallback] element asks its cases ([rendersCheck]).
        (node.element as? Fallback)?.let {
            return everyElementOrFallback(it, emptyCase, otherwise, at.next(ofMap = node.ofMap))
        }
        val skip = skipOrNull(node, at)
        val element = at.next(skip?.description, node.ofMap)
        val elements = elementsOf(element)
        val kinds = elementKinds(node, element)
        val known = kinds?.singleOrNull()
        val guard = kinds?.let { kindsGuard(it, element, otherwise) }
        // A `null` element that decides nothing is skipped: the decision has no branch for it.
        val decision = node.element.let { if (skip?.nulls == true && it is ByKind) it.copy(kinds = it.kinds - UnionDecision.JsonKind.Null) else it }
        if (skip != null) nestedSkipped(node.element)?.let(skippedEmpty::add)
        val decided = when {
            guard == null -> expression(decision, known, otherwise, element)
            decision is ByKey -> expression(decision, known, otherwise, element, guard)
            else -> whenOf(listOf(guard), expression(decision, known, otherwise, element))
        }
        // An array of only elements that decide nothing: every case of an array reads it alike.
        val alike = node.leafCases()
        val none = when {
            !at.isValue && skippedEmpty.any { it === node } -> select(checkNotNull(emptyCase), alike, otherwise)
            skip != null && skip.case != emptyCase && emptyCase != null ->
                whenOf(
                    listOf(Branch(CodeBlock.of("%L.isEmpty()", at.name), select(emptyCase, alike, otherwise))),
                    select(skip.case, alike, otherwise),
                )
            skip != null -> select(skip.case, alike, otherwise)
            else -> expression(node.empty, node.collectionKind(), otherwise, at)
        }
        val firstOf = when {
            skip == null -> CodeBlock.of("%L.firstOrNull()", elements)
            skip.nulls && skip.description == "null" -> CodeBlock.of("%L.firstOrNull { it !is %T }", elements, DecisionJsonNullType)
            else -> CodeBlock.of("%L.firstOrNull { !(%L) }", elements, skip.skippable("it"))
        }
        return CodeBlock.builder()
            .add("when (val %L = %L) {\n", element.name, firstOf)
            .indent()
            .add("null -> ").add(none)
            .add("else -> ").add(decided)
            .unindent()
            .add("}\n")
            .build()
    }

    /** The nested [ByFirstElement]s whose empty array the enclosing one skips: their `null` branch is not reached. */
    private val skippedEmpty = mutableListOf<UnionDecision>()

    /** The [ByFirstElement] of the arrays among the elements that [element] decides. */
    private fun nestedSkipped(element: UnionDecision): ByFirstElement? =
        ((if (element is ByKind) element.kinds[UnionDecision.JsonKind.Array] else element) as? ByFirstElement)
            ?.takeUnless { it.ofMap }

    /**
     * The elements of the array at [at] that decide nothing, when every case reads them alike and selects the same
     * case for an array of only them: `null` where several items are nullable ([MostSpecific] for the null kind), and
     * an inner array of only such elements (empty, at the least) where the items are arrays. `null` when there are none,
     * or when they select different cases.
     */
    private fun skipOrNull(node: ByFirstElement, at: Subject): Skip? {
        val element = node.element
        val nulls = (element as? ByKind)?.kinds?.get(UnionDecision.JsonKind.Null) as? MostSpecific
        val inner = nestedSkipped(element)?.takeIf { rendersCheck(it, JsonTokenKind.Array, at.next(ofMap = node.ofMap)) }
        val innerEmpty = (inner?.empty as? MostSpecific)?.case?.case
        val innerSkip = inner?.let { skipOrNull(it, at.next(ofMap = node.ofMap)) }
        if (inner != null && innerEmpty == null) return null
        val cases = listOfNotNull(nulls?.case?.case, innerEmpty, innerSkip?.case).distinct()
        if (cases.size != 1) return null
        val parts = listOfNotNull<(String) -> CodeBlock>(
            nulls?.let { { name -> CodeBlock.of("%L is %T", name, DecisionJsonNullType) } },
            inner?.let {
                { name ->
                    if (innerSkip == null) CodeBlock.of("%L is %T && %L.isEmpty()", name, DecisionJsonArrayType, name)
                    else CodeBlock.of("%L is %T && %L.all { %L }", name, DecisionJsonArrayType, name, innerSkip.skippable("it"))
                }
            },
        )
        return Skip(
            cases.single(),
            { name -> parts.map { it(name) }.joinToCode(" || ") },
            listOfNotNull(
                nulls?.let { "null" },
                inner?.let { if (innerSkip == null) "empty" else "empty or only ${innerSkip.description}" },
            ).joinToString(" or "),
            nulls = nulls != null,
        )
    }

    /**
     * Items of any JSON value next to items of primitives ([Fallback.primitiveKindsOrNull]): the primitive items when
     * every element is of their kinds, the most specific of those that admit it, any other array the [Fallback.fallback].
     */
    private fun everyElementOrFallback(node: Fallback, emptyCase: Int?, otherwise: Otherwise, element: Subject): CodeBlock {
        val fallback = asking(null) { expression(node.fallback, null, otherwise, element) }
        if (!node.fallback.candidates().all { cases[it].first.model.isFreeFormCase() }) {
            return everyElementBranches(node, emptyCase, otherwise, element, fallback)
        }
        // Items of any JSON value are free-form: taken when no other case admits the array, whatever its elements.
        if (admits && fallback.toString() == "true\n") return fallback
        val typed = node.decision.candidates().filterNot { cases[it].first.model.isFreeFormCase() }
        return asking(asked?.let { outer -> outer + typed.filter { it !in outer } } ?: typed) {
            val taken = Otherwise(otherwise.fallbackCases, freeForm = { fallback }) { fallback }
            everyElementBranches(node, emptyCase, taken, element, ask(emptyList(), pick = null, taken))
        }
    }

    private fun everyElementBranches(
        node: Fallback,
        emptyCase: Int?,
        otherwise: Otherwise,
        element: Subject,
        fallback: CodeBlock,
    ): CodeBlock {
        // Items of a declared object next to items of any object: the declared ones when every element has their key.
        node.objectKeysOrNull()?.let { [case, keys] ->
            val has = keys.map { CodeBlock.of("%S in it", it) }.joinToCode(" || ")
            val all = CodeBlock.of(
                "%L.all { it is %T && %L }",
                elementsOf(element),
                DecisionJsonObjectType,
                if (keys.size == 1) has else CodeBlock.of("(%L)", has),
            )
            return whenOfDistinct(listOf(Branch(all, chosen(case, otherwise))), fallback)
        }
        val groups = checkNotNull(node.primitiveKindsOrNull())
        val branches = mutableListOf<Branch>()
        if (emptyCase != null && emptyCase != groups.keys.first()) {
            branches += Branch(CodeBlock.of("%L.isEmpty()", elementsOf(element)), chosen(emptyCase, otherwise))
        }
        groups.forEach { [case, kinds] ->
            branches += Branch(CodeBlock.of("%L.all { %L }", elementsOf(element), kindsCondition(kinds, "it")), chosen(case, otherwise))
        }
        return whenOfDistinct(branches, fallback)
    }

    /** [whenOf] without the last branches that do what [orElse] does. */
    private fun whenOfDistinct(branches: List<Branch>, orElse: CodeBlock): CodeBlock {
        val distinct = branches.dropLastWhile { it.code.toString() == orElse.toString() }
        return if (distinct.isEmpty()) orElse else whenOf(distinct, orElse)
    }

    /** [condition] on the element `it`, or `null` when case [case]'s items at [at] read `null`. */
    private fun elementCondition(case: Int, at: Subject, condition: CodeBlock): CodeBlock {
        val nullable = modelAtOrNull(case, at)?.jsonTokenKinds(config)?.contains(JsonTokenKind.Null) == true
        return if (nullable) CodeBlock.of("it is %T || %L", DecisionJsonNullType, condition) else condition
    }

    /**
     * How the [ByEnum] [node] compares a value of [kind] with the members of its enum cases, when that is exactly what
     * their serializers read; `null` otherwise. Every case its values select, resolved and followed through nested
     * unions, must be a [Model.Enum] that reads the JSON kind it lists the values under: for strings a plain enum of
     * string members (a mixed or untyped enum is a plain enum too, and reads `"1"` where the analysis lists `1` as a
     * number); for numbers and booleans a typed enum ([typedKind]) of one comparison for all of them. An enum of JSON
     * values ([isJsonPrimitiveEnum]) reads each member as its JSON type: its strings by their content, its numbers by
     * their value whatever the spelling (as a `Double`), its booleans as booleans.
     */
    fun enumCheckOrNull(node: ByEnum, kind: JsonTokenKind?, at: Subject): EnumCheck? {
        val leaves = enumLeavesOrNull(node) ?: return null
        val checks = leaves.map { leaf ->
            val enum = leafModel(leaf, at) as? Model.Enum ?: return null
            val typed = enum.typedKind()
            if (enum.isJsonPrimitiveEnum) when (kind) {
                JsonTokenKind.String -> EnumCheck.String
                JsonTokenKind.Number -> EnumCheck.Double
                JsonTokenKind.Boolean -> EnumCheck.Boolean
                JsonTokenKind.Null, JsonTokenKind.Array, JsonTokenKind.Object, null -> null
            } ?: return null
            else when (kind) {
                JsonTokenKind.String -> EnumCheck.String.takeIf { typed == null && enum.values.all { it is Model.EnumValue.String } }
                JsonTokenKind.Number -> when (typed) {
                    TypedEnumKind.Int, TypedEnumKind.Long -> EnumCheck.Integer
                    TypedEnumKind.Double -> EnumCheck.Double
                    TypedEnumKind.Float -> EnumCheck.Float
                    TypedEnumKind.Boolean, null -> null
                }
                JsonTokenKind.Boolean -> EnumCheck.Boolean.takeIf { typed == TypedEnumKind.Boolean }
                JsonTokenKind.Null, JsonTokenKind.Array, JsonTokenKind.Object, null -> null
            } ?: return null
        }.distinct()
        val check = checks.singleOrNull() ?: return null
        // Two texts of one number (`1` and `1.0`) that select different decisions cannot be told apart by the value.
        val enums = leaves.map { leafModel(it, at) as Model.Enum }
        val literals = node.values.entries.map { [text, decision] -> enumLiteralOrNull(check, text, enums)?.toString() to decision }
        if (literals.any { it.first == null }) return null
        if (literals.groupBy({ it.first }, { it.second }).values.any { it.distinct().size > 1 }) return null
        return check
    }

    /** The cases the values of [node] select; `null` when a value selects another decision. */
    private fun enumLeavesOrNull(node: ByEnum): List<Case>? = node.values.values.flatMap { decision ->
        when (decision) {
            is Case -> listOf(decision)
            is Ambiguous -> decision.cases.map { Case(it) }
            else -> return null
        }
    }.distinct()

    /**
     * The model that [leaf] decodes: its case's model, resolved, and followed through nested unions; below an element,
     * the resolved model of the case's items at that element.
     */
    private fun leafModel(leaf: Case, at: Subject): Model? {
        if (!at.isRoot) return modelAtOrNull(leaf.case, at)?.resolved()
        var model: Model? = cases[leaf.case].first.model.resolved()
        leaf.nested.forEach { index -> model = (model as? Model.Union)?.cases?.getOrNull(index)?.model?.resolved() }
        return model
    }

    private fun Model.resolved(): Model? {
        var model: Model = this
        val seen = mutableSetOf<NamingContext>()
        while (model is Model.Reference) {
            if (!seen.add(model.context)) return null
            model = config.resolve(model) ?: return null
        }
        return model
    }

    /** The Kotlin literal of the member [text] of [enums], as [check] compares it with the value. */
    private fun enumLiteralOrNull(check: EnumCheck, text: String, enums: List<Model.Enum>): CodeBlock? {
        if (check == EnumCheck.String) return CodeBlock.of("%S", text)
        // A string member `"1"` of an enum of JSON values is not the number `1`.
        val member = enums.firstNotNullOfOrNull { enum ->
            enum.values.firstOrNull { it.rawValue == text && it !is Model.EnumValue.String }
                ?: enum.values.firstOrNull { it.rawValue == text }
        } ?: return null
        return when (member) {
            // An integer of an enum of JSON values, which compares numbers by their value.
            is Model.EnumValue.Long if check == EnumCheck.Double -> CodeBlock.of("%L", member.value.toDouble())
            is Model.EnumValue.Int if check == EnumCheck.Integer -> CodeBlock.of("%LL", member.value)
            is Model.EnumValue.Long if check == EnumCheck.Integer -> CodeBlock.of("%LL", member.value)
            is Model.EnumValue.Double if check == EnumCheck.Double -> CodeBlock.of("%L", member.value)
            is Model.EnumValue.Float if check == EnumCheck.Float -> CodeBlock.of("%Lf", member.value)
            is Model.EnumValue.Boolean if check == EnumCheck.Boolean -> CodeBlock.of("%L", member.value)
            else -> null
        }
    }

    /**
     * A `when` over the value as [check] reads it: values that decode alike share a branch, any other value is the
     * decision of [ByEnum.otherwise], or what [otherwise] does with the values expected. Values that decode as any
     * other value does have no branch.
     */
    private fun byEnum(node: ByEnum, check: EnumCheck, otherwise: Otherwise, at: Subject): CodeBlock {
        val kind = check.kind
        val enums = checkNotNull(enumLeavesOrNull(node)).map { leafModel(it, at) as Model.Enum }
        val orElse = node.otherwise?.let { expression(it, kind, otherwise, at) }
            ?: otherwise.code(at.expected("one of ${node.values.keys.joinToString(", ", "[", "]")}"))
        val groups = linkedMapOf<CodeBlock, MutableList<CodeBlock>>()
        node.values.forEach { [text, decision] ->
            val literal = checkNotNull(enumLiteralOrNull(check, text, enums)) { "No member $text" }
            val literals = groups.getOrPut(expression(decision, kind, otherwise, at)) { mutableListOf() }
            if (literals.none { it.toString() == literal.toString() }) literals += literal
        }
        groups.remove(orElse)
        if (groups.isEmpty()) return orElse
        return CodeBlock.builder()
            .add("when (%L) {\n", check.subject(at.name))
            .indent()
            .apply {
                groups.forEach { [code, literals] -> add("%L -> ", literals.joinToCode(", ")).add(code) }
                add("else -> ").add(orElse)
            }
            .unindent()
            .add("}\n")
            .build()
    }

    /**
     * The enum of an element at [at] that is also the [ByEnum.otherwise]'s (`"red"` is a `Color` and a string): each
     * enum case when every element of the array is one of its values (or `null`, where its items are nullable), any
     * other array the decision of the `otherwise` on the element.
     */
    private fun byEnumOfEveryElement(node: ByEnum, check: EnumCheck, otherwise: Otherwise, at: Subject): CodeBlock {
        val enums = checkNotNull(enumLeavesOrNull(node)).map { leafModel(it, at) as Model.Enum }
        val groups = linkedMapOf<Int, MutableList<CodeBlock>>()
        node.values.forEach { [text, decision] ->
            val literal = checkNotNull(enumLiteralOrNull(check, text, enums)) { "No member $text" }
            val literals = groups.getOrPut((decision as Case).case) { mutableListOf() }
            if (literals.none { it.toString() == literal.toString() }) literals += literal
        }
        val branches = groups.map { [case, literals] ->
            val member = CodeBlock.of("%L && %L in setOf(%L)", check.kind.condition("it"), check.subject("it"), literals.joinToCode(", "))
            Branch(CodeBlock.of("%L.all { %L }", elementsOf(at), elementCondition(case, at, member)), chosen(case, otherwise))
        }
        return whenOf(branches, expression(checkNotNull(node.otherwise), check.kind, otherwise, at))
    }

    /** One `when` over the integer ranges of [node] and of the [ByNumberShape]s that are its `otherwise`, in order. */
    private fun byNumberShape(node: ByNumberShape, otherwise: Otherwise, at: Subject): CodeBlock {
        if (!at.isValue && node.otherwise != null) return byNumberShapeOfEveryElement(node, otherwise, at)
        val branches = mutableListOf<Branch>()
        var current: ByNumberShape? = node
        var last: UnionDecision? = null
        while (current != null) {
            val member = when (current.range) {
                UnionDecision.IntegerRange.Int32 -> IntOrNullMember
                UnionDecision.IntegerRange.Int64 -> LongOrNullMember
            }
            branches += Branch(
                CodeBlock.of("%L.%M != null", at.name, member),
                expression(current.integer, JsonTokenKind.Number, otherwise, at),
            )
            last = current.otherwise
            current = last as? ByNumberShape
        }
        val orElse = last?.let { expression(it, JsonTokenKind.Number, otherwise, at) }
            ?: otherwise.code(at.expected("an integer"))
        return whenOf(branches, orElse)
    }

    /**
     * The integer ranges of an element at [at] that the [ByNumberShape.otherwise] admits too (`1` is an integer and a
     * number): the narrowest integer case that every element of the array is in (or `null`, where its items are
     * nullable), any other array the decision of the last `otherwise` on the element.
     */
    private fun byNumberShapeOfEveryElement(node: ByNumberShape, otherwise: Otherwise, at: Subject): CodeBlock {
        val [integers, last] = node.chain()
        val branches = integers.map { [range, decision] ->
            val member = when (range) {
                UnionDecision.IntegerRange.Int32 -> IntOrNullMember
                UnionDecision.IntegerRange.Int64 -> LongOrNullMember
            }
            val case = (decision as Case).case
            val integral = CodeBlock.of("it is %T && !it.isString && it.%M != null", DecisionJsonPrimitiveType, member)
            Branch(CodeBlock.of("%L.all { %L }", elementsOf(at), elementCondition(case, at, integral)), chosen(case, otherwise))
        }
        return whenOf(branches, expression(checkNotNull(last), JsonTokenKind.Number, otherwise, at))
    }

    /**
     * The first format of [node] whose case's serializer parses the string (decision 4 of the design), in nested
     * `try`s: a string that none parses is the decision of [ByFormat.otherwise], or what [otherwise] does with it.
     */
    private fun byFormat(node: ByFormat, otherwise: Otherwise, at: Subject): CodeBlock {
        val names = node.formats.keys.map {
            when (it) {
                UnionDecision.StringFormat.DateTime -> "date-time"
                UnionDecision.StringFormat.Date -> "date"
                UnionDecision.StringFormat.Uuid -> "uuid"
            }
        }
        val orElse = node.otherwise?.let { expression(it, JsonTokenKind.String, otherwise, at) }
            ?: otherwise.code(at.expected("a string of format ${orList(names)}"))
        // The check of a format case is the parser of its serializer: the first whose check admits the string.
        return whenOf(
            node.formats.values.map { decision ->
                val case = (decision as? MostSpecific)?.case?.case ?: (decision as Case).case
                Branch(caseAdmits(case), if (admits) CodeBlock.of("true\n") else decode(case))
            },
            orElse,
        )
    }

    /** Whether the case admits the value, as the serializer `deserialize` decodes it with reads it. */
    private fun caseAdmits(case: Int, exact: String = if (admits) "exact" else "false"): CodeBlock {
        val [model, rendered] = cases[case]
        return unionCaseAdmits(model, rendered, config, originalClassName, className, externalTypeNames, exact)
    }

    private fun decode(case: Int): CodeBlock {
        val [model, rendered] = cases[case]
        if (admits) return CodeBlock.builder().add(caseAdmits(case)).add("\n").build()
        return CodeBlock.builder()
            .add(decodeCaseExpression(model, rendered, config, originalClassName, className, externalTypeNames))
            .add("\n")
            .build()
    }

    private fun byKind(node: ByKind, otherwise: Otherwise, at: Subject): CodeBlock {
        val decisions = node.kinds.entries.map { it.key.tokenKind() to it.value }.sortedBy { it.first }
        // Kinds that select one case directly share a branch.
        val groups = mutableListOf<Pair<List<JsonTokenKind>, UnionDecision>>()
        decisions.forEach { [kind, decision] ->
            val index = groups.indexOfFirst { it.second == decision && decision is Case }
            if (index < 0) groups += listOf(kind) to decision
            else groups[index] = (groups[index].first + kind) to decision
        }
        val branches = groups.map { [kinds, decision] ->
            Branch(kindsCondition(kinds, at), narrowed(decision) { expression(decision, kinds.singleOrNull(), otherwise, at) })
        }
        return whenOf(branches, otherwise.code(at.expected(kindNames(decisions.map { it.first }))))
    }

    private fun objectOnly(kind: JsonTokenKind?, otherwise: Otherwise, at: Subject, inner: () -> CodeBlock): CodeBlock =
        if (kind == JsonTokenKind.Object) inner()
        else whenOf(
            listOf(Branch(CodeBlock.of("%L !is %T", at.name, DecisionJsonObjectType), otherwise.code(at.expected(AnObject)))),
            inner(),
        )

    private fun byTag(node: ByTag, otherwise: Otherwise, at: Subject): CodeBlock {
        val groups = linkedMapOf<UnionDecision, MutableList<String>>()
        node.tags.forEach { [tag, decision] -> groups.getOrPut(decision) { mutableListOf() } += tag }
        val expected = at.expectedTag(node.property, node.tags.keys.joinToString(", ", "[", "]"))
        val tag =
            // The content of the JSON `null` is `null` too, which is no tag.
            if (at.isRoot && node.property == discriminator) {
                CodeBlock.of(
                    "(%L[%S] as? %T)?.takeUnless { it is %T }?.content",
                    at.name, node.property, DecisionJsonPrimitiveType, DecisionJsonNullType,
                )
            }
            else CodeBlock.of("(%L[%S] as? %T)?.takeIf { it.isString }?.content", at.name, node.property, DecisionJsonPrimitiveType)
        return CodeBlock.builder()
            .add("when (%L) {\n", tag)
            .indent()
            .apply {
                groups.forEach { [decision, tags] ->
                    add("%L -> ", tags.map { CodeBlock.of("%S", it) }.joinToCode(", "))
                    add(narrowed(decision) { expression(decision, JsonTokenKind.Object, otherwise, at) })
                }
                add("else -> ").add((otherwise.unknownTag ?: otherwise.code)(expected))
            }
            .unindent()
            .add("}\n")
            .build()
    }

    /**
     * One `when` over the keys of [node] and of the [ByKey]s that are its `otherwise`, in order; an object with none
     * of them is what [otherwise] does with all those keys expected.
     */
    private fun byKey(node: ByKey, kind: JsonTokenKind?, otherwise: Otherwise, at: Subject, guard: Branch?): CodeBlock {
        // Below an element, a key whose case another branch selects too selects it when any element has it.
        val anyElement = if (at.isValue || node.selectsApart()) emptySet() else checkNotNull(node.sharedKeyDecisionsOrNull())
        val branches = mutableListOfNotNull(guard)
        if (kind != JsonTokenKind.Object) {
            branches += Branch(CodeBlock.of("%L !is %T", at.name, DecisionJsonObjectType), otherwise.code(at.expected(AnObject)))
        }
        val expectedKeys = mutableListOf<String>()
        var current: ByKey? = node
        var last: UnionDecision? = null
        while (current != null) {
            val keys = current.keys.entries.toList()
            var index = 0
            while (index < keys.size) {
                val decision = keys[index].value
                // Keys that select one case directly share a branch.
                var end = index + 1
                while (decision is Case && end < keys.size && keys[end].value == decision) end++
                val group = keys.subList(index, end).map { it.key }
                branches += Branch(
                    if (decision in anyElement) {
                        val keys = group.map { CodeBlock.of("%S in it", it) }.joinToCode(" || ")
                        CodeBlock.of(
                            "%L.any { it is %T && %L }",
                            elementsOf(at),
                            DecisionJsonObjectType,
                            if (group.size == 1) keys else CodeBlock.of("(%L)", keys),
                        )
                    } else {
                        group.map { CodeBlock.of("%S in %L", it, at.name) }.joinToCode(" || ")
                    },
                    expression(decision, JsonTokenKind.Object, otherwise, at),
                    isKey = true,
                )
                index = end
            }
            expectedKeys += current.keys.keys
            last = current.otherwise
            current = last as? ByKey
        }
        val orElse = when {
            // No element has a key of a case that reads the others alike: the most specific of those reads them.
            last is MostSpecific && anyElement.isNotEmpty() -> chosen(last.case.case, otherwise)
            last != null -> expression(last, JsonTokenKind.Object, otherwise, at)
            else -> otherwise.code(at.expectedKeys(expectedKeys.distinct().joinToString(", ", "[", "]")))
        }
        // The last keys can select what an object without them selects too (the most specific of several cases).
        val first = branches.size - branches.asReversed().takeWhile { it !== guard && it.isKey && it.code == orElse }.size
        return whenOf(branches.take(first), orElse)
    }

    private fun whenOf(branches: List<Branch>, orElse: CodeBlock): CodeBlock = CodeBlock.builder()
        .add("when {\n")
        .indent()
        .apply {
            branches.forEach { add("%L -> ", it.condition).add(it.code) }
            add("else -> ").add(orElse)
        }
        .unindent()
        .add("}\n")
        .build()

    private fun kindsCondition(kinds: List<JsonTokenKind>, at: Subject): CodeBlock = kindsCondition(kinds, at.name)

    private fun kindsCondition(kinds: List<JsonTokenKind>, name: String): CodeBlock =
        TokenKindBranch(kinds).condition(name)
}

private class Branch(val condition: CodeBlock, val code: CodeBlock, val isKey: Boolean = false)

/** How a [ByEnum] compares the value with the members of its enum cases: the value as their serializers read it. */
private enum class EnumCheck(val kind: JsonTokenKind) {
    String(JsonTokenKind.String),
    Integer(JsonTokenKind.Number),
    Double(JsonTokenKind.Number),
    Float(JsonTokenKind.Number),
    Boolean(JsonTokenKind.Boolean);

    /** The value of the JSON primitive named [name], as the check compares it. */
    fun subject(name: kotlin.String): CodeBlock = when (this) {
        String -> CodeBlock.of("%L.content", name)
        Integer -> CodeBlock.of("%L.%M", name, LongOrNullMember)
        Double -> CodeBlock.of("%L.%M", name, DoubleOrNullMember)
        Float -> CodeBlock.of("%L.%M", name, FloatOrNullMember)
        Boolean -> CodeBlock.of("%L.%M", name, BooleanOrNullMember)
    }
}

private fun <T : Any> mutableListOfNotNull(element: T?): MutableList<T> = listOfNotNull(element).toMutableList()

private const val AnObject = "an object"

/** How many cases are asked in place, at each case a check selects; more are asked by one local function. */
private const val InlineScope = 2

/** The array whose elements are checked one by one, for the element [element] of it. */
private fun elementsOf(element: Subject): String {
    val collection = checkNotNull(element.parent).name
    return if ((element.steps.last() as Subject.Step.Element).ofMap) "$collection.values" else collection
}

/** The kind of the value whose elements [this] looks at: an array, or with [ByFirstElement.ofMap] an object. */
private fun ByFirstElement.collectionKind(): JsonTokenKind = if (ofMap) JsonTokenKind.Object else JsonTokenKind.Array

/**
 * The cases whose items [ByFirstElement.element] decides among: every case of an array, the map cases of a map (its
 * [ByFirstElement.empty] may select a case that is no map).
 */
private fun ByFirstElement.itemCases(): List<Int> = if (ofMap) element.leafCases() else leafCases()

/** `a string or an object`. */
private fun kindNames(kinds: List<JsonTokenKind>): String {
    val names = kinds.distinct().sorted().map {
        when (it) {
            JsonTokenKind.String -> "a string"
            JsonTokenKind.Number -> "a number"
            JsonTokenKind.Boolean -> "a boolean"
            JsonTokenKind.Null -> "null"
            JsonTokenKind.Array -> "an array"
            JsonTokenKind.Object -> "an object"
        }
    }
    return orList(names)
}

/** `a`, `a or b`, `a, b or c`. */
private fun orList(names: List<String>): String =
    if (names.size == 1) names.single() else names.dropLast(1).joinToString(", ") + " or " + names.last()

/**
 * The tree with a decision for every union: unchanged when `toApiTree` built it; for a tree built by hand the unions
 * are decided here, by the same analysis from the models of the tree, and what it reports (cases that admit the same
 * values, a case whose model is not in the tree) is added to the warnings of the tree.
 */
internal fun ApiTree.withComputedUnionDecisions(): ApiTree {
    val reported = linkedMapOf<String, String?>()
    val decided = withMissingUnionDecisions { message, category -> reported[message] = category }
    if (reported.isEmpty()) return decided
    return decided.copy(
        warnings = (warnings + reported.keys).distinct(),
        warningCategories = warningCategories + reported.mapNotNull { [message, category] -> category?.let { message to it } },
    )
}
