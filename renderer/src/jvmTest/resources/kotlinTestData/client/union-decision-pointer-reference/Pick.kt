package io.github.nomisrev.render.test.client.union.decision.pointer.reference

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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

public class Pick internal constructor(
  private val __client: HttpClient,
) {
  public val apart: Apart = Apart(__client)

  public val optional: Optional = Optional(__client)

  public val kinds: Kinds = Kinds(__client)

  public val tags: Tags = Tags(__client)

  public class Apart internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/apart") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @Serializable
        @JvmInline
        public value class CaseAddress(
          public val `value`: User.Address,
        ) : Response

        @Serializable
        @JvmInline
        public value class CaseCity(
          public val `value`: Customer.City,
        ) : Response

        @Serializable
        @JvmInline
        public value class CaseResponse(
          public val `value`: Projects.Get.Response,
        ) : Response

        public object Serializer : KSerializer<Response> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.pointer.reference.Pick.Apart.Get.Response", PolymorphicKind.SEALED) {
            element("CaseAddress", User.Address.serializer().descriptor)
            element("CaseCity", Customer.City.serializer().descriptor)
            element("CaseResponse", Projects.Get.Response.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            fun admitted(exact: Boolean): Response? = when {
              admitsUser_Address(value, json, exact) -> CaseAddress(json.decodeCase("Pick.Apart.Get.Response", "CaseAddress", User.Address.serializer(), value))
              admitsCustomer_City(value, json, exact) -> CaseCity(json.decodeCase("Pick.Apart.Get.Response", "CaseCity", Customer.City.serializer(), value))
              admitsProjects_Get_Response(value, json, exact) -> CaseResponse(json.decodeCase("Pick.Apart.Get.Response", "CaseResponse", Projects.Get.Response.serializer(), value))
              else -> null
            }
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "street" in value -> when {
                admitsUser_Address(value, json, true) -> CaseAddress(json.decodeCase("Pick.Apart.Get.Response", "CaseAddress", User.Address.serializer(), value))
                else -> admitted(true) ?: when {
                  admitsUser_Address(value, json, false) -> CaseAddress(json.decodeCase("Pick.Apart.Get.Response", "CaseAddress", User.Address.serializer(), value))
                  else -> admitted(false) ?: CaseAddress(json.decodeCase("Pick.Apart.Get.Response", "CaseAddress", User.Address.serializer(), value))
                }
              }
              "city" in value -> when {
                admitsCustomer_City(value, json, true) -> CaseCity(json.decodeCase("Pick.Apart.Get.Response", "CaseCity", Customer.City.serializer(), value))
                else -> admitted(true) ?: when {
                  admitsCustomer_City(value, json, false) -> CaseCity(json.decodeCase("Pick.Apart.Get.Response", "CaseCity", Customer.City.serializer(), value))
                  else -> admitted(false) ?: CaseCity(json.decodeCase("Pick.Apart.Get.Response", "CaseCity", Customer.City.serializer(), value))
                }
              }
              "title" in value -> when {
                admitsProjects_Get_Response(value, json, true) -> CaseResponse(json.decodeCase("Pick.Apart.Get.Response", "CaseResponse", Projects.Get.Response.serializer(), value))
                else -> admitted(true) ?: when {
                  admitsProjects_Get_Response(value, json, false) -> CaseResponse(json.decodeCase("Pick.Apart.Get.Response", "CaseResponse", Projects.Get.Response.serializer(), value))
                  else -> admitted(false) ?: CaseResponse(json.decodeCase("Pick.Apart.Get.Response", "CaseResponse", Projects.Get.Response.serializer(), value))
                }
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [street, city, title]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CaseAddress -> encoder.encodeSerializableValue(User.Address.serializer(), value.value)
              is CaseCity -> encoder.encodeSerializableValue(Customer.City.serializer(), value.value)
              is CaseResponse -> encoder.encodeSerializableValue(Projects.Get.Response.serializer(), value.value)
            }
          }
        }
      }
    }
  }

  public class Optional internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/optional") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @Serializable
        @JvmInline
        public value class CasePrefs(
          public val `value`: User.Prefs,
        ) : Response

        @Serializable
        public data class CaseElse(
          public val other: String,
        ) : Response

        public object Serializer : KSerializer<Response> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.pointer.reference.Pick.Optional.Get.Response", PolymorphicKind.SEALED) {
            element("CasePrefs", User.Prefs.serializer().descriptor)
            element("CaseElse", CaseElse.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "other" in value -> when {
                admitsPick_Optional_Get_Response_CaseElse(value, json, true) -> json.decodeCase("Pick.Optional.Get.Response", "CaseElse", CaseElse.serializer(), value)
                admitsUser_Prefs(value, json, true) -> CasePrefs(json.decodeCase("Pick.Optional.Get.Response", "CasePrefs", User.Prefs.serializer(), value))
                admitsPick_Optional_Get_Response_CaseElse(value, json, false) -> json.decodeCase("Pick.Optional.Get.Response", "CaseElse", CaseElse.serializer(), value)
                admitsUser_Prefs(value, json, false) -> CasePrefs(json.decodeCase("Pick.Optional.Get.Response", "CasePrefs", User.Prefs.serializer(), value))
                else -> json.decodeCase("Pick.Optional.Get.Response", "CaseElse", CaseElse.serializer(), value)
              }
              else -> when {
                admitsUser_Prefs(value, json, true) -> CasePrefs(json.decodeCase("Pick.Optional.Get.Response", "CasePrefs", User.Prefs.serializer(), value))
                admitsPick_Optional_Get_Response_CaseElse(value, json, true) -> json.decodeCase("Pick.Optional.Get.Response", "CaseElse", CaseElse.serializer(), value)
                admitsUser_Prefs(value, json, false) -> CasePrefs(json.decodeCase("Pick.Optional.Get.Response", "CasePrefs", User.Prefs.serializer(), value))
                admitsPick_Optional_Get_Response_CaseElse(value, json, false) -> json.decodeCase("Pick.Optional.Get.Response", "CaseElse", CaseElse.serializer(), value)
                else -> CasePrefs(json.decodeCase("Pick.Optional.Get.Response", "CasePrefs", User.Prefs.serializer(), value))
              }
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CasePrefs -> encoder.encodeSerializableValue(User.Prefs.serializer(), value.value)
              is CaseElse -> encoder.encodeSerializableValue(CaseElse.serializer(), value)
            }
          }
        }
      }
    }
  }

  public class Kinds internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/kinds") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @Serializable
        @JvmInline
        public value class CaseAddress(
          public val `value`: User.Address,
        ) : Response

        @Serializable
        @JvmInline
        public value class CaseStatus(
          public val `value`: User.Status,
        ) : Response

        @Serializable
        @JvmInline
        public value class CaseLong(
          public val `value`: Long,
        ) : Response

        public object Serializer : KSerializer<Response> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.pointer.reference.Pick.Kinds.Get.Response", PolymorphicKind.SEALED) {
            element("CaseAddress", User.Address.serializer().descriptor)
            element("CaseStatus", User.Status.serializer().descriptor)
            element("CaseLong", Long.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value is JsonPrimitive && value.isString -> CaseStatus(json.decodeCase("Pick.Kinds.Get.Response", "CaseStatus", User.Status.serializer(), value))
              value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseLong(json.decodeCase("Pick.Kinds.Get.Response", "CaseLong", Long.serializer(), value))
              value is JsonObject -> CaseAddress(json.decodeCase("Pick.Kinds.Get.Response", "CaseAddress", User.Address.serializer(), value))
              else -> throw UnionSerializationException(value, "expected a string, a number or an object")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CaseAddress -> encoder.encodeSerializableValue(User.Address.serializer(), value.value)
              is CaseStatus -> encoder.encodeSerializableValue(User.Status.serializer(), value.value)
              is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
            }
          }
        }
      }
    }
  }

  public class Tags internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/tags") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @Serializable
        @JvmInline
        public value class CaseCat(
          public val `value`: User.Cat,
        ) : Response

        @Serializable
        @JvmInline
        public value class CaseDog(
          public val `value`: User.Dog,
        ) : Response

        @Serializable
        @JvmInline
        public value class CaseString(
          public val `value`: String,
        ) : Response

        public object Serializer : KSerializer<Response> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.pointer.reference.Pick.Tags.Get.Response", PolymorphicKind.SEALED) {
            element("CaseCat", User.Cat.serializer().descriptor)
            element("CaseDog", User.Dog.serializer().descriptor)
            element("CaseString", String.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Pick.Tags.Get.Response", "CaseString", String.serializer(), value))
              value is JsonObject -> when ((value["type"] as? JsonPrimitive)?.takeIf { it.isString }?.content) {
                "cat" -> CaseCat(json.decodeCase("Pick.Tags.Get.Response", "CaseCat", User.Cat.serializer(), value))
                "dog" -> CaseDog(json.decodeCase("Pick.Tags.Get.Response", "CaseDog", User.Dog.serializer(), value))
                else -> throw UnionSerializationException(value, "expected 'type' to be one of [cat, dog]")
              }
              else -> throw UnionSerializationException(value, "expected a string or an object")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CaseCat -> encoder.encodeSerializableValue(User.Cat.serializer(), value.value)
              is CaseDog -> encoder.encodeSerializableValue(User.Dog.serializer(), value.value)
              is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
            }
          }
        }
      }
    }
  }
}

internal fun admitsPick_Optional_Get_Response_CaseElse(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }
