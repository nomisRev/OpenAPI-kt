package io.github.nomisrev.render.test.client.json.pointer.copied.schema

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

public class Pick internal constructor(
  private val __client: HttpClient,
) {
  public val member: Member = Member(__client)

  public val problem: Problem = Problem(__client)

  public val vendor: Vendor = Vendor(__client)

  public val sort: Sort = Sort(__client)

  public class Member internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/member") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @Serializable
        public data class Office(
          public val office: Office,
        ) : Response {
          @Serializable
          public data class Office(
            public val floor: Long,
          )
        }

        @Serializable
        public data class Held(
          public val held: Held,
        ) : Response {
          @Serializable
          public data class Held(
            public val office: Office,
          ) {
            @Serializable
            public data class Office(
              public val floor: Long,
            )
          }
        }

        @Serializable
        public data class Other(
          public val other: String,
        ) : Response

        public object Serializer : KSerializer<Response> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.json.pointer.copied.schema.Pick.Member.Get.Response", PolymorphicKind.SEALED) {
            element("Office", Office.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            fun admitted(exact: Boolean): Response? = when {
              admitsPick_Member_Get_Response_Office(value, json, exact) -> json.decodeCase("Pick.Member.Get.Response", "Office", Office.serializer(), value)
              admitsPick_Member_Get_Response_Held(value, json, exact) -> json.decodeCase("Pick.Member.Get.Response", "Held", Held.serializer(), value)
              admitsPick_Member_Get_Response_Other(value, json, exact) -> json.decodeCase("Pick.Member.Get.Response", "Other", Other.serializer(), value)
              else -> null
            }
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "office" in value -> when {
                admitsPick_Member_Get_Response_Office(value, json, true) -> json.decodeCase("Pick.Member.Get.Response", "Office", Office.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Member_Get_Response_Office(value, json, false) -> json.decodeCase("Pick.Member.Get.Response", "Office", Office.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Member.Get.Response", "Office", Office.serializer(), value)
                }
              }
              "held" in value -> when {
                admitsPick_Member_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Member.Get.Response", "Held", Held.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Member_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Member.Get.Response", "Held", Held.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Member.Get.Response", "Held", Held.serializer(), value)
                }
              }
              "other" in value -> when {
                admitsPick_Member_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Member.Get.Response", "Other", Other.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Member_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Member.Get.Response", "Other", Other.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Member.Get.Response", "Other", Other.serializer(), value)
                }
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [office, held, other]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is Office -> encoder.encodeSerializableValue(Office.serializer(), value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }

  public class Problem internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/problem") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @Serializable
        public data class Message(
          public val message: String,
        ) : Response

        @Serializable
        public data class Held(
          public val held: Held,
        ) : Response {
          @Serializable
          public data class Held(
            public val message: String,
          )
        }

        @Serializable
        public data class Other(
          public val other: String,
        ) : Response

        public object Serializer : KSerializer<Response> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.json.pointer.copied.schema.Pick.Problem.Get.Response", PolymorphicKind.SEALED) {
            element("Message", Message.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            fun admitted(exact: Boolean): Response? = when {
              admitsPick_Problem_Get_Response_Message(value, json, exact) -> json.decodeCase("Pick.Problem.Get.Response", "Message", Message.serializer(), value)
              admitsPick_Problem_Get_Response_Held(value, json, exact) -> json.decodeCase("Pick.Problem.Get.Response", "Held", Held.serializer(), value)
              admitsPick_Problem_Get_Response_Other(value, json, exact) -> json.decodeCase("Pick.Problem.Get.Response", "Other", Other.serializer(), value)
              else -> null
            }
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "message" in value -> when {
                admitsPick_Problem_Get_Response_Message(value, json, true) -> json.decodeCase("Pick.Problem.Get.Response", "Message", Message.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Problem_Get_Response_Message(value, json, false) -> json.decodeCase("Pick.Problem.Get.Response", "Message", Message.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Problem.Get.Response", "Message", Message.serializer(), value)
                }
              }
              "held" in value -> when {
                admitsPick_Problem_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Problem.Get.Response", "Held", Held.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Problem_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Problem.Get.Response", "Held", Held.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Problem.Get.Response", "Held", Held.serializer(), value)
                }
              }
              "other" in value -> when {
                admitsPick_Problem_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Problem.Get.Response", "Other", Other.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Problem_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Problem.Get.Response", "Other", Other.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Problem.Get.Response", "Other", Other.serializer(), value)
                }
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [message, held, other]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is Message -> encoder.encodeSerializableValue(Message.serializer(), value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }

  public class Vendor internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/vendor") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @Serializable
        public enum class TESLAOrBMW : Response {
          TESLA,
          BMW,
        }

        @Serializable
        public data class Held(
          public val held: Held,
        ) : Response {
          @Serializable
          public enum class Held {
            TESLA,
            BMW,
          }
        }

        @Serializable
        public data class Other(
          public val other: String,
        ) : Response

        public object Serializer : KSerializer<Response> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.json.pointer.copied.schema.Pick.Vendor.Get.Response", PolymorphicKind.SEALED) {
            element("TESLAOrBMW", TESLAOrBMW.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value is JsonPrimitive && value.isString -> json.decodeCase("Pick.Vendor.Get.Response", "TESLAOrBMW", TESLAOrBMW.serializer(), value)
              value is JsonObject -> when {
                "held" in value -> when {
                  admitsPick_Vendor_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Vendor.Get.Response", "Held", Held.serializer(), value)
                  admitsPick_Vendor_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Vendor.Get.Response", "Other", Other.serializer(), value)
                  admitsPick_Vendor_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Vendor.Get.Response", "Held", Held.serializer(), value)
                  admitsPick_Vendor_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Vendor.Get.Response", "Other", Other.serializer(), value)
                  else -> json.decodeCase("Pick.Vendor.Get.Response", "Held", Held.serializer(), value)
                }
                "other" in value -> when {
                  admitsPick_Vendor_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Vendor.Get.Response", "Other", Other.serializer(), value)
                  admitsPick_Vendor_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Vendor.Get.Response", "Held", Held.serializer(), value)
                  admitsPick_Vendor_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Vendor.Get.Response", "Other", Other.serializer(), value)
                  admitsPick_Vendor_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Vendor.Get.Response", "Held", Held.serializer(), value)
                  else -> json.decodeCase("Pick.Vendor.Get.Response", "Other", Other.serializer(), value)
                }
                else -> throw UnionSerializationException(value, "expected one of the keys [held, other]")
              }
              else -> throw UnionSerializationException(value, "expected a string or an object")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is TESLAOrBMW -> encoder.encodeSerializableValue(TESLAOrBMW.serializer(), value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }

  public class Sort internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/sort") {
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
        public value class CaseSort(
          public val `value`: Users.Get.Sort,
        ) : Response

        @Serializable
        public data class Held(
          public val held: Users.Get.Sort,
        ) : Response

        @Serializable
        public data class Other(
          public val other: String,
        ) : Response

        public object Serializer : KSerializer<Response> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.json.pointer.copied.schema.Pick.Sort.Get.Response", PolymorphicKind.SEALED) {
            element("CaseSort", Users.Get.Sort.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value is JsonPrimitive && value.isString -> CaseSort(json.decodeCase("Pick.Sort.Get.Response", "CaseSort", Users.Get.Sort.serializer(), value))
              value is JsonObject -> when {
                "held" in value -> when {
                  admitsPick_Sort_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Sort.Get.Response", "Held", Held.serializer(), value)
                  admitsPick_Sort_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Sort.Get.Response", "Other", Other.serializer(), value)
                  admitsPick_Sort_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Sort.Get.Response", "Held", Held.serializer(), value)
                  admitsPick_Sort_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Sort.Get.Response", "Other", Other.serializer(), value)
                  else -> json.decodeCase("Pick.Sort.Get.Response", "Held", Held.serializer(), value)
                }
                "other" in value -> when {
                  admitsPick_Sort_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Sort.Get.Response", "Other", Other.serializer(), value)
                  admitsPick_Sort_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Sort.Get.Response", "Held", Held.serializer(), value)
                  admitsPick_Sort_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Sort.Get.Response", "Other", Other.serializer(), value)
                  admitsPick_Sort_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Sort.Get.Response", "Held", Held.serializer(), value)
                  else -> json.decodeCase("Pick.Sort.Get.Response", "Other", Other.serializer(), value)
                }
                else -> throw UnionSerializationException(value, "expected one of the keys [held, other]")
              }
              else -> throw UnionSerializationException(value, "expected a string or an object")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CaseSort -> encoder.encodeSerializableValue(Users.Get.Sort.serializer(), value.value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }
}

internal fun admitsPick_Member_Get_Response_Office(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["office"]) { property -> admitsPick_Member_Get_Response_Office_Office(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "office" }

internal fun admitsPick_Member_Get_Response_Office_Office(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["floor"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> key == "floor" }

internal fun admitsPick_Member_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsPick_Member_Get_Response_Held_Held(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Member_Get_Response_Held_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["office"]) { property -> admitsPick_Member_Get_Response_Held_Held_Office(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "office" }

internal fun admitsPick_Member_Get_Response_Held_Held_Office(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["floor"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> key == "floor" }

internal fun admitsPick_Member_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }

internal fun admitsPick_Problem_Get_Response_Message(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["message"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "message" }

internal fun admitsPick_Problem_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsPick_Problem_Get_Response_Held_Held(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Problem_Get_Response_Held_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["message"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "message" }

internal fun admitsPick_Problem_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }

internal fun admitsPick_Vendor_Get_Response_TESLAOrBMW(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Pick.Vendor.Get.Response.TESLAOrBMW.serializer().descriptor)

internal fun admitsPick_Vendor_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsPick_Vendor_Get_Response_Held_Held(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Vendor_Get_Response_Held_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Pick.Vendor.Get.Response.Held.Held.serializer().descriptor)

internal fun admitsPick_Vendor_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }

internal fun admitsPick_Sort_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsUsers_Get_Sort(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Sort_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }
