package io.github.nomisrev.openapi.registry

import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.parser.Schema
import io.github.nomisrev.openapi.routes.SchemaContext
import kotlin.jvm.JvmInline

/**
 * Type to track how the schema was resolved. This is important to keep proper track of name generation, and recursion.
 *
 * - `Value` is a schema that was directly defined in the OpenAPI document.
 * - `Reference` is a schema that was referenced from components or network.
 * - `Recursive` is a schema that was referenced from itself, exit value.
 */
sealed interface ResolvedSchema {
    val schema: Schema
    val name: NamingContext
    val isNullable: Boolean
        get() = schema.nullable ?: false

    /**
     * @property pointer set when the schema is the target of a `$ref` that is a JSON Pointer rather than a component
     * ([Registry.Scope.resolve]): what is modelled is a use of the target, see [PointerUse].
     */
    data class Value(
        override val name: NamingContext,
        override val schema: Schema,
        val pointer: PointerUse? = null,
    ) : ResolvedSchema
    data class Reference(val reference: NamingContext.Reference, override val schema: Schema) : ResolvedSchema {
        override val name: NamingContext = NamingContext(reference, emptyList())
    }
    data class Recursive(override val name: NamingContext, override val schema: Schema) : ResolvedSchema
}

/**
 * A use of a schema through a `$ref` that is a JSON Pointer to it (`#/components/schemas/User/properties/address`),
 * not a component. The reference is transparent: the use is what the target generates at its own place
 * ([usedThrough]).
 *
 * @property ref the reference, for messages.
 * @property unshared `null` when the schema is modelled under the name it has where it is declared, so the types it
 * generates are the ones its component declares, and the use refers to them. Otherwise why there is no such name:
 * the use can only be a model that generates no type.
 */
data class PointerUse(val ref: String, val unshared: String? = null)

/**
 * Type to peek at a schema, and now its origin, without
 */
sealed interface PeekSchema {
    val schema: Schema

    @JvmInline
    value class Value(override val schema: Schema) : PeekSchema

    @JvmInline
    value class Reference(override val schema: Schema) : PeekSchema

    @JvmInline
    value class Recursive(override val schema: Schema) : PeekSchema
}
