package io.github.nomisrev.openapi.registry

import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.routes.SchemaContext
import io.github.nomisrev.openapi.transformers.isTopLevel
import io.github.nomisrev.openapi.transformers.nestedOrNull

/**
 * This model, of the target of a `$ref` that is a JSON Pointer, as the model of that use: a type the target declares
 * inside its component (`User.Address`) is not declared again, the use is a [Model.Reference] to it, also as the item
 * of a list or the value of a map. What declares no type (a primitive, a list of them, a component) is used as it is.
 *
 * A target that has no name of its own ([PointerUse.unshared]) can only be used when it declares no type.
 */
internal fun Model.usedThrough(pointer: PointerUse, document: OpenAPI): Model = when (this) {
    is Model.Collection -> copy(inner = inner.usedThrough(pointer, document))
    is Model.Dictionary -> copy(inner = inner.usedThrough(pointer, document))
    is Model.Reference -> this
    is Model.ContextHolder -> when {
        // A component, or any JSON object: neither is declared where the target is.
        context.isTopLevel() || nestedOrNull() == null -> this
        pointer.unshared == null -> Model.Reference(context, description, isNullable, title)
        else -> error(document.referenceFailure(pointer.ref, "Schema", pointer.unshared))
    }

    else -> this
}

/**
 * This model, of [schema], with the definitions of that schema that a `$ref` refers to (`definitions` and `$defs`,
 * [Registry.referencedDefinitions]): each is a type the object declares, named after its key
 * ([NamingContext.Definition]) and numbered when a property of the object, or a definition before it, already
 * declares a type of that name. Only the object of the schema itself declares them: a definition of a schema that is
 * no object has no type to be declared in, and a reference to it fails where it is used.
 */
context(ctx: Registry.Scope)
internal suspend fun Model.withDefinitions(schema: ResolvedSchema, context: SchemaContext): Model {
    val registry = ctx.registry()
    val referenced = registry.referencedDefinitions(schema.schema).ifEmpty { return this }
    val holder = (this as? Model.Object)?.takeIf { it.context == schema.name } ?: return this
    val taken = holder.properties.filterValues { it.model.nestedOrNull() != null }.keys.mapTo(mutableSetOf()) { it.asTypeName() }
    val definitions = referenced.map { [key, definition] ->
        val name = generateSequence(1) { it + 1 }.map { if (it == 1) key else "$key$it" }.first { it.asTypeName() !in taken }
        taken += name.asTypeName()
        with(ctx) {
            definition.resolve(holder.context.nest(NamingContext.Definition(name)), context) { scope, resolved ->
                registry.engine.transform(scope, registry, resolved, context, false)
            }
        }
    }
    // What declares no type (a primitive, a list of them) is what it is where it is used.
    return holder.copy(definitions = definitions.filter { it.nestedOrNull() != null })
}

/** A name as the name of a type, to tell whether two are one: letters and digits, whatever their case. */
private fun String.asTypeName(): String = filter(Char::isLetterOrDigit).lowercase()

/**
 * The model that is declared under [context] in this model or in what it contains: the type a [Model.Reference] with
 * a nested context names (`User.Address`, a reference through a JSON Pointer), or `null` when there is none.
 */
fun Model.declaredAt(context: NamingContext): Model? {
    fun Model.find(): Model? {
        if (this is Model.ContextHolder && this !is Model.Reference && this.context == context) return this
        return when (this) {
            is Model.Reference -> null
            is Model.Collection -> inner.find()
            is Model.Dictionary -> inner.find()
            is Model.Object -> properties.values.firstNotNullOfOrNull { it.model.find() }
                ?: (additionalProperties as? Model.Object.AdditionalProperties.Schema)?.value?.find()
                ?: definitions.firstNotNullOfOrNull { it.find() }

            is Model.Union -> cases.firstNotNullOfOrNull { it.model.find() }
            is Model.DiscriminatedObject -> abstractProperties.values.firstNotNullOfOrNull { it.model.find() }
                ?: subtypes.firstNotNullOfOrNull { it.find() }

            else -> null
        }
    }
    return find()
}
