package io.github.nomisrev.openapi.transformers

import io.github.nomisrev.openapi.Constraints
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.Model.Default
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.routes.SchemaContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import io.github.nomisrev.openapi.registry.ResolvedSchema
import io.github.nomisrev.openapi.registry.description
import io.github.nomisrev.openapi.registry.toModel

context(ctx: Registry.Scope)
suspend fun ResolvedSchema.collection(context: SchemaContext): Model =
    when (this) {
        is ResolvedSchema.Recursive -> Model.Reference(name, description(), isNullable, schema.title)
        is ResolvedSchema.Value -> toCollection(context)
        is ResolvedSchema.Reference -> {
            fun wrapIfNeeded(inner: Model?): Model = when (inner) {
                is Model.ContextHolder if inner.context.isTopLevel() && inner.context != name -> inner
                is Model.Collection -> inner.copy(inner = wrapIfNeeded(inner.inner))
                is Model.Dictionary -> inner.copy(inner = wrapIfNeeded(inner.inner))
                is Model.ContextHolder -> when (inner) {
                    is Model.DiscriminatedObject -> error("Discriminated objects are not supported inline")
                    is Model.Reference -> error("References are not supported inline")
                    is Model.Enum -> inner.copy(context = inner.context.nest(NamingContext.ObjectProperty("item")))
                    is Model.Object -> inner.nestContext(NamingContext.ObjectProperty("item"))
                    is Model.OneOf -> inner.copy(context = inner.context.nest(NamingContext.ObjectProperty("item")))
                    is Model.AnyOf -> inner.copy(context = inner.context.nest(NamingContext.ObjectProperty("item")))
                }

                is Model.ByteArray,
                is Model.RawResponse,
                is Model.Date,
                is Model.DateTime,
                is Model.FreeFormJson,
                is Model.Uuid,
                is Model.Primitive -> inner

                null -> Model.FreeFormJson(description = null, constraint = null, isNullable = false, title = null)
            }

            val inner = wrapIfNeeded(
                schema.items?.toModel(name, context)
            ).normalizeCollectionItemWrapper()

            Model.Object(
                name,
                description(),
                schema.title,
                mapOf(
                    "items" to Model.Object.Property(
                        Model.Collection(
                            inner,
                            collectionDefault(inner),
                            null,
                            Constraints.Collection(schema),
                            isNullable,
                            null
                        ),
                        true
                    )
                ),
                additionalProperties = Model.Object.AdditionalProperties.False,
                isNullable = isNullable,
                isTransparentWrapper = true,
            )
        }
    }

context(ctx: Registry.Scope)
private suspend fun ResolvedSchema.toCollection(context: SchemaContext): Model.Collection {
    val inner = schema.items?.toModel(name, context)?.normalizeCollectionItemWrapper()
        ?: Model.FreeFormJson(description = null, constraint = null, isNullable = false, title = null)
    return Model.Collection(
        inner,
        collectionDefault(inner),
        description(),
        Constraints.Collection(schema),
        isNullable,
        schema.title
    )
}

/**
 * Inserts [prefix] as the first element of the nested list in the context of this object and all
 * nested inline models within its properties, so that the full naming path is consistent after the
 * item wrapping in [collection].
 */
private fun Model.Object.nestContext(prefix: NamingContext.Nested): Model.Object {
    val nestedProperties = properties.mapValues { [_, prop] ->
        prop.copy(model = prop.model.prependContextIfInline(prefix))
    }
    return copy(
        context = context.prepend(prefix),
        properties = nestedProperties
    )
}

private fun NamingContext.prepend(prefix: NamingContext.Nested) = copy(nested = listOf(prefix) + nested)

private fun Model.normalizeCollectionItemWrapper(): Model = when (this) {
    is Model.Object -> {
        val value = properties["value"]?.model
        if (value is Model.FreeFormJson && isScalarWrapper) copy(isScalarWrapper = false) else this
    }
    is Model.Collection -> copy(inner = inner.normalizeCollectionItemWrapper())
    is Model.Dictionary -> copy(inner = inner.normalizeCollectionItemWrapper())
    else -> this
}

private fun Model.prependContextIfInline(prefix: NamingContext.Nested): Model = when (this) {
    is Model.Enum if !context.isTopLevel() -> copy(context = context.prepend(prefix))
    is Model.Object if !context.isTopLevel() -> nestContext(prefix)
    is Model.OneOf if !context.isTopLevel() -> copy(context = context.prepend(prefix))
    is Model.AnyOf if !context.isTopLevel() -> copy(context = context.prepend(prefix))
    is Model.Collection -> copy(inner = inner.prependContextIfInline(prefix))
    is Model.Dictionary -> copy(inner = inner.prependContextIfInline(prefix))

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
    is Model.AnyOf,
    is Model.OneOf,
    is Model.Uuid -> this
}

/**
 * The `default` of a list of [inner]. A scalar is read as the list of that one entry, with a warning. Of a list of an enum it is made of members only, or it is ignored
 * ([enumListDefault]).
 */
context(ctx: Registry.Scope)
private fun ResolvedSchema.collectionDefault(inner: Model): Default<List<String>>? {
    val default: Default<List<String>>? = when (val default = schema.default) {
        null -> null
        JsonNull -> nullDefault(schema.nullable == true)

        is JsonArray -> Default.Value(default.map { if (it is JsonPrimitive) it.content else it.toString() })
        // Not valid: a default MUST conform to the type of its schema (OAS 3.0.3, Schema Object). It is readable.
        is JsonPrimitive -> {
            ctx.registry().warn(
                "Default value $default at ${name.describe()} is not an array, which the schema declares: it is " +
                    "read as the list of that one entry, [$default]."
            )
            Default.Value(listOf(default.content))
        }
        is JsonObject -> Default.Value(listOf(default.toString()))
    }
    return if (inner is Model.Enum) enumListDefault(inner, default) else default
}
