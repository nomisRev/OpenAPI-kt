package io.github.nomisrev.openapi.routes

import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.NamingContext.RouteParam
import io.github.nomisrev.openapi.PathSegment
import io.github.nomisrev.openapi.pathTemplateParameterNames
import io.github.nomisrev.openapi.pathTemplateProblems
import io.github.nomisrev.openapi.parsePathSegments
import io.github.nomisrev.openapi.parser.Operation
import io.github.nomisrev.openapi.parser.Parameter
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.parser.Schema
import io.github.nomisrev.openapi.parser.Style
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.resolveComponent
import io.github.nomisrev.openapi.registry.toModel
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod

enum class SchemaContext {
    Write, Read, Null, JsonWrite, JsonRead, Json;

    val isJson: Boolean get() = this == Json || this == JsonRead || this == JsonWrite

    internal val direction: SchemaContext get() = when (this) {
        JsonRead -> Read
        JsonWrite -> Write
        Json -> Null
        else -> this
    }
}

/**
 * The parameters of an operation, including its path-level ones: [inputs] become arguments of the generated
 * operation, [ignored] are the header parameters OpenAPI says SHALL be ignored (see [isIgnoredHeader]).
 */
data class ResolvedParameters(
    val inputs: List<Route.Input>,
    val ignored: List<Parameter>,
)

/** What makes a parameter one parameter: its location and name, the name of a header in any case. */
private fun Parameter.identity(): Pair<String, Parameter.Input> =
    (if (input == Parameter.Input.Header) name.lowercase() else name) to input

context(ctx: Registry)
suspend fun resolveParameters(
    path: String,
    method: HttpMethod,
    operation: Operation,
): ResolvedParameters {
    val pathParameters = pathTemplateParameterNames(path)
    val declaredPathParameters = operation.parameters.map { it.resolve() }
        .filter { it.input == Parameter.Input.Path }.mapTo(mutableSetOf()) { it.name }
    pathTemplateProblems(path, declaredPathParameters, ctx.declaredPathParameterNames[path].orEmpty()).forEach(ctx::warn)
    val parameters = withMissingPathParameters(operation.parameters, pathParameters)
    val segments = parsePathSegments(path, emptyMap(), ctx.declaredPathParameterNames[path].orEmpty())
    // Per OpenAPI spec, a unique parameter is identified by (name, in).
    // Path-level parameters are prepended before operation-level ones (see withParams).
    // When both declare the same (name, in), the operation-level definition takes precedence.
    // We deduplicate by keeping the last occurrence (operation-level wins).
    // A header name is case-insensitive (RFC 9110, 5.1): `X-Id` and `x-id` are one header, sent once.
    val deduplicated = parameters
        .reversed()
        .distinctBy { it.identity() }
        .reversed()
    parameters.filter { it.input == Parameter.Input.Header }.groupBy { it.identity() }.values.forEach { same ->
        val names = same.map { it.name }.distinct()
        if (names.size > 1) {
            ctx.warn(
                "${method.value} $path declares the header parameters ${names.joinToString(", ") { "'$it'" }}, which " +
                    "are one header: header names are case-insensitive. '${same.last().name}' is generated, the " +
                    "others are ignored."
            )
        }
    }
    val [ignored, inputs] = deduplicated.partition(Parameter::isIgnoredHeader)
    return ResolvedParameters(
        inputs = inputs.mapNotNull { parameter -> parameter.toRouteInput(path, segments, method) },
        ignored = ignored,
    )
}

/**
 * OpenAPI Parameter Object: "If `in` is "header" and the `name` field is "Accept", "Content-Type" or "Authorization",
 * the parameter definition SHALL be ignored." Header names are case-insensitive. The client sends `Content-Type` from
 * the request body, `Accept` from the declared responses, and `Authorization` is described by security schemes, so
 * none of them is an argument of the operation.
 */
val Parameter.isIgnoredHeader: Boolean
    get() = input == Parameter.Input.Header && IgnoredHeaderNames.any { it.equals(name, ignoreCase = true) }

private val IgnoredHeaderNames = listOf("Accept", "Content-Type", "Authorization")

context(ctx: Registry)
private suspend fun Parameter.toRouteInput(
    path: String,
    segments: List<PathSegment>,
    method: HttpMethod,
): Route.Input? {
    val context = NamingContext.path(segments, method).nest(RouteParam(name))
    val [type, contentType] = if (schema != null) {
        schema!!.toModel(context, SchemaContext.Write).asParameterValue(schema) to null
    } else if (content.isNotEmpty()) {
        val [contentType, mediaType] = content.entries.first()
        val mediaTypeSchema = requireNotNull(mediaType.schema) {
            "Parameter $name with content $contentType without schema for ${method.value} $path"
        }
        // Not narrowed by [asParameterValue]: the value of a `content` parameter is serialized by its media type.
        val media = ContentType.parse(contentType)
        mediaTypeSchema.toModel(context, if (media.isJsonLike()) SchemaContext.JsonWrite else SchemaContext.Write) to media
    } else {
        error("Parameter $name without schema or content for ${method.value} $path")
    }
    // The null type has one value, `null`, which no parameter style serializes: there is nothing to send.
    if (contentType == null && (type as? Model.FreeFormJson)?.isNull == true) {
        check(input != Parameter.Input.Path) {
            "${method.value} $path declares the path parameter '$name' with `type: \"null\"`. A path segment cannot " +
                "be null, so the path cannot be built."
        }
        ctx.warn(
            "${method.value} $path declares the ${input.value} parameter '$name' with `type: \"null\"`, whose only " +
                "value is `null`. A ${input.value} parameter cannot be null, so the parameter is left out."
        )
        return null
    }
    val style = style ?: input.defaultStyle
    val explode = explode ?: (style == Style.form)
    if (input == Parameter.Input.Path && type.isNullable) {
        ctx.warn(
            "${method.value} $path declares the path parameter '$name' as nullable. A path segment cannot be null, " +
                "so it is generated as not nullable."
        )
    }
    val isSupported = type.isSerializableParameter(input, style, explode, hasContent = contentType != null)
    if (isSupported && contentType == null) {
        type.nullableItems()?.let { kind ->
            ctx.warn(nullableItemsWarning("${method.value} $path parameter $name", kind, "in a ${input.value}"))
        }
    }
    return Route.Input(
        name = name,
        type = if (input == Parameter.Input.Path) type.notNullable() else type,
        contentType = contentType,
        isRequired = required,
        input = input,
        description = description,
        style = style,
        explode = explode,
        isSupported = isSupported,
    )
}

/**
 * Some specs are missing path parameters even though they're defined in their path. (OpenAI - problem child)
 * We work around this by manually adding the required path parameters and assume they're required.
 */
context(ctx: Registry)
private fun withMissingPathParameters(
    parameters: List<ReferenceOr<Parameter>>,
    pathParameters: List<String>,
): List<Parameter> {
    val resolvedParameters = parameters.map { it.resolve() }
    val parameterNames = resolvedParameters.map { it.name }
    val missing = (pathParameters - parameterNames.toSet()).map { path ->
        Parameter(
            name = path,
            input = Parameter.Input.Path,
            schema = ReferenceOr.value(Schema(type = Schema.Type.Basic.String))
        )
    }

    val priorityOrder = pathParameters.withIndex().associate { it.value to it.index }
    return (missing + resolvedParameters).sortedBy { priorityOrder[it.name] ?: Int.MAX_VALUE }
}

context(ctx: Registry)
internal fun ReferenceOr<Parameter>.resolve(): Parameter =
    resolveComponent("parameters", ctx.openAPI.components.parameters, ctx.openAPI) { it as? Parameter }



/**
 * The model as a value that is never `null`: what a path parameter is, whatever its schema says, and what an `allOf`
 * next to a `type` that rejects `null` is, whatever its members say.
 */
internal fun Model.notNullable(): Model = when (this) {
    is Model.ByteArray -> copy(isNullable = false)
    is Model.RawResponse -> copy(isNullable = false)
    is Model.Collection -> copy(isNullable = false)
    is Model.Dictionary -> copy(isNullable = false)
    is Model.Date -> copy(isNullable = false)
    is Model.DateTime -> copy(isNullable = false)
    is Model.DiscriminatedObject -> copy(isNullable = false)
    is Model.Enum -> copy(isNullable = false)
    is Model.FreeFormJson -> copy(isNullable = false)
    is Model.Object -> copy(isNullable = false)
    is Model.Primitive.Boolean -> copy(isNullable = false)
    is Model.Primitive.Double -> copy(isNullable = false)
    is Model.Primitive.Float -> copy(isNullable = false)
    is Model.Primitive.Int -> copy(isNullable = false)
    is Model.Primitive.Long -> copy(isNullable = false)
    is Model.Primitive.String -> copy(isNullable = false)
    is Model.Primitive.Unit -> copy(isNullable = false)
    is Model.Reference -> copy(isNullable = false)
    is Model.OneOf -> copy(isNullable = false)
    is Model.AnyOf -> copy(isNullable = false)
    is Model.Uuid -> copy(isNullable = false)
}
