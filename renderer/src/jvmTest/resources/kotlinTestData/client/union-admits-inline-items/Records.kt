package io.github.nomisrev.render.test.client.union.admits.`inline`.items

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

public class Records internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("records") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      return when (response.status.value) {
        200 -> response.body<Response.Ok>()
        422 -> response.body<Response.UnprocessableEntity>()
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface Response {
      @Serializable(with = Ok.Serializer::class)
      public sealed interface Ok : Response {
        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class One(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val id: String? = null,
        ) : Ok

        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class Two(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val x: String? = null,
        ) : Ok

        public object Serializer : KSerializer<Ok> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.union.admits.inline.items.Records.Get.Response.Ok", PolymorphicKind.SEALED) {
            element("One", One.serializer().descriptor)
            element("Two", Two.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Ok {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "id" in value -> when {
                admitsRecords_Get_Response_Ok_One(value, json, true) -> json.decodeCase("Records.Get.Response.Ok", "One", One.serializer(), value)
                admitsRecords_Get_Response_Ok_Two(value, json, true) -> json.decodeCase("Records.Get.Response.Ok", "Two", Two.serializer(), value)
                admitsRecords_Get_Response_Ok_One(value, json, false) -> json.decodeCase("Records.Get.Response.Ok", "One", One.serializer(), value)
                admitsRecords_Get_Response_Ok_Two(value, json, false) -> json.decodeCase("Records.Get.Response.Ok", "Two", Two.serializer(), value)
                else -> json.decodeCase("Records.Get.Response.Ok", "One", One.serializer(), value)
              }
              "x" in value -> when {
                admitsRecords_Get_Response_Ok_Two(value, json, true) -> json.decodeCase("Records.Get.Response.Ok", "Two", Two.serializer(), value)
                admitsRecords_Get_Response_Ok_One(value, json, true) -> json.decodeCase("Records.Get.Response.Ok", "One", One.serializer(), value)
                admitsRecords_Get_Response_Ok_Two(value, json, false) -> json.decodeCase("Records.Get.Response.Ok", "Two", Two.serializer(), value)
                admitsRecords_Get_Response_Ok_One(value, json, false) -> json.decodeCase("Records.Get.Response.Ok", "One", One.serializer(), value)
                else -> json.decodeCase("Records.Get.Response.Ok", "Two", Two.serializer(), value)
              }
              else -> when {
                admitsRecords_Get_Response_Ok_One(value, json, true) -> json.decodeCase("Records.Get.Response.Ok", "One", One.serializer(), value)
                admitsRecords_Get_Response_Ok_Two(value, json, true) -> json.decodeCase("Records.Get.Response.Ok", "Two", Two.serializer(), value)
                admitsRecords_Get_Response_Ok_One(value, json, false) -> json.decodeCase("Records.Get.Response.Ok", "One", One.serializer(), value)
                admitsRecords_Get_Response_Ok_Two(value, json, false) -> json.decodeCase("Records.Get.Response.Ok", "Two", Two.serializer(), value)
                else -> json.decodeCase("Records.Get.Response.Ok", "One", One.serializer(), value)
              }
            }
          }

          override fun serialize(encoder: Encoder, `value`: Ok) {
            when(value) {
              is One -> encoder.encodeSerializableValue(One.serializer(), value)
              is Two -> encoder.encodeSerializableValue(Two.serializer(), value)
            }
          }
        }
      }

      @Serializable(with = UnprocessableEntity.Serializer::class)
      public sealed interface UnprocessableEntity : Response {
        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class One(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val title: String? = null,
          @SerialName("invalid_parameters")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val invalidParameters: List<InvalidParameters>? = null,
        ) : UnprocessableEntity {
          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          public data class InvalidParameters(
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val name: String? = null,
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val reason: String? = null,
          )
        }

        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class Two(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val title: String? = null,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val detail: String? = null,
        ) : UnprocessableEntity

        public object Serializer : KSerializer<UnprocessableEntity> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.union.admits.inline.items.Records.Get.Response.UnprocessableEntity", PolymorphicKind.SEALED) {
            element("One", One.serializer().descriptor)
            element("Two", Two.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): UnprocessableEntity {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "invalid_parameters" in value -> when {
                admitsRecords_Get_Response_UnprocessableEntity_One(value, json, true) -> json.decodeCase("Records.Get.Response.UnprocessableEntity", "One", One.serializer(), value)
                admitsRecords_Get_Response_UnprocessableEntity_Two(value, json, true) -> json.decodeCase("Records.Get.Response.UnprocessableEntity", "Two", Two.serializer(), value)
                admitsRecords_Get_Response_UnprocessableEntity_One(value, json, false) -> json.decodeCase("Records.Get.Response.UnprocessableEntity", "One", One.serializer(), value)
                admitsRecords_Get_Response_UnprocessableEntity_Two(value, json, false) -> json.decodeCase("Records.Get.Response.UnprocessableEntity", "Two", Two.serializer(), value)
                else -> json.decodeCase("Records.Get.Response.UnprocessableEntity", "One", One.serializer(), value)
              }
              "detail" in value -> when {
                admitsRecords_Get_Response_UnprocessableEntity_Two(value, json, true) -> json.decodeCase("Records.Get.Response.UnprocessableEntity", "Two", Two.serializer(), value)
                admitsRecords_Get_Response_UnprocessableEntity_One(value, json, true) -> json.decodeCase("Records.Get.Response.UnprocessableEntity", "One", One.serializer(), value)
                admitsRecords_Get_Response_UnprocessableEntity_Two(value, json, false) -> json.decodeCase("Records.Get.Response.UnprocessableEntity", "Two", Two.serializer(), value)
                admitsRecords_Get_Response_UnprocessableEntity_One(value, json, false) -> json.decodeCase("Records.Get.Response.UnprocessableEntity", "One", One.serializer(), value)
                else -> json.decodeCase("Records.Get.Response.UnprocessableEntity", "Two", Two.serializer(), value)
              }
              else -> when {
                admitsRecords_Get_Response_UnprocessableEntity_One(value, json, true) -> json.decodeCase("Records.Get.Response.UnprocessableEntity", "One", One.serializer(), value)
                admitsRecords_Get_Response_UnprocessableEntity_Two(value, json, true) -> json.decodeCase("Records.Get.Response.UnprocessableEntity", "Two", Two.serializer(), value)
                admitsRecords_Get_Response_UnprocessableEntity_One(value, json, false) -> json.decodeCase("Records.Get.Response.UnprocessableEntity", "One", One.serializer(), value)
                admitsRecords_Get_Response_UnprocessableEntity_Two(value, json, false) -> json.decodeCase("Records.Get.Response.UnprocessableEntity", "Two", Two.serializer(), value)
                else -> json.decodeCase("Records.Get.Response.UnprocessableEntity", "One", One.serializer(), value)
              }
            }
          }

          override fun serialize(encoder: Encoder, `value`: UnprocessableEntity) {
            when(value) {
              is One -> encoder.encodeSerializableValue(One.serializer(), value)
              is Two -> encoder.encodeSerializableValue(Two.serializer(), value)
            }
          }
        }
      }
    }
  }
}

internal fun admitsRecords_Get_Response_Ok_One(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "id" }

internal fun admitsRecords_Get_Response_Ok_Two(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["x"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "x" }

internal fun admitsRecords_Get_Response_UnprocessableEntity_One(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["title"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["invalid_parameters"]) { property -> (property as? JsonArray)?.all { item -> admitsRecords_Get_Response_UnprocessableEntity_One_InvalidParameters(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "title", "invalid_parameters" -> true; else -> false } }

internal fun admitsRecords_Get_Response_UnprocessableEntity_One_InvalidParameters(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["reason"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "name", "reason" -> true; else -> false } }

internal fun admitsRecords_Get_Response_UnprocessableEntity_Two(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["title"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["detail"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "title", "detail" -> true; else -> false } }
