package io.github.nomisrev.render.test.client.operation.tagged.case.helper.api

import io.github.nomisrev.render.test.client.operation.tagged.case.helper.model.TaggedCaseSerializer
import io.github.nomisrev.render.test.client.operation.tagged.case.helper.model.admitsEnum
import io.github.nomisrev.render.test.client.operation.tagged.case.helper.model.admitsKeys
import io.github.nomisrev.render.test.client.operation.tagged.case.helper.model.admitsLong
import io.github.nomisrev.render.test.client.operation.tagged.case.helper.model.admitsOptional
import io.github.nomisrev.render.test.client.operation.tagged.case.helper.model.admitsOptionalEnum
import io.github.nomisrev.render.test.client.operation.tagged.case.helper.model.admitsString
import io.github.nomisrev.render.test.client.operation.tagged.case.helper.model.admitsTag
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

public class P internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("p") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Response(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val `data`: Data? = null,
    ) {
      @Serializable(with = Data.Serializer::class)
      public sealed interface Data {
        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class A(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val type: Type? = null,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val a: String? = null,
        ) : Data {
          @Serializable
          public enum class Type(
            public val `value`: String,
          ) {
            @SerialName("x")
            X("x"),
            @SerialName("y")
            Y("y"),
            ;
          }
        }

        @OptIn(ExperimentalSerializationApi::class)
        @KeepGeneratedSerializer
        @Serializable(with = B.Serializer::class)
        public data class B(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val b: Long? = null,
        ) : Data {
          public object Serializer : TaggedCaseSerializer<B>(B.generatedSerializer(), "type", "B")
        }

        public object Serializer : KSerializer<Data> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.operation.tagged.case.helper.api.P.Get.Response.Data", PolymorphicKind.SEALED) {
            element("A", A.serializer().descriptor)
            element("B", B.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Data {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "type" in value -> when ((value["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
                "x", "y" -> json.decodeCase("P.Get.Response.Data", "A", A.serializer(), value)
                "B" -> json.decodeCase("P.Get.Response.Data", "B", B.serializer(), value)
                else -> throw UnionSerializationException(value, "expected 'type' to be one of [x, y, B]")
              }
              else -> when {
                admitsP_Get_Response_Data_A(value, json, true) -> json.decodeCase("P.Get.Response.Data", "A", A.serializer(), value)
                admitsP_Get_Response_Data_B(value, json, true) -> json.decodeCase("P.Get.Response.Data", "B", B.serializer(), value)
                admitsP_Get_Response_Data_A(value, json, false) -> json.decodeCase("P.Get.Response.Data", "A", A.serializer(), value)
                admitsP_Get_Response_Data_B(value, json, false) -> json.decodeCase("P.Get.Response.Data", "B", B.serializer(), value)
                else -> json.decodeCase("P.Get.Response.Data", "A", A.serializer(), value)
              }
            }
          }

          override fun serialize(encoder: Encoder, `value`: Data) {
            when(value) {
              is A -> encoder.encodeSerializableValue(A.serializer(), value)
              is B -> encoder.encodeSerializableValue(B.serializer(), value)
            }
          }
        }
      }
    }
  }
}

internal fun admitsP_Get_Response_Data_A(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptionalEnum(value["type"], json, exact) { property -> admitsP_Get_Response_Data_A_Type(property, json, exact) }
  && admitsOptional(value["a"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "a" -> true; else -> false } }

internal fun admitsP_Get_Response_Data_A_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, P.Get.Response.Data.A.Type.serializer().descriptor)

internal fun admitsP_Get_Response_Data_B(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsTag(value, "type").let { tag -> tag == "B" }
  && admitsOptional(value["b"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "b", "type" -> true; else -> false } }
