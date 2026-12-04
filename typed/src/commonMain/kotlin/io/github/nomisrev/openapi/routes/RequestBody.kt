package io.github.nomisrev.openapi.routes

import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.UnionDispatch
import io.github.nomisrev.openapi.PathSegment
import io.github.nomisrev.openapi.parser.AdditionalProperties
import io.github.nomisrev.openapi.parser.Encoding
import io.github.nomisrev.openapi.parser.MediaType
import io.github.nomisrev.openapi.parser.Operation
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.parser.RequestBody
import io.github.nomisrev.openapi.parser.Schema
import io.github.nomisrev.openapi.parser.Style
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.declaredAt
import io.github.nomisrev.openapi.registry.resolveComponent
import io.github.nomisrev.openapi.registry.toModel
import io.ktor.http.BadContentTypeFormatException
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import kotlin.collections.component1
import kotlin.collections.component2

context(ctx: Registry)
suspend fun resolveBodies(
    path: String,
    segments: List<PathSegment>,
    method: HttpMethod,
    operation: Operation,
): Route.Bodies? = operation.requestBody?.resolve()?.toBodies(path, segments, method)

context(ctx: Registry)
private suspend fun RequestBody.toBodies(
    path: String,
    segments: List<PathSegment>,
    method: HttpMethod,
): Route.Bodies? {
    // Next to the body of another media type, a form names the types of a component as that component does.
    val several = content.entries.count { [contentType, mediaType] -> mediaType.describesBody(contentType) } > 1
    val modelled = content.entries.mapNotNull { [contentType, mediaType] ->
        val schema = mediaType.schema
        if (schema == null) {
            // Only `itemSchema` (OpenAPI 3.2): a stream of items, which request bodies do not model.
            if (mediaType.itemSchema != null) return@mapNotNull null
            // A key that is no media type (plaid.com has `examples` next to `application/json`) describes no body.
            val declared = try {
                ContentType.parse(contentType)
            } catch (_: BadContentTypeFormatException) {
                ctx.warn(
                    "Request body of ${method.value} $path has the content key '$contentType', which is not a " +
                        "media type and has no schema. It is ignored."
                )
                return@mapNotNull null
            }
            return@mapNotNull ModelledBody(contentType, declared, schemalessBody(segments, method, declared, mediaType))
        }
        val declared = ContentType.parse(contentType)
        val uses = ctx.requestBodyUseNames()
        val body = when {
            declared.isMultipartFormData() -> formDataToBody(segments, method, mediaType, schema)
            declared.match(ContentType.Application.FormUrlEncoded) ->
                formUrlEncoded(path, segments, method, mediaType, schema, several)

            else -> toBody(path, segments, method, declared, mediaType, schema)
        }
        ModelledBody(contentType, declared, body.body, body.type, ctx.requestBodyUseNames() - uses)
    }
    val typedBodies = modelled.associateBy { it.contentType }.values.toList()
        .namedByMediaType(path, NamingContext.path(segments, method))
        .associate { Pair(it.contentType, it.body) }

    if (typedBodies.isEmpty()) {
        if (!required) return null
        val renderedContentTypes = content.keys.sorted().ifEmpty { listOf("<none>") }.joinToString(", ")
        throw IllegalArgumentException(
            "Required request body for ${method.value} $path " +
                    "has no schema in any content type. Content types: $renderedContentTypes"
        )
    }

    return Route.Bodies(
        required = required,
        types = typedBodies,
        extensions = extensions
    )
}

/** Whether this entry of `content` under the key [contentType] is a request body: see [toBodies]. */
private fun MediaType.describesBody(contentType: String): Boolean = when {
    schema != null -> true
    itemSchema != null -> false
    else -> try {
        ContentType.parse(contentType)
        true
    } catch (_: BadContentTypeFormatException) {
        false
    }
}

/**
 * The body of a media type declared without `schema`: any JSON and a string are sent like the body of a hand-written
 * schema, and the caller builds the body of any other media type ([Route.Body.CallerSet]). `example` and `examples`
 * never decide the type.
 */
context(scope: Registry)
private suspend fun RequestBody.schemalessBody(
    segments: List<PathSegment>,
    method: HttpMethod,
    declared: ContentType,
    mediaType: MediaType,
): Route.Body {
    val name = NamingContext.path(segments, method).nest(NamingContext.RouteBody)
    val model = declared.schemalessModelOrNull(name, SchemaContext.Write)
        ?: return Route.Body.CallerSet(declared, description, mediaType.extensions)
    return Route.Body.SetBody(declared.requestContentType(model), model, description, mediaType.extensions)
}

/**
 * `multipart/form-data`, or the range of every `multipart` subtype, of which only `form-data` has a form rendering.
 * The declared media type is matched as a pattern: the any-media-type and any-`application`-subtype ranges also admit
 * `multipart/form-data`, but a body declared under them is sent as the media type its model has
 * ([requestContentType]), not as a form.
 */
private fun ContentType.isMultipartFormData(): Boolean =
    match(ContentType.MultiPart.FormData) || (contentType == "multipart" && contentSubtype == "*")

context(scope: Registry)
private suspend fun RequestBody.formDataToBody(
    segments: List<PathSegment>,
    method: HttpMethod,
    mediaType: MediaType,
    schema: ReferenceOr<Schema>,
): TypedBody {
    val component = (schema as? ReferenceOr.Reference)?.let { scope.componentSchemaNameOrNull(it.ref) }
    val name = when {
        component != null -> NamingContext(scope.componentReference(component, SchemaContext.Write), emptyList())
        else -> NamingContext.path(segments, method).nest(NamingContext.RouteBody)
    }
    val resolvedSchema = schema.resolveSchema()
    val formModel = when {
        // A `$ref` that is a JSON Pointer is transparent: the form is the type its target declares, or the model the
        // target has in place when it declares none.
        schema is ReferenceOr.Reference && component == null ->
            with(scope) { schema.toModel(name, SchemaContext.Write) }.let { it.formModel() ?: it }

        else -> with(scope) { ReferenceOr.value(resolvedSchema).toModel(name, SchemaContext.Write) }
    }
    val body = with(scope) { when (val model = formModel) {
        is Model.Object -> {
            val params = model.properties.map { [baseName, prop] ->
                val declared = mediaType.encoding[baseName]?.contentType
                val accepted = declared?.let { io.ktor.http.parseHeaderValue(it).map { entry ->
                    ContentType(entry.value.substringBefore('/'), entry.value.substringAfter('/'), entry.params)
                } }.orEmpty()
                val contentType = declared?.let(ContentType::parse)
                Route.Body.Multipart.FormData(baseName, prop.model, contentType, prop.isRequired, accepted)
            }
            Route.Body.Multipart.Value(params, description, mediaType.extensions)
        }

        else -> Route.Body.Multipart.Ref(model, description, mediaType.extensions)
    } }
    // A form is taken as arguments: the body itself is no type.
    return TypedBody(body, type = null)
}

context(scope: Registry)
private suspend fun RequestBody.formUrlEncoded(
    path: String,
    segments: List<PathSegment>,
    method: HttpMethod,
    mediaType: MediaType,
    schema: ReferenceOr<Schema>,
    several: Boolean,
): TypedBody {
    val name = NamingContext.path(segments, method).nest(NamingContext.RouteBody)
    val resolvedSchema = schema.resolveSchema()
    // Next to the body of another media type, a `$ref` to a component is that component: the fields have the types
    // its properties declare (`Conversion.Protocol`), which the body of the other media type has too when it is the
    // same `$ref`. Alone, the form declares the types of its fields itself, as it always did.
    val component = (schema as? ReferenceOr.Reference)?.takeIf { several }
        ?.takeIf { scope.componentSchemaNameOrNull(it.ref) != null }
        ?.let { with(scope) { it.toModel(name, SchemaContext.Write) }.formModel() as? Model.Object }
    val obj = component ?: with(scope) {
        requireNotNull(ReferenceOr.value(resolvedSchema).toModel(name, SchemaContext.Write) as? Model.Object) {
            "Form URL encoded body must be an object. $this"
        }
    }
    // A form field is a string on the wire, so an untyped one is a `JsonPrimitive` (see [asParameterValue]).
    val properties = obj.properties.mapValues { [baseName, prop] ->
        prop.copy(model = prop.model.asParameterValue(resolvedSchema.properties?.get(baseName)))
    }
    val styles = obj.properties.keys.mapNotNull { baseName ->
        mediaType.encoding[baseName]?.formStyleOrNull()?.let { baseName to it }
    }.toMap()
    val unsupportedFields = with(scope) {
        properties.mapNotNull { [baseName, prop] ->
            val encoding = mediaType.encoding[baseName]
            val style = if (encoding == null) Route.Body.FormStyle.FormExploded else styles[baseName]
            if (prop.model.isFormUrlEncodable(encoding, style)) null else baseName
        }
    }
    with(scope) {
        properties.forEach { [baseName, prop] ->
            if (baseName in unsupportedFields) return@forEach
            prop.model.nullableItems()?.let { kind ->
                scope.warn(nullableItemsWarning("${method.value} $path form field $baseName", kind, "in a form"))
            }
        }
    }
    val params = properties.map { [baseName, prop] -> Route.Body.Multipart.FormData(baseName, prop.model, null, prop.isRequired) }
    val body = Route.Body.FormUrlEncoded(params, unsupportedFields, description, mediaType.extensions, styles)
    return TypedBody(body, type = null)
}

context(scope: Registry)
private suspend fun RequestBody.toBody(
    path: String,
    segments: List<PathSegment>,
    method: HttpMethod,
    declared: ContentType,
    mediaType: MediaType,
    schema: ReferenceOr<Schema>,
): TypedBody {
    val name = NamingContext.path(segments, method).nest(NamingContext.RouteBody)
    val resolvedSchema = schema.resolveSchema()
    val model = schema.toRequestBodyModel(name, if (declared.isJsonLike()) SchemaContext.JsonWrite else SchemaContext.Write)
    val contentType = declared.requestContentType(model)
    val hasExplicitDiscriminator = resolvedSchema.discriminator != null
    val isStructuralPathUnion =
        model is Model.Union &&
                model.context.head is NamingContext.Path &&
                model.dispatch is UnionDispatch.Structural
    val body = if (isStructuralPathUnion && !hasExplicitDiscriminator && !contentType.isSuffixRange()) {
        Route.Body.OverloadedBody(
            contentType = contentType,
            type = model,
            description = description,
            extensions = mediaType.extensions,
        )
    } else {
        Route.Body.SetBody(
            contentType = contentType,
            type = model,
            description = description,
            extensions = mediaType.extensions,
        )
    }
    return TypedBody(body, model.takeIf { it.isNamed(name) })
}

context(ctx: Registry)
private suspend fun ReferenceOr<Schema>.toRequestBodyModel(
    name: NamingContext,
    context: SchemaContext,
): Model =
    when (this) {
        is ReferenceOr.Value<Schema> -> {
            val schema = value
            val additionalProperties = schema.additionalProperties as? AdditionalProperties.PSchema
            val isComposite = schema.allOf != null || schema.oneOf != null || schema.anyOf != null
            if (schema.properties.isNullOrEmpty() && additionalProperties != null && !isComposite) {
                Model.Object(
                    context = name,
                    description = schema.description?.valueOrNull(),
                    title = schema.title,
                    properties = emptyMap(),
                    additionalProperties = Model.Object.AdditionalProperties.Schema(
                        additionalProperties.value.toModel(name.nest(NamingContext.AdditionalProperties), context)
                    ),
                    isNullable = schema.nullable == true,
                )
            } else {
                ReferenceOr.value(schema).toModel(name, context)
            }
        }

        is ReferenceOr.Reference -> toModel(name, context)
    }

context(ctx: Registry)
private fun ReferenceOr<RequestBody>.resolve(): RequestBody =
    resolveComponent("requestBodies", ctx.openAPI.components.requestBodies, ctx.openAPI) { it as? RequestBody }

/**
 * The schema of a request body, following local aliases (`Alias: {$ref: X}`) and failing on cyclic ones,
 * like every other `$ref` the [Registry] resolves.
 */
context(ctx: Registry)
internal suspend fun ReferenceOr<Schema>.resolveSchema(): Schema = with(ctx.scope()) { peek() }

/**
 * The [Route.Body.FormStyle] an Encoding Object declares for a form field, or `null` when it declares none that is
 * known. `style` defaults to `form`, whose `explode` defaults to `true` (OpenAPI 3.1.1, 4.8.15.2); the parser keeps
 * an absent `explode` as `null`, so the default is applied here.
 */
private fun Encoding.formStyleOrNull(): Route.Body.FormStyle? {
    val style = if (style == null) Style.form else Style.entries.firstOrNull { it.name == style } ?: return null
    return formStyleOf(style, explode ?: (style == Style.form))
}

/**
 * Whether a form field of this model has a serialization the client generates, as the Encoding Object of the field
 * describes it (OpenAPI 3.1.1, 4.8.15): a field is serialized like a query parameter of its `style` and `explode`,
 * `form` and `explode: true` by default.
 *
 * - A scalar is its value, so it is supported whatever its style.
 * - An array of scalars is repeated keys (`form`, `explode: true`), or one value joined by `,` (`form`,
 *   `explode: false`), a space (`spaceDelimited`) or `|` (`pipeDelimited`). `deepObject` defines no array.
 * - An object of scalar properties, and nothing else, is one key per property (`form`, `explode: true`) or one
 *   `name[key]` per property (`deepObject`). It needs an explicit `style` or `explode`: without one, its default is
 *   its `contentType`, `application/json`, a JSON string the client does not send.
 */
context(scope: Registry)
private suspend fun Model.isFormUrlEncodable(encoding: Encoding?, style: Route.Body.FormStyle?): Boolean {
    val model = formModel() ?: return false
    if (model.isFormScalar()) return true
    return when (model) {
        // Its `null` items have no form serialization and are left out ([nullableItems]).
        is Model.Collection ->
            style != null && style != Route.Body.FormStyle.DeepObject && model.inner.formModel()?.isFormScalar() == true

        is Model.Object ->
            encoding != null && (encoding.style != null || encoding.explode != null) &&
                (style == Route.Body.FormStyle.FormExploded || style == Route.Body.FormStyle.DeepObject) &&
                model.additionalProperties == Model.Object.AdditionalProperties.False &&
                model.properties.values.all { it.model.formModel()?.isFormScalar() == true }

        else -> false
    }
}

/**
 * The model a form field or parameter of this model is serialized as: a [Model.Reference] is the model it names.
 */
context(scope: Registry)
internal suspend fun Model.formModel(visited: Set<NamingContext.Reference> = emptySet()): Model? = when (this) {
    is Model.Reference -> {
        val reference = context.head as? NamingContext.Reference
        if (reference == null || reference in visited) null
        else with(scope) { reference.toModel() }.named(context)?.formModel(visited + reference)
    }

    else -> this
}

/**
 * A model whose form or parameter value is a single string: a primitive, date, UUID, enum or `JsonPrimitive`, or a wrapper around one.
 */
context(scope: Registry)
internal suspend fun Model.isFormScalar(visited: Set<NamingContext.Reference> = emptySet()): Boolean = when (this) {
    is Model.Date,
    is Model.DateTime,
    is Model.Enum,
    is Model.Primitive.Boolean,
    is Model.Primitive.Double,
    is Model.Primitive.Float,
    is Model.Primitive.Int,
    is Model.Primitive.Long,
    is Model.Primitive.String,
    is Model.Uuid -> true

    // A `JsonPrimitive` ([asParameterValue]): its string is its `content`. Any other JSON has no string form.
    is Model.FreeFormJson -> isPrimitive

    is Model.ByteArray,
    is Model.RawResponse,
    is Model.Collection,
    is Model.Dictionary,
    is Model.DiscriminatedObject,
    is Model.OneOf,
    is Model.AnyOf,
    is Model.Primitive.Unit -> false

    is Model.Object ->
        isScalarWrapper &&
            additionalProperties == Model.Object.AdditionalProperties.False &&
            properties.size == 1 &&
            properties["value"]?.let { property ->
                property.isRequired && property.model.isFormScalar(visited)
            } == true

    is Model.Reference -> {
        val reference = context.head as? NamingContext.Reference
        if (reference == null || reference in visited) false
        else with(scope) { reference.toModel() }.named(context)?.isFormScalar(visited + reference) == true
    }
}

/**
 * The model a reference with [context] names in this model of its component: the component, or a type it declares
 * inside (`User.Role`, which a `$ref` that is a JSON Pointer into the component refers to).
 */
private fun Model.named(context: NamingContext): Model? =
    if (context.nested.isEmpty()) this else declaredAt(context)
