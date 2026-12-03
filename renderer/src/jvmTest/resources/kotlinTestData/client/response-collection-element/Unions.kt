package io.github.nomisrev.render.test.client.response.collection.element

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlin.Double
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

public class Unions internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("unions") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        201 -> Response.Created(response.body())
        else -> Response.Default(response.status, response.body())
      }
    }

    public sealed interface Response {
      @Serializable(with = Item.Serializer::class)
      public sealed interface Item {
        @Serializable
        @JvmInline
        public value class CaseA(
          public val `value`: A,
        ) : Item

        @Serializable
        @JvmInline
        public value class CaseB(
          public val `value`: B,
        ) : Item

        public object Serializer : KSerializer<Item> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.response.collection.element.Unions.Get.Response.Item", PolymorphicKind.SEALED) {
            element("CaseA", A.serializer().descriptor)
            element("CaseB", B.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Item {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "a" in value -> when {
                admitsA(value, json, true) -> CaseA(json.decodeCase("Unions.Get.Response.Item", "CaseA", A.serializer(), value))
                admitsB(value, json, true) -> CaseB(json.decodeCase("Unions.Get.Response.Item", "CaseB", B.serializer(), value))
                admitsA(value, json, false) -> CaseA(json.decodeCase("Unions.Get.Response.Item", "CaseA", A.serializer(), value))
                admitsB(value, json, false) -> CaseB(json.decodeCase("Unions.Get.Response.Item", "CaseB", B.serializer(), value))
                else -> CaseA(json.decodeCase("Unions.Get.Response.Item", "CaseA", A.serializer(), value))
              }
              "b" in value -> when {
                admitsB(value, json, true) -> CaseB(json.decodeCase("Unions.Get.Response.Item", "CaseB", B.serializer(), value))
                admitsA(value, json, true) -> CaseA(json.decodeCase("Unions.Get.Response.Item", "CaseA", A.serializer(), value))
                admitsB(value, json, false) -> CaseB(json.decodeCase("Unions.Get.Response.Item", "CaseB", B.serializer(), value))
                admitsA(value, json, false) -> CaseA(json.decodeCase("Unions.Get.Response.Item", "CaseA", A.serializer(), value))
                else -> CaseB(json.decodeCase("Unions.Get.Response.Item", "CaseB", B.serializer(), value))
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [a, b]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Item) {
            when(value) {
              is CaseA -> encoder.encodeSerializableValue(A.serializer(), value.value)
              is CaseB -> encoder.encodeSerializableValue(B.serializer(), value.value)
            }
          }
        }
      }

      @Serializable(with = Item2.Serializer::class)
      public sealed interface Item2 {
        @Serializable
        @JvmInline
        public value class CaseDouble(
          public val `value`: Double,
        ) : Item2

        @Serializable
        @JvmInline
        public value class CaseString(
          public val `value`: String,
        ) : Item2

        public object Serializer : KSerializer<Item2> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.response.collection.element.Unions.Get.Response.Item2", PolymorphicKind.SEALED) {
            element("CaseDouble", Double.serializer().descriptor)
            element("CaseString", String.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Item2 {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Unions.Get.Response.Item2", "CaseString", String.serializer(), value))
              value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseDouble(json.decodeCase("Unions.Get.Response.Item2", "CaseDouble", Double.serializer(), value))
              else -> throw UnionSerializationException(value, "expected a string or a number")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Item2) {
            when(value) {
              is CaseDouble -> encoder.encodeSerializableValue(Double.serializer(), value.value)
              is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
            }
          }
        }
      }

      @Serializable(with = Value.Serializer::class)
      public sealed interface Value {
        @Serializable
        @JvmInline
        public value class CaseA(
          public val `value`: A,
        ) : Value

        @Serializable
        @JvmInline
        public value class CaseB(
          public val `value`: B,
        ) : Value

        public object Serializer : KSerializer<Value> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.response.collection.element.Unions.Get.Response.Value", PolymorphicKind.SEALED) {
            element("CaseA", A.serializer().descriptor)
            element("CaseB", B.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Value {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "a" in value -> when {
                admitsA(value, json, true) -> CaseA(json.decodeCase("Unions.Get.Response.Value", "CaseA", A.serializer(), value))
                admitsB(value, json, true) -> CaseB(json.decodeCase("Unions.Get.Response.Value", "CaseB", B.serializer(), value))
                admitsA(value, json, false) -> CaseA(json.decodeCase("Unions.Get.Response.Value", "CaseA", A.serializer(), value))
                admitsB(value, json, false) -> CaseB(json.decodeCase("Unions.Get.Response.Value", "CaseB", B.serializer(), value))
                else -> CaseA(json.decodeCase("Unions.Get.Response.Value", "CaseA", A.serializer(), value))
              }
              "b" in value -> when {
                admitsB(value, json, true) -> CaseB(json.decodeCase("Unions.Get.Response.Value", "CaseB", B.serializer(), value))
                admitsA(value, json, true) -> CaseA(json.decodeCase("Unions.Get.Response.Value", "CaseA", A.serializer(), value))
                admitsB(value, json, false) -> CaseB(json.decodeCase("Unions.Get.Response.Value", "CaseB", B.serializer(), value))
                admitsA(value, json, false) -> CaseA(json.decodeCase("Unions.Get.Response.Value", "CaseA", A.serializer(), value))
                else -> CaseB(json.decodeCase("Unions.Get.Response.Value", "CaseB", B.serializer(), value))
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [a, b]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Value) {
            when(value) {
              is CaseA -> encoder.encodeSerializableValue(A.serializer(), value.value)
              is CaseB -> encoder.encodeSerializableValue(B.serializer(), value.value)
            }
          }
        }
      }

      public data class Ok(
        public val `value`: List<Item>,
      ) : Response

      public data class Created(
        public val `value`: List<Item2>,
      ) : Response

      public data class Default(
        public val status: HttpStatusCode,
        public val `value`: Map<String, Value>,
      ) : Response
    }
  }
}
