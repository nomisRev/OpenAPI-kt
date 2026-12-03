package io.github.nomisrev.render.test.client.json.pointer.path.holder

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
  public val body: Body = Body(__client)

  public val sort: Sort = Sort(__client)

  public val receipt: Receipt = Receipt(__client)

  public val owner: Owner = Owner(__client)

  public class Body internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/body") {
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
        public value class CaseBody(
          public val `value`: V1.Service.Post.Body,
        ) : Response

        @Serializable
        public data class Held(
          public val held: V1.Service.Post.Body,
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
              buildSerialDescriptor("io.github.nomisrev.render.test.client.json.pointer.path.holder.Pick.Body.Get.Response", PolymorphicKind.SEALED) {
            element("CaseBody", V1.Service.Post.Body.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            fun admitted(exact: Boolean): Response? = when {
              admitsV1_Service_Post_Body(value, json, exact) -> CaseBody(json.decodeCase("Pick.Body.Get.Response", "CaseBody", V1.Service.Post.Body.serializer(), value))
              admitsPick_Body_Get_Response_Held(value, json, exact) -> json.decodeCase("Pick.Body.Get.Response", "Held", Held.serializer(), value)
              admitsPick_Body_Get_Response_Other(value, json, exact) -> json.decodeCase("Pick.Body.Get.Response", "Other", Other.serializer(), value)
              else -> null
            }
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "item" in value -> when {
                admitsV1_Service_Post_Body(value, json, true) -> CaseBody(json.decodeCase("Pick.Body.Get.Response", "CaseBody", V1.Service.Post.Body.serializer(), value))
                else -> admitted(true) ?: when {
                  admitsV1_Service_Post_Body(value, json, false) -> CaseBody(json.decodeCase("Pick.Body.Get.Response", "CaseBody", V1.Service.Post.Body.serializer(), value))
                  else -> admitted(false) ?: CaseBody(json.decodeCase("Pick.Body.Get.Response", "CaseBody", V1.Service.Post.Body.serializer(), value))
                }
              }
              "held" in value -> when {
                admitsPick_Body_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Body.Get.Response", "Held", Held.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Body_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Body.Get.Response", "Held", Held.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Body.Get.Response", "Held", Held.serializer(), value)
                }
              }
              "other" in value -> when {
                admitsPick_Body_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Body.Get.Response", "Other", Other.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Body_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Body.Get.Response", "Other", Other.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Body.Get.Response", "Other", Other.serializer(), value)
                }
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [item, held, other]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CaseBody -> encoder.encodeSerializableValue(V1.Service.Post.Body.serializer(), value.value)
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
          public val `value`: V1.Service.Post.Sort,
        ) : Response

        @Serializable
        public data class Held(
          public val held: V1.Service.Post.Sort,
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
              buildSerialDescriptor("io.github.nomisrev.render.test.client.json.pointer.path.holder.Pick.Sort.Get.Response", PolymorphicKind.SEALED) {
            element("CaseSort", V1.Service.Post.Sort.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value is JsonPrimitive && value.isString -> CaseSort(json.decodeCase("Pick.Sort.Get.Response", "CaseSort", V1.Service.Post.Sort.serializer(), value))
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
              is CaseSort -> encoder.encodeSerializableValue(V1.Service.Post.Sort.serializer(), value.value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }

  public class Receipt internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/receipt") {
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
        public value class CaseOkBody(
          public val `value`: V1.Service.Post.Response.OkBody,
        ) : Response

        @Serializable
        public data class Held(
          public val held: V1.Service.Post.Response.OkBody,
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
              buildSerialDescriptor("io.github.nomisrev.render.test.client.json.pointer.path.holder.Pick.Receipt.Get.Response", PolymorphicKind.SEALED) {
            element("CaseOkBody", V1.Service.Post.Response.OkBody.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            fun admitted(exact: Boolean): Response? = when {
              admitsV1_Service_Post_Response_OkBody(value, json, exact) -> CaseOkBody(json.decodeCase("Pick.Receipt.Get.Response", "CaseOkBody", V1.Service.Post.Response.OkBody.serializer(), value))
              admitsPick_Receipt_Get_Response_Held(value, json, exact) -> json.decodeCase("Pick.Receipt.Get.Response", "Held", Held.serializer(), value)
              admitsPick_Receipt_Get_Response_Other(value, json, exact) -> json.decodeCase("Pick.Receipt.Get.Response", "Other", Other.serializer(), value)
              else -> null
            }
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "id" in value -> when {
                admitsV1_Service_Post_Response_OkBody(value, json, true) -> CaseOkBody(json.decodeCase("Pick.Receipt.Get.Response", "CaseOkBody", V1.Service.Post.Response.OkBody.serializer(), value))
                else -> admitted(true) ?: when {
                  admitsV1_Service_Post_Response_OkBody(value, json, false) -> CaseOkBody(json.decodeCase("Pick.Receipt.Get.Response", "CaseOkBody", V1.Service.Post.Response.OkBody.serializer(), value))
                  else -> admitted(false) ?: CaseOkBody(json.decodeCase("Pick.Receipt.Get.Response", "CaseOkBody", V1.Service.Post.Response.OkBody.serializer(), value))
                }
              }
              "held" in value -> when {
                admitsPick_Receipt_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Receipt.Get.Response", "Held", Held.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Receipt_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Receipt.Get.Response", "Held", Held.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Receipt.Get.Response", "Held", Held.serializer(), value)
                }
              }
              "other" in value -> when {
                admitsPick_Receipt_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Receipt.Get.Response", "Other", Other.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Receipt_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Receipt.Get.Response", "Other", Other.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Receipt.Get.Response", "Other", Other.serializer(), value)
                }
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [id, held, other]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CaseOkBody -> encoder.encodeSerializableValue(V1.Service.Post.Response.OkBody.serializer(), value.value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }

  public class Owner internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/owner") {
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
        public value class CaseOwner(
          public val `value`: V1.Service.Post.Response.OkBody.Owner,
        ) : Response

        @Serializable
        public data class Held(
          public val held: V1.Service.Post.Response.OkBody.Owner,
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
              buildSerialDescriptor("io.github.nomisrev.render.test.client.json.pointer.path.holder.Pick.Owner.Get.Response", PolymorphicKind.SEALED) {
            element("CaseOwner", V1.Service.Post.Response.OkBody.Owner.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            fun admitted(exact: Boolean): Response? = when {
              admitsV1_Service_Post_Response_OkBody_Owner(value, json, exact) -> CaseOwner(json.decodeCase("Pick.Owner.Get.Response", "CaseOwner", V1.Service.Post.Response.OkBody.Owner.serializer(), value))
              admitsPick_Owner_Get_Response_Held(value, json, exact) -> json.decodeCase("Pick.Owner.Get.Response", "Held", Held.serializer(), value)
              admitsPick_Owner_Get_Response_Other(value, json, exact) -> json.decodeCase("Pick.Owner.Get.Response", "Other", Other.serializer(), value)
              else -> null
            }
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "name" in value -> when {
                admitsV1_Service_Post_Response_OkBody_Owner(value, json, true) -> CaseOwner(json.decodeCase("Pick.Owner.Get.Response", "CaseOwner", V1.Service.Post.Response.OkBody.Owner.serializer(), value))
                else -> admitted(true) ?: when {
                  admitsV1_Service_Post_Response_OkBody_Owner(value, json, false) -> CaseOwner(json.decodeCase("Pick.Owner.Get.Response", "CaseOwner", V1.Service.Post.Response.OkBody.Owner.serializer(), value))
                  else -> admitted(false) ?: CaseOwner(json.decodeCase("Pick.Owner.Get.Response", "CaseOwner", V1.Service.Post.Response.OkBody.Owner.serializer(), value))
                }
              }
              "held" in value -> when {
                admitsPick_Owner_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Owner.Get.Response", "Held", Held.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Owner_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Owner.Get.Response", "Held", Held.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Owner.Get.Response", "Held", Held.serializer(), value)
                }
              }
              "other" in value -> when {
                admitsPick_Owner_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Owner.Get.Response", "Other", Other.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Owner_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Owner.Get.Response", "Other", Other.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Owner.Get.Response", "Other", Other.serializer(), value)
                }
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [name, held, other]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CaseOwner -> encoder.encodeSerializableValue(V1.Service.Post.Response.OkBody.Owner.serializer(), value.value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }
}

internal fun admitsPick_Body_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsV1_Service_Post_Body(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Body_Get_Response_Other(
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
  && admitsRequired(value["held"]) { property -> admitsV1_Service_Post_Sort(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Sort_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }

internal fun admitsPick_Receipt_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsV1_Service_Post_Response_OkBody(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Receipt_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }

internal fun admitsPick_Owner_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsV1_Service_Post_Response_OkBody_Owner(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Owner_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }
