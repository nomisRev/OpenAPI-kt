@file:Suppress("TooManyFunctions")

package io.github.nomisrev.openapi

import io.github.nomisrev.openapi.UnionDecision.Ambiguous
import io.github.nomisrev.openapi.UnionDecision.ByEnum
import io.github.nomisrev.openapi.UnionDecision.ByFirstElement
import io.github.nomisrev.openapi.UnionDecision.ByFormat
import io.github.nomisrev.openapi.UnionDecision.ByKey
import io.github.nomisrev.openapi.UnionDecision.ByKind
import io.github.nomisrev.openapi.UnionDecision.ByNullProperty
import io.github.nomisrev.openapi.UnionDecision.ByNumberShape
import io.github.nomisrev.openapi.UnionDecision.ByProperty
import io.github.nomisrev.openapi.UnionDecision.ByTag
import io.github.nomisrev.openapi.UnionDecision.Case
import io.github.nomisrev.openapi.UnionDecision.Fallback
import io.github.nomisrev.openapi.UnionDecision.IntegerRange
import io.github.nomisrev.openapi.UnionDecision.JsonKind
import io.github.nomisrev.openapi.UnionDecision.MostSpecific
import io.github.nomisrev.openapi.UnionDecision.StringFormat
import io.github.nomisrev.openapi.registry.declaredAt
import io.github.nomisrev.openapi.routes.Route
import io.github.nomisrev.openapi.transformers.isTopLevel

/**
 * How many levels of object properties and array items the analysis recurses into below a union's cases. Cases that
 * only differ deeper are [UnionDecision.Ambiguous]: the generated code asks each whether it admits the value.
 */
const val UnionDecisionMaxDepth: Int = 3

/**
 * The tree with a [Model.Union.decision] on every union it contains: the models, and the models of every operation
 * (parameters, path segments, request bodies, responses and their streams). Runs on the finished tree, where every
 * [Model.Reference] resolves to a model of [ApiTree.models] or to a type a model of the tree declares inside
 * ([ModelReferences]), so the decision sees what the generated serializers accept.
 * Each [UnionDecision.Ambiguous] of a decision is reported to [warn], with the category [AmbiguousUnionCategory].
 */
fun ApiTree.withUnionDecisions(warn: (message: String, category: String?) -> Unit): ApiTree =
    withUnionDecisions(reportUnresolved = false, warn)

/**
 * The tree with the decision of every union, for a tree whose unions `toApiTree` did not decide (one built by hand,
 * or changed since): the same analysis, from the models of this tree. Unchanged when every union has a decision.
 * A case that refers to a model that is not in the tree is also reported: nothing is known about the values it admits.
 */
fun ApiTree.withMissingUnionDecisions(warn: (message: String, category: String?) -> Unit): ApiTree =
    if (unions().all { it.decision != null }) this else withUnionDecisions(reportUnresolved = true, warn)

private fun ApiTree.withUnionDecisions(
    reportUnresolved: Boolean,
    warn: (message: String, category: String?) -> Unit,
): ApiTree {
    val analysis = UnionAnalysis(references(), reportUnresolved)
    val decided = mapModels { it.withDecisions(analysis) }
    analysis.warnings.distinct().forEach { warn(it, AmbiguousUnionCategory) }
    return decided
}

/**
 * The decision of this union alone, computed from [named], the models a [Model.Reference] resolves to, by itself or as
 * a type one of them declares inside: for a union that is rendered without the tree it belongs to. Its warnings are
 * not reported.
 */
fun Model.Union.computedDecision(named: Map<NamingContext, Model>): UnionDecision =
    decision ?: UnionAnalysis(ModelReferences(named) { named.values.toList() }, reportUnresolved = false).decide(this)

/** Every union of the tree once, as [withUnionDecisions] sees them: in the models and in the operations. */
fun ApiTree.unions(): List<Model.Union> {
    val unions = linkedSetOf<Model.Union>()
    fun Model.collect() {
        when (this) {
            is Model.Union -> {
                unions += this
                cases.forEach { it.model.collect() }
            }
            is Model.Object -> {
                properties.values.forEach { it.model.collect() }
                (additionalProperties as? Model.Object.AdditionalProperties.Schema)?.value?.collect()
                definitions.forEach { it.collect() }
            }
            is Model.Collection -> inner.collect()
            is Model.Dictionary -> inner.collect()
            is Model.DiscriminatedObject -> {
                abstractProperties.values.forEach { it.model.collect() }
                subtypes.forEach { it.collect() }
            }
            else -> Unit
        }
    }
    val _ = mapModels { it.also { model -> model.collect() } }
    return unions.toList()
}

/** [visit] with each model the tree declares: its models, and those of every operation. Not what they contain. */
fun ApiTree.forEachModel(visit: (Model) -> Unit) {
    val _ = mapModels { it.also(visit) }
}

/** Every node of the decision, depth first. */
fun UnionDecision.nodes(): Sequence<UnionDecision> = sequence {
    yield(this@nodes)
    when (val node = this@nodes) {
        is Case, is Ambiguous -> Unit
        is ByKind -> node.kinds.values.forEach { yieldAll(it.nodes()) }
        is ByTag -> node.tags.values.forEach { yieldAll(it.nodes()) }
        is ByKey -> {
            node.keys.values.forEach { yieldAll(it.nodes()) }
            node.otherwise?.let { yieldAll(it.nodes()) }
        }
        is ByEnum -> {
            node.values.values.forEach { yieldAll(it.nodes()) }
            node.otherwise?.let { yieldAll(it.nodes()) }
        }
        is ByNumberShape -> {
            yieldAll(node.integer.nodes())
            node.otherwise?.let { yieldAll(it.nodes()) }
        }
        is ByFormat -> {
            node.formats.values.forEach { yieldAll(it.nodes()) }
            node.otherwise?.let { yieldAll(it.nodes()) }
        }
        is ByFirstElement -> {
            yieldAll(node.element.nodes())
            yieldAll(node.empty.nodes())
        }
        is ByProperty -> {
            yieldAll(node.value.nodes())
            node.absent?.let { yieldAll(it.nodes()) }
        }
        is ByNullProperty -> {
            yieldAll(node.isNull.nodes())
            yieldAll(node.otherwise.nodes())
        }
        is MostSpecific -> yield(node.case)
        is Fallback -> {
            yieldAll(node.decision.nodes())
            yieldAll(node.fallback.nodes())
        }
    }
}

/** Whether a value of the union can be admitted by several cases that nothing tells apart. */
val UnionDecision.isAmbiguous: Boolean get() = nodes().any { it is Ambiguous }

/**
 * Whether the decision tells a format case from the plain string case by parsing: a malformed value meant for the
 * format case is read as the plain string, which is a warning of [AmbiguousUnionCategory] too.
 */
val UnionDecision.dependsOnFormatParsing: Boolean get() = nodes().any { it is ByFormat && it.otherwise != null }

/** Whether the decision selects a free-form case as the fallback ([UnionDecisionRules.freeFormFallback]). */
val UnionDecision.dependsOnFreeFormFallback: Boolean get() = nodes().any { it is Fallback }

/** Whether the decision selects a case through a case of a nested union ([UnionDecisionRules.flattenNestedUnions]). */
val UnionDecision.dependsOnNestedUnionFlattening: Boolean
    get() = nodes().any { it is Case && it.nested.isNotEmpty() }

/**
 * The two rules of the analysis whose reading is not settled, in one place so that they can be changed, and so that
 * the census can count the unions that depend on them ([dependsOnFreeFormFallback], [dependsOnNestedUnionFlattening]).
 */
object UnionDecisionRules {
    /**
     * A free-form case ([isFreeForm], or [isFreeFormObject] among the object cases) is the fallback of the decision of
     * the other cases: it is selected for every value they select nothing for, without a warning. The decision of the
     * other cases then checks the JSON kind (or, for objects, a key) even when they have one kind, so that it can
     * select nothing. Several free-form cases admit the same values, and are [UnionDecision.Ambiguous].
     */
    internal fun freeFormFallback(decision: UnionDecision?, fallback: UnionDecision): UnionDecision =
        if (decision == null) fallback else Fallback(decision, fallback)

    /**
     * A case that admits any JSON value: free-form JSON other than an object, or a reference to no model of the tree
     * (which the renderer reads as any value).
     */
    internal fun isFreeForm(model: Model): Boolean =
        (model is Model.FreeFormJson && !model.isObject) || model is Model.Reference

    /**
     * An object case that admits any object: an object without properties that allows any, a map of any JSON, or a
     * free-form object ([Model.FreeFormJson.isObject]).
     */
    internal fun isFreeFormObject(model: Model): Boolean = when (model) {
        is Model.FreeFormJson -> model.isObject
        is Model.Object -> model.properties.isEmpty() && model.additionalProperties == Model.Object.AdditionalProperties.Allowed(true)
        is Model.Dictionary -> model.inner is Model.FreeFormJson
        else -> false
    }

    /**
     * A case that is itself a union is replaced by its cases, each of which selects that case
     * ([UnionDecision.Case.nested] says which of its cases), so that the decision looks at their shapes.
     */
    internal fun <C> flattenNestedUnions(union: Model.Union, case: (index: Int, model: Model) -> C): List<C> =
        union.cases.mapIndexed { index, it -> case(index, it.model) }
}

internal fun namedModels(models: List<Model>): Map<NamingContext, Model> = buildMap {
    models.forEach { model ->
        if (model is Model.ContextHolder && model !is Model.Reference) put(model.context, model)
        if (model is Model.DiscriminatedObject) model.subtypes.forEach { put(it.context, it) }
    }
}

/** The model [reference] points at: under its context, or under its schema name in another context. */
internal fun Map<NamingContext, Model>.resolve(reference: Model.Reference): Model? =
    this[reference.context]
        ?: (reference.context.head as? NamingContext.Reference)?.name?.let { name ->
            entries.firstOrNull { [context, _] ->
                (context.head as? NamingContext.Reference)?.name == name && context.nested == reference.context.nested
            }?.value
        }

/**
 * What a [Model.Reference] is: the model of [named] it points at, or the type a model declares inside, which a `$ref`
 * that is a JSON Pointer names by a nested context (`User.Address`, a definition, a type of the body of a response or
 * of a request of an operation, `issues/ref-json-pointer-not-resolved.md`). That type is looked for in [declaring],
 * the models that can declare one: those of the schemas and those of the operations, which are no named models.
 */
internal class ModelReferences(private val named: Map<NamingContext, Model>, declaring: () -> List<Model>) {
    private val declaring by lazy(declaring)
    private val declared = hashMapOf<NamingContext, Model?>()

    /** The named models: what a reference without a nested context can be. */
    val models: Collection<Model> get() = named.values

    /** The model [reference] is, or `null` when the tree declares none at its context. */
    fun resolve(reference: Model.Reference): Model? =
        named.resolve(reference) ?: reference.context.takeIf { it.nested.isNotEmpty() }?.let { context ->
            if (context !in declared) declared[context] = declaring.firstNotNullOfOrNull { it.declaredAt(context) }
            declared[context]
        }
}

/** What each [Model.Reference] of this tree is: a model of the tree, or a type one of its models or operations declares inside. */
internal fun ApiTree.references(): ModelReferences = ModelReferences(namedModels(models)) { buildList { forEachModel(::add) } }

// ---------------------------------------------------------------------------------------------------------------------
// The tree, with every model mapped.

/** The tree with each model it declares replaced by what [transform] gives for it: its models, and those of every operation. */
fun ApiTree.mapModels(transform: (Model) -> Model): ApiTree = copy(
    models = models.map(transform),
    operations = operations.mapValues { [_, route] -> route.mapModels(transform) },
    children = children.map { it.mapModels(transform) },
)

private fun PathNode.mapModels(transform: (Model) -> Model): PathNode = copy(
    segment = segment.mapModels(transform),
    operations = operations.mapValues { [_, route] -> route.mapModels(transform) },
    children = children.map { it.mapModels(transform) },
)

private fun PathSegment.mapModels(transform: (Model) -> Model): PathSegment = when (this) {
    is PathSegment.Parameter -> copy(model = transform(model))
    is PathSegment.OverloadedParameter -> copy(type = transform(type) as Model.Union)
    is PathSegment.Composite -> copy(
        parts = parts.map { part -> if (part is PathSegment.Composite.Part.Param) part.copy(model = transform(part.model)) else part }
    )
    is PathSegment.FixedValue, is PathSegment.Literal -> this
}

private fun Route.mapModels(transform: (Model) -> Model): Route = copy(
    segments = segments.map { it.mapModels(transform) },
    body = body?.let { bodies -> bodies.copy(types = bodies.types.mapValues { [_, body] -> body.mapModels(transform) }) },
    parameters = parameters.map { it.copy(type = transform(it.type)) },
    returns = returns.copy(
        default = returns.default?.mapModels(transform),
        responses = returns.responses.mapValues { [_, it] -> it.mapModels(transform) },
        responseRanges = returns.responseRanges.mapValues { [_, it] -> it.mapModels(transform) },
    ),
)

private fun Route.Body.mapModels(transform: (Model) -> Model): Route.Body = when (this) {
    is Route.Body.SetBody -> copy(type = transform(type))
    is Route.Body.OverloadedBody -> copy(type = transform(type) as Model.Union)
    is Route.Body.FormUrlEncoded -> copy(parameters = parameters.map { it.copy(type = transform(it.type)) })
    is Route.Body.Multipart.Value -> copy(parameters = parameters.map { it.copy(type = transform(it.type)) })
    is Route.Body.Multipart.Ref -> copy(value = transform(value))
    is Route.Body.CallerSet -> this
}

private fun Route.ReturnType.mapModels(transform: (Model) -> Model): Route.ReturnType = copy(
    types = types.mapValues { [_, model] -> transform(model) },
    streams = streams.mapValues { [_, stream] -> stream.mapModels(transform) },
)

/** The model with the decision of every union it contains. A union's decision is of the union as it is declared. */
private fun Model.withDecisions(analysis: UnionAnalysis): Model = when (this) {
    is Model.OneOf -> copy(cases = cases.map { it.copy(model = it.model.withDecisions(analysis)) }, decision = analysis.decide(this))
    is Model.AnyOf -> copy(cases = cases.map { it.copy(model = it.model.withDecisions(analysis)) }, decision = analysis.decide(this))
    is Model.Object -> withDecisions(analysis)
    is Model.Collection -> copy(inner = inner.withDecisions(analysis))
    is Model.Dictionary -> copy(inner = inner.withDecisions(analysis))
    is Model.DiscriminatedObject -> copy(
        abstractProperties = abstractProperties.mapValues { [_, it] -> it.copy(model = it.model.withDecisions(analysis)) },
        subtypes = subtypes.map { it.withDecisions(analysis) },
    )
    else -> this
}

private fun Model.Object.withDecisions(analysis: UnionAnalysis): Model.Object = copy(
    properties = properties.mapValues { [_, it] -> it.copy(model = it.model.withDecisions(analysis)) },
    additionalProperties = when (val additional = additionalProperties) {
        is Model.Object.AdditionalProperties.Schema ->
            Model.Object.AdditionalProperties.Schema(additional.value.withDecisions(analysis))
        is Model.Object.AdditionalProperties.Allowed -> additional
    },
    definitions = definitions.map { it.withDecisions(analysis) },
)

// ---------------------------------------------------------------------------------------------------------------------
// The analysis.

/** What a candidate admits for one JSON kind. */
private sealed interface KindShape {
    /** A string: of [format], or one of [enum], or any string. */
    data class Text(val format: StringFormat?, val enum: List<String>?) : KindShape

    /** A number: an integer of [range], one of [enum], or any number. */
    data class Number(val range: IntegerRange?, val enum: List<String>?) : KindShape

    data class Bool(val enum: List<String>?) : KindShape

    data object Null : KindShape

    data class Array(val item: Model) : KindShape

    /** An object: [model] is an [Model.Object], [Model.Dictionary], [Model.DiscriminatedObject] or `Unit`. */
    data class Object(val model: Model) : KindShape

    /** A union or object that refers to itself, met again while it is resolved: the analysis stops there. */
    data object Cyclic : KindShape
}

/**
 * A case of the union, or what a case declares at a property or for its items, while the analysis looks at it: the
 * case it selects ([leaf], [nested]), its resolved [model], and the references resolved on the way ([path]).
 */
private class Candidate(
    val leaf: Int,
    val nested: List<Int>,
    val model: Model,
    val path: Set<NamingContext>,
    val isNullable: Boolean = model.isNullable,
    /** Whether [model] is a reference or union met again while it is resolved: the analysis stops there. */
    val isCyclic: Boolean = false,
    /**
     * The discriminator property and the tags of this case in the union with a discriminator that it is a case of: an
     * object of it always has the property, with one of the tags, also when the model does not declare it (the case
     * of a native discriminator, whose property is the class discriminator).
     */
    val tag: Pair<String, List<String>>? = null,
) {
    fun case(): Case = Case(leaf, nested)
}

private class Shaped(val candidate: Candidate, val shape: KindShape) {
    val leaf: Int get() = candidate.leaf
}

/**
 * An object candidate: its declared [properties], the ones removed because they told it apart ([stripped]), and the
 * keys the object is known to have because a key only some candidates require was checked ([present]).
 */
private class ObjectCandidate(
    val candidate: Candidate,
    val properties: Map<String, Model.Object.Property>,
    val tags: Map<String, Set<String>>,
    val isFreeForm: Boolean,
    val stripped: List<String> = emptyList(),
    val present: List<String> = emptyList(),
    /** Lower is preferred where nothing tells the candidates apart: `1` for one that admits `null` where others do not. */
    val rank: Int = 0,
) {
    val leaf: Int get() = candidate.leaf
    val required: Set<String> get() = properties.filterValues { it.isRequired }.keys

    fun without(keys: Collection<String>): ObjectCandidate =
        ObjectCandidate(candidate, properties - keys.toSet(), tags - keys.toSet(), isFreeForm, stripped + keys, present, rank)

    /** Without [key], which did not tell it apart: an object known to have it ([isPresent]) or known not to. */
    fun checked(key: String, isPresent: Boolean): ObjectCandidate = ObjectCandidate(
        candidate, properties - key, tags - key, isFreeForm, stripped, if (isPresent) present + key else present, rank,
    )

    fun ranked(rank: Int): ObjectCandidate = ObjectCandidate(candidate, properties, tags, isFreeForm, stripped, present, rank)
}

private val AnyKind = JsonKind.entries.toSet()

/** The reason of cases of one shape: they read every value alike ([Ambiguous.alike]). */
private const val IdenticalShapes = "identical shapes"

private class UnionAnalysis(
    private val references: ModelReferences,
    /** Whether a reference that resolves to no model of [references] is a warning: it is, when the tree may be incomplete. */
    private val reportUnresolved: Boolean = false,
) {
    val warnings: MutableList<String> = mutableListOf()

    /**
     * The discriminator property and the tags of each subtype of a discriminated object whose tag is certain: an
     * object of it always has the property with one of the tags, though its class has no property for it. Not a
     * subtype of a base without a mapping whose tag the schema does not confirm, nor the base's own case.
     */
    private val subtypeTags: Map<NamingContext, Pair<String, Set<String>>> = buildMap {
        references.models.filterIsInstance<Model.DiscriminatedObject>().distinct().forEach { base ->
            val implicit = base.implicitMapping
            base.subtypes.forEach { subtype ->
                val name = (subtype.context.nested.lastOrNull() as? NamingContext.DiscriminatedObjectCase)?.discriminator
                    ?: return@forEach
                if (implicit != null && (name == implicit.default || name in implicit.unchecked)) return@forEach
                if (name == base.defaultCase) return@forEach
                val tags = (base.caseTags[name] ?: listOf(name)).filter { implicit == null || it !in implicit.ambiguousTags }
                if (tags.isNotEmpty()) put(subtype.context, base.discriminator to tags.toSet())
            }
        }
    }

    /** The references of the union being decided that resolve to no model. */
    private val unresolved = linkedSetOf<NamingContext>()
    private val shapeKeys = mutableMapOf<Model, String>()

    fun decide(union: Model.Union): UnionDecision {
        unresolved.clear()
        val decision = when (val dispatch = union.dispatch) {
            is UnionDispatch.NativeDiscriminator -> taggedByDispatch(union, dispatch.propertyName)
            is UnionDispatch.TaggedCustom -> taggedCustom(union, dispatch.propertyName)
            UnionDispatch.Structural -> {
                val path = setOf(union.context)
                decide(
                    union.cases.mapIndexed { index, case -> Candidate(index, emptyList(), case.model, path) },
                    depth = 0,
                    top = true,
                    nullIsTheUnions = union.isNullable,
                )
            }
        }
        report(union, decision)
        if (reportUnresolved) unresolved.forEach { context ->
            warnings += "Union '${union.context.displayName()}': '${context.displayName()}' is not among the models that " +
                "are generated, so nothing is known about the values it admits. Its case is read as one that admits " +
                "any value, and may be selected for a value that another case reads."
        }
        return decision
    }

    /** Today's dispatch by a declared or inferred discriminator already decides by tag, deterministically. */
    private fun taggedByDispatch(union: Model.Union, property: String): UnionDecision {
        val tags = linkedMapOf<String, UnionDecision>()
        union.cases.forEachIndexed { index, case -> case.discriminatorValues.forEach { if (it !in tags) tags[it] = Case(index) } }
        return ByTag(property, tags)
    }

    /**
     * A declared or inferred discriminator whose tags do not each select one case: a tag selects its cases, which are
     * decided among themselves when it has several, and the cases without a tag are decided among themselves for
     * every value that no tag selects. Where every case has tags, an object without the property is one of the cases
     * that do not require it.
     */
    private fun taggedCustom(union: Model.Union, property: String): UnionDecision {
        val path = setOf(union.context)
        fun among(indices: List<Int>): UnionDecision =
            if (indices.size == 1) Case(indices.single())
            else decide(indices.map { Candidate(it, emptyList(), union.cases[it].model, path) }, depth = 0, top = true)
        val byTag = linkedMapOf<String, MutableList<Int>>()
        union.cases.forEachIndexed { index, case ->
            case.discriminatorValues.distinct().forEach { byTag.getOrPut(it) { mutableListOf() } += index }
        }
        val tagged = ByTag(property, byTag.mapValues { [_, indices] -> among(indices) })
        val untagged = union.cases.indices.filter { union.cases[it].discriminatorValues.isEmpty() }
        if (untagged.isNotEmpty()) return Fallback(tagged, among(untagged))
        // A case that has tags but does not require the property (GitHub's check runs: `status` is required of a
        // completed one only) admits an object without it, which no tag selects.
        val optional = union.cases.indices.filter { !requiresProperty(union.cases[it].model, property) }
        return if (optional.isEmpty()) tagged else ByKey(mapOf(property to tagged), among(optional))
    }

    /** Whether [model], a case, requires [property]; `true` when it is not an object whose properties are known. */
    private fun requiresProperty(model: Model, property: String): Boolean {
        var resolved = model
        val seen = mutableSetOf<NamingContext>()
        while (resolved is Model.Reference) {
            if (!seen.add(resolved.context)) return true
            resolved = resolve(resolved) ?: return true
        }
        return (resolved as? Model.Object)?.properties?.get(property)?.isRequired ?: true
    }

    private fun report(union: Model.Union, decision: UnionDecision) {
        val ambiguous = decision.nodes().filterIsInstance<Ambiguous>().distinctBy { it.cases to it.reason }
        ambiguous.forEach { node ->
            val names = node.cases.map { union.cases[it].model.displayName() }
            val labels = node.cases.mapIndexed { position, index ->
                if (names.count { it == names[position] } > 1) "'${names[position]}' (case ${index + 1})"
                else "'${names[position]}'"
            }
            val cases = if (labels.size == 2) labels.joinToString(" and ")
            else labels.dropLast(1).joinToString(", ") + " and " + labels.last()
            val selected = labels[node.cases.indexOf(node.selected)]
            // Where the analysis stopped, it does not know whether they do: the generated code asks each case.
            val admit = if (stopOf(node) != null) "may admit the same values" else "admit the same values"
            val read = "Such a value is read as $selected."
            val advice = if (node.cases in objectCases) " $TellObjectsApart" else ""
            warnings += "Union '${union.context.displayName()}': cases $cases $admit (${node.reason}). $read$advice"
        }
        // A format case and the plain string case both admit a string of the format. Parsing tells them apart, and
        // a malformed value meant for the format case is then the plain string: accepted, with a warning.
        decision.nodes().filterIsInstance<ByFormat>().filter { it.otherwise != null }.distinct().forEach { node ->
            val indices = node.nodes().flatMap {
                when (it) {
                    is Case -> listOf(it.case)
                    is Ambiguous -> it.cases
                    else -> emptyList()
                }
            }.distinct().toList()
            val names = indices.map { union.cases[it].model.displayName() }
            val labels = indices.mapIndexed { position, index ->
                if (names.count { it == names[position] } > 1) "'${names[position]}' (case ${index + 1})"
                else "'${names[position]}'"
            }
            val cases = if (labels.size == 2) labels.joinToString(" and ")
            else labels.dropLast(1).joinToString(", ") + " and " + labels.last()
            val formats = node.formats.keys.map { it.label }
            val parsed = if (formats.size == 1) formats.single() else formats.dropLast(1).joinToString(", ") + " or " + formats.last()
            warnings += "Union '${union.context.displayName()}': cases $cases admit the same values " +
                "(a string is told apart by parsing it as $parsed; one that does not parse is the plain string)."
        }
    }

    private val StringFormat.label: String
        get() = when (this) {
            StringFormat.DateTime -> "date-time"
            StringFormat.Date -> "date"
            StringFormat.Uuid -> "uuid"
        }

    // -----------------------------------------------------------------------------------------------------------------

    private fun decide(
        candidates: List<Candidate>,
        depth: Int,
        top: Boolean = false,
        nullIsTheUnions: Boolean = false,
    ): UnionDecision {
        singleCase(candidates.map { it.leaf }, candidates)?.takeIf { candidates.size > 1 }?.let { return it }
        if (depth > UnionDecisionMaxDepth) {
            return ambiguous(candidates.map { it.leaf }, depthReason, Stop.Depth)
        }
        val resolved = candidates.flatMap { resolveAndFlatten(it, top) }
        singleCase(resolved.map { it.leaf }, resolved)?.let { return it }
        val [free, rest] = resolved.partition { it.isFreeForm() }
        if (free.isEmpty()) return byKind(rest, depth, forceKind = false, nullIsTheUnions)
        val fallback = leafDecision(free.map { it.leaf }, free) { "both admit any JSON value" }
        return UnionDecisionRules.freeFormFallback(
            if (rest.isEmpty()) null else byKind(rest, depth, forceKind = true, nullIsTheUnions),
            fallback,
        )
    }

    /** The cases that nothing tells apart: the first declared of them is selected. */
    private fun ambiguous(cases: List<Int>, reason: String, stop: Stop? = null): Ambiguous =
        leaves(cases).let { Ambiguous(it, reason, selected = it.first(), alike = reason == IdenticalShapes) }.stoppedAt(stop)

    /**
     * Where the analysis stops: below [UnionDecisionMaxDepth] levels, at a model that refers to itself, and at the
     * values of a map that also declares properties, which it does not look at. The cases it could not tell apart
     * there are [Ambiguous], and may not admit the same values; the generated code is not limited by it, it asks each
     * case whether it admits the value.
     */
    private enum class Stop { Depth, Cycle, Values }

    /** Where the analysis stopped for an [Ambiguous], by its cases and reason: what the warning says, and what an enclosing object reports. */
    private val stops = mutableMapOf<Pair<List<Int>, String>, Stop>()

    private fun stopOf(node: Ambiguous): Stop? = stops[node.cases to node.reason]

    private fun Ambiguous.stoppedAt(stop: Stop?): Ambiguous = also { if (stop != null) stops[cases to reason] = stop }

    /** [transform]ed, where the analysis stopped as for the node it was. */
    private fun UnionDecision.mapStopped(transform: (Ambiguous) -> Ambiguous): UnionDecision =
        mapAmbiguous { node -> transform(node).stoppedAt(stopOf(node)) }

    /** The sets of cases that are ambiguous as objects: their warning says how the document can tell them apart. */
    private val objectCases = mutableSetOf<List<Int>>()

    /** One [Case] when every candidate selects one case; with [Case.nested] only when there is one candidate. */
    private fun singleCase(leaves: List<Int>, candidates: List<Candidate>): Case? = when {
        leaves.distinct().size != 1 -> null
        candidates.size == 1 -> candidates.single().case()
        else -> Case(leaves.first())
    }

    private fun leafDecision(leaves: List<Int>, candidates: List<Candidate>, reason: () -> String): UnionDecision =
        singleCase(leaves, candidates) ?: ambiguous(leaves, reason())

    private fun Candidate.isFreeForm(): Boolean = !isCyclic && UnionDecisionRules.isFreeForm(model)

    /**
     * The candidate with its references resolved and its transparent wrappers unwrapped; a union is its cases
     * ([UnionDecisionRules.flattenNestedUnions]), unless it is met again while it is resolved. A reference that
     * resolves to no model of the tree stays a [Model.Reference], which admits any value as the renderer reads it.
     */
    private fun resolveAndFlatten(candidate: Candidate, top: Boolean): List<Candidate> {
        var model = candidate.model
        var path = candidate.path
        var nullable = candidate.isNullable
        while (true) {
            model = when {
                model is Model.Reference -> {
                    val context = model.context
                    if (context in path) {
                        return listOf(Candidate(candidate.leaf, candidate.nested, model, path, nullable, isCyclic = true, tag = candidate.tag))
                    }
                    val target = resolve(model) ?: run {
                        unresolved += context
                        return listOf(Candidate(candidate.leaf, candidate.nested, model, path, nullable, tag = candidate.tag))
                    }
                    path = path + context
                    target
                }
                model is Model.Object && model.transparentValueOrNull() != null -> model.transparentValueOrNull()!!
                else -> break
            }
            nullable = nullable || model.isNullable
        }
        val union = model as? Model.Union
            ?: return listOf(Candidate(candidate.leaf, candidate.nested, model, path, nullable, tag = candidate.tag))
        if (union.context.isTopLevel() && union.context in candidate.path) {
            return listOf(Candidate(candidate.leaf, candidate.nested, union, path, nullable, isCyclic = true, tag = candidate.tag))
        }
        val unionPath = path + union.context
        val discriminator = when (val dispatch = union.dispatch) {
            is UnionDispatch.NativeDiscriminator -> dispatch.propertyName
            is UnionDispatch.TaggedCustom -> dispatch.propertyName
            UnionDispatch.Structural -> null
        }
        return UnionDecisionRules.flattenNestedUnions(union) { index, case ->
            val tags = union.cases[index].discriminatorValues
            Candidate(
                candidate.leaf,
                if (top) candidate.nested + index else candidate.nested,
                case,
                unionPath,
                nullable || case.isNullable,
                tag = discriminator?.takeIf { tags.isNotEmpty() }?.let { it to tags.toList() } ?: candidate.tag,
            )
        }.flatMap { resolveAndFlatten(it, top) }
    }

    private fun resolve(reference: Model.Reference): Model? = references.resolve(reference)

    // -----------------------------------------------------------------------------------------------------------------
    // By the JSON kind.

    private fun byKind(candidates: List<Candidate>, depth: Int, forceKind: Boolean, nullIsTheUnions: Boolean): UnionDecision {
        val byKind = linkedMapOf<JsonKind, MutableList<Shaped>>()
        candidates.forEach { candidate ->
            candidate.shapes().forEach { [kind, shape] ->
                if (!(kind == JsonKind.Null && nullIsTheUnions)) byKind.getOrPut(kind) { mutableListOf() } += Shaped(candidate, shape)
            }
        }
        val decisions = JsonKind.entries.mapNotNull { kind -> byKind[kind]?.let { kind to decideKind(kind, it, depth, mustReject = forceKind) } }.toMap()
        return if (decisions.size == 1 && !forceKind) decisions.values.single() else ByKind(decisions)
    }

    /**
     * [mustReject]: the decision is the inner one of a [Fallback] to a case that admits any JSON value, so it must
     * select nothing for a value that no candidate admits, also when one candidate admits the kind: an object that no
     * candidate has the keys of (see [objects]), a string that is not a member of the enum or does not parse as the
     * format, a number that is not an integer.
     */
    private fun decideKind(kind: JsonKind, shaped: List<Shaped>, depth: Int, mustReject: Boolean): UnionDecision {
        val checked = kind == JsonKind.Object || kind == JsonKind.String || kind == JsonKind.Number || kind == JsonKind.Boolean
        if (!(mustReject && checked) || shaped.any { it.shape == KindShape.Cyclic }) {
            singleCase(shaped.map { it.leaf }, shaped.map { it.candidate })?.let { return it }
        }
        if (shaped.any { it.shape == KindShape.Cyclic }) {
            return ambiguous(shaped.map { it.leaf }, "nothing tells them apart before they refer to themselves", Stop.Cycle)
        }
        return when (kind) {
            JsonKind.Null -> MostSpecific(shaped.first().candidate.case(), leaves(shaped.map { it.leaf }), "null")
            JsonKind.String -> strings(shaped)
            JsonKind.Number -> numbers(shaped, mustReject)
            JsonKind.Boolean -> booleans(shaped)
            JsonKind.Array -> arrays(shaped, depth)
            JsonKind.Object -> checkNotNull(objects(shaped.map { it.objectCandidate() }, depth, mustReject))
        }
    }

    private fun Candidate.shapes(): Map<JsonKind, KindShape> {
        val shapes: Map<JsonKind, KindShape> = if (isCyclic) cyclicKinds(model, path).associateWith { KindShape.Cyclic }
        else when (val model = model) {
            is Model.Primitive.String -> mapOf(JsonKind.String to KindShape.Text(null, null))
            is Model.DateTime -> mapOf(JsonKind.String to KindShape.Text(StringFormat.DateTime, null))
            is Model.Date -> mapOf(JsonKind.String to KindShape.Text(StringFormat.Date, null))
            is Model.Uuid -> mapOf(JsonKind.String to KindShape.Text(StringFormat.Uuid, null))
            is Model.Primitive.Int -> mapOf(JsonKind.Number to KindShape.Number(IntegerRange.Int32, null))
            is Model.Primitive.Long -> mapOf(JsonKind.Number to KindShape.Number(IntegerRange.Int64, null))
            is Model.Primitive.Float, is Model.Primitive.Double -> mapOf(JsonKind.Number to KindShape.Number(null, null))
            is Model.Primitive.Boolean -> mapOf(JsonKind.Boolean to KindShape.Bool(null))
            is Model.Primitive.Unit, is Model.Object, is Model.Dictionary, is Model.DiscriminatedObject ->
                mapOf(JsonKind.Object to KindShape.Object(model))
            is Model.FreeFormJson if model.isObject -> mapOf(JsonKind.Object to KindShape.Object(model))
            // `ByteArraySerializer()` reads an array of numbers.
            is Model.ByteArray, is Model.RawResponse -> mapOf(JsonKind.Array to KindShape.Array(ByteModel))
            is Model.Collection -> mapOf(JsonKind.Array to KindShape.Array(model.inner))
            is Model.Enum -> model.enumShapes()
            // Not met here: free-form candidates (other than objects) are the fallback, and unions are flattened.
            is Model.FreeFormJson, is Model.Reference, is Model.Union -> AnyKind.associateWith { KindShape.Cyclic }
        }
        return if (isNullable) shapes + (JsonKind.Null to KindShape.Null) else shapes
    }

    private fun Model.Enum.enumShapes(): Map<JsonKind, KindShape> {
        val shapes = mutableMapOf<JsonKind, KindShape>()
        val strings = values.filterIsInstance<Model.EnumValue.String>().map { it.value }
        val numbers = values.filter {
            it is Model.EnumValue.Int || it is Model.EnumValue.Long || it is Model.EnumValue.Float || it is Model.EnumValue.Double
        }.map { it.rawValue.orEmpty() }
        val booleans = values.filterIsInstance<Model.EnumValue.Boolean>().map { it.rawValue }
        if (strings.isNotEmpty()) shapes[JsonKind.String] = KindShape.Text(null, strings)
        if (numbers.isNotEmpty()) shapes[JsonKind.Number] = KindShape.Number(null, numbers)
        if (booleans.isNotEmpty()) shapes[JsonKind.Boolean] = KindShape.Bool(booleans)
        if (values.any { it is Model.EnumValue.Null }) shapes[JsonKind.Null] = KindShape.Null
        return shapes
    }

    /** The JSON kinds of a model that is met again while it is resolved: those of its target, or of its cases. */
    private fun cyclicKinds(model: Model, path: Set<NamingContext>): Set<JsonKind> =
        when (val target = (model as? Model.Reference)?.let(::resolve) ?: model) {
            is Model.Union -> target.cases.flatMapTo(mutableSetOf()) { kindsOf(it.model, path) }
            is Model.Reference -> AnyKind
            else -> kindsOf(target.with(isNullable = false), path)
        }

    /** The JSON kinds a model admits, as the renderer's `jsonTokenKinds`: a model met again while resolved adds none. */
    private fun kindsOf(model: Model, resolving: Set<NamingContext>): Set<JsonKind> {
        val kinds: Set<JsonKind> = when (model) {
            is Model.Primitive.String, is Model.Uuid, is Model.Date, is Model.DateTime -> setOf(JsonKind.String)
            is Model.Primitive.Int, is Model.Primitive.Long, is Model.Primitive.Float, is Model.Primitive.Double ->
                setOf(JsonKind.Number)
            is Model.Primitive.Boolean -> setOf(JsonKind.Boolean)
            is Model.Primitive.Unit, is Model.Dictionary, is Model.DiscriminatedObject -> setOf(JsonKind.Object)
            is Model.ByteArray, is Model.RawResponse, is Model.Collection -> setOf(JsonKind.Array)
            is Model.Object -> model.transparentValueOrNull()?.let { kindsOf(it, resolving) } ?: setOf(JsonKind.Object)
            is Model.Enum -> model.enumShapes().keys
            is Model.Union -> {
                val inner = if (model.context.isTopLevel()) resolving + model.context else resolving
                if (model.context.isTopLevel() && model.context in resolving) emptySet()
                else model.cases.flatMapTo(mutableSetOf()) { kindsOf(it.model, inner) }
            }
            is Model.FreeFormJson -> if (model.isObject) setOf(JsonKind.Object) else AnyKind
            is Model.Reference -> when {
                model.context in resolving -> emptySet()
                else -> resolve(model)?.let { kindsOf(it.with(isNullable = false), resolving + model.context) } ?: AnyKind
            }
        }
        return if (model.isNullable) kinds + JsonKind.Null else kinds
    }

    // -----------------------------------------------------------------------------------------------------------------
    // Primitives.

    private fun strings(shaped: List<Shaped>): UnionDecision {
        val texts = shaped.map { it to it.shape as KindShape.Text }
        val enums = texts.filter { it.second.enum != null }
        val formats = texts.filter { it.second.enum == null && it.second.format != null }
        val plain = texts.filter { it.second.enum == null && it.second.format == null }.map { it.first }
        val plainDecision = plain.decisionOrNull { identicalOrNot(it) }
        val formatDecision = if (formats.isEmpty()) plainDecision else ByFormat(
            StringFormat.entries.mapNotNull { format ->
                formats.filter { it.second.format == format }.map { it.first }
                    .decisionOrNull { IdenticalShapes }?.let { format to it }
            }.toMap(),
            plainDecision,
        )
        return if (enums.isEmpty()) checkNotNull(formatDecision)
        else ByEnum(enumValues(enums.map { it.first to it.second.enum.orEmpty() }), formatDecision)
    }

    private fun numbers(shaped: List<Shaped>, mustReject: Boolean): UnionDecision {
        val numbers = shaped.map { it to it.shape as KindShape.Number }
        val enums = numbers.filter { it.second.enum != null }
        val int32 = numbers.filter { it.second.enum == null && it.second.range == IntegerRange.Int32 }.map { it.first }
        val int64 = numbers.filter { it.second.enum == null && it.second.range == IntegerRange.Int64 }.map { it.first }
        val fractional = numbers.filter { it.second.enum == null && it.second.range == null }.map { it.first }
        val groups = listOf(int32, int64, fractional).count { it.isNotEmpty() }
        val number = fractional.decisionOrNull { IdenticalShapes }
        val long = int64.decisionOrNull { IdenticalShapes }
        val int = int32.decisionOrNull { IdenticalShapes }
        val shapes = when {
            // Next to a case that admits any JSON value, a number that is not an integer is that case.
            groups <= 1 && mustReject ->
                number ?: long?.let { ByNumberShape(it, IntegerRange.Int64, null) } ?: int?.let { ByNumberShape(it, IntegerRange.Int32, null) }
            groups <= 1 -> number ?: long ?: int
            else -> {
                val wide = if (long != null && (int != null || number != null)) ByNumberShape(long, IntegerRange.Int64, number) else long ?: number
                if (int != null) ByNumberShape(int, IntegerRange.Int32, wide) else wide
            }
        }
        return if (enums.isEmpty()) shapes!!
        else ByEnum(enumValues(enums.map { it.first to it.second.enum.orEmpty() }), shapes)
    }

    private fun booleans(shaped: List<Shaped>): UnionDecision {
        val booleans = shaped.map { it to it.shape as KindShape.Bool }
        val enums = booleans.filter { it.second.enum != null }
        val plain = booleans.filter { it.second.enum == null }.map { it.first }.decisionOrNull { IdenticalShapes }
        return if (enums.isEmpty()) plain!!
        else ByEnum(enumValues(enums.map { it.first to it.second.enum.orEmpty() }), plain)
    }

    /** Each enum value's case; the values that several cases list are one [Ambiguous] per set of cases. */
    private fun enumValues(enums: List<Pair<Shaped, List<String>>>): Map<String, UnionDecision> {
        val byValue = linkedMapOf<String, MutableList<Shaped>>()
        enums.forEach { [shaped, values] -> values.forEach { byValue.getOrPut(it) { mutableListOf() } += shaped } }
        val shared = byValue.filterValues { cases -> cases.map { it.leaf }.distinct().size > 1 }
            .entries.groupBy({ leaves(it.value.map(Shaped::leaf)) }, { it.key })
            .mapValues { [cases, values] ->
                val listed = values.joinToString { "'$it'" }
                ambiguous(cases, if (values.size == 1) "both list the value $listed" else "both list the values $listed")
            }
        return byValue.mapValues { [_, cases] ->
            singleCase(cases.map { it.leaf }, cases.map { it.candidate }) ?: shared.getValue(leaves(cases.map { it.leaf }))
        }
    }

    private fun List<Shaped>.decisionOrNull(reason: (List<Shaped>) -> String): UnionDecision? =
        if (isEmpty()) null else leafDecision(map { it.leaf }, map { it.candidate }) { reason(this) }

    private fun identicalOrNot(shaped: List<Shaped>): String =
        if (shaped.map { shapeKey(it.candidate.model) }.distinct().size == 1) IdenticalShapes
        else "nothing tells them apart"

    // -----------------------------------------------------------------------------------------------------------------
    // Arrays.

    /** Whether the candidate's model is a union, also through references and wrappers. */
    private fun Candidate.isUnion(): Boolean {
        var model: Model = model
        val seen = path.toMutableSet()
        while (true) {
            model = when {
                model is Model.Reference -> if (!seen.add(model.context)) return false else resolve(model) ?: return false
                model is Model.Object && model.transparentValueOrNull() != null -> model.transparentValueOrNull()!!
                else -> return model is Model.Union
            }
        }
    }

    private fun arrays(shaped: List<Shaped>, depth: Int): UnionDecision {
        val items = shaped.map { Candidate(it.leaf, emptyList(), (it.shape as KindShape.Array).item, it.candidate.path) }
        // Items that are a union are compared member by member: `Pet` reads an object as `Pet | String` does, but
        // `Pet[]` does not read what `(Pet | String)[]` does. Such cases are not alike for the whole array.
        val unions = items.any { it.isUnion() }
        val element = decide(items, depth + 1)
            .mapStopped { it.copy(reason = "their items: ${it.reason}", alike = it.alike && !unions) }
        return ByFirstElement(element, MostSpecific(shaped.first().candidate.case(), leaves(shaped.map { it.leaf }), "an empty array"))
    }

    // -----------------------------------------------------------------------------------------------------------------
    // Objects.

    private fun Shaped.objectCandidate(): ObjectCandidate = when (val model = (shape as KindShape.Object).model) {
        is Model.Object -> {
            val tags = model.properties
                .mapNotNull { [name, property] -> property.model.tagValuesOrNull(candidate.path)?.let { name to it } }
                .toMap()
            // The discriminator of the union this is a case of, or of the base this is a subtype of, when the model
            // does not declare it.
            val tag = (candidate.tag ?: subtypeTags[model.context]?.let { it.first to it.second.toList() })
                ?.takeIf { it.first !in model.properties }
            ObjectCandidate(
                candidate,
                if (tag == null) model.properties else model.properties + (tag.first to Model.Object.Property(TagModel, isRequired = true)),
                if (tag == null) tags else tags + (tag.first to tag.second.toSet()),
                isFreeForm = UnionDecisionRules.isFreeFormObject(model),
            )
        }
        is Model.Dictionary, is Model.FreeFormJson ->
            ObjectCandidate(candidate, emptyMap(), emptyMap(), isFreeForm = UnionDecisionRules.isFreeFormObject(model))
        is Model.DiscriminatedObject -> {
            val properties = linkedMapOf<String, Model.Object.Property>()
            properties[model.discriminator] = Model.Object.Property(TagModel, isRequired = true)
            properties.putAll(model.abstractProperties)
            model.subtypes.forEach { subtype ->
                subtype.properties.forEach { [name, property] ->
                    if (name !in properties) properties[name] = property.copy(isRequired = false)
                }
            }
            val tags = if (model.implicitMapping != null || model.defaultCase != null) emptyMap() else mapOf(
                model.discriminator to model.subtypes.flatMapTo(mutableSetOf()) { subtype ->
                    val name = (subtype.context.nested.lastOrNull() as? NamingContext.DiscriminatedObjectCase)?.discriminator
                    model.caseTags[name] ?: listOfNotNull(name)
                }
            )
            ObjectCandidate(candidate, properties, tags, isFreeForm = false)
        }
        else -> ObjectCandidate(candidate, emptyMap(), emptyMap(), isFreeForm = false)
    }

    /** The values of an enum property (a tag), or `null` for any other property. */
    private fun Model.tagValuesOrNull(path: Set<NamingContext>): Set<String>? {
        var model: Model = this
        val seen = path.toMutableSet()
        while (model is Model.Reference) {
            if (!seen.add(model.context)) return null
            model = resolve(model) ?: return null
        }
        return (model as? Model.Enum)?.values?.filterIsInstance<Model.EnumValue.String>()?.mapTo(mutableSetOf()) { it.value }
            ?.takeIf { it.isNotEmpty() && it.size == model.values.size }
    }

    /**
     * Decides among object candidates, in this order: a free-form object is the fallback of the others; a tag, of
     * strings ([byTag]) or of other values ([byEnumProperty]); a key
     * only one case declares (required, then optional); the value of a property every case declares; a key every case
     * declares and only some require (see [byRequired]); a property only some cases admit `null` for
     * (see [byNullProperty]). [mustReject]: the
     * decision is the inner one of a [Fallback], so it must select nothing for an object that no candidate has the keys
     * of, rather than always select its last candidate.
     */
    private fun objects(candidates: List<ObjectCandidate>, depth: Int, mustReject: Boolean): UnionDecision? {
        if (candidates.isEmpty()) return null
        val leaves = candidates.map { it.leaf }
        if (leaves.distinct().size == 1) {
            val single = singleCase(leaves, candidates.map { it.candidate })!!
            return if (mustReject) candidates.first().selectingKeysOrNull(single) ?: single else single
        }
        val [free, rest] = candidates.partition { it.isFreeForm }
        if (free.isNotEmpty()) {
            val fallback = leafDecision(free.map { it.leaf }, free.map { it.candidate }) { "both admit any object" }
            return UnionDecisionRules.freeFormFallback(objects(rest, depth, mustReject = true), fallback)
        }
        return byTag(candidates)
            ?: byEnumProperty(candidates, depth)
            ?: byKey(candidates, depth, mustReject)
            ?: byProperty(candidates, depth, mustReject)
    }

    /**
     * By a property that every candidate requires as an enum, whose every value is one candidate's: a tag that is no
     * string (`success: [true]` next to `success: [false]`, `version: [1]` next to `version: [2]`), which [byTag]
     * does not read. Before the keys only one candidate declares: every object has the property, while such a key is
     * optional, and an object may carry the key of another candidate as `null`.
     */
    private fun byEnumProperty(candidates: List<ObjectCandidate>, depth: Int): UnionDecision? {
        val shared = candidates.first().properties.keys.filter { name ->
            candidates.all { candidate ->
                val property = candidate.properties[name]
                property != null && property.isRequired && property.model.isEnum(candidate.candidate.path)
            }
        }
        for (name in shared) {
            val value = decide(
                candidates.map { Candidate(it.leaf, emptyList(), it.properties.getValue(name).model, it.candidate.path) },
                depth + 1,
            )
            if (value.nodes().none { it is Ambiguous || it is MostSpecific }) return ByProperty(name, value, absent = null)
        }
        return null
    }

    /** Whether the model is an enum, also through references; not one that admits `null`. */
    private fun Model.isEnum(path: Set<NamingContext>): Boolean {
        var model: Model = this
        val seen = path.toMutableSet()
        while (model is Model.Reference) {
            if (model.isNullable || !seen.add(model.context)) return false
            model = resolve(model) ?: return false
        }
        return model is Model.Enum && !model.isNullable
    }

    /** For a single candidate that must reject other objects: its keys, a required one or else every declared one. */
    private fun ObjectCandidate.selectingKeysOrNull(case: Case): UnionDecision? {
        val keys = required.take(1).ifEmpty { properties.keys }
        return if (keys.isEmpty()) null else ByKey(keys.associateWith { case }, otherwise = null)
    }

    private fun byTag(candidates: List<ObjectCandidate>): UnionDecision? {
        val property = candidates.first().properties.keys.firstOrNull { name ->
            candidates.all { name in it.required && it.tags[name] != null } &&
                candidates.flatMap { it.tags.getValue(name) }.let { it.size == it.toSet().size }
        } ?: return null
        val tags = linkedMapOf<String, UnionDecision>()
        candidates.forEach { candidate -> candidate.tags.getValue(property).forEach { tags[it] = candidate.candidate.case() } }
        return ByTag(property, tags)
    }

    /**
     * By keys: a key that some of the candidates require and no other declares selects those (decided further among
     * them), and then a key that one candidate declares as optional and no other declares selects it. An object with
     * none of these keys is one of the others, or one of the optional ones without its keys.
     */
    private fun byKey(candidates: List<ObjectCandidate>, depth: Int, mustReject: Boolean): UnionDecision? {
        val keys = linkedMapOf<String, UnionDecision>()
        val grouped = mutableSetOf<ObjectCandidate>()
        candidates.flatMap { it.properties.keys }.distinct().forEach { key ->
            val group = candidates.filter { key in it.required }
            val selects = group.isNotEmpty() && group.size < candidates.size && group.none { it in grouped } &&
                candidates.none { it !in group && key in it.properties }
            if (selects) {
                keys[key] = checkNotNull(objects(group, depth, mustReject = false))
                grouped += group
            }
        }
        val rest = candidates.filter { it !in grouped }
        val unique = rest.associateWith { candidate ->
            candidate.properties.keys - candidates.filter { it !== candidate }.flatMapTo(mutableSetOf()) { it.properties.keys }
        }
        val byOptional = rest.filter { unique.getValue(it).isNotEmpty() }
        byOptional.forEach { candidate -> unique.getValue(candidate).forEach { keys[it] = candidate.candidate.case() } }
        if (keys.isEmpty()) return null
        val otherwise = rest.filter { it !in byOptional } + byOptional.map { it.without(unique.getValue(it)) }
        return ByKey(keys, objects(otherwise, depth, mustReject))
    }

    private fun byProperty(candidates: List<ObjectCandidate>, depth: Int, mustReject: Boolean): UnionDecision {
        val shared = candidates.first().properties.keys.filter { name -> candidates.all { name in it.properties } }
        val limits = mutableListOf<Pair<Stop, String>>()
        // The first property that tells the candidates apart. One that every candidate requires and whose every value
        // is one candidate's is preferred to an earlier one that leaves some values to the most specific candidate
        // (`null`, where two candidates admit it): the candidates may differ in the later one for exactly those.
        var first: Pair<String, UnionDecision>? = null
        for (name in shared) {
            val models = candidates.map { it.properties.getValue(name).model }
            if (models.map(::shapeKey).distinct().size == 1) continue
            val value = decide(
                candidates.map { Candidate(it.leaf, emptyList(), it.properties.getValue(name).model, it.candidate.path) },
                depth + 1,
            )
            val ambiguous = value.nodes().filterIsInstance<Ambiguous>().toList()
            if (ambiguous.isEmpty()) {
                val exact = candidates.all { it.properties.getValue(name).isRequired } && value.nodes().none { it is MostSpecific }
                if (exact) return ByProperty(name, value, absent = null)
                if (first == null) first = name to value
            }
            ambiguous.mapNotNullTo(limits) { node -> stopOf(node)?.let { it to name } }
        }
        first?.let { [name, value] ->
            val absent = candidates.filter { !it.properties.getValue(name).isRequired }.map { it.without(listOf(name)) }
            return ByProperty(name, value, objects(absent, depth, mustReject))
        }
        return byRequired(candidates, depth, mustReject)
            ?: byNullProperty(candidates, depth, mustReject)
            ?: terminal(candidates, limits, depth)
    }

    /**
     * By a property that every candidate declares and only some admit `null` for, when nothing else tells them apart:
     * an object with `null` there is one of those, and any other object is decided among all of them without the
     * property, where the candidates that do not admit `null` are preferred (they are the more specific ones). One property at a
     * time; the decisions below it apply the next.
     */
    private fun byNullProperty(candidates: List<ObjectCandidate>, depth: Int, mustReject: Boolean): UnionDecision? {
        val shared = candidates.first().properties.keys.filter { name -> candidates.all { name in it.properties } }
        for (name in shared) {
            val [nullable, strict] = candidates.partition { it.admitsNull(name) }
            if (nullable.isEmpty() || strict.isEmpty()) continue
            val isNull = checkNotNull(objects(nullable.map { it.checked(name, isPresent = true) }, depth, mustReject))
            val otherwise = checkNotNull(
                objects(candidates.map { it.checked(name, isPresent = true).ranked(if (it in nullable) 1 else it.rank) }, depth, mustReject)
            )
            return ByNullProperty(name, isNull, otherwise)
        }
        return null
    }

    /** Whether the candidate reads `null` at [name]: a nullable property, or one that is not required. */
    private fun ObjectCandidate.admitsNull(name: String): Boolean {
        val property = properties.getValue(name)
        if (!property.isRequired) return true
        return resolveAndFlatten(Candidate(leaf, emptyList(), property.model, candidate.path), top = false)
            .any { it.isFreeForm() || JsonKind.Null in it.shapes() }
    }

    /**
     * By a key that every candidate declares, that some require and some do not, when nothing else tells them apart:
     * an object without it is one of the candidates that do not require it, and an object with it is decided among
     * all of them without the key. One key at a time; the decisions below it apply the next. Not for candidates that
     * all had a key that told them apart removed: [terminal] selects the most specific of those without a warning.
     */
    private fun byRequired(candidates: List<ObjectCandidate>, depth: Int, mustReject: Boolean): UnionDecision? {
        if (candidates.all { it.stripped.isNotEmpty() }) return null
        val key = candidates.first().properties.keys.firstOrNull { name ->
            candidates.all { name in it.properties } &&
                candidates.any { name in it.required } && candidates.any { name !in it.required }
        } ?: return null
        val present = checkNotNull(objects(candidates.map { it.checked(key, isPresent = true) }, depth, mustReject = false))
        val absent = candidates.filter { key !in it.required }.map { it.checked(key, isPresent = false) }
        return ByKey(mapOf(key to present), objects(absent, depth, mustReject))
    }

    /**
     * Nothing tells the candidates apart: the preferred one ([ObjectCandidate.rank]), and of those the first declared,
     * is selected, with a warning.
     */
    private fun terminal(candidates: List<ObjectCandidate>, limits: List<Pair<Stop, String>>, depth: Int): UnionDecision {
        val leaves = leaves(candidates.map { it.leaf })
        objectCases += leaves
        fun List<ObjectCandidate>.preferred(): Int = minWith(compareBy({ it.rank }, { it.leaf })).leaf
        @Suppress("FunctionName")
        fun Ambiguous(
            cases: List<Int>,
            reason: String,
            stop: Stop? = null,
            among: List<ObjectCandidate> = candidates,
            alike: Boolean = false,
        ): Ambiguous = UnionDecision.Ambiguous(cases, reason, among.preferred(), alike).stoppedAt(stop)
        limits.firstOrNull { it.first == Stop.Cycle }?.let { [_, name] ->
            return Ambiguous(leaves, "nothing tells them apart before the cycle through '$name'", Stop.Cycle)
        }
        if (limits.any { it.first == Stop.Depth }) return Ambiguous(leaves, depthReason, Stop.Depth)
        limits.firstOrNull { it.first == Stop.Values }?.let { [_, name] ->
            return Ambiguous(leaves, "nothing tells them apart but the values of the map '$name', which are not looked at", Stop.Values)
        }
        if (candidates.map { it.valuesKey() }.distinct().size > 1) {
            return byFirstValue(candidates, depth)
                ?: Ambiguous(leaves, "nothing tells them apart but the values of the map, which are not looked at", Stop.Values)
        }
        val [stripped, declared] = candidates.partition { it.stripped.isNotEmpty() }
        return when {
            declared.isEmpty() -> MostSpecific(
                candidates.first().candidate.case(),
                leaves,
                "an object without " + stripped.flatMap { it.stripped }.distinct().joinToString(" or ") { "'$it'" },
            )
            stripped.isNotEmpty() -> Ambiguous(leaves, plusOptionalReason(stripped, declared), among = declared, alike = true)
            candidates.map { shapeKey(it.candidate.model) }.distinct().size == 1 ->
                Ambiguous(leaves, IdenticalShapes, alike = true)
            else -> {
                val present = candidates.flatMap { it.present }.distinct()
                if (present.isEmpty()) Ambiguous(leaves, "no key or property tells them apart")
                else Ambiguous(leaves, "no key or property tells apart an object with " + present.joinToString(" and ") { "'$it'" })
            }
        }
    }

    /**
     * By the first value of the object, where the candidates are maps whose values differ, as [arrays] by the first
     * element: the values decide among the maps, and an object without values is the first declared candidate, which every
     * candidate reads. A candidate that is no map is an object none of whose properties is left to look at (they are
     * all optional, and a key of it was checked before): it reads no other key, so an object with a value is a map.
     * `null` when a map also declares properties, whose values are not the map's.
     */
    private fun byFirstValue(candidates: List<ObjectCandidate>, depth: Int): UnionDecision? {
        val maps = candidates.mapNotNull { candidate -> candidate.mapValuesOrNull()?.let { candidate to it } }
        val others = candidates.filter { other -> maps.none { it.first === other } }
        if (maps.isEmpty() || candidates.any { it.valuesKey() != null && it.mapValuesOrNull() == null }) return null
        if (others.any { it.properties.isNotEmpty() || it.present.isNotEmpty() || it.candidate.model !is Model.Object }) return null
        val values = maps.map { [candidate, value] -> Candidate(candidate.leaf, emptyList(), value, candidate.candidate.path) }
        val unions = values.any { it.isUnion() }
        val element = decide(values, depth + 1)
            .mapStopped { it.copy(reason = "their values: ${it.reason}", alike = it.alike && !unions) }
        val first = candidates.minBy { it.leaf }.candidate.case()
        val empty = MostSpecific(first, leaves(candidates.map { it.leaf }), "an empty object")
        return ByFirstElement(element, empty, ofMap = true)
    }

    /** The model of the values of a candidate that is a map and declares no properties, or `null`. */
    private fun ObjectCandidate.mapValuesOrNull(): Model? = when (val model = candidate.model) {
        is Model.Dictionary -> model.inner
        is Model.Object -> (model.additionalProperties as? Model.Object.AdditionalProperties.Schema)?.value
            ?.takeIf { model.properties.isEmpty() }
        else -> null
    }

    /** The shape of the values of a map candidate (its `additionalProperties` schema), which no rule looks at. */
    private fun ObjectCandidate.valuesKey(): String? = when (val model = candidate.model) {
        is Model.Dictionary -> shapeKey(model.inner)
        is Model.Object -> (model.additionalProperties as? Model.Object.AdditionalProperties.Schema)?.let { shapeKey(it.value) }
        else -> null
    }

    /** `'B' is 'A' plus optional properties`, `'B' and 'C' are 'A' or 'D' plus optional properties`. */
    private fun plusOptionalReason(stripped: List<ObjectCandidate>, declared: List<ObjectCandidate>): String {
        fun List<ObjectCandidate>.names(conjunction: String): String {
            val names = map { "'${it.name()}'" }.distinct()
            return if (names.size == 1) names.single() else names.dropLast(1).joinToString(", ") + " $conjunction " + names.last()
        }
        val verb = if (stripped.map { it.name() }.distinct().size == 1) "is" else "are"
        return "${stripped.names("and")} $verb ${declared.names("or")} plus optional properties"
    }

    private fun ObjectCandidate.name(): String = when (val model = candidate.model) {
        is Model.ContextHolder -> model.context.caseName()
        else -> model.displayName()
    }

    private val depthReason = "nothing tells them apart within the depth limit of $UnionDecisionMaxDepth"

    // -----------------------------------------------------------------------------------------------------------------

    /**
     * The shape of a model as JSON, without descriptions, titles, defaults and constraints the serializers do not
     * check: two models with one shape key admit the same values. A reference is its name, so the key is finite.
     */
    private fun shapeKey(model: Model): String = shapeKeys.getOrPut(model) {
        val nullable = if (model.isNullable) "?" else ""
        when (model) {
            is Model.Reference -> "ref(${model.context.displayName()})"
            is Model.Object -> model.transparentValueOrNull()?.let(::shapeKey) ?: buildString {
                append("{")
                model.properties.entries.sortedBy { it.key }.forEach { [name, property] ->
                    append(name).append(if (property.isRequired) "!" else "").append(":").append(shapeKey(property.model)).append(",")
                }
                append("additional=")
                append(
                    when (val additional = model.additionalProperties) {
                        is Model.Object.AdditionalProperties.Allowed -> additional.value.toString()
                        is Model.Object.AdditionalProperties.Schema -> shapeKey(additional.value)
                    }
                )
                append("}")
            }
            is Model.Collection -> "[${shapeKey(model.inner)}]"
            is Model.Dictionary -> "map(${shapeKey(model.inner)})"
            is Model.Enum -> "enum(${model.values.joinToString { it.rawValue ?: "null" }})"
            is Model.Union -> "union(${model.cases.joinToString { shapeKey(it.model) }})"
            is Model.DiscriminatedObject -> "discriminated(${model.context.displayName()})"
            else -> model::class.simpleName.orEmpty()
        } + nullable
    }
}

/**
 * How a document tells apart object cases that nothing tells apart today, at the end of their warning.
 * (An overlay that does this without changing the document is to be referred to here.)
 */
private const val TellObjectsApart: String =
    "To tell them apart, give each case a required property with its own `enum` or `const` value, or declare a `discriminator`."

private val ByteModel: Model = Model.Primitive.Int(null, null, null, false, null)
private val TagModel: Model = Model.Primitive.String(null, null, null, false, null)

private fun leaves(leaves: List<Int>): List<Int> = leaves.distinct().sorted()

private fun UnionDecision.mapAmbiguous(transform: (Ambiguous) -> Ambiguous): UnionDecision = when (this) {
    is Ambiguous -> transform(this)
    is Case -> this
    is ByKind -> copy(kinds = kinds.mapValues { [_, it] -> it.mapAmbiguous(transform) })
    is ByTag -> copy(tags = tags.mapValues { [_, it] -> it.mapAmbiguous(transform) })
    is ByKey -> copy(keys = keys.mapValues { [_, it] -> it.mapAmbiguous(transform) }, otherwise = otherwise?.mapAmbiguous(transform))
    is ByEnum -> copy(values = values.mapValues { [_, it] -> it.mapAmbiguous(transform) }, otherwise = otherwise?.mapAmbiguous(transform))
    is ByNumberShape -> copy(integer = integer.mapAmbiguous(transform), otherwise = otherwise?.mapAmbiguous(transform))
    is ByFormat -> copy(formats = formats.mapValues { [_, it] -> it.mapAmbiguous(transform) }, otherwise = otherwise?.mapAmbiguous(transform))
    is ByFirstElement -> copy(element = element.mapAmbiguous(transform), empty = empty.mapAmbiguous(transform))
    is ByProperty -> copy(value = value.mapAmbiguous(transform), absent = absent?.mapAmbiguous(transform))
    is ByNullProperty -> copy(isNull = isNull.mapAmbiguous(transform), otherwise = otherwise.mapAmbiguous(transform))
    is MostSpecific -> this
    is Fallback -> copy(decision = decision.mapAmbiguous(transform), fallback = fallback.mapAmbiguous(transform))
}

/** The bare value a synthetic wrapper around a non-object schema is (a `value class`), or `null`. */
private fun Model.Object.transparentValueOrNull(): Model? =
    properties.values.singleOrNull()?.model
        ?.takeIf { isTransparentWrapper && additionalProperties == Model.Object.AdditionalProperties.False }

/** The name of a case in a warning: its schema name, the name of its inline context, or its type. */
private fun Model.displayName(): String = when (this) {
    is Model.ContextHolder -> context.caseName()
    is Model.Primitive.String -> "String"
    is Model.Primitive.Int -> "Int"
    is Model.Primitive.Long -> "Long"
    is Model.Primitive.Float -> "Float"
    is Model.Primitive.Double -> "Double"
    is Model.Primitive.Boolean -> "Boolean"
    is Model.Primitive.Unit -> "Unit"
    is Model.Uuid -> "Uuid"
    is Model.Date -> "Date"
    is Model.DateTime -> "DateTime"
    is Model.ByteArray -> "ByteArray"
    is Model.RawResponse -> "RawResponse"
    is Model.FreeFormJson -> if (isObject) "JsonObject" else "JsonElement"
    is Model.Collection -> "List<${inner.displayName()}>"
    is Model.Dictionary -> "Map<String, ${inner.displayName()}>"
}

/** A case's name: its schema name for a component, else the last step of its context. */
private fun NamingContext.caseName(): String =
    if (nested.isEmpty()) displayName() else nested.last().text()

private fun NamingContext.displayName(): String {
    val head = when (val head = head) {
        is NamingContext.Reference -> head.name
        is NamingContext.Path -> "${head.method.value} /" + head.segments.joinToString("/") { it.name }
    }
    return (listOf(head) + nested.map { it.text() }).joinToString(".")
}

private fun NamingContext.Nested.text(): String = when (this) {
    is NamingContext.ObjectProperty -> name
    is NamingContext.UnionCase -> value
    is NamingContext.DiscriminatedObjectCase -> discriminator
    NamingContext.AdditionalProperties -> "additionalProperties"
    is NamingContext.Definition -> name
    is NamingContext.RouteParam -> name
    NamingContext.RouteBody -> "body"
    is NamingContext.MediaTypeBody -> "body"
    NamingContext.Response -> "response"
    is NamingContext.ResponseBody -> "response"
}
