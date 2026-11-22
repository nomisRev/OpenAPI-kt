package io.github.nomisrev.openapi.parser

import com.charleskorn.kaml.YamlInput
import com.charleskorn.kaml.YamlList
import com.charleskorn.kaml.YamlMap
import com.charleskorn.kaml.YamlNode
import com.charleskorn.kaml.YamlNull
import com.charleskorn.kaml.YamlScalar
import com.charleskorn.kaml.YamlTaggedNode
import io.github.nomisrev.openapi.parser.ReferenceOr.Companion.schema
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.doubleOrNull

/**
 * The Schema Object allows the definition of input and output data types. These types can be
 * objects, but also primitives and arrays. This object is an extended subset of the
 * [JSON Schema Specification Wright Draft 00](https://json-schema.org/). For more information about
 * the properties, see [JSON Schema Core](https://tools.ietf.org/html/draft-wright-json-schema-00)
 * and [JSON Schema Validation](https://tools.ietf.org/html/draft-wright-json-schema-validation-00).
 * Unless stated otherwise, the property definitions follow the JSON Schema.
 */
@OptIn(ExperimentalSerializationApi::class)
@KeepGeneratedSerializer
@Serializable(with = Schema.Serializer::class)
public data class Schema(
    /**
     * JSON Schema boolean schema (OpenAPI 3.1): the literal `true` accepts any instance, `false`
     * accepts none. When set, the schema was written as a bare boolean and all other keywords are
     * absent; it encodes back to the bare boolean.
     */
    val booleanSchema: Boolean? = null,
    val title: String? = null,
    val description: ReferenceOr<String>? = null,
    /** required is an object-level attribute, not a property attribute. */
    val required: List<String> = emptyList(),
    val nullable: Boolean? = null,
    val allOf: List<ReferenceOr<Schema>>? = null,
    val oneOf: List<ReferenceOr<Schema>>? = null,
    val not: ReferenceOr<Schema>? = null,
    /**
     * JSON Schema's conditional keywords (OpenAPI 3.1): a value that validates against [if] must validate against
     * [then], any other against [else].
     */
    val `if`: ReferenceOr<Schema>? = null,
    val then: ReferenceOr<Schema>? = null,
    val `else`: ReferenceOr<Schema>? = null,
    val anyOf: List<ReferenceOr<Schema>>? = null,
    val properties: Map<String, ReferenceOr<Schema>>? = null,
    val additionalProperties: AdditionalProperties? = null,
    val discriminator: Discriminator? = null,
    val readOnly: Boolean? = null,
    val writeOnly: Boolean? = null,
    val xml: Xml? = null,
    val externalDocs: ExternalDocs? = null,
    val example: @Serializable(DeclaredJsonElementSerializer::class) JsonElement? = null,
    val deprecated: Boolean? = null,
    val maxProperties: Int? = null,
    val minProperties: Int? = null,
    /** Unlike JSON Schema this value MUST conform to the defined type for this parameter. */
    val default: @Serializable(DeclaredJsonElementSerializer::class) JsonElement? = null,
    val type: @Serializable(Type.Serializer::class) Type? = null,
    val format: String? = null,
    val items: ReferenceOr<Schema>? = null,
    val maximum: Double? = null,
    val exclusiveMaximum: ExclusiveLimit? = null,
    val minimum: Double? = null,
    val exclusiveMinimum: ExclusiveLimit? = null,
    val maxLength: Int? = null,
    val minLength: Int? = null,
    val pattern: String? = null,
    val maxItems: Int? = null,
    val minItems: Int? = null,
    val uniqueItems: Boolean? = null,
    val enum: List<@Serializable(JsonElementWithYamlSerializer::class) JsonElement>? = null,
    val `const`: @Serializable(JsonElementWithYamlSerializer::class) JsonElement? = null,
    val multipleOf: Double? = null,
    @SerialName("\$id") val id: String? = null,
    @SerialName("\$anchor") val anchor: String? = null,
    @SerialName("\$recursiveAnchor") val recursiveAnchor: Boolean? = null,
    /**
     * JSON Schema 2020-12: the media type of the contents of a string instance, e.g.
     * `application/json` for the `data` field of a Server-Sent Event.
     */
    val contentMediaType: String? = null,
    /** JSON Schema 2020-12: the schema of the decoded string contents, see [contentMediaType]. */
    val contentSchema: ReferenceOr<Schema>? = null,
    /**
     * JSON Schema draft 4 to 7: schemas that are declared for a `$ref` to point to
     * (`#/components/schemas/User/definitions/address`). They say nothing about the instance.
     */
    val definitions: Map<String, ReferenceOr<Schema>>? = null,
    /** JSON Schema 2019-09 and later: [definitions] under their new name. */
    @SerialName("\$defs") val defs: Map<String, ReferenceOr<Schema>>? = null,
    /**
     * Any additional external documentation for this schema. The key is the name of the extension (beginning with
     * x-), and the value is the data. The value can be a [kotlinx.serialization.json.JsonNull], [JsonPrimitive],
     * [JsonArray] or [JsonObject].
     */
    val extensions: Map<String, JsonElement> = emptyMap(),
) {
    public companion object {
        public val string: Schema = Schema(type = Type.Basic.String)
        public val uuid: Schema = Schema(type = Type.Basic.String, format = "uuid")
        public val integer: Schema = Schema(type = Type.Basic.Integer)
        public val boolean: Schema = Schema(type = Type.Basic.Boolean)
        public val number: Schema = Schema(type = Type.Basic.Number)
        public val NULL: Schema = Schema(type = Type.Basic.Null)

        public fun list(schema: Schema): Schema = Schema(type = Type.Basic.Array, items = ReferenceOr.value(schema))
        public fun list(schema: ReferenceOr<Schema>): Schema = Schema(type = Type.Basic.Array, items = schema)

        public fun fromJson(json: String): Schema =
            OpenAPI.Json.decodeFromString(serializer(), json)

        public fun fromYaml(yaml: String): Schema =
            OpenAPI.Yaml.decodeFromString(serializer(), yaml)
    }

    /**
     * Decodes a bare JSON/YAML boolean into `Schema(booleanSchema = b)` and encodes it back to the
     * bare boolean; every other schema goes through the generated serializer, with its `x-` keys as [extensions].
     */
    internal object Serializer : KSerializer<Schema> {
        @OptIn(InternalSerializationApi::class, ExperimentalSerializationApi::class)
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.github.nomisrev.openapi.Schema", SerialKind.CONTEXTUAL)

        private val withExtensions =
            KSerializerWithExtensions<Schema>(
                generatedSerializer(),
                Schema::extensions,
                { schema, extensions -> schema.copy(extensions = extensions) },
            )

        override fun deserialize(decoder: Decoder): Schema =
            when (decoder) {
                is JsonDecoder -> {
                    val json = decoder.decodeSerializableValue(JsonElement.serializer())
                    when {
                        json is JsonPrimitive && !json.isString && json.booleanOrNull != null ->
                            Schema(booleanSchema = json.boolean)

                        // Anything but an object fails in the generated serializer, as before.
                        json is JsonObject -> decoder.json.decodeFromJsonElement(withExtensions, json)
                        else -> decoder.json.decodeFromJsonElement(generatedSerializer(), json)
                    }
                }

                is YamlInput -> {
                    val node = decoder.decodeSerializableValue(YamlNode.serializer())
                    val boolean = (node as? YamlScalar)?.content?.toBooleanStrictOrNull()
                    when {
                        boolean != null -> Schema(booleanSchema = boolean)
                        node is YamlMap -> decoder.yaml.decodeFromYamlNode(withExtensions, node)
                        else -> decoder.yaml.decodeFromYamlNode(generatedSerializer(), node)
                    }
                }

                else -> error("Unknown decoder ($decoder) cannot deserialise Schema.")
            }

        override fun serialize(encoder: Encoder, value: Schema) {
            val booleanSchema = value.booleanSchema
            if (booleanSchema != null) encoder.encodeBoolean(booleanSchema)
            else encoder.encodeSerializableValue(withExtensions, value)
        }
    }

    @Serializable
    public data class Discriminator(
        val propertyName: String,
        val mapping: Map<String, String>? = null,
        /**
         * OpenAPI 3.2: the schema (a name or a reference, as the values of [mapping]) that a value is validated
         * against when the discriminating property is absent, or has a value that no mapping selects. With it the
         * property may be optional.
         */
        val defaultMapping: String? = null,
    )

    @Serializable(with = ExclusiveLimit.Serializer::class)
    public sealed interface ExclusiveLimit {
        @Serializable
        @JvmInline
        public value class BooleanValue(public val value: Boolean) : ExclusiveLimit

        @Serializable
        @JvmInline
        public value class NumberValue(public val value: Double) : ExclusiveLimit

        public object Serializer : KSerializer<ExclusiveLimit> {
            @OptIn(InternalSerializationApi::class, ExperimentalSerializationApi::class)
            override val descriptor: SerialDescriptor =
                buildSerialDescriptor("io.github.nomisrev.openapi.Schema.ExclusiveLimit", SerialKind.CONTEXTUAL)

            override fun deserialize(decoder: Decoder): ExclusiveLimit =
                when (decoder) {
                    is JsonDecoder -> {
                        when (val json = decoder.decodeSerializableValue(JsonElement.serializer())) {
                            is JsonPrimitive if !json.isString && json.booleanOrNull != null -> BooleanValue(json.boolean)
                            is JsonPrimitive if !json.isString && json.doubleOrNull != null -> NumberValue(json.double)
                            else -> throw SerializationException("Schema.ExclusiveLimit can only be a boolean or a number")
                        }
                    }

                    is YamlInput -> {
                        when (val node = decoder.decodeSerializableValue(YamlNode.serializer())) {
                            is YamlScalar ->
                                node.content.toBooleanStrictOrNull()?.let(::BooleanValue)
                                    ?: node.content.toDoubleOrNull()?.let(::NumberValue)
                                    ?: throw SerializationException(
                                        "Schema.ExclusiveLimit can only be a boolean or a number"
                                    )

                            else -> throw SerializationException("Schema.ExclusiveLimit can only be a boolean or a number")
                        }
                    }

                    else -> error("This $decoder is not supported")
                }

            override fun serialize(encoder: Encoder, value: ExclusiveLimit) {
                when (value) {
                    is BooleanValue -> encoder.encodeBoolean(value.value)
                    is NumberValue -> encoder.encodeDouble(value.value)
                }
            }
        }
    }

    @Serializable(with = Type.Serializer::class)
    public sealed interface Type {

        public data class Array(val types: List<Basic>) : Type

        public enum class Basic(public val value: String) : Type {
            @SerialName("array")
            Array("array"),
            @SerialName("object")
            Object("object"),
            @SerialName("number")
            Number("number"),
            @SerialName("boolean")
            Boolean("boolean"),
            @SerialName("integer")
            Integer("integer"),
            @SerialName("null")
            Null("null"),
            @SerialName("string")
            String("string");

            public companion object {
                public fun fromString(value: String): Basic? =
                    entries.find { it.value.equals(value, ignoreCase = true) }
            }
        }

        public object Serializer : KSerializer<Type> {
            @OptIn(InternalSerializationApi::class, ExperimentalSerializationApi::class)
            override val descriptor: SerialDescriptor =
                buildSerialDescriptor("io.github.nomisrev.openapi.Schema.Type", SerialKind.CONTEXTUAL)

            override fun deserialize(decoder: Decoder): Type =
                when (decoder) {
                    is JsonDecoder -> {
                        when (val json = decoder.decodeSerializableValue(JsonElement.serializer())) {
                            is JsonArray -> Array(
                                json
                                    .mapNotNull { (it as? JsonPrimitive)?.content }
                                    .mapNotNull(Basic.Companion::fromString)
                            )

                            is JsonPrimitive if json.isString ->
                                Basic.fromString(json.content)
                                    ?: throw SerializationException("Invalid Basic.Type value: ${json.content}")

                            else -> throw SerializationException("Schema.Type can only be a string or an array")
                        }
                    }

                    is YamlInput -> {
                        when (val node = decoder.decodeSerializableValue(YamlNode.serializer())) {
                            is YamlList -> Array(
                                node.items
                                    .mapNotNull { item ->
                                        when (item) {
                                            is YamlScalar -> item.content
                                            is YamlNull -> "null"
                                            is YamlList,
                                            is YamlMap,
                                            is YamlTaggedNode -> null
                                        }
                                    }
                                    .mapNotNull(Basic.Companion::fromString)
                            )

                            is YamlScalar -> Basic.fromString(node.content)
                                ?: throw SerializationException("Invalid Basic.Type value: ${node.content}")

                            else -> throw SerializationException("Schema.Type can only be a string or an array")
                        }
                    }

                    else -> error("This $decoder is not supported")
                }

            override fun serialize(encoder: Encoder, value: Type) {
                when (value) {
                    is Array ->
                        encoder.encodeSerializableValue(
                            ListSerializer(String.serializer()),
                            value.types.map { it.value },
                        )

                    is Basic -> encoder.encodeString(value.value)
                }
            }
        }
    }

    override fun toString(): String = JSON_NO_NULL.encodeToString(serializer(), this)
}

private val JSON_NO_NULL = Json { explicitNulls = false }
