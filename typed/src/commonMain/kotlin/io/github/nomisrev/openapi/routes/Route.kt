@file:Suppress("TooManyFunctions")
package io.github.nomisrev.openapi.routes

import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.PathSegment
import io.github.nomisrev.openapi.isFlattenablePathUnion
import io.github.nomisrev.openapi.namingPathParametersWithoutIdentifier
import io.github.nomisrev.openapi.parsePathSegments
import io.github.nomisrev.openapi.toPathSegment
import io.github.nomisrev.openapi.wireValue
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.parser.Operation
import io.github.nomisrev.openapi.parser.Parameter
import io.github.nomisrev.openapi.parser.PathItem
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.parser.Server
import io.github.nomisrev.openapi.parser.StatusCodeOrRange
import io.github.nomisrev.openapi.parser.Style
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.resolveComponent
import io.github.nomisrev.openapi.routes.Route.Bodies
import io.github.nomisrev.openapi.routes.Route.Body
import io.github.nomisrev.openapi.routes.Route.Input
import io.github.nomisrev.openapi.routes.Route.Returns
import io.github.nomisrev.openapi.transformers.nestedOrNull
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.JsonElement
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.collections.flatMapTo
import kotlin.collections.mapNotNullTo
import kotlin.collections.orEmpty

context(ctx: Registry)
suspend fun OpenAPI.toRoutes(): List<Route> {
    val routes = paths.paths.entries.flatMap { [declaredPath, declared] ->
        val [path, pathItem] = declared.resolve(declaredPath, this).namingPathParameters(declaredPath, warn = true)
        suspend fun Operation.route(method: HttpMethod): Route =
            toRoute(path, method, withParams(pathItem.parameters), servers.ifEmpty { pathItem.servers.orEmpty() })
        listOfNotNull(
            pathItem.get?.route(HttpMethod.Get),
            pathItem.put?.route(HttpMethod.Put),
            pathItem.post?.route(HttpMethod.Post),
            pathItem.delete?.route(HttpMethod.Delete),
            pathItem.head?.route(HttpMethod.Head),
            pathItem.options?.route(HttpMethod.Options),
            pathItem.trace?.route(HttpMethod.Trace),
            pathItem.patch?.route(HttpMethod.Patch),
        )
    }
    val concreteOperations = routes.filter { route ->
        route.segments.all { segment ->
            segment is PathSegment.Literal ||
                (segment is PathSegment.Composite && segment.parts.none { it is PathSegment.Composite.Part.Param })
        }
    }.mapTo(mutableSetOf()) { it.method to it.path }

    return routes.flatMap { route ->
        route.expandFiniteEnumPathSegments().filterNot { expanded ->
            val shadowed = expanded !== route && (expanded.method to expanded.path) in concreteOperations
            if (shadowed) {
                ctx.warn(
                    "${route.method.value} ${route.documentPath}: the enum expansion to '${expanded.path}' is skipped " +
                        "because the explicit operation at that path takes precedence."
                )
            }
            shadowed
        }
    }
}

/**
 * The path [path] and this path item of it with a name for each path parameter whose name has no letter or digit
 * ([namingPathParametersWithoutIdentifier]): the template expressions of the path, and the path parameters the path
 * item and its operations declare under those names. Everything that is generated for the path is named from the
 * result; [warn] reports each parameter that is named.
 */
context(ctx: Registry)
private fun PathItem.namingPathParameters(path: String, warn: Boolean): Pair<String, PathItem> {
    val [named, renamed] = namingPathParametersWithoutIdentifier(path)
    if (renamed.isEmpty()) return path to this
    ctx.declaredPathParameterNames[named] = renamed.entries.associate { [declared, name] -> name to declared }
    if (warn) {
        renamed.forEach { [declared, name] ->
            ctx.warn(
                "Path '$path': the path parameter '$declared' has no letter or digit, so it is generated as '$name'. " +
                    "The path is requested as written."
            )
        }
    }
    fun List<ReferenceOr<Parameter>>.named(): List<ReferenceOr<Parameter>> = map { parameter ->
        val resolved = parameter.resolve()
        val name = renamed[resolved.name].takeIf { resolved.input == Parameter.Input.Path } ?: return@map parameter
        ReferenceOr.Value(resolved.copy(name = name))
    }
    fun Operation.named(): Operation = copy(parameters = parameters.named())
    return named to copy(
        parameters = parameters.named(),
        get = get?.named(),
        put = put?.named(),
        post = post?.named(),
        delete = delete?.named(),
        options = options?.named(),
        head = head?.named(),
        patch = patch?.named(),
        trace = trace?.named(),
    )
}

/**
 * Resolves a path item that is a `$ref` to a `components.pathItems` entry, following aliases of path item components
 * (see [resolveComponent]). OpenAPI leaves fields declared on both the referencing and the referenced path item
 * undefined; the referencing item is the more specific one, so its own fields take precedence: its summary,
 * description and servers replace the referenced ones, and its path-level parameters are added after the referenced
 * ones, so one with the same `(name, in)` overrides the referenced one like an operation parameter overrides a
 * path-level one (see [resolveParameters]). Operations are combined, and an operation declared on both fails rather
 * than one of them being dropped.
 */
private fun PathItem.resolve(path: String, document: OpenAPI): PathItem {
    val ref = ref ?: return this
    val target = ReferenceOr.Reference(ref).resolveComponent("pathItems", document.components.pathItems, document) { it as? PathItem }
    fun Operation?.merge(method: String, referenced: Operation?): Operation? {
        require(this == null || referenced == null) {
            "Path $path declares $method both inline and in its referenced path item $ref."
        }
        return this ?: referenced
    }
    return PathItem(
        ref = null,
        summary = summary ?: target.summary,
        description = description ?: target.description,
        get = get.merge("get", target.get),
        put = put.merge("put", target.put),
        post = post.merge("post", target.post),
        delete = delete.merge("delete", target.delete),
        options = options.merge("options", target.options),
        head = head.merge("head", target.head),
        patch = patch.merge("patch", target.patch),
        trace = trace.merge("trace", target.trace),
        servers = servers ?: target.servers,
        parameters = target.parameters + parameters,
        extensions = target.extensions + extensions,
    )
}

private fun Operation.withParams(pathParams: List<ReferenceOr<io.github.nomisrev.openapi.parser.Parameter>>): Operation =
    copy(parameters = pathParams + parameters)

/**
 * The segments the operation [method] of [path] is named by ([NamingContext.Path]), as its route has them before a
 * path parameter that is an enum is expanded, or `null` when the path has no such operation. The target of a `$ref`
 * that is a JSON Pointer into the operation is named by them.
 */
context(ctx: Registry)
internal suspend fun OpenAPI.operationSegments(path: String, method: HttpMethod): List<PathSegment>? {
    val [path, pathItem] = paths.paths[path]?.resolve(path, this)?.namingPathParameters(path, warn = false) ?: return null
    val operation = when (method) {
        HttpMethod.Get -> pathItem.get
        HttpMethod.Put -> pathItem.put
        HttpMethod.Post -> pathItem.post
        HttpMethod.Delete -> pathItem.delete
        HttpMethod.Head -> pathItem.head
        HttpMethod.Options -> pathItem.options
        HttpMethod.Trace -> pathItem.trace
        HttpMethod.Patch -> pathItem.patch
        else -> null
    } ?: return null
    return pathSegments(path, resolveParameters(path, method, operation.withParams(pathItem.parameters)).inputs)
}

context(ctx: Registry)
private fun pathSegments(path: String, params: List<Route.Input>): List<PathSegment> =
    parsePathSegments(
        path,
        params.filter { it.input == Parameter.Input.Path }.associate { it.name to it.type },
        ctx.declaredPathParameterNames[path].orEmpty(),
    )

context(ctx: Registry)
private suspend fun toRoute(path: String, method: HttpMethod, operation: Operation, servers: List<Server>): Route {
    val [params, ignoredParameters] = resolveParameters(path, method, operation)
    val segments = pathSegments(path, params)

    return Route(
        summary = operation.summary,
        servers = servers,
        segments = segments,
        method = method,
        parameters = params,
        body = resolveBodies(path, segments, method, operation),
        returns = resolveReturns(path, segments, method, operation),
        extensions = operation.extensions,
        deprecated = operation.deprecated,
        ignoredParameters = ignoredParameters,
    )
}

data class Route(
    val summary: String?,
    val segments: List<PathSegment>,
    val method: HttpMethod,
    val body: Bodies?,
    val parameters: List<Input>,
    val returns: Returns,
    val extensions: Map<String, JsonElement>,
    val deprecated: Boolean,
    /**
     * The `Accept`, `Content-Type` and `Authorization` header parameters the operation declares, which OpenAPI says
     * SHALL be ignored (see [isIgnoredHeader]). They are not [parameters]; they are kept so the generator can report
     * what their definitions declared.
     */
    val ignoredParameters: List<Parameter> = emptyList(),
    /** The operation or path-item servers. An empty list inherits the configured client base URL. */
    val servers: List<Server> = emptyList(),
) {
    /** The path as the document writes it, for a message: [path] with the declared name of every parameter. */
    val documentPath: String
        get() = segments.joinToString(separator = "/", prefix = "/") { segment ->
            when (segment) {
                is PathSegment.FixedValue -> segment.wireValue
                is PathSegment.Literal -> segment.name
                is PathSegment.Parameter, is PathSegment.OverloadedParameter -> "{${segment.declared}}"
                is PathSegment.Composite -> segment.declared
            }
        }

    val path: String
        get() = segments.joinToString(separator = "/", prefix = "/") { segment ->
            when (segment) {
                is PathSegment.FixedValue -> segment.wireValue
                is PathSegment.Literal -> segment.name
                is PathSegment.Parameter -> "{${segment.name}}"
                is PathSegment.OverloadedParameter -> "{${segment.name}}"
                is PathSegment.Composite -> segment.name
            }
        }

    val nested: Set<Model> = body.nested() + parameters.nested() + returns.nested()

    data class Bodies(
        /** Request bodies are optional by default! */
        val required: Boolean,
        val types: Map<ContentType, Body>,
        val extensions: Map<String, JsonElement>,
    ) {
        data class Variant(
            val contentType: ContentType,
            val body: Body,
        )

        fun variants(): List<Variant> = types.entries.map { [contentType, body] ->
            Variant(contentType, body)
        }

        /**
         * The body an operation renders when its request bodies do not each get their own overload: the first JSON
         * (including `+json`), XML, octet-stream or plain-text body, else the form or multipart body, else the first
         * declared body, which is sent with its own media type. A request body is never dropped for its media type.
         */
        fun defaultOrNull(): Body? =
            defaultBodyOrNull() ?: formUrlEncodedOrNull() ?: multipartOrNull() ?: types.values.firstOrNull()

        private fun defaultBodyOrNull(): Body? =
            types.entries.firstNotNullOfOrNull { (key, value) ->
                val mediaType = key.withoutParameters()
                val isDefault =
                    mediaType.isJsonLike() ||
                            mediaType.match(ContentType.Application.Xml) ||
                            mediaType.match(ContentType.Application.OctetStream) ||
                            mediaType.match(ContentType.Text.Plain)
                if (isDefault) value else null
            }

        fun formUrlEncodedOrNull(): Body.FormUrlEncoded? =
            types.entries.firstNotNullOfOrNull { (key, value) ->
                if (key.match(ContentType.Application.FormUrlEncoded)) value as? Body.FormUrlEncoded
                else null
            }

        fun multipartOrNull(): Body.Multipart? =
            types.entries.firstNotNullOfOrNull { (key, value) ->
                if (key.match(ContentType.MultiPart.Any)) value as? Body.Multipart else null
            }
    }

    sealed interface Body {
        val description: String?
        val extensions: Map<String, JsonElement>

        /**
         * Generic body sent using setBody(...). Includes JSON, XML, octet-stream and other encodings
         * that are directly supported by Ktor serialization/plugins.
         */
        data class SetBody(
            val contentType: ContentType,
            val type: Model,
            override val description: String?,
            override val extensions: Map<String, JsonElement>,
        ) : Body {
            /**
             * The media type range the caller chooses this body's `Content-Type` in, or `null` when [contentType] is
             * the media type the body is sent as. Bytes declared under a range that admits neither media type the
             * client sends bytes as (`application/octet-stream`, `text/plain`; see [requestContentType]), such as
             * any `image` subtype, are sent verbatim: only the caller knows whether they are a PNG or a JPEG, so the
             * caller supplies the concrete media type within this range. A model other than bytes under such a range
             * has no encoding as any of its media types and is not sendable.
             */
            val callerContentTypeRange: ContentType?
                get() = contentType.takeIf { (type is Model.ByteArray && it.isWildcard()) || it.isSuffixRange() }
        }

        /**
         * A request body of a media type declared without `schema` that is neither JSON nor text
         * ([MediaTypeKind.Other]): the spec says nothing about its content, so the generated function takes a request
         * builder block, and the caller sets the body in it. [contentType] is set before the block runs, so the caller
         * can override it; a media type range is not a `Content-Type`, so the caller supplies the media type within it.
         */
        data class CallerSet(
            val contentType: ContentType,
            override val description: String?,
            override val extensions: Map<String, JsonElement>,
        ) : Body

        /**
         * A request body whose inline non-discriminated union has been marked for future overload
         * rendering while still carrying the underlying union model for phased renderer migration.
         */
        data class OverloadedBody(
            val contentType: ContentType,
            val type: Model.Union,
            override val description: String?,
            override val extensions: Map<String, JsonElement>,
        ) : Body {
            val cases: List<Model.Union.Case>
                get() = type.cases
        }

        /**
         * application/x-www-form-urlencoded body. Represented as key/value pairs.
         *
         * @property unsupportedFields the fields that have no form serialization the client generates.
         * @property styles how each array or object field is laid out, by field name; [FormStyle.FormExploded],
         * the Encoding Object default, when absent. A scalar field is its value whatever its style.
         */
        data class FormUrlEncoded(
            val parameters: List<Multipart.FormData>,
            val unsupportedFields: List<String> = emptyList(),
            override val description: String?,
            override val extensions: Map<String, JsonElement>,
            val styles: Map<String, FormStyle> = emptyMap(),
        ) : Body, List<Multipart.FormData> by parameters {
            val isSupported: Boolean
                get() = unsupportedFields.isEmpty()

            fun styleOf(field: Multipart.FormData): FormStyle = styles[field.name] ?: FormStyle.FormExploded
        }

        /** The Encoding Object `style` and `explode` of an array or object form field, as query parameters use them. */
        enum class FormStyle {
            /** `form`, `explode: true`: an array is `name=a&name=b`, an object one `key=value` per property. */
            FormExploded,

            /** `form`, `explode: false`: an array is `name=a,b`. */
            Form,

            /** `spaceDelimited`: an array is `name=a b`. */
            SpaceDelimited,

            /** `pipeDelimited`: an array is `name=a|b`. */
            PipeDelimited,

            /** `deepObject`: an object is one `name[key]=value` per property. */
            DeepObject,
        }

        sealed interface Multipart : Body {
            data class FormData(
                val name: String,
                val type: Model,
                val contentType: ContentType? = null,
                val isRequired: Boolean,
                val acceptedContentTypes: List<ContentType> = listOfNotNull(contentType),
            )

            // Inline schemas for multipart bodies do not generate a type,
            // they should be defined as functions parameters.
            data class Value(
                val parameters: List<FormData>,
                override val description: String?,
                override val extensions: Map<String, JsonElement>,
            ) : Multipart

            // Top-level references get a top-level type.
            data class Ref(
                val value: Model,
                override val description: String?,
                override val extensions: Map<String, JsonElement>,
            ) : Multipart
        }
    }

    /**
     * A parameter of the operation.
     *
     * @property style the `style` it is serialized with: the declared one, or the default of its [input] location
     * ([defaultStyle]: `form` for query and cookie parameters, `simple` for path and header parameters).
     * @property explode whether it is exploded: the declared `explode`, or `true` for [Style.form] and `false` for
     * every other style (OpenAPI 3.1.1, 4.8.12.2).
     * @property isSupported whether the client generates the serialization its type, location, [style] and [explode]
     * define (see [isSerializableParameter]).
     */
    data class Input(
        val name: String,
        val type: Model,
        val contentType: ContentType?,
        val isRequired: Boolean,
        val input: Parameter.Input,
        val description: String?,
        val style: Style = input.defaultStyle,
        val explode: Boolean = style == Style.form,
        val isSupported: Boolean = true,
    ) {
        /** How a query parameter or cookie lays out its pairs, or `null` for a path or header parameter. */
        val formStyle: Body.FormStyle?
            get() = when (input) {
                Parameter.Input.Query, Parameter.Input.Cookie -> formStyleOf(style, explode)
                Parameter.Input.Path, Parameter.Input.Header -> null
            }
    }

    data class Returns(
        val default: ReturnType?,
        val responses: Map<HttpStatusCode, ReturnType>,
        val extensions: Map<String, JsonElement>,
        val responseRanges: Map<StatusCodeOrRange.Range, ReturnType> = emptyMap(),
    )

    /**
     * The content of a response, per media type.
     *
     * @property types the models of media types that declare a `schema`, describing the complete content, and of
     * those that declare neither `schema` nor `itemSchema`, which the media type types ([MediaTypeKind]): any JSON, a
     * string, or the [Model.RawResponse].
     * @property streams OpenAPI 3.2: the media types that declare an `itemSchema`, describing every item of a
     * sequential media type such as `application/jsonl` or `text/event-stream`. A media type that declares both
     * `schema` and `itemSchema` appears in both maps, since they describe the same content at different levels.
     */
    data class ReturnType(
        val types: Map<ContentType, Model>,
        val extensions: Map<String, JsonElement>,
        val streams: Map<ContentType, Stream> = emptyMap(),
    ) {
        /** All models of this response: whole-content models and every model referenced by [streams]. */
        val models: List<Model>
            get() = types.values + streams.values.flatMap(Stream::models)
    }
}

private fun Bodies?.nested(): Set<Model> =
    this?.types.orEmpty().flatMapTo(mutableSetOf()) { [_, body] ->
        when (body) {
            is Body.Multipart.Value -> body.parameters.mapNotNull { it.type.nestedOrNull()?.takeUnless(Model::isOfAComponent) }
            is Body.Multipart.Ref -> listOfNotNull(body.value.nestedOrNull())
            is Body.FormUrlEncoded -> body.parameters.mapNotNull { it.type.nestedOrNull()?.takeUnless(Model::isOfAComponent) }
            is Body.SetBody -> listOfNotNull(body.type.nestedOrNull())
            is Body.CallerSet -> emptyList()
            // The cases, and the inline types of the properties they share, which the operation declares once.
            is Body.OverloadedBody -> body.type.inline
        }
    }

/**
 * Whether the model is an inline type of a component (`Upload.Label`): the fields of a body that is a `$ref` to an
 * object are the properties of that component, which declares their inline types. The operation declares the inline
 * types of a body it declares itself.
 */
private fun Model.isOfAComponent(): Boolean =
    (this as? Model.ContextHolder)?.context?.head is NamingContext.Reference

private fun Returns.nested(): Set<Model> {
    val defaultNested = default?.models.orEmpty().mapNotNullTo(mutableSetOf()) { it.nestedOrNull() }
    val responsesNested = responses.values.flatMapTo(mutableSetOf()) { returnType ->
        returnType.models.mapNotNull { it.nestedOrNull() }
    }
    val responseRangesNested = responseRanges.values.flatMapTo(mutableSetOf()) { returnType ->
        returnType.models.mapNotNull { it.nestedOrNull() }
    }
    return defaultNested + responsesNested + responseRangesNested
}

private fun List<Input>.nested(): Set<Model> =
    flatMapTo(mutableSetOf()) { input ->
        input.type.nestedOrNull()?.let { setOf(it) } ?: emptySet()
    }

private data class ResolvedPathEnumCase(
    val original: Model.Union.Case,
    val enumModel: Model.Enum?,
)

context(ctx: Registry)
private suspend fun Route.expandFiniteEnumPathSegments(index: Int = 0): List<Route> {
    if (index >= segments.size) return listOf(this)

    val expanded = expandFiniteEnumPathSegmentAt(index)
    return if (expanded == null) {
        expandFiniteEnumPathSegments(index + 1)
    } else {
        expanded.flatMap { route ->
            route.expandFiniteEnumPathSegments(index + 1)
        }
    }
}

@Suppress("ReturnCount")
context(ctx: Registry)
private suspend fun Route.expandFiniteEnumPathSegmentAt(index: Int): List<Route>? {
    val segment = segments[index]
    if (segment is PathSegment.Composite) return expandFiniteEnumCompositeParts(index, segment)
    if (segment is PathSegment.Literal || segment is PathSegment.FixedValue) return null

    val pathInput = parameters.firstOrNull { it.input == Parameter.Input.Path && it.name == segment.name }
    // A fixed segment or an overload is the value as is: `simple`. A `label` or `matrix` enum or union is reported.
    if (pathInput != null && pathInput.style != Style.simple) return null
    val model = pathInput?.type ?: when (segment) {
        is PathSegment.Parameter -> segment.model
        is PathSegment.OverloadedParameter -> segment.type
        is PathSegment.Literal, is PathSegment.FixedValue, is PathSegment.Composite -> return null
    }

    val fixedEnum = model.closedEnumOrNull()
    if (fixedEnum != null) {
        return fixedEnum.values
            .map { it.wireValue() }
            .distinct()
            .map { wireValue ->
                replacePathSegment(
                    index = index,
                    paramName = segment.name,
                    segment = PathSegment.FixedValue(wireValue = wireValue, sourceName = segment.name),
                    replacementType = null,
                )
            }
    }

    val union = model as? Model.Union ?: return null
    val cases = union.resolvedPathEnumCases()
    if (cases.none { it.enumModel != null }) return null

    val fixedRoutes: List<Route> = cases
        .flatMap { case ->
            case.enumModel
                ?.values
                .orEmpty()
                .map { enumValue ->
                    val wireValue = enumValue.wireValue()
                    replacePathSegment(
                        index = index,
                        paramName = segment.name,
                        segment = PathSegment.FixedValue(wireValue = wireValue, sourceName = segment.name),
                        replacementType = null,
                    )
                }
        }
        .distinctBy { route -> "${route.method.value} ${route.path}" }

    val dynamicCases = cases
        .filter { it.enumModel == null }
        .map(ResolvedPathEnumCase::original)

    val dynamicRoute = union.rebuildDynamicPathSegment(segment.name, segment.declared, dynamicCases)?.let { [replacementSegment, replacementType] ->
        replacePathSegment(
            index = index,
            paramName = segment.name,
            segment = replacementSegment,
            replacementType = replacementType,
        )
    }

    return fixedRoutes + listOfNotNull(dynamicRoute)
}

/**
 * A parameter of a composite segment that is a fixed enum is a step per value, as a whole segment is:
 * `/orders/{status}.json` is `orders.paid.json`. Every such parameter of the segment is expanded; a union stays a
 * parameter. `null` when the segment has none.
 */
context(ctx: Registry)
private suspend fun Route.expandFiniteEnumCompositeParts(index: Int, segment: PathSegment.Composite): List<Route>? {
    val partIndex = segment.parts.indices.firstOrNull { segment.parts[it].fixedEnumOrNull(this) != null } ?: return null
    val part = segment.parts[partIndex] as PathSegment.Composite.Part.Param
    val enum = requireNotNull(part.fixedEnumOrNull(this))
    return enum.values.map { it.wireValue() }.distinct().flatMap { wireValue ->
        val parts = segment.parts.mapIndexed { current, existing ->
            if (current == partIndex) PathSegment.Composite.Part.FixedValue(wireValue, part.name) else existing
        }
        val expanded = PathSegment.Composite(parts)
        val route = replacePathSegment(index = index, paramName = part.name, segment = expanded, replacementType = null)
        route.expandFiniteEnumCompositeParts(index, expanded) ?: listOf(route)
    }
}

context(ctx: Registry)
private suspend fun PathSegment.Composite.Part.fixedEnumOrNull(route: Route): Model.Enum? {
    if (this !is PathSegment.Composite.Part.Param) return null
    val pathInput = route.parameters.firstOrNull { it.input == Parameter.Input.Path && it.name == name }
    if (pathInput != null && pathInput.style != Style.simple) return null
    return (pathInput?.type ?: model).closedEnumOrNull()
}

private fun Route.replacePathSegment(
    index: Int,
    paramName: String,
    segment: PathSegment,
    replacementType: Model?,
): Route =
    copy(
        segments = segments.replaceAt(index, segment),
        parameters = parameters.mapNotNull { input ->
            if (input.input != Parameter.Input.Path || input.name != paramName) {
                input
            } else {
                replacementType?.let { type -> input.copy(type = type, contentType = null) }
            }
        }
    )

private fun List<PathSegment>.replaceAt(index: Int, segment: PathSegment): List<PathSegment> =
    mapIndexed { currentIndex, current ->
        if (currentIndex == index) segment else current
    }

context(ctx: Registry)
private suspend fun Model.closedEnumOrNull(): Model.Enum? = when (this) {
    is Model.Enum -> this
    // The enum a reference names: a component, or a type a component declares inside (a `$ref` that is a JSON Pointer).
    is Model.Reference -> formModel() as? Model.Enum

    is Model.ByteArray,
    is Model.RawResponse,
    is Model.Collection,
    is Model.Dictionary,
    is Model.Date,
    is Model.DateTime,
    is Model.DiscriminatedObject,
    is Model.FreeFormJson,
    is Model.Object,
    is Model.Primitive,
    is Model.AnyOf,
    is Model.OneOf,
    is Model.Uuid -> null
}

context(ctx: Registry)
private suspend fun Model.Union.resolvedPathEnumCases(): List<ResolvedPathEnumCase> =
    cases.map { case ->
        ResolvedPathEnumCase(case, case.model.closedEnumOrNull())
    }

private fun Model.Union.rebuildDynamicPathSegment(
    paramName: String,
    declaredName: String,
    dynamicCases: List<Model.Union.Case>,
): Pair<PathSegment, Model>? {
    if (dynamicCases.isEmpty()) return null
    val dynamicModel = if (dynamicCases.size == 1) {
        dynamicCases.single().model
    } else {
        when (this) {
            is Model.OneOf -> copy(cases = dynamicCases)
            is Model.AnyOf -> copy(cases = dynamicCases)
        }
    }

    val dynamicSegment = when (dynamicModel) {
        is Model.Union -> {
            if (dynamicModel.isFlattenablePathUnion()) {
                PathSegment.OverloadedParameter(paramName, dynamicModel, declaredName)
            } else {
                PathSegment.Parameter(paramName, dynamicModel, declaredName)
            }
        }

        is Model.ByteArray,
        is Model.RawResponse,
        is Model.Collection,
        is Model.Dictionary,
        is Model.Date,
        is Model.DateTime,
        is Model.DiscriminatedObject,
        is Model.Enum,
        is Model.FreeFormJson,
        is Model.Object,
        is Model.Primitive,
        is Model.Reference,
        is Model.Uuid -> dynamicModel.toPathSegment(paramName, declaredName)
    }

    return dynamicSegment to dynamicModel
}
