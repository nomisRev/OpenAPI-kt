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
 * for its target (`Orders.Get.Response.OkBody`, `Users.Id.Get.Response.Company`). The body is named by a
 * [NamingContext.ResponseBody], which says which body it is but not where its class stands: that depends on the
 * responses of the operation, and is found here once for the rendered tree ([RenderConfig.responseBodyClassNames]).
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
 * This config with the class of every response body of [tree] that a reference leads into, and with those bodies as
 * named models, so that a [Model.Reference] to one resolves ([resolve]). A body whose operation declares no class
 * for it has no entry: a reference to it fails ([responseBodyClassName]).
 */
internal fun RenderConfig.withResponseBodyClassNames(tree: ApiTree): RenderConfig {
    if (responseBodyClassNames.isNotEmpty()) return this
    val pointed = linkedMapOf<NamingContext, Triple<Route, ClassName, PointedResponseBody>>()
    tree.forEachOperation(this) { method, route, pathClassName ->
        val bodies = route.pointedResponseBodies().ifEmpty { return@forEachOperation }
        // The types of an operation of a value of an enum path parameter are those of the holder of the parameter.
        val methodClassName = route.typeOwnerClassName(method, this, pathClassName()).nestedClass(methodTypeName(method))
        bodies.forEach { body ->
            val context = body.context
            // An operation that is rendered once per value of a path parameter declares the body once per value.
            check(context !in pointed) {
                "The body of the response ${context.nested.single()} of ${method.value} ${route.path} is the " +
                    "target of a reference, and is declared by several operations: there is no one type to share."
            }
            pointed[context] = Triple(route, methodClassName, body)
        }
    }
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
 * The class of the response body a reference with this context refers to, or of a type that body declares. It fails
 * when the operation declares no class for that body: the reference has no type then.
 */
internal fun NamingContext.responseBodyClassName(config: RenderConfig): ClassName? {
    val body = nested.firstOrNull() as? NamingContext.ResponseBody ?: return null
    val path = head as? NamingContext.Path ?: return null
    val declared = checkNotNull(config.responseBodyClassNames[NamingContext(path, listOf(body))]) {
        "A reference points into the body of the response ${body.status} (${body.mediaType}) of ${path.method.value} " +
            "/${path.segments.joinToString("/") { it.name }}, for which that operation declares no type of its own."
    }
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
            when {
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
            val interfaces = strategy.successContentTypes.fold(linkedMapOf<ContentType, ClassName>()) { acc, contentType ->
                val simpleName = contentTypeResponseTypeName(contentType, acc.values.mapTo(mutableSetOf()) { it.simpleName })
                acc[contentType] = methodClassName.nestedClass(simpleName)
                acc
            }
            when (slot) {
                is ResponseSlot.Exact if !sealed ->
                    strategy.successContentTypes.firstOrNull { returns.singlePreferredModelOrNull(it) === model }
                        ?.let { methodClassName.nestedClass(contentTypeResponseTypeName(it)) }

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
                        val contentType = error.variants.firstOrNull { it.second === model }?.first ?: return null
                        val caseClassName =
                            methodClassName.nestedClass("${contentTypeToIdentifier(contentType)}${slot.statusCode.toCaseName()}")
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
                        val caseName = if (returnType.types.size == 1) status.caseName
                        else "${contentTypeToIdentifier(body.contentType)}${status.caseName}"
                        methodClassName.nestedClass(caseName).nestedClass(RangeBodyTypeName)
                    }
                }

                is ResponseSlot.Default ->
                    if (model !== returnType.preferredModel()) null
                    else methodClassName.nestedClass("Default")
                        .nestedClass(defaultBodyTypeName(null, hasMultipleContentTypes = returnType.types.size > 1))
            }
        }
    }
}
