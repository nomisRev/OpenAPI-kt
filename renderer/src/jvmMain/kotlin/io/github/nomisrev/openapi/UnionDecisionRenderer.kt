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
import io.github.nomisrev.openapi.UnionDecision.ByProperty
import io.github.nomisrev.openapi.UnionDecision.ByTag
import io.github.nomisrev.openapi.UnionDecision.Case
import io.github.nomisrev.openapi.UnionDecision.Fallback
import io.github.nomisrev.openapi.UnionDecision.MostSpecific

private val DecisionJsonElementType = ClassName("kotlinx.serialization.json", "JsonElement")
private val DecisionJsonDecoderType = ClassName("kotlinx.serialization.json", "JsonDecoder")
private val DecisionJsonObjectType = ClassName("kotlinx.serialization.json", "JsonObject")
private val DecisionJsonPrimitiveType = ClassName("kotlinx.serialization.json", "JsonPrimitive")
private val DecisionIllegalArgumentExceptionType = ClassName("kotlin", "IllegalArgumentException")
private val IntOrNullMember = MemberName("kotlinx.serialization.json", "intOrNull")
private val LongOrNullMember = MemberName("kotlinx.serialization.json", "longOrNull")
private val FloatOrNullMember = MemberName("kotlinx.serialization.json", "floatOrNull")
private val DoubleOrNullMember = MemberName("kotlinx.serialization.json", "doubleOrNull")
private val BooleanOrNullMember = MemberName("kotlinx.serialization.json", "booleanOrNull")

/**
 * The body of a structural union's `deserialize` from its [Model.Union.decision]: checks on the decoded JSON value
 * select one case, which is decoded once with its serializer. `null` (today's code applies) for a union without a
 * decision, for another dispatch, and for a decision that would not let a case read a JSON kind its serializer reads
 * ([routesEveryKindOfEveryCase]).
 *
 * The nodes are checks in a `when`: [ByKind] the kind of the value, [ByTag] the string value of the tag, [ByKey] the
 * presence of keys, [ByEnum] the value itself (the string, or the number or boolean as the enum's serializer reads it),
 * [ByNumberShape] whether the number is an `Int` or a `Long`, [Fallback] the fallback for every value its decision
 * selects nothing for, [Case] and [MostSpecific] the decoding of their case. [ByFormat] decodes the string with the
 * serializer of each format case in turn, and takes the first that parses it (decision 4 of the design). A [ByEnum]
 * whose enum cases do not read exactly the values it lists (see [DecisionRenderer.enumCheckOrNull]), a [ByFormat] that
 * selects more than one case per format, and every other node ([ByFirstElement], [ByProperty], [Ambiguous]) are
 * today's `attemptDeserialize`, narrowed to the cases they can select. A value that the decision selects nothing for
 * is a `UnionSerializationException` that says what was expected.
 */
@Suppress("LongParameterList")
internal fun Model.Union.decisionDeserializeCodeOrNull(
    config: RenderConfig,
    originalClassName: ClassName,
    className: ClassName,
    declarationCases: List<Pair<Model.Union.Case, RenderedUnionCase>>,
    externalTypeNames: Map<ClassName, TypeName>,
): CodeBlock? {
    val decision = decision ?: return null
    if (dispatch != UnionDispatch.Structural) return null
    if (decision.nodes().flatMap { it.caseIndices() }.any { it !in declarationCases.indices }) return null
    // Today an `anyOf` of objects that each but one have a key no other declares reads an object without such keys as
    // that one (`AnyOfUniqueKeyDispatch`): it is tried first where the decision still tries several cases.
    val uniqueKeys = (this as? Model.AnyOf)?.uniqueKeyDispatchAnalysis()
    val withoutUniqueKeys = uniqueKeys?.let { analysis -> cases.indices.singleOrNull { analysis.uniqueKeysFor(cases[it]).isEmpty() } }
    val renderer = DecisionRenderer(config, originalClassName, className, declarationCases, externalTypeNames, withoutUniqueKeys)
    val caseKinds = declarationCases.map { [case, _] -> case.model.jsonTokenKinds(config) }
    val rootKinds = if (decision is ByKind) null else caseKinds.flatMapTo(mutableSetOf()) { it }.takeIf { it != AllTokenKinds }
    if (!routesEveryKindOfEveryCase(decision, caseKinds, rootKinds, ignoreNull = isNullable, renderer::rendersCheck)) return null
    return renderer.deserializeCode(decision, rootKinds)
}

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

/** The cases a decision can select, in [Model.Union.cases] order. */
private fun UnionDecision.selectableCases(): List<Int> =
    nodes().flatMap {
        when (it) {
            is Case -> listOf(it.case)
            is Ambiguous -> it.cases
            else -> emptyList()
        }
    }.distinct().sorted().toList()

// ---------------------------------------------------------------------------------------------------------------------
// The kinds each case reads, against the kinds the decision lets it read.

/**
 * Whether the rendered decision lets each case read every JSON kind its serializer reads ([jsonTokenKinds], which
 * today's token-kind dispatch tries it for): if not, a value that decodes today would select nothing or another case.
 * A case that reads any JSON value is the fallback of the others (`UnionDecisionRules.freeFormFallback`) and need only
 * be selected for what they do not read. The `null` of a nullable union is its own and never reaches the serializer.
 */
private fun routesEveryKindOfEveryCase(
    decision: UnionDecision,
    caseKinds: List<Set<JsonTokenKind>>,
    rootKinds: Set<JsonTokenKind>?,
    ignoreNull: Boolean,
    rendersCheck: (UnionDecision, JsonTokenKind) -> Boolean,
): Boolean = caseKinds.withIndex().filter { it.value != AllTokenKinds }.all { [index, kinds] ->
    kinds.all { kind ->
        (ignoreNull && kind == JsonTokenKind.Null) ||
            (rootKinds != null && kind !in rootKinds) ||
            index in decision.selection(kind, emptyList(), rendersCheck).cases
    }
}

/** The cases a value of [kind] can select, and whether it can select nothing, as the decision is rendered. */
private class Selection(val cases: Set<Int>, val nothing: Boolean)

/**
 * [rendersCheck]: whether a [ByEnum], [ByNumberShape] or [ByFormat] is rendered as its check for a value of the kind,
 * rather than as `attemptDeserialize`.
 */
private fun UnionDecision.selection(
    kind: JsonTokenKind,
    fallbackCases: List<Int>,
    rendersCheck: (UnionDecision, JsonTokenKind) -> Boolean,
): Selection = when (this) {
    is Case -> Selection(setOf(case), nothing = false)
    is MostSpecific -> Selection(setOf(case.case), nothing = false)
    is ByKind -> kinds.entries.firstOrNull { it.key.tokenKind() == kind }?.value?.selection(kind, fallbackCases, rendersCheck)
        ?: Selection(emptySet(), nothing = true)
    is ByTag ->
        if (kind != JsonTokenKind.Object) Selection(emptySet(), nothing = true)
        else Selection(tags.values.flatMapTo(mutableSetOf()) { it.selection(kind, fallbackCases, rendersCheck).cases }, nothing = true)
    is ByKey ->
        if (kind != JsonTokenKind.Object) Selection(emptySet(), nothing = true)
        else {
            val branches = keys.values.map { it.selection(kind, fallbackCases, rendersCheck) } +
                listOf(otherwise?.selection(kind, fallbackCases, rendersCheck) ?: Selection(emptySet(), nothing = true))
            Selection(branches.flatMapTo(mutableSetOf()) { it.cases }, branches.any { it.nothing })
        }
    is Fallback -> {
        val inner = decision.selection(kind, fallbackCases + fallback.selectableCases(), rendersCheck)
        if (!inner.nothing) inner
        else {
            val outer = fallback.selection(kind, fallbackCases, rendersCheck)
            Selection(inner.cases + outer.cases, outer.nothing)
        }
    }
    is ByEnum if rendersCheck(this, kind) -> branchesSelection(values.values + otherwise, kind, fallbackCases, rendersCheck)
    is ByNumberShape if rendersCheck(this, kind) -> branchesSelection(listOf(integer, otherwise), kind, fallbackCases, rendersCheck)
    is ByFormat if rendersCheck(this, kind) -> branchesSelection(formats.values + otherwise, kind, fallbackCases, rendersCheck)
    // `attemptDeserialize` tries each of them, and the cases of the enclosing fallbacks after them.
    else -> Selection((selectableCases() + fallbackCases).toSet(), nothing = false)
}

/** The cases of each branch, and nothing when a branch (a `null` one: none) selects nothing. */
private fun branchesSelection(
    branches: List<UnionDecision?>,
    kind: JsonTokenKind,
    fallbackCases: List<Int>,
    rendersCheck: (UnionDecision, JsonTokenKind) -> Boolean,
): Selection {
    val selections = branches.map { it?.selection(kind, fallbackCases, rendersCheck) ?: Selection(emptySet(), nothing = true) }
    return Selection(selections.flatMapTo(mutableSetOf()) { it.cases }, selections.any { it.nothing })
}

// ---------------------------------------------------------------------------------------------------------------------
// The code.

/** What a node does for a value it selects nothing for: throw, or the fallback of an enclosing [Fallback]. */
private class Otherwise(
    /** The cases of the enclosing fallbacks, tried after its own by a node rendered as `attemptDeserialize`. */
    val fallbackCases: List<Int>,
    /** The code for such a value, given what the node expected. Ends with a newline. */
    val code: (expected: String) -> CodeBlock,
)

private val Throw = Otherwise(emptyList()) { expected ->
    CodeBlock.of("throw UnionSerializationException(value, %S)\n", expected)
}

private class DecisionRenderer(
    val config: RenderConfig,
    val originalClassName: ClassName,
    val className: ClassName,
    val cases: List<Pair<Model.Union.Case, RenderedUnionCase>>,
    val externalTypeNames: Map<ClassName, TypeName>,
    /** A case that `attemptDeserialize` tries before the others it can select. */
    val triedFirst: Int?,
) {
    /**
     * [rootKinds]: the kinds the cases read, when the root is not a [ByKind] and they are not every kind: another
     * kind is rejected first, as today's token-kind dispatch does.
     */
    fun deserializeCode(decision: UnionDecision, rootKinds: Set<JsonTokenKind>?): CodeBlock {
        val builder = CodeBlock.builder()
            .addStatement("val value = decoder.decodeSerializableValue(%T.serializer())", DecisionJsonElementType)
            .addStatement(
                "val json = requireNotNull(decoder as? %T) { %S }.json",
                DecisionJsonDecoderType,
                "Complex unions currently only supported for Json",
            )
        val known = rootKinds?.singleOrNull()
        val guard = rootKinds?.let { kinds ->
            Branch(
                if (known == JsonTokenKind.Object) CodeBlock.of("value !is %T", DecisionJsonObjectType)
                else CodeBlock.of("!(%L)", kindsCondition(kinds.sorted())),
                Throw.code(expectedKinds(kinds.sorted())),
            )
        }
        // A root of keys checks the kind in its own `when`; any other root before it.
        val keys = decision.keysRootOrNull()
        if (guard != null && keys == null) {
            builder.add("if (%L) ", guard.condition).add(guard.code)
        }
        return builder.add("return ").add(expression(decision, known, Throw, guard.takeIf { keys != null })).build()
    }

    /** The [ByKey] that a root decision starts with: itself, or the decision of a [Fallback] at the root. */
    private fun UnionDecision.keysRootOrNull(): ByKey? = when (this) {
        is ByKey -> this
        is Fallback -> decision.keysRootOrNull()
        else -> null
    }

    /**
     * The expression that decodes `value` by [node], whose kind is [kind] when known; ends with a newline. [guard]: a
     * first branch of the `when` of the root's [ByKey].
     */
    private fun expression(node: UnionDecision, kind: JsonTokenKind?, otherwise: Otherwise, guard: Branch? = null): CodeBlock =
        when (node) {
            is Case -> decode(node.case)
            is MostSpecific -> decode(node.case.case)
            is ByKind -> byKind(node, otherwise)
            is ByTag -> objectOnly(kind, otherwise) { byTag(node, otherwise) }
            is ByKey -> byKey(node, kind, otherwise, guard)
            is Fallback -> {
                val fallback = expression(node.fallback, kind, otherwise)
                val inner = Otherwise(node.fallback.selectableCases() + otherwise.fallbackCases) { fallback }
                expression(node.decision, kind, inner, guard)
            }
            is ByEnum -> enumCheckOrNull(node, kind)?.let { byEnum(node, it, otherwise) }
                ?: attempt(node.selectableCases(), otherwise.fallbackCases)
            is ByNumberShape if rendersCheck(node, kind) -> byNumberShape(node, otherwise)
            is ByFormat if rendersCheck(node, kind) -> byFormat(node, otherwise)
            is ByNumberShape, is ByFormat, is ByFirstElement, is ByProperty, is Ambiguous ->
                attempt(node.selectableCases(), otherwise.fallbackCases)
        }

    /**
     * Whether [node] is rendered as its check for a value of [kind] (`null`: not known), not as `attemptDeserialize`:
     * a [ByEnum] whose enum cases read exactly the values it lists ([enumCheckOrNull]), a [ByNumberShape] of a number,
     * and a [ByFormat] of a string that selects one case per format.
     */
    fun rendersCheck(node: UnionDecision, kind: JsonTokenKind?): Boolean = when (node) {
        is ByEnum -> enumCheckOrNull(node, kind) != null
        is ByNumberShape -> kind == JsonTokenKind.Number
        is ByFormat -> kind == JsonTokenKind.String && node.formats.values.all { it is Case || it is MostSpecific }
        else -> false
    }

    /**
     * How the [ByEnum] [node] compares a value of [kind] with the members of its enum cases, when that is exactly what
     * their serializers read; `null` otherwise. Every case its values select, resolved and followed through nested
     * unions, must be a [Model.Enum] that reads the JSON kind it lists the values under: for strings a plain enum of
     * string members (a mixed or untyped enum is a plain enum too, and reads `"1"` where the analysis lists `1` as a
     * number); for numbers and booleans a typed enum ([typedKind]) of one comparison for all of them.
     */
    fun enumCheckOrNull(node: ByEnum, kind: JsonTokenKind?): EnumCheck? {
        val leaves = enumLeavesOrNull(node) ?: return null
        val checks = leaves.map { leaf ->
            val enum = leafModel(leaf) as? Model.Enum ?: return null
            val typed = enum.typedKind()
            when (kind) {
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
        val enums = leaves.map { leafModel(it) as Model.Enum }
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

    /** The model that [leaf] decodes: its case's model, resolved, and followed through nested unions. */
    private fun leafModel(leaf: Case): Model? {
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
        val member = enums.firstNotNullOfOrNull { enum -> enum.values.firstOrNull { it.rawValue == text } } ?: return null
        return when (member) {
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
    private fun byEnum(node: ByEnum, check: EnumCheck, otherwise: Otherwise): CodeBlock {
        val kind = check.kind
        val enums = checkNotNull(enumLeavesOrNull(node)).map { leafModel(it) as Model.Enum }
        val orElse = node.otherwise?.let { expression(it, kind, otherwise) }
            ?: otherwise.code("expected one of ${node.values.keys.joinToString(", ", "[", "]")}")
        val groups = linkedMapOf<CodeBlock, MutableList<CodeBlock>>()
        node.values.forEach { [text, decision] ->
            val literal = checkNotNull(enumLiteralOrNull(check, text, enums)) { "No member $text" }
            val literals = groups.getOrPut(expression(decision, kind, otherwise)) { mutableListOf() }
            if (literals.none { it.toString() == literal.toString() }) literals += literal
        }
        groups.remove(orElse)
        if (groups.isEmpty()) return orElse
        return CodeBlock.builder()
            .add("when (%L) {\n", check.subject())
            .indent()
            .apply {
                groups.forEach { [code, literals] -> add("%L -> ", literals.joinToCode(", ")).add(code) }
                add("else -> ").add(orElse)
            }
            .unindent()
            .add("}\n")
            .build()
    }

    /** One `when` over the integer ranges of [node] and of the [ByNumberShape]s that are its `otherwise`, in order. */
    private fun byNumberShape(node: ByNumberShape, otherwise: Otherwise): CodeBlock {
        val branches = mutableListOf<Branch>()
        var current: ByNumberShape? = node
        var last: UnionDecision? = null
        while (current != null) {
            val member = when (current.range) {
                UnionDecision.IntegerRange.Int32 -> IntOrNullMember
                UnionDecision.IntegerRange.Int64 -> LongOrNullMember
            }
            branches += Branch(CodeBlock.of("value.%M != null", member), expression(current.integer, JsonTokenKind.Number, otherwise))
            last = current.otherwise
            current = last as? ByNumberShape
        }
        val orElse = last?.let { expression(it, JsonTokenKind.Number, otherwise) } ?: otherwise.code("expected an integer")
        return whenOf(branches, orElse)
    }

    /**
     * The first format of [node] whose case's serializer parses the string (decision 4 of the design), in nested
     * `try`s: a string that none parses is the decision of [ByFormat.otherwise], or what [otherwise] does with it.
     */
    private fun byFormat(node: ByFormat, otherwise: Otherwise): CodeBlock {
        val names = node.formats.keys.map {
            when (it) {
                UnionDecision.StringFormat.DateTime -> "date-time"
                UnionDecision.StringFormat.Date -> "date"
                UnionDecision.StringFormat.Uuid -> "uuid"
            }
        }
        val orElse = node.otherwise?.let { expression(it, JsonTokenKind.String, otherwise) }
            ?: otherwise.code("expected a string of format ${orList(names)}")
        return node.formats.values.reversed().fold(orElse) { next, decision ->
            CodeBlock.builder()
                .add("try {\n")
                .indent()
                .add(expression(decision, JsonTokenKind.String, otherwise))
                .unindent()
                .add("} catch (e: %T) {\n", DecisionIllegalArgumentExceptionType)
                .indent()
                .add(next)
                .unindent()
                .add("}\n")
                .build()
        }
    }

    private fun decode(case: Int): CodeBlock {
        val [model, rendered] = cases[case]
        return CodeBlock.builder()
            .add(decodeCaseExpression(model, rendered, config, originalClassName, className, externalTypeNames))
            .add("\n")
            .build()
    }

    /**
     * Today's `attemptDeserialize` over [selectable], in today's order ([triedFirst] first), and then the cases of the
     * enclosing fallbacks.
     */
    private fun attempt(selectable: List<Int>, fallbackCases: List<Int>): CodeBlock {
        val own = selectable.map { cases[it] }.sortedByDeserializationOrder(config)
            .sortedBy { triedFirst == null || it !== cases[triedFirst] }
        val fallbacks = fallbackCases.distinct().filter { it !in selectable }.map { cases[it] }.sortedByDeserializationOrder(config)
        return buildAttemptDeserializeCall(config, originalClassName, className, own + fallbacks, externalTypeNames)
    }

    private fun byKind(node: ByKind, otherwise: Otherwise): CodeBlock {
        val decisions = node.kinds.entries.map { it.key.tokenKind() to it.value }.sortedBy { it.first }
        // Kinds that select one case directly share a branch.
        val groups = mutableListOf<Pair<List<JsonTokenKind>, UnionDecision>>()
        decisions.forEach { [kind, decision] ->
            val index = groups.indexOfFirst { it.second == decision && decision is Case }
            if (index < 0) groups += listOf(kind) to decision
            else groups[index] = (groups[index].first + kind) to decision
        }
        val branches = groups.map { [kinds, decision] ->
            Branch(TokenKindBranch(kinds, emptyList<Unit>()).condition(), expression(decision, kinds.singleOrNull(), otherwise))
        }
        return whenOf(branches, otherwise.code(expectedKinds(decisions.map { it.first })))
    }

    private fun objectOnly(kind: JsonTokenKind?, otherwise: Otherwise, inner: () -> CodeBlock): CodeBlock =
        if (kind == JsonTokenKind.Object) inner()
        else whenOf(
            listOf(Branch(CodeBlock.of("value !is %T", DecisionJsonObjectType), otherwise.code(ExpectedObject))),
            inner(),
        )

    private fun byTag(node: ByTag, otherwise: Otherwise): CodeBlock {
        val groups = linkedMapOf<UnionDecision, MutableList<String>>()
        node.tags.forEach { [tag, decision] -> groups.getOrPut(decision) { mutableListOf() } += tag }
        val expected = "expected '${node.property}' to be one of ${node.tags.keys.joinToString(", ", "[", "]")}"
        return CodeBlock.builder()
            .add(
                "when ((value[%S] as? %T)?.takeIf { it.isString }?.content) {\n",
                node.property,
                DecisionJsonPrimitiveType,
            )
            .indent()
            .apply {
                groups.forEach { [decision, tags] ->
                    add("%L -> ", tags.map { CodeBlock.of("%S", it) }.joinToCode(", "))
                    add(expression(decision, JsonTokenKind.Object, otherwise))
                }
                add("else -> ").add(otherwise.code(expected))
            }
            .unindent()
            .add("}\n")
            .build()
    }

    /**
     * One `when` over the keys of [node] and of the [ByKey]s that are its `otherwise`, in order; an object with none
     * of them is what [otherwise] does with all those keys expected.
     */
    private fun byKey(node: ByKey, kind: JsonTokenKind?, otherwise: Otherwise, guard: Branch?): CodeBlock {
        val branches = mutableListOfNotNull(guard)
        if (kind != JsonTokenKind.Object) {
            branches += Branch(CodeBlock.of("value !is %T", DecisionJsonObjectType), otherwise.code(ExpectedObject))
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
                    group.map { CodeBlock.of("%S in value", it) }.joinToCode(" || "),
                    expression(decision, JsonTokenKind.Object, otherwise),
                    isKey = true,
                )
                index = end
            }
            expectedKeys += current.keys.keys
            last = current.otherwise
            current = last as? ByKey
        }
        val orElse = last?.let { expression(it, JsonTokenKind.Object, otherwise) }
            ?: otherwise.code("expected one of the keys ${expectedKeys.distinct().joinToString(", ", "[", "]")}")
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

    private fun kindsCondition(kinds: List<JsonTokenKind>): CodeBlock =
        TokenKindBranch(kinds, emptyList<Unit>()).condition()
}

private class Branch(val condition: CodeBlock, val code: CodeBlock, val isKey: Boolean = false)

/** How a [ByEnum] compares the value with the members of its enum cases: the value as their serializers read it. */
private enum class EnumCheck(val kind: JsonTokenKind) {
    String(JsonTokenKind.String),
    Integer(JsonTokenKind.Number),
    Double(JsonTokenKind.Number),
    Float(JsonTokenKind.Number),
    Boolean(JsonTokenKind.Boolean);

    fun subject(): CodeBlock = when (this) {
        String -> CodeBlock.of("value.content")
        Integer -> CodeBlock.of("value.%M", LongOrNullMember)
        Double -> CodeBlock.of("value.%M", DoubleOrNullMember)
        Float -> CodeBlock.of("value.%M", FloatOrNullMember)
        Boolean -> CodeBlock.of("value.%M", BooleanOrNullMember)
    }
}

private fun <T : Any> mutableListOfNotNull(element: T?): MutableList<T> = listOfNotNull(element).toMutableList()

private const val ExpectedObject = "expected an object"

/** `expected a string or an object`. */
private fun expectedKinds(kinds: List<JsonTokenKind>): String {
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
    return "expected " + orList(names)
}

/** `a`, `a or b`, `a, b or c`. */
private fun orList(names: List<String>): String =
    if (names.size == 1) names.single() else names.dropLast(1).joinToString(", ") + " or " + names.last()
