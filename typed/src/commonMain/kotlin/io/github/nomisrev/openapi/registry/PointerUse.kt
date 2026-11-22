package io.github.nomisrev.openapi.registry

import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.parser.OpenAPI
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

            is Model.Union -> cases.firstNotNullOfOrNull { it.model.find() }
            is Model.DiscriminatedObject -> abstractProperties.values.firstNotNullOfOrNull { it.model.find() }
                ?: subtypes.firstNotNullOfOrNull { it.find() }

            else -> null
        }
    }
    return find()
}
