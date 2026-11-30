package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ClassName
import io.github.nomisrev.openapi.parser.StatusCodeOrRange
import io.github.nomisrev.openapi.routes.Route
import io.github.nomisrev.openapi.transformers.nestedOrNull
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode

/*
 * A `$ref` that is a JSON Pointer into the body of a response of an operation is the type that operation declares
 * for its target (`Orders.Get.Response.OkBody`, `Users.Id.Get.Response.Company`), where it declares one
 * ([sharingRequestBodyTypes]). The body is named by a [NamingContext.ResponseBody], which says which body it is but
 * not where its class stands: that depends on the responses of the operation, and is found here once for the rendered
 * tree ([RenderConfig.responseBodyClassNames]).
 */

/** The body of a response that a reference leads into: the model of the response and the type it declares. */
private class PointedResponseBody(
    val slot: ResponseSlot,
    val contentType: ContentType,
    val model: Model,
    val type: Model,
    val context: NamingContext,
)

/** The place of a response among the responses of its operation. */
private sealed interface ResponseSlot {
    val returnType: Route.ReturnType

    class Exact(val statusCode: HttpStatusCode, override val returnType: Route.ReturnType) : ResponseSlot
    class Range(val range: StatusCodeOrRange.Range, override val returnType: Route.ReturnType) : ResponseSlot
    class Default(override val returnType: Route.ReturnType) : ResponseSlot
}

/**
 * The cases of this response when it is no success response and has a case per Kotlin type of its media types
 * ([mediaTypeCases]), `null` when it is one case.
 */
private fun ResponseSlot.casePerMediaTypeOrNull(): List<MediaTypeCase>? {
    val success = when (this) {
        is ResponseSlot.Exact -> statusCode.isSuccessStatusCode()
        is ResponseSlot.Range -> range.value.startsWith('2')
        is ResponseSlot.Default -> false
    }
    return returnType.mediaTypeCases().takeIf { !success && it.size > 1 }
}

/**
 * This config with the class of every response body of [tree] that a reference leads into, and with those bodies as
 * named models, so that a [Model.Reference] to one resolves ([resolve]). A body whose operation declares no class
 * for it has no entry: what refers to it is the type its own place declares ([sharingRequestBodyTypes]).
 *
 * The operations of the values of an enum path parameter are one operation of the document, and declare the body
 * once, in the holder of the parameter ([typeOwnerClassName]). A body that operations declare in more than one class
 * has no entry either.
 */
internal fun RenderConfig.withResponseBodyClassNames(tree: ApiTree): RenderConfig {
    if (responseBodyClassNames.isNotEmpty()) return this
    val pointed = linkedMapOf<NamingContext, Triple<Route, ClassName, PointedResponseBody>>()
    val declaredTwice = mutableSetOf<NamingContext>()
    tree.forEachOperation(this) { method, route, pathClassName ->
        val bodies = route.pointedResponseBodies().ifEmpty { return@forEachOperation }
        // The types of an operation of a value of an enum path parameter are those of the holder of the parameter.
        val methodClassName = route.typeOwnerClassName(method, this, pathClassName()).nestedClass(methodTypeName(method))
        bodies.forEach { body ->
            val context = body.context
            val declared = pointed[context]
            if (declared == null) pointed[context] = Triple(route, methodClassName, body)
            else if (declared.second != methodClassName) declaredTwice += context
        }
    }
    declaredTwice.forEach { pointed -= it }
    if (pointed.isEmpty()) return this
    val named = copy(namedModels = namedModels + pointed.mapValues { [_, body] -> body.third.type })
    // Finding the class of one body renders types of its operation, which may refer to another body: every body has
    // a class to refer to meanwhile, which is not part of what is found.
    val finding = named.copy(responseBodyClassNames = pointed.mapValues { [_, body] -> body.second.nestedClass("Response") })
    return named.copy(
        responseBodyClassNames = buildMap {
            pointed.forEach { [context, body] ->
                val [route, methodClassName, pointedBody] = body
                route.responseBodyClassName(finding, methodClassName, pointedBody)?.let { put(context, it) }
            }
        }
    )
}

/**
 * [visit] with each operation of this tree and the class of its path, which declares the class of the operation
 * ([methodTypeName]) and is only found when it is asked for.
 */
internal fun ApiTree.forEachOperation(
    config: RenderConfig,
    visit: (method: HttpMethod, route: Route, pathClassName: () -> ClassName) -> Unit,
) = forEachPath(config) { operations, _, pathClassName ->
    operations.forEach { [method, route] -> visit(method, route, pathClassName) }
}

/**
 * [visit] with the operations of each path of this tree, the class of that path, which is only found when it is asked
 * for, and the steps that lead to it: each segment below the root with the class of its step, the path's own last.
 */
internal fun ApiTree.forEachPath(
    config: RenderConfig,
    visit: (operations: Map<HttpMethod, Route>, steps: List<Pair<PathSegment, ClassName>>, pathClassName: () -> ClassName) -> Unit,
) {
    val packageName = config.apiPackage.toPackageName()
    fun visit(nodes: List<PathNode>, operations: Set<HttpMethod>, parent: ClassName?, above: List<Pair<PathSegment, ClassName>>) {
        nodes.zip(nodes.uniqueNames(operations, topLevel = parent == null)).forEach { [node, name] ->
            val className = parent?.nestedClass(name.simpleName) ?: ClassName(packageName, name.simpleName)
            val steps = above + Pair(node.segment, className)
            visit(node.operations, steps) { className }
            visit(node.children, node.operations.keys, className, steps)
        }
    }
    visit(operations, emptyList()) { ClassName(packageName, rootClassName(config).simpleName) }
    visit(children, operations.keys, null, emptyList())
}

/**
 * The class of the response body a reference with this context refers to, or of a type that body declares. `null`
 * for any other context, and for a body its operation declares no class for: no reference is made to one
 * ([sharingRequestBodyTypes]).
 */
internal fun NamingContext.responseBodyClassName(config: RenderConfig): ClassName? {
    val body = nested.firstOrNull() as? NamingContext.ResponseBody ?: return null
    val path = head as? NamingContext.Path ?: return null
    val declared = config.responseBodyClassNames[NamingContext(path, listOf(body))] ?: return null
    return (1 until nested.size).fold(declared) { owner, index -> owner.nestedClass(sanitizeSimpleName(simpleNameAt(index, config))) }
}

private fun Route.pointedResponseBodies(): List<PointedResponseBody> {
    val slots = returns.responses.map { [status, returnType] -> ResponseSlot.Exact(status, returnType) } +
        returns.responseRanges.map { [range, returnType] -> ResponseSlot.Range(range, returnType) } +
        listOfNotNull(returns.default?.let(ResponseSlot::Default))
    return slots.flatMap { slot ->
        slot.returnType.types.mapNotNull { [contentType, model] ->
            val type = model.nestedOrNull() ?: return@mapNotNull null
            val context = (type as? Model.ContextHolder)?.context ?: return@mapNotNull null
            val pointed = context.head is NamingContext.Path && context.nested.singleOrNull() is NamingContext.ResponseBody
            if (pointed) PointedResponseBody(slot, contentType, model, type, context) else null
        }
    }
}

internal fun Model.responseBodyContext(): NamingContext.ResponseBody? =
    if (isRouteInlineModel()) (this as Model.ContextHolder).context.nested.singleOrNull() as? NamingContext.ResponseBody else null

/**
 * In a success status with separate media-type methods, refer to the declared pointer target when another
 * representation has the same inline payload. The status cases still belong to their respective response types.
 */
internal fun Route.ReturnType.sharedResponseBody(model: Model?): Model? {
    if (model == null || !model.isRouteInlineModel()) return model
    val key by lazy { model.normalizedForSharingKey() }
    // A reference to the whole body must point to a payload class, even if a nested target was declared first.
    val target = types.values.filter { candidate ->
        candidate.responseBodyContext() != null && candidate.normalizedForSharingKey() == key
    }.maxByOrNull { it.responseBodyContext()?.isTarget == true } ?: return model
    if (target === model) return model
    return Model.Reference((target as Model.ContextHolder).context, model.description, model.isNullable, model.title)
}

/**
 * The class this operation declares for [body], as [buildResponseTypeSpec] and [buildMultiContentTypeResponseSpecs]
 * declare it, or `null` when they declare none: the body of a media type that is not the one the operation reads, or
 * a kind of model that has no class of its own there.
 */
@Suppress("CyclomaticComplexMethod", "ReturnCount")
private fun Route.responseBodyClassName(
    config: RenderConfig,
    methodClassName: ClassName,
    body: PointedResponseBody,
): ClassName? {
    val model = body.model
    // The inline element of a list or a map is a type of the operation, which the response finds by what it is.
    if (model is Model.Collection || model is Model.Dictionary) {
        return inlineModelScope(config, methodClassName).responseElementClassName(model)
    }
    if (model !is Model.Object && model !is Model.Enum && model !is Model.Union) return null
    val slot = body.slot
    val returnType = slot.returnType
    val isCase = model.isInlineResponseCase()
    val sealed = returns.needsSealedInterface()
    val hasMultipleStatuses = returns.responses.size + returns.responseRanges.size + (if (returns.default != null) 1 else 0) > 1
    return when (val strategy = returns.contentTypeStrategy()) {
        ContentTypeStrategy.SingleContentType -> {
            val responseClassName = methodClassName.nestedClass("Response")
            val perMediaType = slot.casePerMediaTypeOrNull()?.let { cases -> cases.firstOrNull { it.model === model } ?: return null }
            when {
                perMediaType != null -> when (slot) {
                    is ResponseSlot.Exact -> responseClassName.nestedClass(perMediaType.caseName(slot.statusCode.toCaseName())).let {
                        if (isCase) it
                        else it.nestedClass(
                            bodyTypeName(slot.statusCode, perMediaType.contentType, hasMultipleStatuses, hasMultipleContentTypes = true)
                        )
                    }

                    is ResponseSlot.Range -> responseClassName
                        .nestedClass(perMediaType.caseName(ResponseStatus.Range(slot.range, returnType).caseName))
                        .nestedClass(RangeBodyTypeName)

                    is ResponseSlot.Default -> responseClassName.nestedClass(perMediaType.caseName(DefaultCaseName))
                        .nestedClass(defaultBodyTypeName(null, hasMultipleContentTypes = true))
                }

                model !== returnType.preferredModel() -> null
                !sealed -> responseClassName
                slot is ResponseSlot.Exact -> responseClassName.nestedClass(
                    if (isCase && returnType.types.size == 1) slot.statusCode.toCaseName()
                    else bodyTypeName(slot.statusCode, null, hasMultipleStatuses, hasMultipleContentTypes = false)
                )

                slot is ResponseSlot.Range ->
                    responseClassName.nestedClass(ResponseStatus.Range(slot.range, returnType).caseName).nestedClass(RangeBodyTypeName)

                else -> responseClassName.nestedClass(defaultBodyTypeName(null, hasMultipleContentTypes = false))
            }
        }

        is ContentTypeStrategy.SeparateMethods -> {
            val interfaces = strategy.methods.associate { it.contentType to methodClassName.nestedClass(it.responseTypeName) }
            val success = slot is ResponseSlot.Exact && slot.statusCode.isSuccessStatusCode() ||
                slot is ResponseSlot.Range && slot.range.value.startsWith('2')
            if (sealed && success) {
                val shared = returnType.sharedResponseBody(model)
                if (shared is Model.Reference) {
                    val owner = pointedResponseBodies().first { it.context == shared.context }
                    return responseBodyClassName(config, methodClassName, owner)
                }
            }
            when (slot) {
                is ResponseSlot.Exact if !sealed ->
                    strategy.successContentTypes.firstOrNull { returns.singlePreferredModelOrNull(it) === model }
                        ?.let { interfaces.getValue(it) }

                is ResponseSlot.Exact if slot.statusCode.isSuccessStatusCode() -> {
                    val contentType = strategy.successContentTypes.firstOrNull { returnType.modelForMediaType(it) === model }
                        ?: return null
                    interfaces.getValue(contentType).nestedClass(
                        if (isCase) slot.statusCode.toCaseName()
                        else bodyTypeName(slot.statusCode, contentType, hasMultipleStatuses, hasMultipleContentTypes = true)
                    )
                }

                is ResponseSlot.Exact -> when (val error = classifyErrorStatus(slot.statusCode, returnType)) {
                    ErrorCaseStrategy.NoContent -> null
                    is ErrorCaseStrategy.SingleContentType -> {
                        val caseClassName = methodClassName.nestedClass(slot.statusCode.toCaseName())
                        when {
                            error.model !== model -> null
                            isCase -> caseClassName
                            else -> caseClassName.nestedClass(
                                bodyTypeName(slot.statusCode, error.contentType, hasMultipleStatuses, hasMultipleContentTypes = false)
                            )
                        }
                    }

                    is ErrorCaseStrategy.MultipleContentTypes -> {
                        val case = error.cases.firstOrNull { it.model === model } ?: return null
                        val contentType = case.contentType
                        val caseClassName = methodClassName.nestedClass(case.caseName(slot.statusCode.toCaseName()))
                        if (isCase) caseClassName
                        else caseClassName.nestedClass(
                            bodyTypeName(slot.statusCode, contentType, hasMultipleStatuses, hasMultipleContentTypes = true)
                        )
                    }
                }

                is ResponseSlot.Range -> {
                    val status = ResponseStatus.Range(slot.range, returnType)
                    if (status.isSuccessStatusCode) {
                        val contentType = strategy.successContentTypes.firstOrNull { returnType.modelForContentType(it) === model }
                            ?: return null
                        interfaces.getValue(contentType).nestedClass(status.caseName).nestedClass(RangeBodyTypeName)
                    } else {
                        val cases = returnType.mediaTypeCases()
                        val caseName = when {
                            cases.size > 1 -> (cases.firstOrNull { it.model === model } ?: return null).caseName(status.caseName)
                            model !== returnType.preferredModel() -> return null
                            else -> status.caseName
                        }
                        methodClassName.nestedClass(caseName).nestedClass(RangeBodyTypeName)
                    }
                }

                is ResponseSlot.Default if returnType.hasCasePerMediaType() ->
                    returnType.mediaTypeCases().firstOrNull { it.model === model }?.let { case ->
                        methodClassName.nestedClass(case.caseName(DefaultCaseName))
                            .nestedClass(defaultBodyTypeName(null, hasMultipleContentTypes = true))
                    }

                is ResponseSlot.Default ->
                    if (model !== returnType.preferredModel()) null
                    else methodClassName.nestedClass("Default")
                        .nestedClass(defaultBodyTypeName(null, hasMultipleContentTypes = returnType.types.size > 1))
            }
        }
    }
}
