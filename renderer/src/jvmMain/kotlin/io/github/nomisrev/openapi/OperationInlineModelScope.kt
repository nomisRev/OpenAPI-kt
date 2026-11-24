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
    private val requestCollectionTypeRemaps: Map<Pair<String, String>, TypeName>,
    private val responseCollectionTypeRemaps: Map<Pair<String, String>, TypeName>,
    private val methodStandaloneTypes: List<StandaloneInlineType>,
    private val responseStandaloneTypes: List<StandaloneInlineType>,
) {
    fun remap(typeName: TypeName): TypeName = typeName.remapTypeNames(typeRemaps)

    /** The type of a request body: a list or a map of an inline type is one of the element the operation declares. */
    fun remapRequestType(model: Model, config: RenderConfig): TypeName =
        remapCollectionType(model, config, requestCollectionTypeRemaps)

    fun remapResponseType(model: Model, config: RenderConfig): TypeName =
        remapCollectionType(model, config, responseCollectionTypeRemaps)

    private fun remapCollectionType(
        model: Model,
        config: RenderConfig,
        collectionTypeRemaps: Map<Pair<String, String>, TypeName>,
    ): TypeName =
        when (model) {
            is Model.Collection,
            is Model.Dictionary -> model.collectionElementOrNull()
                ?.let { element -> collectionTypeRemaps[element.key] }
                ?.let { element -> model.collectionTypeAround(element) }
                ?: remap(model.toTypeName(config))

            is Model.ByteArray,
            is Model.RawResponse,
            is Model.Date,
            is Model.DateTime,
            is Model.DiscriminatedObject,
            is Model.Enum,
            is Model.FreeFormJson,
            is Model.Object,
            is Model.Primitive,
            is Model.Reference,
            is Model.Union,
            is Model.Uuid -> remap(model.toTypeName(config))
        }

    /** The class the operation declares for the inline element of a response that is a list or a map, if it has one. */
    fun responseElementClassName(model: Model): ClassName? =
        model.collectionElementOrNull()?.let { element -> responseCollectionTypeRemaps[element.key] } as? ClassName

    /** The inline element of a request body that is a list or a map, and the class the operation declares for it. */
    fun requestElement(model: Model): Pair<Model, ClassName>? =
        model.collectionElementOrNull()?.let { element ->
            (requestCollectionTypeRemaps[element.key] as? ClassName)?.let { Pair(element.model, it) }
        }

    fun externalTypeNames(): Map<ClassName, TypeName> = typeRemaps

    fun methodTypeSpecs(config: RenderConfig): List<TypeSpec> =
        methodStandaloneTypes.mapNotNull { it.toTypeSpec(config, typeRemaps) }

    fun responseTypeSpecs(config: RenderConfig): List<TypeSpec> =
        responseStandaloneTypes.mapNotNull { it.toTypeSpec(config, typeRemaps) }

    companion object {
        fun empty(): OperationInlineModelScope = OperationInlineModelScope(
            typeRemaps = emptyMap(),
            requestCollectionTypeRemaps = emptyMap(),
            responseCollectionTypeRemaps = emptyMap(),
            methodStandaloneTypes = emptyList(),
            responseStandaloneTypes = emptyList(),
        )
    }
}

private enum class InlineCandidateKind(val priority: Int) {
    OverloadedRoot(priority = 0),

    /** The inline element of a request body that is a collection, or of a case of one that is. */
    RequestCollectionItem(priority = 0),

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
    /** The key a body or a response finds the type of its element by ([CollectionElement.key]), for such an element. */
    val elementKey: Pair<String, String>? = null,
) {
    val structuralKey: String =
        InlineModelSharingJson.encodeToString(model.normalizedForSharingKey())

    val groupingKey: Pair<String, String>
        get() = simpleName to structuralKey
}

private val CollectionListType = ClassName("kotlin.collections", "List")
private val CollectionMapType = ClassName("kotlin.collections", "Map")

/**
 * The type of a request body or a response around its inline [item]: every array and map between it and the item is
 * a level of the type (`List<List<Item>>`, `List<Map<String, Value>>`), with its own nullability, as the item has its
 * own. The item is found through all of them ([collectionElementOrNull]); one `List` around it is not what the body
 * or the response is.
 */
private fun Model.collectionTypeAround(item: TypeName): TypeName =
    when (this) {
        is Model.Collection ->
            CollectionListType.parameterizedBy(inner.collectionTypeAround(item)).copy(nullable = isNullable)

        is Model.Dictionary ->
            CollectionMapType.parameterizedBy(STRING, inner.collectionTypeAround(item)).copy(nullable = isNullable)

        else -> item.copy(nullable = isNullable)
    }

/** The name of the inline item of a body or a response that is a list, and of the inline value of one that is a map. */
private const val ListItemName = "Item"
private const val MapValueName = "Value"

/**
 * The inline element of a request body or a response that is a collection: an object, an enum or a union that only
 * this body or response declares. [fixedName] is its name, [ListItemName] or [MapValueName], after the innermost
 * collection that holds it: the context name of the element is `<Method>.Body` or `<Method>.Response`, the name of the
 * body or the response, which is not a name for one element of it, is the same for the body of every media type, and
 * is the name of the sealed response itself when the operation has several.
 */
private class CollectionElement(val model: Model, val context: NamingContext, val fixedName: String) {
    /** Elements with one key are one declared type: equal elements of two bodies or two responses share it. */
    val key: Pair<String, String> =
        fixedName to InlineModelSharingJson.encodeToString(model.normalizedForSharingKey())
}

private tailrec fun Model.collectionElementOrNull(fixedName: String? = null): CollectionElement? =
    when (this) {
        is Model.Collection -> inner.collectionElementOrNull(ListItemName)
        is Model.Dictionary -> inner.collectionElementOrNull(MapValueName)
        else -> fixedName?.let { name ->
            val element = nestedOrNull()
            (element as? Model.ContextHolder)?.let { CollectionElement(element, it.context, name) }
        }
    }

/**
 * The names the elements of the collections of one class have: [taken] are the names of the types the class declares,
 * which an element is numbered past (`Item2`), and equal elements have one name.
 */
private class CollectionElementNames(taken: Set<String>) {
    private val taken = taken.toMutableSet()
    private val names = mutableMapOf<Pair<String, String>, String>()

    fun nameOf(element: CollectionElement): String =
        names.getOrPut(element.key) { element.fixedName.uniqueName(taken).also(taken::add) }
}

/**
 * The names of the cases of the response of an operation and of their bodies, which the class that declares them
 * cannot give to an element as well.
 */
private fun Route.Returns.responseCaseTypeNames(): Set<String> = buildSet {
    val hasMultipleStatuses = responses.size + responseRanges.size + (if (default != null) 1 else 0) > 1
    responses.forEach { [statusCode, returnType] ->
        if (!statusCode.isSuccessStatusCode()) returnType.mediaTypeCases().forEach { add(it.caseName(statusCode.toCaseName())) }
        add(statusCode.toCaseName())
        add(bodyTypeName(statusCode, contentType = null, hasMultipleStatuses, hasMultipleContentTypes = false))
    }
    responseRanges.forEach { [range, returnType] -> add(ResponseStatus.Range(range, returnType).caseName) }
    if (default != null) {
        add("Default")
        add(defaultBodyTypeName(contentType = null, hasMultipleContentTypes = false))
    }
}

internal data class StandaloneInlineType(
    val model: Model,
    val targetClassName: ClassName,
)

internal fun Route.operationInlineModelScope(
    config: RenderConfig,
    methodClassName: ClassName,
    /** The names of the types the class of the operation declares for its parameters and its request body. */
    methodTypeNames: Set<String> = emptySet(),
): OperationInlineModelScope {
    // When response payloads are emitted directly from method APIs, standalone response
    // collection item types must live on the method class rather than a nested Response type.
    val responseOwnerClassName =
        if (returns.isSingleDirectModelResponse() || returns.contentTypeStrategy() is ContentTypeStrategy.SeparateMethods) methodClassName
        else methodClassName.nestedClass("Response")

    // The names the class that declares the elements of the response has given away: an element takes another.
    val responseOwnerTypeNames = returns.responseCaseTypeNames() +
        if (responseOwnerClassName == methodClassName) methodTypeNames + "Response" else emptySet()

    val overloadedCases = body?.overloadedBodies().orEmpty().flatMap { it.cases }
    val caseNames = OverloadedCaseNames(config, overloadedCases.map { it.model })
    // Every body that is sent as it is given: the body of each media type, and each case of an overloaded one.
    val requestModels = body?.types?.values.orEmpty().flatMap { requestBody ->
        when (requestBody) {
            is Route.Body.SetBody -> listOf(requestBody.type)
            is Route.Body.OverloadedBody -> requestBody.cases.map { it.model }

            is Route.Body.CallerSet,
            is Route.Body.FormUrlEncoded,
            is Route.Body.Multipart -> emptyList()
        }
    }
    val responseModels = (returns.responses.values + returns.responseRanges.values + listOfNotNull(returns.default))
        .flatMap { returnType -> returnType.types.entries.sortedBy { it.key.toString() }.map { it.value } }

    var sourceOrder = 0
    val candidates = buildList {
        overloadedCases.forEach { case ->
            case.model.directOverloadedBodyCandidateOrNull(config, methodClassName, caseNames, sourceOrder++)?.let(::add)
            addAll(case.model.nestedOverloadedBodyCandidates(config, methodClassName, caseNames, sourceOrder).also {
                sourceOrder += it.size
            })
        }
        // The class of the operation declares the elements of its bodies, and the elements of its responses when
        // they are not declared by a sealed `Response`: one set of names then, so that a name is one type.
        val bodyTypeNames = filter { it.targetClassName.enclosingClassName() == methodClassName }
            .map(OperationInlineModelCandidate::simpleName)
        val methodOwnerTypeNames =
            if (responseOwnerClassName == methodClassName) responseOwnerTypeNames else methodTypeNames + "Response"
        val requestNames = CollectionElementNames(methodOwnerTypeNames + bodyTypeNames)
        val responseNames =
            if (responseOwnerClassName == methodClassName) requestNames else CollectionElementNames(responseOwnerTypeNames)
        addAll(
            requestModels.collectionElementCandidates(
                config, InlineCandidateKind.RequestCollectionItem, methodClassName, requestNames, sourceOrder,
            ).also { sourceOrder += it.size }
        )
        addAll(
            responseModels.collectionElementCandidates(
                config, InlineCandidateKind.ResponseCollectionItem, responseOwnerClassName, responseNames, sourceOrder,
            )
        )
    }
    return candidates.toOperationInlineModelScope(methodClassName, responseOwnerClassName)
}

/**
 * The inline elements of the bodies or the responses that are collections, each a type [ownerClassName] declares
 * under its fixed name ([CollectionElement.fixedName]). Equal elements are one type. An element that differs from the
 * one that has the name, or whose name is taken in [names], is numbered (`Item2`) in the order of the models.
 */
private fun List<Model>.collectionElementCandidates(
    config: RenderConfig,
    kind: InlineCandidateKind,
    ownerClassName: ClassName,
    names: CollectionElementNames,
    sourceOrderStart: Int,
): List<OperationInlineModelCandidate> {
    var sourceOrder = sourceOrderStart
    return mapNotNull { model ->
        val element = model.collectionElementOrNull() ?: return@mapNotNull null
        val simpleName = names.nameOf(element)
        OperationInlineModelCandidate(
            kind = kind,
            model = element.model,
            sourceClassName = element.context.toClassName(config),
            simpleName = simpleName,
            targetClassName = ownerClassName.nestedClass(simpleName),
            sourceOrder = sourceOrder++,
            elementKey = element.key,
        )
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
    val requestCollectionTypeRemaps = linkedMapOf<Pair<String, String>, TypeName>()
    val responseCollectionTypeRemaps = linkedMapOf<Pair<String, String>, TypeName>()
    for (candidate in this) {
        val winner = winners.getValue(candidate.groupingKey)
        when (val elementKey = candidate.elementKey) {
            null -> if (candidate.sourceClassName != winner.targetClassName) {
                typeRemaps[candidate.sourceClassName] = winner.targetClassName
            }

            // Every element of every body has the one context name `<Method>.Body`, and every element of every
            // response `<Method>.Response`, which says nothing of which element it is, so a body and a response find
            // their element by what the element is.
            else -> when (candidate.kind) {
                InlineCandidateKind.ResponseCollectionItem ->
                    responseCollectionTypeRemaps[elementKey] = winner.targetClassName

                else -> requestCollectionTypeRemaps[elementKey] = winner.targetClassName
            }
        }
    }

    val methodStandaloneTypes = linkedMapOf<ClassName, StandaloneInlineType>()
    val responseStandaloneTypes = linkedMapOf<ClassName, StandaloneInlineType>()
    for (winner in winners.values.sortedBy(OperationInlineModelCandidate::sourceOrder)) {
        val standalone = when (winner.kind) {
            InlineCandidateKind.RequestCollectionItem,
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
        requestCollectionTypeRemaps = requestCollectionTypeRemaps,
        responseCollectionTypeRemaps = responseCollectionTypeRemaps,
        methodStandaloneTypes = methodStandaloneTypes.values.toList(),
        responseStandaloneTypes = responseStandaloneTypes.values.toList(),
    )
}

/**
 * The names of the inline cases of the bodies of an operation that are an overload per case ([models] are all of
 * them), as the class of the operation declares them: the name of the case, which is its name when its body is the
 * only one. The bodies of two media types may each have a case of one name: equal cases are one type, and different
 * ones are each named after their media type as well (`JsonA`, `XmlA`), as the bodies themselves are
 * ([NamingContext.MediaTypeBody]).
 */
private class OverloadedCaseNames(private val config: RenderConfig, models: List<Model>) {
    private val clashing: Set<String> = models
        .filter { it.isRouteInlineModel() && (it is Model.Object || it is Model.Enum || it is Model.Union) }
        .groupBy({ it.caseName() }) { InlineModelSharingJson.encodeToString(it.normalizedForSharingKey()) }
        .filterValues { it.toSet().size > 1 }
        .keys

    private fun Model.caseName(): String = (this as Model.ContextHolder).context.toClassName(config).simpleName

    fun nameOf(model: Model.ContextHolder): String {
        val name = (model as Model).caseName()
        val mediaType = (model.context.nested.firstOrNull() as? NamingContext.MediaTypeBody)?.mediaType
        return if (name in clashing && mediaType != null) mediaType + name else name
    }
}

@Suppress("ReturnCount")
private fun Model.directOverloadedBodyCandidateOrNull(
    config: RenderConfig,
    methodClassName: ClassName,
    caseNames: OverloadedCaseNames,
    sourceOrder: Int,
): OperationInlineModelCandidate? {
    val contextHolder = this as? Model.ContextHolder ?: return null
    if (contextHolder.context.head !is NamingContext.Path) return null
    return when (this) {
        // Every case `directInlineTypeSpecs` declares in the operation: a case that is itself a union is one of them.
        is Model.Object,
        is Model.Enum,
        is Model.Union -> {
            val simpleName = caseNames.nameOf(contextHolder)
            OperationInlineModelCandidate(
                kind = InlineCandidateKind.OverloadedRoot,
                model = this,
                sourceClassName = contextHolder.context.toClassName(config),
                simpleName = simpleName,
                targetClassName = methodClassName.nestedClass(simpleName),
                sourceOrder = sourceOrder,
            )
        }

        else -> null
    }
}

private fun Model.nestedOverloadedBodyCandidates(
    config: RenderConfig,
    methodClassName: ClassName,
    caseNames: OverloadedCaseNames,
    sourceOrderStart: Int,
): List<OperationInlineModelCandidate> {
    val rootModel = this as? Model.Object ?: return emptyList()
    val rootSimpleName = if (rootModel.isRouteInlineModel()) caseNames.nameOf(rootModel) else rootModel.context.toClassName(config).simpleName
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

/** Like `MAX_CODE_LENGTH` of the names of union cases: a longer name is no name to read, and soon no file name. */
private const val MaxJoinedNameLength = 90

/**
 * The name of the inline object of the items of an array that is a property of a case of a request body: its
 * properties (`IdAndName`). The class
 * is a class file named after it and every class around it, which a file system limits to 255 bytes, so the joined
 * names of many properties are not used: the object then has the name of its place, as one without properties has.
 */
private fun Model.Object.collectionItemSimpleName(config: RenderConfig): String =
    properties.keys
        .joinToString(separator = "And") { it.toPascalCase() }
        .takeIf { it.isNotBlank() && it.length < MaxJoinedNameLength }
        ?: context.toClassName(config).simpleName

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

        is Model.Union ->
            model.toTypeSpec(
                config = config,
                classNameOverride = targetClassName,
                externalTypeNames = typeRemaps,
            )

        is Model.DiscriminatedObject -> model.toTypeSpec(config = config, classNameOverride = targetClassName)

        is Model.ByteArray,
        is Model.RawResponse,
        is Model.Collection,
        is Model.Dictionary,
        is Model.Date,
        is Model.DateTime,
        is Model.FreeFormJson,
        is Model.Primitive,
        is Model.Reference,
        is Model.Uuid -> null
    }
