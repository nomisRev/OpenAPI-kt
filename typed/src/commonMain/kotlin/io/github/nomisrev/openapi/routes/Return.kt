package io.github.nomisrev.openapi.routes

import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.PathSegment
import io.github.nomisrev.openapi.parser.Operation
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.parser.Response
import io.github.nomisrev.openapi.parser.StatusCodeOrRange
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.resolveComponent
import io.github.nomisrev.openapi.registry.token
import io.github.nomisrev.openapi.registry.toModel
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode

context(ctx: Registry)
suspend fun resolveReturns(
    path: String,
    segments: List<PathSegment>,
    method: HttpMethod,
    operation: Operation,
): Route.Returns {
    val exactResponses = operation.responses.responses.filterKeys { it is StatusCodeOrRange.Code }
    val responseRanges = operation.responses.responses.filterKeys { it is StatusCodeOrRange.Range }
    return Route.Returns(
        default = operation.responses.default?.resolve()?.toReturnType(path, segments, method, "default"),
        responses = exactResponses.entries.associate { entry ->
            val statusCode = (entry.key as StatusCodeOrRange.Code).value
            HttpStatusCode.fromValue(statusCode) to entry.value.resolve().toReturnType(path, segments, method, entry.key.token())
        },
        responseRanges = responseRanges.entries.associate { entry ->
            val range = entry.key as StatusCodeOrRange.Range
            range to entry.value.resolve().toReturnType(path, segments, method, range.token())
        },
        extensions = operation.responses.extensions
    )
}

/**
 * The models of the content of a response. [status] is the key the operation declares the response under (`200`,
 * `4XX`, `default`): a body that a `$ref` that is a JSON Pointer leads into, or that is such a `$ref` into the body of
 * another response, is named after it ([Registry.responseBodyName]), every other one is `Response`.
 */
context(ctx: Registry)
private suspend fun Response.toReturnType(
    path: String,
    segments: List<PathSegment>,
    method: HttpMethod,
    status: String,
): Route.ReturnType {
    val name = NamingContext.path(segments, method).nest(NamingContext.Response)
    return Route.ReturnType(
        types = content.entries.mapNotNull { [contentType, mediaType] ->
            val parsed = ContentType.parse(contentType)
            val schema = mediaType.schema
            when {
                schema != null -> {
                    val body = NamingContext.path(segments, method).nest(ctx.responseBodyName(path, method, status, contentType, schema))
                    Pair(parsed, schema.toModel(body, if (parsed.isJsonLike()) SchemaContext.JsonRead else SchemaContext.Read))
                }
                // Only `itemSchema`: the content is a stream of items, described by [Route.ReturnType.streams].
                mediaType.itemSchema != null -> null
                // Neither: the media type alone says how the content is read. `example` and `examples` never do.
                else -> {
                    val model: Model = parsed.schemalessModelOrNull(name, SchemaContext.Read)
                        ?: Model.RawResponse(description = null, isNullable = false, title = null)
                    Pair(parsed, model)
                }
            }
        }.toMap(),
        extensions = extensions,
        streams = content.entries.mapNotNull { [contentType, mediaType] ->
            mediaType.itemSchema?.let { itemSchema ->
                val parsed = ContentType.parse(contentType)
                Pair(parsed, itemSchema.toStream(parsed, name))
            }
        }.toMap(),
    )
}

context(ctx: Registry)
private fun ReferenceOr<Response>.resolve(): Response =
    resolveComponent("responses", ctx.openAPI.components.responses, ctx.openAPI) { it as? Response }
