package io.github.nomisrev.render.test.client.response.collection.element

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

public class OneOfDefault internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("oneOfDefault") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        else -> Response.Default(response.status, response.body())
      }
    }

    public sealed interface Response {
      @Serializable(with = Item.Serializer::class)
      public sealed interface Item {
        @Serializable
        public data class A(
          public val a: String,
        ) : Item

        @Serializable
        public data class B(
          public val b: Long,
        ) : Item

        public object Serializer : KSerializer<Item> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.response.collection.element.OneOfDefault.Get.Response.Item", PolymorphicKind.SEALED) {
            element("A", A.serializer().descriptor)
            element("B", B.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Item {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "a" in value -> when {
                admitsOneOfDefault_Get_Response_Item_A(value, json, true) -> json.decodeCase("OneOfDefault.Get.Response.Item", "A", A.serializer(), value)
                admitsOneOfDefault_Get_Response_Item_B(value, json, true) -> json.decodeCase("OneOfDefault.Get.Response.Item", "B", B.serializer(), value)
                admitsOneOfDefault_Get_Response_Item_A(value, json, false) -> json.decodeCase("OneOfDefault.Get.Response.Item", "A", A.serializer(), value)
                admitsOneOfDefault_Get_Response_Item_B(value, json, false) -> json.decodeCase("OneOfDefault.Get.Response.Item", "B", B.serializer(), value)
                else -> json.decodeCase("OneOfDefault.Get.Response.Item", "A", A.serializer(), value)
              }
              "b" in value -> when {
                admitsOneOfDefault_Get_Response_Item_B(value, json, true) -> json.decodeCase("OneOfDefault.Get.Response.Item", "B", B.serializer(), value)
                admitsOneOfDefault_Get_Response_Item_A(value, json, true) -> json.decodeCase("OneOfDefault.Get.Response.Item", "A", A.serializer(), value)
                admitsOneOfDefault_Get_Response_Item_B(value, json, false) -> json.decodeCase("OneOfDefault.Get.Response.Item", "B", B.serializer(), value)
                admitsOneOfDefault_Get_Response_Item_A(value, json, false) -> json.decodeCase("OneOfDefault.Get.Response.Item", "A", A.serializer(), value)
                else -> json.decodeCase("OneOfDefault.Get.Response.Item", "B", B.serializer(), value)
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [a, b]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Item) {
            when(value) {
              is A -> encoder.encodeSerializableValue(A.serializer(), value)
              is B -> encoder.encodeSerializableValue(B.serializer(), value)
            }
          }
        }
      }

      public data class Ok(
        public val `value`: List<Item>,
      ) : Response

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class DefaultBody(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val m: String? = null,
      )

      public data class Default(
        public val status: HttpStatusCode,
        public val `value`: DefaultBody,
      ) : Response
    }
  }
}

internal fun admitsOneOfDefault_Get_Response_Item_A(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["a"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "a" }

internal fun admitsOneOfDefault_Get_Response_Item_B(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["b"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> key == "b" }
