package io.github.nomisrev.openapi

import io.github.nomisrev.openapi.routes.SchemaContext
import io.ktor.http.HttpMethod
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

// TODO refactor model so you can recognise NamingContext.Reference (isTopLevel) by type like before
@Serializable
data class NamingContext(val head: Head, val nested: List<Nested>) {
    fun nest(nest: Nested) = copy(nested = nested + nest)

    companion object {
        fun reference(name: String, context: SchemaContext) = NamingContext(Reference(name, context), emptyList())
        fun path(segments: List<PathSegment>, method: HttpMethod) = NamingContext(Path(segments, method), emptyList())
        fun path(parts: List<String>) = path(parts.map(PathSegment::Literal), HttpMethod.Get)
        fun path(part: String) = path(listOf(part))
    }

    @Serializable
    sealed interface Head

    @Serializable
    @SerialName("Path")
    data class Path(
        val segments: List<PathSegment>,
        @Serializable(with = HttpMethodSerializer::class)
        val method: HttpMethod,
    ) : Head

    @Serializable
    @SerialName("Reference")
    data class Reference(val name: String, val context: SchemaContext) : Head

    // Nested always seems to be 'value.toString()' unify? How important are these types?
    @Serializable
    sealed interface Nested

    @Serializable
    @SerialName("ObjectProperty")
    data class ObjectProperty(val name: String) : Nested

    @Serializable
    @SerialName("UnionCase")
    data class UnionCase(val value: String) : Nested

    @Serializable
    @SerialName("DiscriminatedObjectCase")
    data class DiscriminatedObjectCase(val discriminator: String) : Nested

    @Serializable
    @SerialName("AdditionalProperties")
    data object AdditionalProperties : Nested

    /**
     * A schema under `definitions` or `$defs` of the schema that is named so far, which a `$ref` that is a JSON Pointer
     * refers to (`#/components/schemas/User/definitions/address`): a type that schema declares, like the type of a
     * property.
     *
     * @property name the key of the definition, with a number after it when a property of the schema, or another
     * definition, already declares a type of that name (`address2`).
     */
    @Serializable
    @SerialName("Definition")
    data class Definition(val name: String) : Nested

    @Serializable
    @SerialName("RouteParam")
    data class RouteParam(val name: String) : Nested

    @Serializable
    @SerialName("RouteBody")
    data object RouteBody : Nested

    /**
     * The request body of one media type of an operation with several request media types, where [RouteBody] does not
     * say which body it is: the operation declares another inline type for the body of another media type. It stands
     * where [RouteBody] stands, which is the name of a body that is the only one, or the same for every media type
     * that has one.
     *
     * @property mediaType the name of the method that sends the body, with a capital (`Json`, `Xml`, `Form`,
     * `Multipart`, `TextPlain`, `Form2`): the type is `JsonBody`. Media types whose bodies are one type, next to one
     * that has another, have one name: theirs in alphabetical order (`JsonXml`).
     */
    @Serializable
    @SerialName("MediaTypeBody")
    data class MediaTypeBody(val mediaType: String) : Nested

    @Serializable
    @SerialName("Response")
    data object Response : Nested

    /**
     * The body of one response of an operation that a `$ref` that is a JSON Pointer leads into
     * (`#/paths/~1users/get/responses/200/content/application~1json/schema`, or a schema below it). It stands where
     * [Response] stands for any other body: every response of an operation has that one name, which does not say
     * which body a reference means. A body that is itself such a `$ref` into the body of another response has this
     * name too, so that it is known which body it is a use of.
     *
     * @property status the key of the response: `200`, `4XX` or `default`.
     * @property mediaType the key of the content, as it is written.
     * @property isTarget whether a reference points to the body itself, and not only to a schema inside it: the
     * operation then declares the body as a type of its own, never as a case of its result.
     */
    @Serializable
    @SerialName("ResponseBody")
    data class ResponseBody(val status: String, val mediaType: String, val isTarget: Boolean) : Nested
}

private object HttpMethodSerializer : KSerializer<HttpMethod> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("HttpMethod", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: HttpMethod) {
        encoder.encodeString(value.value)
    }

    override fun deserialize(decoder: Decoder): HttpMethod =
        HttpMethod(decoder.decodeString())
}
