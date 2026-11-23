@file:Suppress("TooManyFunctions")
package io.github.nomisrev.openapi

import io.github.nomisrev.openapi.parser.Server
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.pipeline.SchemaTransformerEngine
import io.github.nomisrev.openapi.registry.DefaultDiscriminatorValueExtensions
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.routes.Route
import io.github.nomisrev.openapi.routes.SchemaContext
import io.github.nomisrev.openapi.routes.toRoutes
import io.github.nomisrev.openapi.transformers.topLevelNames
import io.ktor.http.HttpMethod
import kotlin.collections.flatMapTo

data class ApiTree(
    val name: String,
    val operations: Map<HttpMethod, Route>,
    val children: List<PathNode>,
    val models: List<Model> = emptyList(),
    val servers: List<Server> = emptyList(),
    /** Schemas that are generated differently from how they are declared, as the warning for each. */
    val warnings: List<String> = emptyList(),
    /** The category of each of [warnings] that has one, by its message (see [Registry.warn]). */
    val warningCategories: Map<String, String> = emptyMap(),
    /**
     * The inline types of this tree that are a schema of the request body of an operation, used through a `$ref` that
     * is a JSON Pointer: the name of each, with the name its target has in the operation that declares the body
     * ([Registry.requestBodyUses]). Each is declared where the reference stands, as if the schema was written there.
     */
    val requestBodyUses: Map<NamingContext, NamingContext> = emptyMap(),
    /**
     * As [requestBodyUses], for the inline types that are the schema of a parameter of an operation, or a schema
     * inside it ([Registry.parameterUses]).
     */
    val parameterUses: Map<NamingContext, NamingContext> = emptyMap(),
    /**
     * As [requestBodyUses], for the inline types that are the schema of a response of an operation, or a schema
     * inside it ([Registry.responseBodyUses]).
     */
    val responseBodyUses: Map<NamingContext, NamingContext> = emptyMap(),
)

/**
 * A node of the tree: one step of a path ([PathStep]). [joinedBy] and [trailing] say how the step is written in the
 * path, `/` and nothing for a segment between slashes, and are the text of a [PathSegment.Composite] between its steps
 * (`.` for `json` in `{id}.json`). Two nodes with one [segment] and different text are different paths.
 */
data class PathNode(
    val segment: PathSegment,
    val operations: Map<HttpMethod, Route>,
    val children: List<PathNode>,
    val joinedBy: String = "/",
    val trailing: String = "",
)

fun Iterable<Route>.buildTree(
    name: String,
    models: List<Model> = emptyList(),
    servers: List<Server> = emptyList(),
): ApiTree {
    val routes = validatedConcreteRoutes()
    val pathsByResource = routes.groupBy(Route::resourceSegments) { it.path }.mapValues { it.value.toSet() }
    val placements = routes.map { route ->
        val resource = route.resourceSegments()
        Placement(
            if (pathsByResource.getValue(resource).size > 1) route.segments.flatMap(PathSegment::toSteps) else resource,
            route,
        )
    }

    return ApiTree(
        name = name,
        operations = placements.operations(),
        children = placements.childNodes(parentSegments = emptyList()),
        models = models,
        servers = servers,
    )
}

/**
 * The node a route is placed on: its segments without the empty ones of a trailing slash (`/owners/`) or a double
 * slash (`/a//b`), so a path that is the only one of its resource is named as it is without them. When two paths share
 * these segments (`/owners` and `/owners/`), each keeps its own, and an empty segment is a node of its own. The route
 * keeps its [Route.segments] either way, so it requests its path as written.
 */
private fun Route.resourceSegments(): List<PathStep> =
    segments.filterNot { it is PathSegment.Literal && it.name.isEmpty() }.flatMap(PathSegment::toSteps)

private tailrec suspend fun Set<NamingContext.Reference>.topLevelModels(registry: Registry): List<Model> {
    val models = with(registry) { map { it.toModel() } }
    val newNames = models.flatMapTo(mutableSetOf()) { it.topLevelNames() }
    return if (newNames == this) models else newNames.topLevelModels(registry)
}

suspend fun OpenAPI.toApiTree(
    name: String = info.title.toPascalCase(),
    preprocessor: OpenApiPreprocessor = OpenApiPreprocessor.None,
    engine: SchemaTransformerEngine = SchemaTransformerEngine.default(),
    discriminatorValueExtensions: List<String> = DefaultDiscriminatorValueExtensions,
): ApiTree {
    val preprocessed = preprocessedBy(preprocessor)
    return Registry(preprocessed, engine, discriminatorValueExtensions).use { registry ->
        val globalServers = preprocessed.servers.normalizeForClientGeneration()
        val routes = with(registry) { preprocessed.toRoutes() }
        val models = with(registry) {
            (routes.flatMapTo(mutableSetOf()) { it.topLevelNames() } + preprocessed.webhookModelNames(registry))
                .topLevelModels(registry)
        }
        preprocessed.unreferencedSchemasWarning()?.let(registry::warn)
        routes.buildTree(name = name, models = models, servers = globalServers)
            .withUnionDecisions(registry::warn)
            .copy(
                warnings = registry.warnings(),
                warningCategories = registry.warningCategories(),
                requestBodyUses = registry.requestBodyUses(),
                parameterUses = registry.parameterUses(),
                responseBodyUses = registry.responseBodyUses(),
            )
    }
}

private fun Route.topLevelNames(): Set<NamingContext.Reference> =
    parameters.topLevelNames() + returns.topLevelNames() + body.topLevelNames()

private fun Route.Bodies?.topLevelNames(): Set<NamingContext.Reference> =
    this?.types.orEmpty().flatMapTo(mutableSetOf()) { [_, body] ->
        when (body) {
            is Route.Body.Multipart.Value -> body.parameters.flatMap { it.type.topLevelNames() }
            is Route.Body.Multipart.Ref -> body.value.topLevelNames()
            is Route.Body.FormUrlEncoded -> body.parameters.flatMap { it.type.topLevelNames() }
            is Route.Body.SetBody -> body.type.topLevelNames()
            is Route.Body.CallerSet -> emptySet()
            is Route.Body.OverloadedBody -> body.type.topLevelNames()
        }
    }

private fun Route.Returns.topLevelNames(): Set<NamingContext.Reference> {
    val defaultNested = default?.models.orEmpty().flatMapTo(mutableSetOf()) { it.topLevelNames() }
    val responsesNested = responses.values.flatMapTo(mutableSetOf()) { returnType ->
        returnType.models.flatMap { it.topLevelNames() }
    }
    val responseRangesNested = responseRanges.values.flatMapTo(mutableSetOf()) { returnType ->
        returnType.models.flatMap { it.topLevelNames() }
    }
    return defaultNested + responsesNested + responseRangesNested
}

private fun List<Route.Input>.topLevelNames(): Set<NamingContext.Reference> =
    flatMapTo(mutableSetOf()) { input ->
        input.type.topLevelNames()
    }

private fun List<Server>.normalizeForClientGeneration(): List<Server> {
    if (size != 1) return this
    val only = first()
    val isImplicitDefault = only.url == "/" &&
        only.description == null &&
        only.variables.isNullOrEmpty() &&
        only.extensions.isNullOrEmpty()
    return if (isImplicitDefault) emptyList() else this
}

/** A route and the steps of its node that are still to be placed below the current one. */
private class Placement(val remaining: List<PathStep>, val route: Route) {
    fun next(): Placement = Placement(remaining.drop(1), route)
}

/** The operations of the node the placements end on. Two would be one path, which [validatedConcreteRoutes] keeps once. */
private fun List<Placement>.operations(): Map<HttpMethod, Route> =
    filter { it.remaining.isEmpty() }.fold(mutableMapOf()) { operations, placement ->
        val route = placement.route
        val previous = operations.put(route.method, route)
        check(previous == null) { "Two operations on one node: ${previous?.descriptor()} and ${route.descriptor()}" }
        operations
    }

/**
 * The child nodes of the placements that continue below this node, in the order their first route is declared.
 *
 * Segments with one [identityKey] share a node, so a fixed enum value `secret_scanning` and the literal
 * `secret-scanning` are one resource. Their spellings are distinct paths, though, and each route requests its own: a
 * spelling joins a node of its identity only when none of their routes has the same method and the same identity below
 * it, and is a node of its own otherwise. One spelling stays on one node, so no operation replaces another.
 */
private fun List<Placement>.childNodes(parentSegments: List<PathSegment>): List<PathNode> {
    val spellings = filter { it.remaining.isNotEmpty() }
        .groupBy { it.remaining.first().spellingKey() to it.remaining.first().parameterShape() }.values
    val clusters = mutableListOf<MutableList<Placement>>()
    for (spelling in spellings) {
        val identity = spelling.first().remaining.first().identityKey()
        val cluster = clusters.firstOrNull { cluster ->
            cluster.first().remaining.first().identityKey() == identity &&
                cluster.all { it.remaining.first().canShareNodeWith(spelling.first().remaining.first()) } &&
                !cluster.sharesAnOperationWith(spelling)
        }
        if (cluster != null) cluster += spelling else clusters += spelling.toMutableList()
    }
    // The spellings of one node are placed in the order of their first route, so the children of the node, and which
    // of two with one Kotlin name is suffixed, follow the order the routes are declared in.
    val order = withIndex().associate { [index, placement] -> placement to index }
    return clusters.map { cluster -> cluster.sortedBy { order.getValue(it) }.toNode(parentSegments) }
}

private fun List<Placement>.toNode(parentSegments: List<PathSegment>): PathNode {
    val first = first()
    val firstSegment = first.remaining.first().segment
    val segment = drop(1).fold(firstSegment) { segment, placement ->
        val head = placement.remaining.first().segment
        segment.requireCompatibleWith(
            other = head,
            nodePath = parentSegments + firstSegment,
            existingRoute = first.route,
            incomingRoute = placement.route,
        )
        segment.preferredRepresentation(head)
    }
    val below = map(Placement::next)
    return PathNode(
        segment = segment,
        operations = below.operations(),
        children = below.childNodes(parentSegments + firstSegment),
        joinedBy = first.remaining.first().joinedBy,
        trailing = first.remaining.first().trailing,
    )
}

/** Whether a route of these placements and one of [other] would end on one node with one method. */
private fun List<Placement>.sharesAnOperationWith(other: List<Placement>): Boolean {
    val operations = mapTo(mutableSetOf()) { it.route.method to it.remaining.drop(1).map(PathStep::identityKey) }
    return other.any { (it.route.method to it.remaining.drop(1).map(PathStep::identityKey)) in operations }
}

/**
 * Normalizes a raw path segment string so that hyphen-separated names (used in literal URL
 * segments like "secret-scanning") and underscore-separated names (used in OpenAPI enum values
 * like "secret_scanning") are treated as equivalent for identity and compatibility purposes.
 */
private fun String.normalizeSegmentSeparators(): String = replace('-', '_')

/** The step as it is sent: a literal and a fixed enum value with one wire value are one spelling. */
private fun PathStep.spellingKey(): String =
    segment.spellingKey() + identitySuffix() + if (fromComposite) "|composite:${segment.compatibilityDescription()}" else ""

/** The resource a step names: spellings that differ only by `-` and `_` name one. */
private fun PathStep.identityKey(): String = segment.identityKey() + identitySuffix()

/**
 * What distinguishes two steps with one name: how they are joined to the step before them, and what trails the last
 * one. Empty for the steps of a path of `/`-separated segments, so their identity is that of their segment.
 */
private fun PathStep.identitySuffix(): String =
    if (joinedBy == "/" && trailing.isEmpty()) "" else "|$joinedBy|$trailing"

/**
 * Whether two steps of one identity can be one node. Each operation declares its path parameters itself, so two can
 * declare one parameter as different types (`string` and `integer`, `string` and `uuid`). A node takes the parameter
 * once, so those are a node each, and an operation is reached only with the type it declares.
 */
private fun PathStep.canShareNodeWith(other: PathStep): Boolean = parameterShape() == other.parameterShape()

/**
 * What decides the Kotlin type of a parameter step, and so which declarations of it are one node: its model without
 * descriptions, validation keywords and defaults. `null` for a step that is not a parameter.
 */
private fun PathStep.parameterShape(): PathSegment? = when (segment) {
    is PathSegment.Parameter, is PathSegment.OverloadedParameter -> segment.normalizedForCompatibility()
    is PathSegment.FixedValue, is PathSegment.Literal, is PathSegment.Composite -> null
}

private fun PathSegment.spellingKey(): String = when (this) {
    is PathSegment.Literal -> "literal:$name"
    is PathSegment.FixedValue -> "literal:$wireValue"
    is PathSegment.Parameter -> "parameter:$name"
    is PathSegment.OverloadedParameter -> "parameter:$name"
    is PathSegment.Composite -> "composite:$name"
}

private fun PathSegment.identityKey(): String = when (this) {
    is PathSegment.Literal -> "literal:${name.normalizeSegmentSeparators()}"
    is PathSegment.FixedValue -> "literal:${wireValue.normalizeSegmentSeparators()}"
    is PathSegment.Parameter -> "parameter:$name"
    is PathSegment.OverloadedParameter -> "parameter:$name"
    is PathSegment.Composite -> "composite:$name"
}

private fun PathSegment.preferredRepresentation(other: PathSegment): PathSegment = when {
    this is PathSegment.FixedValue -> this
    other is PathSegment.FixedValue -> other
    // Operations may declare one parameter with different validation keywords or defaults. The node is all of them,
    // so it keeps those only when every declaration has the same, whatever the order of the routes.
    this is PathSegment.Parameter && other is PathSegment.Parameter && !model.sameValidationAs(other.model) ->
        copy(model = model.withoutValidation())
    else -> this
}

/** Whether two models of one shape also have the same validation keywords and defaults. */
private fun Model.sameValidationAs(other: Model): Boolean =
    normalizedForCompatibility() == other.normalizedForCompatibility()

/**
 * The model without its validation keywords (`minLength`, `pattern`, `maximum`, `maxItems`) and its default. They do
 * not change the Kotlin type of a path parameter or how it is written into the path, so two declarations of one path
 * parameter that differ only by them are one parameter.
 */
private fun Model.withoutValidation(): Model = when (this) {
    is Model.Primitive.Int -> copy(default = null, constraint = null)
    is Model.Primitive.Long -> copy(default = null, constraint = null)
    is Model.Primitive.Float -> copy(default = null, constraint = null)
    is Model.Primitive.Double -> copy(default = null, constraint = null)
    is Model.Primitive.Boolean -> copy(default = null)
    is Model.Primitive.String -> copy(default = null, constraint = null)
    is Model.Collection -> copy(inner = inner.withoutValidation(), default = null, constraint = null)
    is Model.Enum -> copy(inner = inner.withoutValidation(), default = null)
    else -> this
}

private val SharedPathNodeNamingContext = NamingContext.reference("Shared", SchemaContext.Null)

private fun PathSegment.requireCompatibleWith(
    other: PathSegment,
    nodePath: List<PathSegment>,
    existingRoute: Route,
    incomingRoute: Route,
) {
    if (normalizedForCompatibility() == other.normalizedForCompatibility()) return

    val conflicts = listOf(
        existingRoute to compatibilityDescription(),
        incomingRoute to other.compatibilityDescription(),
    ).sortedBy { [route, _] -> route.descriptor() }

    val routes = conflicts.joinToString(separator = "; ") { [route, segment] ->
        "${route.descriptor()} -> $segment"
    }
    throw IllegalArgumentException(
        "Conflicting shared path parameter node '${nodePath.toPathTemplate()}': " +
            "$routes. Shared path nodes must resolve to the same segment shape."
    )
}

private fun Route.descriptor(): String = "${method.value} $path"

private fun Iterable<Route>.validatedConcreteRoutes(): List<Route> {
    val routes = toList()
    if (routes.isEmpty()) return routes

    val duplicatesByDescriptor = routes.groupBy { route -> route.descriptor() }
    for (descriptor in duplicatesByDescriptor.keys.sorted()) {
        val duplicates = duplicatesByDescriptor.getValue(descriptor)
        val variants = duplicates
            .map(Route::normalizedForConcreteCollision)
            .distinct()
        if (variants.size > 1) {
            val details = variants
                .map(Route::concreteCollisionDescription)
                .sorted()
                .joinToString(separator = "; ")
            throw IllegalArgumentException(
                "Conflicting concrete route '$descriptor': $details"
            )
        }
    }

    val seen = mutableSetOf<String>()
    return routes.filter { route ->
        seen.add(route.descriptor())
    }
}

private fun List<PathSegment>.toPathTemplate(): String {
    val path = joinToString(separator = "/") { segment ->
        when (segment) {
            is PathSegment.FixedValue -> segment.wireValue
            is PathSegment.Literal -> segment.name
            is PathSegment.Parameter -> "{${segment.name}}"
            is PathSegment.OverloadedParameter -> "{${segment.name}}"
            is PathSegment.Composite -> segment.name
        }
    }
    return if (path.isEmpty()) "/" else "/$path"
}

private fun PathSegment.normalizedForCompatibility(): PathSegment = when (this) {
    is PathSegment.FixedValue -> PathSegment.Literal(wireValue.normalizeSegmentSeparators())
    is PathSegment.Literal -> PathSegment.Literal(name.normalizeSegmentSeparators())
    is PathSegment.Parameter -> copy(model = model.normalizedForCompatibility().withoutValidation())
    is PathSegment.OverloadedParameter -> copy(type = type.normalizedForCompatibility() as Model.Union)
    is PathSegment.Composite -> copy(
        parts = parts.map { part ->
            if (part is PathSegment.Composite.Part.Param) {
                part.copy(model = part.model.normalizedForCompatibility().withoutValidation())
            } else {
                part
            }
        }
    )
}

private fun Route.normalizedForConcreteCollision(): Route = copy(
    summary = null,
    segments = segments.map(PathSegment::normalizedForCompatibility),
    body = body.normalizedForConcreteCollision(),
    parameters = parameters.map(Route.Input::normalizedForConcreteCollision),
    returns = returns.normalizedForConcreteCollision(),
    extensions = emptyMap(),
)

private fun Route.Input.normalizedForConcreteCollision(): Route.Input =
    copy(type = type.normalizedForCompatibility(), description = null)

private fun Route.Bodies?.normalizedForConcreteCollision(): Route.Bodies? =
    this?.copy(
        types = types.mapValues { [_, body] -> body.normalizedForConcreteCollision() },
        extensions = emptyMap(),
    )

private fun Route.Body.normalizedForConcreteCollision(): Route.Body = when (this) {
    is Route.Body.SetBody -> copy(
        type = type.normalizedForCompatibility(),
        description = null,
        extensions = emptyMap(),
    )

    is Route.Body.CallerSet -> copy(description = null, extensions = emptyMap())

    is Route.Body.OverloadedBody -> copy(
        type = type.normalizedForCompatibility() as Model.Union,
        description = null,
        extensions = emptyMap(),
    )

    is Route.Body.FormUrlEncoded -> copy(
        parameters = parameters.map { it.copy(type = it.type.normalizedForCompatibility()) },
        description = null,
        extensions = emptyMap(),
    )

    is Route.Body.Multipart.Value -> copy(
        parameters = parameters.map { it.copy(type = it.type.normalizedForCompatibility()) },
        description = null,
        extensions = emptyMap(),
    )

    is Route.Body.Multipart.Ref -> copy(
        value = value.normalizedForCompatibility(),
        description = null,
        extensions = emptyMap(),
    )
}

private fun Route.Returns.normalizedForConcreteCollision(): Route.Returns = copy(
    default = default?.normalizedForConcreteCollision(),
    responses = responses.mapValues { [_, value] -> value.normalizedForConcreteCollision() },
    extensions = emptyMap(),
)

private fun Route.ReturnType.normalizedForConcreteCollision(): Route.ReturnType = copy(
    types = types.mapValues { [_, model] -> model.normalizedForCompatibility() },
    extensions = emptyMap(),
    streams = streams.mapValues { [_, stream] -> stream.mapModels { it.normalizedForCompatibility() } },
)

private fun Route.concreteCollisionDescription(): String = buildString {
    append("parameters=")
    append(parameters.joinToString(prefix = "[", postfix = "]") { input ->
        "${input.input.name.lowercase()}:${input.name}:${input.type.compatibilityDescription()}"
    })
    append(", body=")
    append(body?.types?.entries?.joinToString(prefix = "[", postfix = "]") { [contentType, body] ->
        "$contentType:${body.concreteCollisionDescription()}"
    } ?: "null")
    append(", returns=")
    append(returns.concreteCollisionDescription())
    append(", deprecated=")
    append(deprecated)
}

private fun Route.Body.concreteCollisionDescription(): String = when (this) {
    is Route.Body.SetBody -> "SetBody(${type.compatibilityDescription()})"
    is Route.Body.OverloadedBody -> "OverloadedBody(${type.compatibilityDescription()})"
    is Route.Body.CallerSet -> "CallerSet($contentType)"
    is Route.Body.FormUrlEncoded ->
        "FormUrlEncoded(${parameters.joinToString { "${it.name}:${it.type.compatibilityDescription()}" }})"

    is Route.Body.Multipart.Value ->
        "MultipartValue(${parameters.joinToString { "${it.name}:${it.type.compatibilityDescription()}" }})"

    is Route.Body.Multipart.Ref -> "MultipartRef(${value.compatibilityDescription()})"
}

private fun Route.Returns.concreteCollisionDescription(): String = buildString {
    append("default=")
    append(default?.concreteCollisionDescription() ?: "null")
    append(", responses=")
    append(
        responses.entries
            .sortedBy { it.key.value }
            .joinToString(prefix = "[", postfix = "]") { [status, response] ->
                "${status.value}:${response.concreteCollisionDescription()}"
            }
    )
}

private fun Route.ReturnType.concreteCollisionDescription(): String =
    types.entries
        .sortedBy { it.key.toString() }
        .joinToString(prefix = "[", postfix = "]") { [contentType, model] ->
            "$contentType:${model.compatibilityDescription()}"
        } + streams.entries
        .sortedBy { it.key.toString() }
        .joinToString(prefix = "[", postfix = "]") { [contentType, stream] ->
            "$contentType:${stream::class.simpleName}(${stream.models.joinToString { it.compatibilityDescription() }})"
        }

private fun Model.normalizedForCompatibility(): Model = when (this) {
    is Model.Collection -> normalizedForCompatibility()
    is Model.Dictionary -> copy(inner = inner.normalizedForCompatibility(), description = null, title = null)
    is Model.DiscriminatedObject -> normalizedForCompatibility()
    is Model.Enum -> normalizedForCompatibility()
    is Model.Object -> normalizedForCompatibility()
    is Model.OneOf -> normalizedForCompatibility()
    is Model.AnyOf -> normalizedForCompatibility()

    is Model.ByteArray,
    is Model.RawResponse,
    is Model.Date,
    is Model.DateTime,
    is Model.FreeFormJson,
    is Model.Primitive.Boolean,
    is Model.Primitive.Double,
    is Model.Primitive.Float,
    is Model.Primitive.Int,
    is Model.Primitive.Long,
    is Model.Primitive.String,
    is Model.Primitive.Unit,
    is Model.Reference,
    is Model.Uuid -> clearedCompatibilityMetadata()
}

private fun Model.Collection.normalizedForCompatibility(): Model = copy(
    inner = inner.normalizedForCompatibility(),
    description = null,
    title = null,
)

private fun Model.DiscriminatedObject.normalizedForCompatibility(): Model = copy(
    context = SharedPathNodeNamingContext,
    abstractProperties = abstractProperties.mapValues { [_, property] ->
        property.copy(model = property.model.normalizedForCompatibility())
    },
    subtypes = subtypes.map { subtype ->
        subtype.copy(
            context = SharedPathNodeNamingContext,
            description = null,
            title = null,
            properties = subtype.properties.mapValues { [_, property] ->
                property.copy(model = property.model.normalizedForCompatibility())
            },
            additionalProperties = subtype.additionalProperties.normalizedForCompatibility(),
        )
    },
    description = null,
    title = null,
)

private fun Model.Enum.normalizedForCompatibility(): Model = copy(
    context = SharedPathNodeNamingContext,
    inner = inner.normalizedForCompatibility(),
    description = null,
    title = null,
)

private fun Model.Object.normalizedForCompatibility(): Model = copy(
    context = SharedPathNodeNamingContext,
    description = null,
    title = null,
    properties = properties.mapValues { [_, property] ->
        property.copy(model = property.model.normalizedForCompatibility())
    },
    additionalProperties = additionalProperties.normalizedForCompatibility(),
)

private fun Model.OneOf.normalizedForCompatibility(): Model = copy(
    context = SharedPathNodeNamingContext,
    cases = cases.map { case ->
        case.copy(model = case.model.normalizedForCompatibility())
    },
    description = null,
    title = null,
)

private fun Model.AnyOf.normalizedForCompatibility(): Model = copy(
    context = SharedPathNodeNamingContext,
    cases = cases.map { case ->
        case.copy(model = case.model.normalizedForCompatibility())
    },
    description = null,
    title = null,
)

private fun Model.clearedCompatibilityMetadata(): Model =
    if (this is Model.ByteArray) copy(description = null, title = null)
    else if (this is Model.Date) copy(description = null, title = null)
    else if (this is Model.DateTime) copy(description = null, title = null)
    else if (this is Model.FreeFormJson) copy(description = null, title = null)
    else if (this is Model.Primitive.Boolean) copy(description = null, title = null)
    else if (this is Model.Primitive.Double) copy(description = null, title = null)
    else if (this is Model.Primitive.Float) copy(description = null, title = null)
    else if (this is Model.Primitive.Int) copy(description = null, title = null)
    else if (this is Model.Primitive.Long) copy(description = null, title = null)
    else if (this is Model.Primitive.String) copy(description = null, title = null)
    else if (this is Model.Primitive.Unit) copy(description = null, title = null)
    else if (this is Model.Reference) copy(
        context = SharedPathNodeNamingContext,
        description = null,
        title = null,
    )
    else if (this is Model.Uuid) copy(description = null, title = null)
    else if (this is Model.RawResponse) copy(description = null, title = null)
    else error("Unsupported model: $this")

private fun Model.Object.AdditionalProperties.normalizedForCompatibility(): Model.Object.AdditionalProperties =
    when (this) {
        is Model.Object.AdditionalProperties.Allowed -> this
        is Model.Object.AdditionalProperties.Schema ->
            Model.Object.AdditionalProperties.Schema(value.normalizedForCompatibility())
    }

private fun PathSegment.compatibilityDescription(): String = when (val segment = normalizedForCompatibility()) {
    is PathSegment.FixedValue -> "FixedValue(wireValue=${segment.wireValue})"
    is PathSegment.Literal -> "Literal(name=${segment.name})"
    is PathSegment.Parameter -> "Parameter(name=${segment.name}, model=${segment.model.compatibilityDescription()})"
    is PathSegment.OverloadedParameter ->
        "OverloadedParameter(name=${segment.name}, type=${segment.type.compatibilityDescription()})"
    is PathSegment.Composite -> "Composite(name=${segment.name})"
}

@Suppress("CyclomaticComplexMethod")
private fun Model.compatibilityDescription(): String {
    val suffix = if (isNullable) "?" else ""
    return when (this) {
        is Model.ByteArray -> "ByteArray$suffix"
        is Model.RawResponse -> "RawResponse$suffix"
        is Model.Collection -> "List<${inner.compatibilityDescription()}>$suffix"
        is Model.Dictionary -> "Map<String, ${inner.compatibilityDescription()}>$suffix"
        is Model.Date -> "Date$suffix"
        is Model.DateTime -> "DateTime$suffix"
        is Model.DiscriminatedObject -> "DiscriminatedObject(discriminator=$discriminator)$suffix"
        is Model.Enum -> "Enum(values=${values.compatibilityDescription()})$suffix"
        is Model.FreeFormJson -> "FreeFormJson$suffix"
        is Model.Object -> {
            val propertiesDescription = properties.entries
                .sortedBy { it.key }
                .joinToString(prefix = "[", postfix = "]") { [name, property] ->
                    "$name:${property.model.compatibilityDescription()}"
                }
            val kind = if (isScalarWrapper) "ScalarWrapper" else "Object"
            "$kind(properties=$propertiesDescription)$suffix"
        }
        is Model.Primitive.Boolean -> "Boolean$suffix"
        is Model.Primitive.Double -> "Double$suffix"
        is Model.Primitive.Float -> "Float$suffix"
        is Model.Primitive.Int -> "Int$suffix"
        is Model.Primitive.Long -> "Long$suffix"
        is Model.Primitive.String -> "String$suffix"
        is Model.Primitive.Unit -> "Unit$suffix"
        is Model.Reference -> "Reference$suffix"
        is Model.OneOf -> "OneOf(cases=${cases.map { it.model.compatibilityDescription() }})$suffix"
        is Model.AnyOf -> "AnyOf(cases=${cases.map { it.model.compatibilityDescription() }})$suffix"
        is Model.Uuid -> "Uuid$suffix"
    }
}

private fun List<Model.EnumValue>.compatibilityDescription(): String =
    joinToString(prefix = "[", postfix = "]")
