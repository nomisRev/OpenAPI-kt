package io.github.nomisrev.openapi

import io.github.nomisrev.openapi.transformers.nestedOrNull
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlin.jvm.JvmInline

@Serializable
sealed interface UnionDispatch {
    @Serializable
    data object Structural : UnionDispatch

    @Serializable
    data class NativeDiscriminator(val propertyName: String) : UnionDispatch

    @Serializable
    data class TaggedCustom(val propertyName: String) : UnionDispatch
}

@Serializable
sealed interface Model {
    val description: String?
    val title: String?
    val isNullable: Boolean

    sealed interface ContextHolder {
        val context: NamingContext
    }

    fun with(
        description: String? = this.description,
        isNullable: Boolean = this.isNullable,
        title: String? = this.title
    ) = when (this) {
        is ByteArray -> copy(description = description, isNullable = isNullable, title = title)
        is RawResponse -> copy(description = description, isNullable = isNullable, title = title)
        is Collection -> copy(description = description, isNullable = isNullable, title = title)
        is Dictionary -> copy(description = description, isNullable = isNullable, title = title)
        is Date -> copy(description = description, isNullable = isNullable, title = title)
        is DateTime -> copy(description = description, isNullable = isNullable, title = title)
        is DiscriminatedObject -> copy(description = description, isNullable = isNullable, title = title)
        is Enum -> copy(description = description, isNullable = isNullable, title = title)
        is FreeFormJson -> copy(description = description, isNullable = isNullable, title = title)
        is Object -> copy(description = description, isNullable = isNullable, title = title)
        is Primitive.Boolean -> copy(description = description, isNullable = isNullable, title = title)
        is Primitive.Double -> copy(description = description, isNullable = isNullable, title = title)
        is Primitive.Float -> copy(description = description, isNullable = isNullable, title = title)
        is Primitive.Int -> copy(description = description, isNullable = isNullable, title = title)
        is Primitive.Long -> copy(description = description, isNullable = isNullable, title = title)
        is Primitive.String -> copy(description = description, isNullable = isNullable, title = title)
        is Primitive.Unit -> copy(description = description, isNullable = isNullable, title = title)
        is Reference -> copy(description = description, isNullable = isNullable, title = title)
        is Union -> when (this) {
            is OneOf -> copy(description = description, isNullable = isNullable, title = title)
            is AnyOf -> copy(description = description, isNullable = isNullable, title = title)
        }
        is Uuid -> copy(description = description, isNullable = isNullable, title = title)
    }

    /**
     * Reference to a named component type. Used to preserve structure and avoid recursively expanding
     * schemas during transformation while still allowing code generation to refer to the correct
     * Kotlin type.
     */
    @Serializable
    data class Reference(
        override val context: NamingContext,
        override val description: String?,
        override val isNullable: Boolean,
        override val title: String?
    ) : Model, ContextHolder

    @Serializable
    sealed interface Default<out A : Any> {
        @Serializable
        @SerialName("Value")
        data class Value<A : Any>(val value: A) : Default<A>

        /**
         * Guaranteed to never be set for a `!isNullable` schema. Leniency mode decides error mode.
         *
         * Alternative is to complicate `isNullable` to include defaults, and/or split nullable and non-null hierarchy.
         * Both would complicate the codebase and have been decided against.
         */
        @Serializable
        @SerialName("Null")
        data object Null : Default<Nothing>
    }

    @Serializable
    sealed interface Primitive : Model {
        @SerialName("Int")
        @Serializable
        data class Int(
            val default: Default<kotlin.Int>?,
            override val description: kotlin.String?,
            val constraint: Constraints.Number?,
            override val isNullable: kotlin.Boolean,
            override val title: kotlin.String?
        ) : Primitive

        @SerialName("Long")
        @Serializable
        data class Long(
            val default: Default<kotlin.Long>?,
            override val description: kotlin.String?,
            val constraint: Constraints.Number?,
            override val isNullable: kotlin.Boolean,
            override val title: kotlin.String?
        ) : Primitive

        @SerialName("Float")
        @Serializable
        data class Float(
            val default: Default<kotlin.Float>?,
            override val description: kotlin.String?,
            val constraint: Constraints.Number?,
            override val isNullable: kotlin.Boolean,
            override val title: kotlin.String?
        ) : Primitive

        @SerialName("Double")
        @Serializable
        data class Double(
            val default: Default<kotlin.Double>?,
            override val description: kotlin.String?,
            val constraint: Constraints.Number?,
            override val isNullable: kotlin.Boolean,
            override val title: kotlin.String?
        ) : Primitive

        @SerialName("Boolean")
        @Serializable
        data class Boolean(
            val default: Default<kotlin.Boolean>?,
            override val description: kotlin.String?,
            override val isNullable: kotlin.Boolean,
            override val title: kotlin.String?
        ) : Primitive

        @SerialName("String")
        @Serializable
        data class String(
            val default: Default<kotlin.String>?,
            override val description: kotlin.String?,
            val constraint: Constraints.Text?,
            override val isNullable: kotlin.Boolean,
            override val title: kotlin.String?
        ) : Primitive

        @SerialName("Unit")
        @Serializable
        data class Unit(
            override val description: kotlin.String?,
            override val isNullable: kotlin.Boolean,
            override val title: kotlin.String?
        ) : Primitive

        companion object
    }

    @Serializable
    sealed interface EnumValue {
        val rawValue: kotlin.String?

        @Serializable
        @SerialName("String")
        data class String(val value: kotlin.String) : EnumValue {
            override val rawValue: kotlin.String = value

            override fun toString(): kotlin.String = value
        }

        @Serializable
        @SerialName("Int")
        data class Int(val value: kotlin.Int, override val rawValue: kotlin.String) : EnumValue {
            override fun toString(): kotlin.String = rawValue
        }

        @Serializable
        @SerialName("Long")
        data class Long(val value: kotlin.Long, override val rawValue: kotlin.String) : EnumValue {
            override fun toString(): kotlin.String = rawValue
        }

        @Serializable
        @SerialName("Float")
        data class Float(val value: kotlin.Float, override val rawValue: kotlin.String) : EnumValue {
            override fun toString(): kotlin.String = rawValue
        }

        @Serializable
        @SerialName("Double")
        data class Double(val value: kotlin.Double, override val rawValue: kotlin.String) : EnumValue {
            override fun toString(): kotlin.String = rawValue
        }

        @Serializable
        @SerialName("Boolean")
        data class Boolean(val value: kotlin.Boolean, override val rawValue: kotlin.String) : EnumValue {
            override fun toString(): kotlin.String = rawValue
        }

        @Serializable
        @SerialName("Null")
        data class Null(override val rawValue: kotlin.String? = null) : EnumValue {
            override fun toString(): kotlin.String = rawValue ?: "null"
        }
    }

    @Serializable
    data class ByteArray(
        override val description: String?,
        override val isNullable: Boolean,
        override val title: String?
    ) : Model

    /**
     * The response itself rather than a value decoded from its body: the content of a response whose media type is
     * declared without a `schema` and is neither JSON nor text (`application/pdf`, a media type range, ...). The spec
     * says nothing about what the bytes are, so the client hands the caller the Ktor `HttpResponse`, to read as bytes,
     * as a channel, or with its headers. Only ever a response model, never part of a request.
     */
    @SerialName("RawResponse")
    @Serializable
    data class RawResponse(
        override val description: String?,
        override val isNullable: Boolean,
        override val title: String?
    ) : Model

    @Serializable
    data class Uuid(
        override val description: String?,
        override val isNullable: Boolean,
        override val title: String?,
        /** The `default` of the schema, as the text that `Uuid.parse` reads; one that cannot be read is no default. */
        val default: Default<String>? = null,
    ) : Model

    @Serializable
    data class Date(
        override val description: String?,
        override val isNullable: Boolean,
        override val title: String?,
        /** The `default` of the schema, as the text that `LocalDate.parse` reads; one that cannot be read is no default. */
        val default: Default<String>? = null,
    ) : Model

    @Serializable
    data class DateTime(
        override val description: String?,
        override val isNullable: Boolean,
        override val title: String?,
        /** The `default` of the schema, as the text that `Instant.parse` reads; one that cannot be read is no default. */
        val default: Default<String>? = null,
    ) : Model

    @Serializable
    data class FreeFormJson(
        override val description: String?,
        val constraint: Constraints.Object?,
        override val isNullable: Boolean,
        override val title: String?,
        /**
         * Whether this is the value of a parameter or form field, which is a string on the wire: a
         * `kotlinx.serialization.json.JsonPrimitive` sent as its `content`, rather than any `JsonElement`. It is also
         * the inner model of an enum of JSON values (`isJsonPrimitiveEnum`), whose members are JSON primitives.
         */
        val isPrimitive: Boolean = false,
        /**
         * Whether this is a free-form object branch of a union (`type: object` without properties, any
         * `additionalProperties`), which admits any JSON object but no other value: a
         * `kotlinx.serialization.json.JsonObject` rather than any `JsonElement`. Elsewhere `type: object` without
         * properties stays any `JsonElement` (see `issues/untyped-schema-parameters-and-form-fields-refused.md`).
         */
        val isObject: Boolean = false,
        /**
         * Whether this is the null type (`type: "null"`), whose only value is `null`: a
         * `kotlinx.serialization.json.JsonNull`, which decodes `null` and nothing else. The model is not nullable: the
         * `null` is its value, so an optional property of it is absent or `null`
         * (`issues/null-type-schema-crash.md`).
         */
        val isNull: Boolean = false,
        //  val default: Default<String>?
    ) : Model {
        init {
            require(listOf(isPrimitive, isObject, isNull).count { it } <= 1) {
                "A free-form JSON value is a primitive, an object or null, not several of them"
            }
        }

        /** Whether this is any JSON value: neither only a primitive ([isPrimitive]) nor only an object ([isObject]). */
        val isAnyJson: Boolean
            get() = !isPrimitive && !isObject

        // TODO support default values
        //     val value: JsonElement?
        //         get() = when (default) {
        //             Default.Null -> JsonNull
        //             is Default.Value<String> -> Json.parseToJsonElement(default.value)
        //             null -> null
        //         }
    }

    @SerialName("List")
    @Serializable
    data class Collection(
        val inner: Model,
        /** The entries as the text of their value; `null` is the entry `null`, which only nullable items have. */
        val default: Default<List<String?>>?,
        override val description: String?,
        val constraint: Constraints.Collection?,
        override val isNullable: Boolean,
        override val title: String?
    ) : Model

    /**
     * A map: a `type: object` schema whose only content is a schema-typed `additionalProperties`.
     * On the wire it is a JSON object with arbitrary keys whose values all match [inner],
     * e.g. `{"a": "x", "b": "y"}`, so it maps to `Map<String, inner>`.
     */
    @SerialName("Dictionary")
    @Serializable
    data class Dictionary(
        val inner: Model,
        override val description: String?,
        val constraint: Constraints.Object?,
        override val isNullable: Boolean,
        override val title: String?
    ) : Model {
        /**
         * Whether the values are any JSON (`additionalProperties: {}`, nullable or not): any JSON object, rendered as a
         * `kotlinx.serialization.json.JsonObject` like an array of any JSON is a `JsonArray`. A map of free-form
         * objects or of a parameter's primitives has values of their own kind.
         */
        val isAnyJsonObject: Boolean
            get() = (inner as? FreeFormJson)?.isAnyJson == true
    }

    @SerialName("Object")
    @Serializable
    data class Object(
        override val context: NamingContext,
        override val description: String?,
        override val title: String?,
        val properties: Map<String, Property>,
        val additionalProperties: AdditionalProperties,
        override val isNullable: Boolean,
        /**
         * `true` when the schema had properties in the spec but they were all stripped away by the
         * Read/Write context split (readOnly / writeOnly stripping). This flag distinguishes a
         * "schema with no properties by design" (should render as `data object`) from a "schema
         * whose properties were stripped" (must render as `data class`, possibly with zero
         * constructor parameters, to preserve correct serialization semantics).
         */
        val hadPropertiesBeforeStripping: Boolean = false,
        /**
         * `true` when this object is a generated wrapper around a referenced scalar schema.
         * The renderer keeps the wrapper model for request/response bodies, but may flatten it
         * at public input boundaries such as path/query/header/cookie parameters.
         */
        val isScalarWrapper: Boolean = false,
        /**
         * `true` when this object is a synthetic wrapper the typed layer creates to give a named,
         * non-object schema (a referenced scalar, array, map or free-form JSON schema) a Kotlin type.
         * Its single property *is* the wire value, so it serializes as that bare value (a
         * `value class`). A `type: object` schema from the spec never sets this, even when it has
         * exactly one property: on the wire it is a JSON object `{"name": value}`.
         */
        val isTransparentWrapper: Boolean = false,
        /**
         * The properties this case of a union has from next to the union's `oneOf` / `anyOf`, with the type declared
         * there (`issues/union-sibling-properties-dropped.md`): every case of the union has them, so they are members
         * of the sealed interface, which this case overrides. Their inline types are named after the union and
         * declared by it ([Union.inline]), not by this case. Empty for any other object.
         */
        val inherited: Set<String> = emptySet(),
        /**
         * The schemas under `definitions` and `$defs` of this object's schema that a `$ref` that is a JSON Pointer
         * refers to, and that declare a type: types of this object ([NamingContext.Definition]), like the inline types
         * of its properties, which no property has. A definition without a reference is not here, nor is one that is a
         * primitive.
         */
        val definitions: List<Model> = emptyList(),
    ) : Model, ContextHolder {
        val inline: Set<Model> =
            properties.mapNotNullTo(mutableSetOf()) { [name, prop] -> prop.model.takeIf { name !in inherited }?.nestedOrNull() } +
                    setOfNotNull((additionalProperties as? AdditionalProperties.Schema)?.value?.nestedOrNull()) +
                    definitions.mapNotNull { it.nestedOrNull() }

        /** The inline types of the [inherited] properties, which the union declares. */
        val inheritedInline: Set<Model>
            get() = properties.mapNotNullTo(mutableSetOf()) { [name, prop] -> prop.model.takeIf { name in inherited }?.nestedOrNull() }

        constructor(
            context: NamingContext,
            description: String?,
            title: String?,
            properties: Map<String, Property>,
            additionalProperties: Boolean,
            isNullable: Boolean,
            isScalarWrapper: Boolean = false,
            hadPropertiesBeforeStripping: Boolean = false,
        ) : this(
            context,
            description,
            title,
            properties,
            AdditionalProperties.Allowed(additionalProperties),
            isNullable,
            hadPropertiesBeforeStripping,
            isScalarWrapper,
        )

        @Serializable
        sealed interface AdditionalProperties {
            @Serializable
            @SerialName("Allowed")
            data class Allowed(val value: Boolean) : AdditionalProperties

            @Serializable
            @SerialName("Schema")
            @JvmInline
            value class Schema(val value: Model) : AdditionalProperties

            companion object {
                val False = Allowed(false)
            }
        }

        @SerialName("Property")
        @Serializable
        data class Property(val model: Model, val isRequired: Boolean)

        companion object {
            /**
             * The wrapper of a component that is not an object, around its [property]. The wrapper is nullable where
             * the component is and the wrapped value is not: the `null` of the component lives in its uses (`W?`).
             * A `default: null` of the component is therefore no default of the wrapped value
             * ([withoutNullDefault]); a use is `null` by its own optionality.
             */
            fun value(
                context: NamingContext.Reference,
                property: Model,
                title: String? = null,
                isScalarWrapper: Boolean = false,
            ) = Object(
                NamingContext(context, emptyList()),
                property.description,
                title,
                mapOf(
                    "value" to Property(
                        property.with(description = null, isNullable = false).withoutNullDefault(),
                        true,
                    )
                ),
                additionalProperties = AdditionalProperties.Allowed(false),
                property.isNullable,
                isScalarWrapper = isScalarWrapper,
                isTransparentWrapper = true,
            )
        }
    }

    sealed interface Union : Model, ContextHolder {
        override val context: NamingContext
        val cases: List<Case>
        val default: Default<JsonElement>?
        override val description: String?
        override val title: String?
        val dispatch: UnionDispatch
        override val isNullable: Boolean

        /**
         * How the deserializer selects the case of a JSON value, see [UnionDecision]. Filled by [withUnionDecisions]
         * at the end of [toApiTree], from the finished models; `null` for a union that has not been analysed.
         */
        val decision: UnionDecision?

        /** The inline cases, and the inline types of the properties the cases inherit ([Object.inherited]). */
        val inline: Set<Model>
            get() = cases.mapNotNullTo(mutableSetOf()) { it.model.nestedOrNull() } +
                cases.flatMap { (it.model as? Object)?.inheritedInline.orEmpty() }

        @Serializable
        data class Case(
            val model: Model,
            val discriminatorValues: Set<String>,
            /**
             * The properties a case that is a [Reference] has as they are declared next to the union: members of the
             * sealed interface, which the case reads from the class it wraps. An [Object] case of the union has its
             * own in [Object.inherited].
             */
            val inherited: Set<String> = emptySet(),
        )
    }

    @SerialName("OneOf")
    @Serializable
    data class OneOf(
        override val context: NamingContext,
        override val cases: List<Union.Case>,
        override val default: Default<JsonElement>?,
        override val description: String?,
        override val title: String?,
        override val dispatch: UnionDispatch,
        override val isNullable: Boolean,
        override val decision: UnionDecision? = null,
    ) : Union

    @SerialName("AnyOf")
    @Serializable
    data class AnyOf(
        override val context: NamingContext,
        override val cases: List<Union.Case>,
        override val default: Default<JsonElement>?,
        override val description: String?,
        override val title: String?,
        override val dispatch: UnionDispatch,
        override val isNullable: Boolean,
        override val decision: UnionDecision? = null,
    ) : Union

    /**
     * Represents a discriminated object pattern - an inheritance-based type system where:
     * - A base schema defines common properties and a discriminator field
     * - Subtype schemas use allOf to inherit from the base and add their own properties
     * - The discriminator mapping identifies which subtype to use based on a property value
     *
     * This is distinct from Union (oneOf/anyOf) as it represents true inheritance with
     * shared base properties rather than a choice between unrelated alternatives.
     */
    @SerialName("DiscriminatedObject")
    @Serializable
    data class DiscriminatedObject(
        override val context: NamingContext,
        val abstractProperties: Map<String, Object.Property>,
        val subtypes: List<Object>,
        override val description: String?,
        override val title: String?,
        val discriminator: String,
        override val isNullable: Boolean,
        /**
         * The properties a subtype redeclares so that no value satisfies both its declaration and the one it inherits.
         * The subtype's declaration is its property, as a subclass overrides one, see [PropertyOverride].
         */
        val overriddenProperties: List<PropertyOverride> = emptyList(),
        /**
         * The tags of each case whose tags are not just its name, by the case's name (the
         * [NamingContext.DiscriminatedObjectCase] of its context): a case that the mapping selects under several tags,
         * or a case of a base without a mapping whose confirmed tag is not its schema name ([ImplicitMapping]). A case
         * of several tags has the discriminator property, an enum of these tags, so that a value is written with its
         * own; a case of one tag has no property for it. A case not listed here is selected by its name.
         */
        val caseTags: Map<String, List<String>> = emptyMap(),
        /**
         * How a base whose discriminator has no mapping selects its cases, see [ImplicitMapping]; `null` for a base with
         * a mapping, which selects each case by its tags and rejects any other tag.
         */
        val implicitMapping: ImplicitMapping? = null,
        /**
         * The name of the default case of a base with a mapping (OpenAPI 3.2 `discriminator.defaultMapping`): the
         * case of a value whose tag the mapping does not select, or that has none. It keeps the discriminator
         * property, optional, with the tag it was read with, and its serializer checks and writes no tag. `null`
         * without a `defaultMapping`: such a value is refused.
         */
        val defaultCase: String? = null,
    ) : Model, ContextHolder {
        /**
         * A base without a mapping is selected by the implicit mapping: the tag is the schema name of a subtype. Each
         * subtype is a case under its schema name. Its tag is confirmed when the schema says it (a single-value `enum`
         * or `const` of the discriminator property, or the base's `enum` of it listing the schema name): such a case
         * has no property for its tag, and its serializer writes and checks it, as a case of a mapping does.
         * The cases in [unchecked] are not confirmed: they keep the discriminator property as an ordinary property,
         * their serializer checks and writes no tag, and the base selects them by their name after every confirmed
         * tag. [default] is the base's own case: it keeps the property too, and any other tag, or none, selects it.
         * A tag in [ambiguousTags] is confirmed by several cases: the base selects none of them by it.
         */
        @Serializable
        data class ImplicitMapping(
            val default: String,
            val unchecked: Set<String>,
            val ambiguousTags: Set<String> = emptySet(),
        )

        /**
         * Subtype [schema] redeclares [property], which it inherits from [parent] as [inherited], as [declared], and no
         * value satisfies both ([reason]). The subtype is generated with [declared]: an `allOf` requires a value to
         * satisfy both, so taken literally no value of the subtype has the property, but a hierarchy that redeclares
         * a property means the subtype's declaration, as YouTrack's `{type: object}` placeholders do.
         * [inherited] and [declared] are the declarations as JSON.
         */
        @Serializable
        data class PropertyOverride(
            val schema: String,
            val parent: String,
            val property: String,
            val inherited: String,
            val declared: String,
            val reason: String,
        )
    }

    @SerialName("Enum")
    @Serializable
    data class Enum(
        override val context: NamingContext,
        val inner: Model,
        val values: List<EnumValue>,
        val default: Default<EnumValue>?,
        override val description: String?,
        override val title: String?,
        override val isNullable: Boolean,
    ) : Model, ContextHolder
}

/** This model without a default `null`, for a value that is made non-null: [Model.Default.Null] is never its default. */
private fun Model.withoutNullDefault(): Model = when (this) {
    is Model.Primitive.Int -> if (default == Model.Default.Null) copy(default = null) else this
    is Model.Primitive.Long -> if (default == Model.Default.Null) copy(default = null) else this
    is Model.Primitive.Float -> if (default == Model.Default.Null) copy(default = null) else this
    is Model.Primitive.Double -> if (default == Model.Default.Null) copy(default = null) else this
    is Model.Primitive.Boolean -> if (default == Model.Default.Null) copy(default = null) else this
    is Model.Primitive.String -> if (default == Model.Default.Null) copy(default = null) else this
    is Model.Enum -> if (default == Model.Default.Null) copy(default = null) else this
    is Model.Collection -> if (default == Model.Default.Null) copy(default = null) else this
    is Model.Date -> if (default == Model.Default.Null) copy(default = null) else this
    is Model.DateTime -> if (default == Model.Default.Null) copy(default = null) else this
    is Model.Uuid -> if (default == Model.Default.Null) copy(default = null) else this
    is Model.OneOf -> if (default == Model.Default.Null) copy(default = null) else this
    is Model.AnyOf -> if (default == Model.Default.Null) copy(default = null) else this
    else -> this
}
