package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.TypeSpec
import io.github.nomisrev.openapi.routes.Route
import io.ktor.http.HttpMethod

/*
 * A path parameter that is a closed enum is a step per value (`/v1/{service}` is `api.v1.payments` and `api.v1.bulk`),
 * and its operation is generated once per value. The types that operation declares (its `Body`, the enum of a form
 * field or of a query parameter, its `Response`, its `RequestType`) are the same for every value, and are declared
 * once: in a holder that is named after the parameter, without the `Path` of the class of a parameter step, and
 * stands where that step would, `V1.Service.Post.Body`. The steps below the parameter are holders too
 * (`Shops.Kind.Items.IdPath.Put.Body` for `/shops/{kind}/items/{id}`). The operation of every value refers to these
 * types. A holder is an `object`: it declares types only, and has no operation and no client.
 */

/** A holder of the types of the operations below the path parameter [parameter] of [path], which is a step per value. */
internal class PathTypeHolder(
    /** The classes down to the holder, its own last. */
    val classNames: List<String>,
    /** The path down to the parameter, as it is written in the document. */
    val path: String,
    val parameter: String,
    /** The number the holder is named with, when a class of its parent has its name. */
    val suffix: Int?,
)

/**
 * Where the operations of a tree declare their types: [classNames] are the classes down to the one that declares the
 * class of each operation, by the path template as it is written in the document ([sourcePathClassKey]) and the
 * method, and [holders] are those of them that no step of a path has.
 */
internal class PathTypeOwners(
    val classNames: Map<Pair<String, String>, List<String>>,
    val holders: List<PathTypeHolder>,
)

/**
 * The path template of these segments as it is written in the document, which is how the [NamingContext.Path] of a
 * type of an operation names it ([pathClassKey]): a value of an enum parameter is that parameter.
 */
internal fun List<PathSegment>.sourcePathClassKey(): String = joinToString("/") { segment ->
    when (segment) {
        is PathSegment.FixedValue -> "{${segment.sourceName}}"
        is PathSegment.Composite -> segment.parts.joinToString("") { part ->
            if (part is PathSegment.Composite.Part.FixedValue) "{${part.sourceName}}" else part.template
        }

        is PathSegment.Literal, is PathSegment.Parameter, is PathSegment.OverloadedParameter -> listOf(segment).pathClassKey()
    }
}

/**
 * The class that declares the class of the operation [method] of this route, with the types of that operation: the
 * class of its path, [pathClassName], unless the route is one of the values of an enum path parameter, whose types the
 * holder of that parameter declares ([pathTypeOwners]).
 */
internal fun Route.typeOwnerClassName(method: HttpMethod, config: RenderConfig, pathClassName: ClassName): ClassName =
    config.pathClassNames[segments.sourcePathClassKey() to method.value]
        ?.let { ClassName(pathClassName.packageName, it) }
        ?: pathClassName

/**
 * The inline types of parameters that operations of one path share ([sharedInlineParameterModels]), by the class
 * that declares them: the class of the path, [pathClassName], and for the operations of a value of an enum path
 * parameter the holder of that parameter ([typeOwnerClassName]). Every class that declares the types of one of
 * [operations] has an entry.
 */
internal fun Map<HttpMethod, Route>.sharedInlineParameterModelsByOwner(
    config: RenderConfig,
    pathClassName: ClassName,
): Map<ClassName, List<InlineParameterModel>> =
    entries.sortedBy { it.key.value }
        .groupBy({ [method, route] -> route.typeOwnerClassName(method, config, pathClassName) }) { it.value }
        .mapValues { [_, routes] -> routes.sharedInlineParameterModels() }

private class PlacedOperation(val route: Route, val method: HttpMethod, val classNames: List<String>)

/** A class of the holders of one parent, with the names its nested classes have, in lower case ([uniqueNames]). */
private class TypeHolderNode(val taken: MutableSet<String>) {
    val children = linkedMapOf<String, Pair<String, TypeHolderNode>>()
}

/**
 * The steps of this route as its node is placed in the tree, which is [size] classes deep: all of them, or those
 * without the empty segment of a trailing slash (`ApiTree.buildTree`).
 */
private fun Route.placedSteps(size: Int): List<PathStep>? {
    val steps = segments.flatMap(PathSegment::toSteps)
    if (steps.size == size) return steps
    return segments.filterNot { it is PathSegment.Literal && it.name.isEmpty() }.flatMap(PathSegment::toSteps)
        .takeIf { it.size == size }
}

private val MethodClassNames: Set<String> =
    listOf(
        HttpMethod.Get, HttpMethod.Put, HttpMethod.Post, HttpMethod.Delete, HttpMethod.Head, HttpMethod.Options,
        HttpMethod.Trace, HttpMethod.Patch,
    ).mapTo(mutableSetOf()) { methodTypeName(it).lowercase() }

/**
 * Where the operations of this tree declare their types ([PathTypeOwners]).
 *
 * An operation declares them in its own class, which the class of its path declares. The operations that are one
 * operation of the document, generated per value of an enum path parameter (and, for a parameter that is a union of
 * an enum and another type, once more for the values of that other type), declare them in a holder instead: a class
 * for the parameter, and one for each step below it, in the class of the step above the parameter. A holder is named
 * like the class of its step, a parameter without `Path`. When that is the name of a class of its parent (the class
 * of `/v1/service` next to `/v1/{service}`, of a value `service`, or of an operation), it is numbered with the first
 * number from 2 that is free, in the order of the tree.
 */
internal fun ApiTree.pathTypeOwners(config: RenderConfig): PathTypeOwners {
    val rootName = rootClassName(config).simpleName
    val placed = mutableListOf<PlacedOperation>()
    // The names of the classes each class of a path declares, and of the classes of the client package.
    val declared = mutableMapOf<List<String>, MutableSet<String>>()
    fun visit(nodes: List<PathNode>, operations: Set<HttpMethod>, parents: List<String>) {
        val names = nodes.uniqueNames(operations, topLevel = parents.isEmpty())
        val nested = if (parents.isEmpty()) listOf(rootName) else operations.map(::methodTypeName)
        declared[parents] = (names.map { it.simpleName } + nested).mapTo(mutableSetOf()) { it.lowercase() }
        nodes.zip(names).forEach { [node, name] ->
            val classNames = parents + name.simpleName
            node.operations.forEach { [method, route] -> placed += PlacedOperation(route, method, classNames) }
            visit(node.children, node.operations.keys, classNames)
        }
    }
    visit(children, operations.keys, emptyList())

    val classNames = linkedMapOf<Pair<String, String>, List<String>>()
    val holders = mutableListOf<PathTypeHolder>()
    val parents = mutableMapOf<List<String>, TypeHolderNode>()
    placed.groupBy { it.route.segments.sourcePathClassKey() to it.method.value }.forEach { [key, operations] ->
        val steps = operations.map { it.route.placedSteps(it.classNames.size) }
        val size = steps.first()?.size
        val expanded = steps.filterNotNull().takeIf { it.size == steps.size && it.all { each -> each.size == size } }
            ?.takeIf { all -> all.any { each -> each.any { it.segment is PathSegment.FixedValue } } }
        if (expanded == null) {
            operations.forEach { classNames[key] = it.classNames }
            return@forEach
        }
        // The steps that are a value of a parameter for one of the operations: the parameter is their holder.
        val parameters = expanded.first().indices.mapNotNull { index ->
            expanded.firstNotNullOfOrNull { it[index].segment as? PathSegment.FixedValue }?.let { index to it.sourceName }
        }.toMap()
        val first = parameters.keys.min()
        val parentNames = operations.first().classNames.take(first)
        var node = parents.getOrPut(parentNames) { TypeHolderNode(declared.getValue(parentNames)) }
        val owner = parentNames.toMutableList()
        var path = expanded.first().take(first).joinToString("") { it.joinedBy + it.segment.pathClassKeyText() + it.trailing }
        for (index in first until expanded.first().size) {
            val step = expanded.first()[index]
            val parameter = parameters[index]
            val text = parameter?.let { "{$it}" } ?: step.segment.pathClassKeyText()
            path += step.joinedBy + text + step.trailing
            val topLevel = owner.isEmpty()
            val [name, child] = node.children.getOrPut(step.joinedBy + text) {
                val base = parameter?.toPascalCase() ?: step.segment.routeSegmentSimpleName(topLevel = false)
                val suffix = if (node.taken.add(base.lowercase())) null
                else generateSequence(2) { it + 1 }.first { node.taken.add("$base$it".lowercase()) }
                val name = (base + suffix?.toString().orEmpty()).toPathClassName(topLevel)
                if (parameter != null) holders += PathTypeHolder(owner + name, path, parameter, suffix)
                // The classes of the operations of a holder are declared in it, whichever they are.
                name to TypeHolderNode(MethodClassNames.toMutableSet())
            }
            owner += name
            node = child
        }
        classNames[key] = owner
    }
    return PathTypeOwners(classNames, holders)
}

private fun PathSegment.pathClassKeyText(): String = listOf(this).pathClassKey()

/**
 * The types that the holders of a tree declare ([pathTypeOwners]), collected while the classes of the paths are
 * generated: each operation of a value of an enum path parameter gives the types it declares, which are the same for
 * every value, and the class above the parameter declares the holders with them.
 */
internal class PathTypeHolderSpecs {
    private val types = linkedMapOf<List<String>, MutableList<TypeSpec>>()

    /** [type] is declared in [owner], once. */
    fun add(owner: ClassName, type: TypeSpec) {
        val declared = types.getOrPut(owner.simpleNames) { mutableListOf() }
        if (declared.none { it.name == type.name }) declared += type
    }

    /** [operation] without the types it declares, which the class [owner] of a holder declares instead. */
    fun hold(owner: ClassName, operation: TypeSpec): TypeSpec {
        operation.typeSpecs.forEach { add(owner, it) }
        return operation.toBuilder().apply { typeSpecs.clear() }.build()
    }

    /**
     * The holders that the class [parent] declares, or the client package when it is empty: those with types to
     * declare. [declared] are the names of the classes [parent] declares itself, none of which is a holder.
     */
    fun holdersOf(parent: List<String>, declared: Set<String>): List<TypeSpec> =
        nestedNames(parent).filterNot { it in declared }.map { holder(parent + it) }

    private fun nestedNames(owner: List<String>): List<String> =
        types.keys.filter { it.size > owner.size && it.subList(0, owner.size) == owner }.map { it[owner.size] }.distinct()

    private fun holder(classNames: List<String>): TypeSpec =
        TypeSpec.objectBuilder(classNames.last())
            .addTypes(types[classNames].orEmpty())
            .addTypes(nestedNames(classNames).map { holder(classNames + it) })
            .build()
}
