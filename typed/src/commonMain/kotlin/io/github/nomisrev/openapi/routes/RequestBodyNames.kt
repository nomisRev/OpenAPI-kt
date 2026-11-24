package io.github.nomisrev.openapi.routes

import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.transformers.nestedOrNull
import io.ktor.http.ContentType

/*
 * The names of the inline types of the request bodies of an operation with several request media types.
 *
 * The body of every media type is modelled under the one name of a body ([NamingContext.RouteBody]), which is the
 * name of the type of a body that is the only one: `Body` for a body that is sent as it is given, and `Body.Size` for
 * the inline type of its property `size`, or of the field `size` of a form, which is taken as arguments and is no
 * type itself. With several media types these names are those of the types of each of them, so each is one type only
 * when the types that have it are equal:
 * - Where they are, every type keeps its name and is one type: the object of `application/json` and of
 *   `application/xml`, or the enum of a property of the one and of a field of a form next to it.
 * - Where two of them differ, the types of a body that only one media type has are named after that media type
 *   ([NamingContext.MediaTypeBody]): all of them, so that no name depends on the order of `content`. The one type
 *   that the bodies of several media types are keeps the name of a body next to them: JSON and XML with one object
 *   and YAML with another are `Body` and `YamlBody`. Two such types cannot both be the body, so each has the names
 *   of its media types, `JsonXmlBody`. The inline type of a property that the bodies of two media types both have,
 *   and that is equal in every body that has one, keeps its name under [NamingContext.RouteBody]: one type again.
 *
 * A form whose field has an inline type that the object next to it does not have differs from it as well: the type
 * of a field is not declared in the class of another body.
 *
 * Two types are equal when their models are, their descriptions and titles aside: they are modelled under one name,
 * so every name inside them, every reference, `required`, nullability, default, format and constraint counts.
 */

/** A request body with [type], the inline type the body itself is: an object, an enum or a union named [NamingContext.RouteBody]. */
internal class TypedBody(val body: Route.Body, val type: Model?)

/**
 * The request body of the entry [key] of `content`, as it is modelled under [NamingContext.RouteBody].
 *
 * @property type see [TypedBody.type].
 * @property uses the uses of the types of the bodies of other operations that were recorded while it was modelled
 * ([Registry.requestBodyUses]): schemas inside it, which are renamed with it.
 */
internal class ModelledBody(
    val key: String,
    val contentType: ContentType,
    val body: Route.Body,
    val type: Model? = null,
    val uses: Set<NamingContext> = emptySet(),
)

/** Whether this model is a type that is named [name]: declared in place, not the item of a list and no reference. */
internal fun Model.isNamed(name: NamingContext): Boolean =
    this is Model.ContextHolder && this !is Model.Reference && context == name

/**
 * These bodies, the request bodies of the operation that is named [operation] at [path], with the inline types that
 * differ between media types named after their media type. See the top of this file.
 *
 * A body that is taken a case at a time ([Route.Body.OverloadedBody]) declares no type for its union, so it takes
 * the name of a body from none: the union alone is named after its media type, next to any other type of a body.
 */
context(registry: Registry)
internal fun List<ModelledBody>.namedByMediaType(path: String, operation: NamingContext): List<ModelledBody> {
    if (size < 2) return this
    val body = operation.nest(NamingContext.RouteBody)
    val types = filter { it.type != null }.associateWith { requireNotNull(it.type).withoutDocumentation() }
    // The types that are declared for a body, and the inline types of the properties or the fields of each body.
    val declared = types.filterKeys { it.body !is Route.Body.OverloadedBody }
    val properties = associateWith { it.propertyTypes(body, declared[it]) }.filterValues { it.isNotEmpty() }
    val named = filter { it in declared || it in properties }
    val differing = properties.values.flatMap { it.keys }.toSet()
        .filterTo(mutableSetOf()) { name -> properties.values.mapNotNullTo(mutableSetOf()) { it[name] }.size > 1 }
    val one = declared.values.toSet().singleOrNull()
    val differ = declared.values.toSet().size > 1 || differing.isNotEmpty() ||
        // A field with a type that the declared type next to it does not have, or that no declared type can have.
        (declared.isNotEmpty() && properties.any { [modelled, own] -> modelled !in declared && own.any { [name, type] -> one.propertyType(body, name) != type } })
    val unions = filter { it.body is Route.Body.OverloadedBody && types.values.toSet().size > 1 }
    val renamed = (if (differ) named else emptyList()) + unions
    if (renamed.isEmpty()) return this

    val methods = requestMediaTypeNames(map { it.contentType })
    val groups = renamed.groupBy { types[it] ?: it }.values
    // The one type that several media types share stays the body, where every other type is named after a media type.
    val kept = groups.singleOrNull { it.size > 1 }?.takeIf { differ || named.isEmpty() }
    // Bodies of one type have one name: the names of their media types, in alphabetical order.
    val names = groups.filter { it !== kept }.flatMap { bodies ->
        val name = bodies.map { modelled -> methods[indexOf(modelled)].replaceFirstChar { it.uppercase() } }.sorted().joinToString("")
        bodies.map { it to NamingContext.MediaTypeBody(name) }
    }.toMap()
    // One type of the operation: of the bodies of two media types that are not one type themselves.
    val shared = properties.values.flatMap { it.keys }.toSet().filterTo(mutableSetOf()) { name ->
        name !in differing && properties.filterValues { name in it }.keys.distinctBy { types[it] ?: it }.size > 1
    }

    return map { modelled ->
        val name = names[modelled] ?: return@map modelled
        // The types of the properties that the cases of a union share are named like these, and are types of the union.
        val sharing = modelled.body !is Route.Body.OverloadedBody
        val rename = { context: NamingContext ->
            val property = (context.nested.getOrNull(1) as? NamingContext.ObjectProperty)?.name
            if (context.nested.firstOrNull() != NamingContext.RouteBody || (sharing && property != null && property in shared)) context
            else context.copy(nested = listOf(name) + context.nested.drop(1))
        }
        registry.renameRequestBody(path, operation.method(), modelled.key, modelled.uses, rename)
        val renamedBody = modelled.body.mapModels { model ->
            model.mapDeep { if (it is Model.ContextHolder && it.context.head == operation.head) it.named(rename(it.context)) else it }
        }
        ModelledBody(modelled.key, modelled.contentType, renamedBody)
    }
}

private fun NamingContext.method() = (head as NamingContext.Path).method

/**
 * The inline types of the properties of the object [declared] for this body, or of the fields of this form, each
 * named as the type of a property of [body], by the name of the property: without its documentation, to be compared.
 */
private fun ModelledBody.propertyTypes(body: NamingContext, declared: Model?): Map<String, Model> {
    fun List<Route.Body.Multipart.FormData>.types() =
        mapNotNull { field -> field.type.declaredFor(body, field.name)?.let { field.name to it.withoutDocumentation() } }.toMap()
    return when (val sent = this.body) {
        is Route.Body.FormUrlEncoded -> sent.parameters.types()
        is Route.Body.Multipart.Value -> sent.parameters.types()
        else -> (declared as? Model.Object)?.properties.orEmpty().keys
            .mapNotNull { name -> declared.propertyType(body, name)?.let { name to it } }.toMap()
    }
}

/** The inline type of the property [name] of this object, which is named [body], if it has one. */
private fun Model?.propertyType(body: NamingContext, name: String): Model? =
    (this as? Model.Object)?.properties?.get(name)?.model?.declaredFor(body, name)

/** The inline type that this model, of the property [name] of the object named [body], declares in that object. */
private fun Model.declaredFor(body: NamingContext, name: String): Model? =
    nestedOrNull()?.takeIf { it.isNamed(body.nest(NamingContext.ObjectProperty(name))) }

private fun Route.Body.mapModels(transform: (Model) -> Model): Route.Body = when (this) {
    is Route.Body.SetBody -> copy(type = transform(type))
    is Route.Body.OverloadedBody -> copy(type = transform(type) as Model.Union)
    is Route.Body.FormUrlEncoded -> copy(parameters = parameters.map { it.copy(type = transform(it.type)) })
    is Route.Body.Multipart.Value -> copy(parameters = parameters.map { it.copy(type = transform(it.type)) })
    is Route.Body.Multipart.Ref -> copy(value = transform(value))
    is Route.Body.CallerSet -> this
}

/**
 * This model without the description and the title of any model in it: what two equal types may differ in. The
 * request bodies of several media types are compared by it, and so are the responses of several media types.
 */
fun Model.withoutDocumentation(): Model = mapDeep { it.with(description = null, title = null) }

private fun Model.named(context: NamingContext): Model = when (this) {
    is Model.Object -> copy(context = context)
    is Model.OneOf -> copy(context = context)
    is Model.AnyOf -> copy(context = context)
    is Model.DiscriminatedObject -> copy(context = context)
    is Model.Enum -> copy(context = context)
    is Model.Reference -> copy(context = context)
    else -> this
}

/** This model with every model in it, the innermost first and itself last, replaced by what [transform] gives for it. */
private fun Model.mapDeep(transform: (Model) -> Model): Model = transform(
    when (this) {
        is Model.Collection -> copy(inner = inner.mapDeep(transform))
        is Model.Dictionary -> copy(inner = inner.mapDeep(transform))
        is Model.Enum -> copy(inner = inner.mapDeep(transform))
        is Model.Object -> mapInner(transform)
        is Model.OneOf -> copy(cases = cases.map { it.copy(model = it.model.mapDeep(transform)) })
        is Model.AnyOf -> copy(cases = cases.map { it.copy(model = it.model.mapDeep(transform)) })
        is Model.DiscriminatedObject -> copy(
            abstractProperties = abstractProperties.mapValues { [_, it] -> it.copy(model = it.model.mapDeep(transform)) },
            subtypes = subtypes.map { transform(it.mapInner(transform)) as Model.Object },
        )

        else -> this
    }
)

private fun Model.Object.mapInner(transform: (Model) -> Model): Model.Object = copy(
    properties = properties.mapValues { [_, property] -> property.copy(model = property.model.mapDeep(transform)) },
    additionalProperties = when (val additional = additionalProperties) {
        is Model.Object.AdditionalProperties.Allowed -> additional
        is Model.Object.AdditionalProperties.Schema -> Model.Object.AdditionalProperties.Schema(additional.value.mapDeep(transform))
    },
    definitions = definitions.map { it.mapDeep(transform) },
)
