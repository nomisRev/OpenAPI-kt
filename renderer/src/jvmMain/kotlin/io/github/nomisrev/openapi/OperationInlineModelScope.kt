package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import io.github.nomisrev.openapi.routes.Route
import io.github.nomisrev.openapi.routes.SchemaContext
import io.github.nomisrev.openapi.transformers.nestedOrNull

internal class OperationInlineModelScope(
    private val typeRemaps: Map<ClassName, TypeName>,
    private val responseCollectionTypeRemaps: Map<Pair<String, String>, TypeName>,
    private val methodStandaloneTypes: List<StandaloneInlineType>,
    private val responseStandaloneTypes: List<StandaloneInlineType>,
) {
    fun remap(typeName: TypeName): TypeName = typeName.remapTypeNames(typeRemaps)

    fun remapResponseType(model: Model, config: RenderConfig): TypeName =
        when (model) {
            is Model.Collection -> model.responseCollectionItemGroupingKey(config)
                ?.let(responseCollectionTypeRemaps::get)
                ?.let { item -> model.responseTypeAround(item) }
                ?: remap(model.toTypeName(config))

            is Model.ByteArray,
            is Model.RawResponse,
            is Model.Date,
            is Model.DateTime,
            is Model.Dictionary,
            is Model.DiscriminatedObject,
            is Model.Enum,
            is Model.FreeFormJson,
            is Model.Object,
            is Model.Primitive,
            is Model.Reference,
            is Model.Union,
            is Model.Uuid -> remap(model.toTypeName(config))
        }

    fun externalTypeNames(): Map<ClassName, TypeName> = typeRemaps

    fun methodTypeSpecs(config: RenderConfig): List<TypeSpec> =
        methodStandaloneTypes.mapNotNull { it.toTypeSpec(config, typeRemaps) }

    fun responseTypeSpecs(config: RenderConfig): List<TypeSpec> =
        responseStandaloneTypes.mapNotNull { it.toTypeSpec(config, typeRemaps) }

    companion object {
        fun empty(): OperationInlineModelScope = OperationInlineModelScope(
            typeRemaps = emptyMap(),
            responseCollectionTypeRemaps = emptyMap(),
            methodStandaloneTypes = emptyList(),
            responseStandaloneTypes = emptyList(),
        )
    }
}

private enum class InlineCandidateKind(val priority: Int) {
    OverloadedRoot(priority = 0),
    OverloadedCollectionItem(priority = 0),

    /** The inline type of a property the cases share ([Model.Object.inherited]): one type of the operation. */
    OverloadedShared(priority = 0),
    OverloadedNested(priority = 1),
    ResponseCollectionItem(priority = 2),
}

private data class OperationInlineModelCandidate(
    val kind: InlineCandidateKind,
    val model: Model,
    val sourceClassName: ClassName,
    val simpleName: String,
    val targetClassName: ClassName,
    val sourceOrder: Int,
) {
    val structuralKey: String =
        InlineModelSharingJson.encodeToString(model.normalizedForSharingKey())

    val groupingKey: Pair<String, String>
        get() = simpleName to structuralKey
}

private val ResponseCollectionListType = ClassName("kotlin.collections", "List")
private val ResponseCollectionMapType = ClassName("kotlin.collections", "Map")

/**
 * The type of a response around its inline [item]: every array and map between the response and the item is a level
 * of the type (`List<List<A>>`, `List<Map<String, A>>`), with its own nullability. The item is found through all of
 * them ([nestedOrNull]); one `List` around it is not what the response is.
 */
private fun Model.responseTypeAround(item: TypeName): TypeName =
    when (this) {
        is Model.Collection ->
            ResponseCollectionListType.parameterizedBy(inner.responseTypeAround(item)).copy(nullable = isNullable)

        is Model.Dictionary ->
            ResponseCollectionMapType.parameterizedBy(STRING, inner.responseTypeAround(item)).copy(nullable = isNullable)

        else -> item
    }

internal data class StandaloneInlineType(
    val model: Model,
    val targetClassName: ClassName,
)

internal fun Route.operationInlineModelScope(
    config: RenderConfig,
    methodClassName: ClassName,
): OperationInlineModelScope {
    // When response payloads are emitted directly from method APIs, standalone response
    // collection item types must live on the method class rather than a nested Response type.
    val responseOwnerClassName =
        if (returns.isSingleDirectModelResponse() || returns.contentTypeStrategy() is ContentTypeStrategy.SeparateMethods) methodClassName
        else methodClassName.nestedClass("Response")

    val overloadedBody = body?.defaultOrNull() as? Route.Body.OverloadedBody ?: return responseInlineModelScopeOnly(
        config = config,
        methodClassName = methodClassName,
        responseOwnerClassName = responseOwnerClassName,
    )
    var sourceOrder = 0
    val candidates = buildList {
        overloadedBody.cases.forEach { case ->
            case.model.directOverloadedBodyCandidateOrNull(config, methodClassName, sourceOrder++)?.let(::add)
            addAll(case.model.nestedOverloadedBodyCandidates(config, methodClassName, sourceOrder).also {
                sourceOrder += it.size
            })
            case.model.collectionItemCandidateOrNull(config, methodClassName, InlineCandidateKind.OverloadedCollectionItem, sourceOrder++)
                ?.let(::add)
        }
        addAll(responseCollectionItemCandidates(config, responseOwnerClassName, sourceOrder).also {
            sourceOrder += it.size
        })
    }
    return candidates.toOperationInlineModelScope(methodClassName, responseOwnerClassName)
}

private fun Route.responseInlineModelScopeOnly(
    config: RenderConfig,
    methodClassName: ClassName,
    responseOwnerClassName: ClassName = methodClassName.nestedClass("Response"),
): OperationInlineModelScope {
    val candidates = responseCollectionItemCandidates(config, responseOwnerClassName, sourceOrderStart = 0)
    if (candidates.isEmpty()) return OperationInlineModelScope.empty()
    return candidates.toOperationInlineModelScope(methodClassName, responseOwnerClassName)
}

private fun Route.responseCollectionItemCandidates(
    config: RenderConfig,
    ownerClassName: ClassName,
    sourceOrderStart: Int,
): List<OperationInlineModelCandidate> {
    var sourceOrder = sourceOrderStart
    return buildList {
        (returns.responses.values + returns.responseRanges.values)
            .forEach { returnType ->
                returnType.types.entries
                    .sortedBy { it.key.toString() }
                    .forEach { [_, model] ->
                        model.collectionItemCandidateOrNull(
                            config = config,
                            ownerClassName = ownerClassName,
                            kind = InlineCandidateKind.ResponseCollectionItem,
                            sourceOrder = sourceOrder++,
                        )?.let(::add)
                    }
            }

        returns.default
            ?.types
            ?.entries
            ?.sortedBy { it.key.toString() }
            ?.forEach { [_, model] ->
                model.collectionItemCandidateOrNull(
                    config = config,
                    ownerClassName = ownerClassName,
                    kind = InlineCandidateKind.ResponseCollectionItem,
                    sourceOrder = sourceOrder++,
                )?.let(::add)
            }
    }
}

private fun List<OperationInlineModelCandidate>.toOperationInlineModelScope(
    methodClassName: ClassName,
    responseClassName: ClassName,
): OperationInlineModelScope {
    if (isEmpty()) return OperationInlineModelScope.empty()

    val winners = groupBy(OperationInlineModelCandidate::groupingKey)
        .mapValues { [_, candidates] ->
            candidates.minWith(
                compareBy<OperationInlineModelCandidate> { it.kind.priority }
                    .thenBy { it.sourceOrder }
            )
        }

    val typeRemaps = linkedMapOf<ClassName, TypeName>()
    for (candidate in this) {
        val winner = winners.getValue(candidate.groupingKey)
        if (candidate.sourceClassName != winner.targetClassName) {
            typeRemaps[candidate.sourceClassName] = winner.targetClassName
        }
    }

    val responseCollectionTypeRemaps = winners.values
        .asSequence()
        .filter { it.kind == InlineCandidateKind.ResponseCollectionItem }
        .associate { it.groupingKey to it.targetClassName }

    val methodStandaloneTypes = linkedMapOf<ClassName, StandaloneInlineType>()
    val responseStandaloneTypes = linkedMapOf<ClassName, StandaloneInlineType>()
    for (winner in winners.values.sortedBy(OperationInlineModelCandidate::sourceOrder)) {
        val standalone = when (winner.kind) {
            InlineCandidateKind.OverloadedCollectionItem,
            InlineCandidateKind.OverloadedShared ->
                StandaloneInlineType(winner.model, winner.targetClassName)

            InlineCandidateKind.ResponseCollectionItem ->
                StandaloneInlineType(winner.model, winner.targetClassName)

            InlineCandidateKind.OverloadedNested,
            InlineCandidateKind.OverloadedRoot -> null
        } ?: continue

        when {
            winner.targetClassName.enclosingClassName() == methodClassName ->
                methodStandaloneTypes.putIfAbsent(winner.targetClassName, standalone)

            winner.targetClassName.enclosingClassName() == responseClassName ->
                responseStandaloneTypes.putIfAbsent(winner.targetClassName, standalone)
        }
    }

    return OperationInlineModelScope(
        typeRemaps = typeRemaps,
        responseCollectionTypeRemaps = responseCollectionTypeRemaps,
        methodStandaloneTypes = methodStandaloneTypes.values.toList(),
        responseStandaloneTypes = responseStandaloneTypes.values.toList(),
    )
}

@Suppress("ReturnCount")
private fun Model.directOverloadedBodyCandidateOrNull(
    config: RenderConfig,
    methodClassName: ClassName,
    sourceOrder: Int,
): OperationInlineModelCandidate? {
    val contextHolder = this as? Model.ContextHolder ?: return null
    if (contextHolder.context.head !is NamingContext.Path) return null
    return when (this) {
        // Every case `directInlineTypeSpecs` declares in the operation: a case that is itself a union is one of them.
        is Model.Object,
        is Model.Enum,
        is Model.Union -> {
            val sourceClassName = contextHolder.context.toClassName(config)
            OperationInlineModelCandidate(
                kind = InlineCandidateKind.OverloadedRoot,
                model = this,
                sourceClassName = sourceClassName,
                simpleName = sourceClassName.simpleName,
                targetClassName = methodClassName.nestedClass(sourceClassName.simpleName),
                sourceOrder = sourceOrder,
            )
        }

        else -> null
    }
}

private fun Model.nestedOverloadedBodyCandidates(
    config: RenderConfig,
    methodClassName: ClassName,
    sourceOrderStart: Int,
): List<OperationInlineModelCandidate> {
    val rootModel = this as? Model.Object ?: return emptyList()
    val rootSimpleName = rootModel.context.toClassName(config).simpleName
    val rootTargetClassName = methodClassName.nestedClass(rootSimpleName)
    return rootModel.properties.entries
        .sortedBy { it.key }
        .mapIndexedNotNull { index, [name, property] ->
            val nestedModel = property.model.nestedOrNull() as? Model.ContextHolder ?: return@mapIndexedNotNull null
            // A type the cases share is declared once, by the operation, not by the first case that uses it.
            val shared = name in rootModel.inherited
            val kind = if (shared) InlineCandidateKind.OverloadedShared else InlineCandidateKind.OverloadedNested
            val owner = if (shared) methodClassName else rootTargetClassName
            when (nestedModel) {
                is Model.Object -> {
                    val sourceClassName = nestedModel.context.toClassName(config)
                    val simpleName = if (property.model is Model.Collection) {
                        nestedModel.collectionItemSimpleName(config)
                    } else {
                        sourceClassName.simpleName
                    }
                    OperationInlineModelCandidate(
                        kind = kind,
                        model = nestedModel,
                        sourceClassName = sourceClassName,
                        simpleName = simpleName,
                        targetClassName = owner.nestedClass(simpleName),
                        sourceOrder = sourceOrderStart + index,
                    )
                }

                is Model.Enum -> {
                    val sourceClassName = nestedModel.context.toClassName(config)
                    OperationInlineModelCandidate(
                        kind = kind,
                        model = nestedModel,
                        sourceClassName = sourceClassName,
                        simpleName = sourceClassName.simpleName,
                        targetClassName = owner.nestedClass(sourceClassName.simpleName),
                        sourceOrder = sourceOrderStart + index,
                    )
                }

                is Model.DiscriminatedObject,
                is Model.Reference,
                is Model.OneOf,
                is Model.AnyOf -> null
            }
        }
        .toList()
}

@Suppress("ReturnCount")
private fun Model.collectionItemCandidateOrNull(
    config: RenderConfig,
    ownerClassName: ClassName,
    kind: InlineCandidateKind,
    sourceOrder: Int,
): OperationInlineModelCandidate? {
    val collection = this as? Model.Collection ?: return null
    val nestedModel = collection.inner.nestedOrNull() as? Model.ContextHolder ?: return null
    val sourceClassName = nestedModel.context.toClassName(config)
    return when (val model = nestedModel) {
        is Model.Object -> {
            val simpleName = model.collectionItemSimpleName(config)
            OperationInlineModelCandidate(
                kind = kind,
                model = model,
                sourceClassName = sourceClassName,
                simpleName = simpleName,
                targetClassName = ownerClassName.nestedClass(simpleName),
                sourceOrder = sourceOrder,
            )
        }

        is Model.Enum -> OperationInlineModelCandidate(
            kind = kind,
            model = model,
            sourceClassName = sourceClassName,
            simpleName = sourceClassName.simpleName,
            targetClassName = ownerClassName.nestedClass(sourceClassName.simpleName),
            sourceOrder = sourceOrder,
        )

        is Model.DiscriminatedObject,
        is Model.Reference,
        is Model.OneOf,
        is Model.AnyOf -> null
    }
}

/** Like `MAX_CODE_LENGTH` of the names of union cases: a longer name is no name to read, and soon no file name. */
private const val MaxJoinedNameLength = 90

/**
 * The name of the inline object of the items of an array: its properties (`IdAndName`). The class is a class file
 * named after it and every class around it, which a file system limits to 255 bytes, so the joined names of many
 * properties are not used: the object then has the name of its place, as one without properties has.
 */
private fun Model.Object.collectionItemSimpleName(config: RenderConfig): String =
    properties.keys
        .joinToString(separator = "And") { it.toPascalCase() }
        .takeIf { it.isNotBlank() && it.length < MaxJoinedNameLength }
        ?: context.toClassName(config).simpleName

private fun Model.Collection.responseCollectionItemGroupingKey(config: RenderConfig): Pair<String, String>? {
    val nestedModel = inner.nestedOrNull() as? Model.ContextHolder ?: return null
    val simpleName = when (val model = nestedModel) {
        is Model.Object -> model.collectionItemSimpleName(config)
        is Model.Enum -> nestedModel.context.toClassName(config).simpleName
        is Model.DiscriminatedObject,
        is Model.Reference,
        is Model.OneOf,
        is Model.AnyOf -> return null
    }
    val structuralKey = InlineModelSharingJson.encodeToString((nestedModel as Model).normalizedForSharingKey())
    return simpleName to structuralKey
}

private fun StandaloneInlineType.toTypeSpec(
    config: RenderConfig,
    typeRemaps: Map<ClassName, TypeName>,
): TypeSpec? =
    when (model) {
        is Model.Object ->
            model.toTypeSpec(
                config = config,
                classNameOverride = targetClassName,
                externalTypeNames = typeRemaps,
            )

        is Model.Enum -> model.toTypeSpec(config, nameOverride = targetClassName.simpleName)

        is Model.ByteArray,
        is Model.RawResponse,
        is Model.Collection,
        is Model.Dictionary,
        is Model.Date,
        is Model.DateTime,
        is Model.DiscriminatedObject,
        is Model.FreeFormJson,
        is Model.Primitive,
        is Model.Reference,
        is Model.Union,
        is Model.Uuid -> null
    }
