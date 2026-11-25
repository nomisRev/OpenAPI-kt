package io.github.nomisrev.openapi.transformers

import io.github.nomisrev.openapi.Constraints
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.Model.Default
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.routes.SchemaContext
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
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
 * The `default` of a list of [inner]. A default that can be read is kept, and one that cannot is ignored with a
 * warning, never without one:
 * - An array is read entry by entry: as members of an enum ([enumListDefault]), or as strings, integers, numbers,
 *   booleans, dates, date-times or UUIDs ([primitiveListDefault]). One entry that cannot be read ignores the default.
 * - A scalar is read as the list of that one entry, with a warning: a default MUST conform to the type of its schema
 *   (OAS 3.0.3, Schema Object), so the document is wrong, and it is readable.
 * - An object is read the same way: as one entry of the type of the items. No type whose default is written reads an
 *   object, so it is ignored, with a warning that says both.
 * - For items of any other type (objects, lists, maps, unions, values of any type) no default is written: the empty
 *   list is kept, and any other default is ignored with a warning ([unwrittenListDefault]).
 */
context(ctx: Registry.Scope)
private fun ResolvedSchema.collectionDefault(inner: Model): Default<List<String?>>? {
    val default: Default<List<String?>>? = when (val default = schema.default) {
        null -> null
        JsonNull -> nullDefault(schema.nullable == true)

        is JsonArray -> Default.Value(
            default.map { entry ->
                when (entry) {
                    is JsonNull -> null
                    is JsonPrimitive -> entry.content
                    else -> entry.toString()
                }
            }
        )
        is JsonPrimitive -> {
            // Said for the items whose default is read; for the others the one warning says that it is ignored.
            if (inner is Model.Enum || inner.primitiveTypeLabel() != null) {
                ctx.registry().warn(
                    "Default value $default at ${name.describe()} is not an array, which the schema declares: it is " +
                        "read as the list of that one entry, [$default]."
                )
            }
            Default.Value(listOf(default.content))
        }
        is JsonObject -> Default.Value(listOf(default.toString()))
    }
    return when {
        inner is Model.Enum -> enumListDefault(inner, default)
        inner.primitiveTypeLabel() != null -> primitiveListDefault(inner, default)
        else -> unwrittenListDefault(inner, default)
    }
}

/**
 * How a warning says that the default [declared] of an array is ignored: an object is no array either, which the
 * warning of a scalar ([collectionDefault]) says for a scalar.
 */
internal fun ResolvedSchema.ignoredListDefault(declared: JsonElement): String =
    "Default value $declared at ${name.describe()} " +
        if (declared is JsonArray || declared is JsonPrimitive) "is ignored" else "is not an array, which the schema declares, and is ignored"

/**
 * The `default` of a list of [inner], a type no default is written for: the empty list is kept, any other default is
 * ignored with a warning that names the schema, the default and the kind of the items.
 */
context(ctx: Registry.Scope)
private fun ResolvedSchema.unwrittenListDefault(inner: Model, default: Default<List<String?>>?): Default<List<String?>>? {
    if (default !is Default.Value || default.value.isEmpty()) return default
    val declared = schema.default ?: return default
    val items = when (inner) {
        is Model.Object, is Model.DiscriminatedObject -> "objects"
        is Model.Collection -> "lists"
        is Model.Dictionary -> "maps"
        is Model.AnyOf, is Model.OneOf -> "unions"
        is Model.Reference -> "a recursive schema"
        is Model.ByteArray, is Model.RawResponse -> "binary values"
        else -> "values of any type"
    }
    // A scalar is no array either, and nothing else says so for these items ([collectionDefault]).
    val ignored = if (declared is JsonArray) "is ignored" else "is not an array, which the schema declares, and is ignored"
    ctx.registry().warn("Default value $declared at ${name.describe()} $ignored: no default is generated for a list of $items.")
    return null
}

/**
 * The `default` of a list of the primitive [inner]: each entry is read as the type of the items. A default with an
 * entry that cannot be read as it (`"x"` for an integer, an array, `null` for items that are not nullable, a day that
 * does not exist for a date) is ignored whole, with a warning naming the schema, the default, the entry and the type,
 * as a default with an entry that is no member of an enum is ([enumListDefault]): a default with fewer entries would
 * be a value the document does not state.
 */
context(ctx: Registry.Scope)
private fun ResolvedSchema.primitiveListDefault(inner: Model, default: Default<List<String?>>?): Default<List<String?>>? {
    if (default !is Default.Value) return default
    val type = inner.primitiveTypeLabel() ?: return default
    val declared = schema.default ?: return default
    val entries = if (declared is JsonArray) declared else listOf(declared)
    val unreadable = entries.firstOrNull { !inner.reads(it) } ?: return default
    ctx.registry().warn(
        if (declared is JsonObject) "${ignoredListDefault(declared)}: it cannot be read as one entry of the type of its items, $type."
        else "${ignoredListDefault(declared)}: its entry $unreadable cannot be read as the type of its items, $type."
    )
    return null
}

/** The name of the type of these items in a warning, for the types whose list default is read entry by entry. */
private fun Model.primitiveTypeLabel(): String? = when (this) {
    is Model.Primitive.String -> "string"
    is Model.Primitive.Int, is Model.Primitive.Long -> "integer"
    is Model.Primitive.Float, is Model.Primitive.Double -> "number"
    is Model.Primitive.Boolean -> "boolean"
    is Model.Date -> "date"
    is Model.DateTime -> "date-time"
    is Model.Uuid -> "uuid"
    else -> null
}

/** Whether the JSON value [entry] is a value of this primitive, read as the text of a default is read. */
@OptIn(ExperimentalUuidApi::class)
internal fun Model.reads(entry: JsonElement): Boolean {
    // `null` is an entry where the items are nullable, and of no type where they are not.
    if (entry is JsonNull) return isNullable
    if (entry !is JsonPrimitive) return false
    val content = entry.content
    return when (this) {
        is Model.Primitive.Int -> content.toIntOrNull() != null
        is Model.Primitive.Long -> content.toLongOrNull() != null
        is Model.Primitive.Float -> content.toFloatOrNull() != null
        is Model.Primitive.Double -> content.toDoubleOrNull() != null
        is Model.Primitive.Boolean -> content.toBooleanStrictOrNull() != null
        // What the generated default parses: `LocalDate.parse`, `Instant.parse`, `Uuid.parse`.
        is Model.Date -> runCatching { LocalDate.parse(content) }.isSuccess
        is Model.DateTime -> Instant.parseOrNull(content) != null
        is Model.Uuid -> runCatching { Uuid.parse(content) }.isSuccess
        // The text of a number or a boolean is a string, as it is for the member of a string enum.
        else -> true
    }
}
