package io.github.nomisrev.render.test.client.json.pointer.unshared.response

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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

public class Pick internal constructor(
  private val __client: HttpClient,
) {
  public val volume: Volume = Volume(__client)

  public val region: Region = Region(__client)

  public val detail: Detail = Detail(__client)

  public val snapshot: Snapshot = Snapshot(__client)

  public class Volume internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/volume") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @Serializable
        public data class IdAndRegion(
          public val id: String,
          public val region: Region,
        ) : Response {
          @Serializable
          public enum class Region(
            public val `value`: String,
          ) {
            @SerialName("ams")
            Ams("ams"),
            @SerialName("nyc")
            Nyc("nyc"),
            ;
          }
        }

        @Serializable
        public data class Held(
          public val held: Held,
        ) : Response {
          @Serializable
          public data class Held(
            public val id: String,
            public val region: Region,
          ) {
            @Serializable
            public enum class Region(
              public val `value`: String,
            ) {
              @SerialName("ams")
              Ams("ams"),
              @SerialName("nyc")
              Nyc("nyc"),
              ;
            }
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
              buildSerialDescriptor("io.github.nomisrev.render.test.client.json.pointer.unshared.response.Pick.Volume.Get.Response", PolymorphicKind.SEALED) {
            element("IdAndRegion", IdAndRegion.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            fun admitted(exact: Boolean): Response? = when {
              admitsPick_Volume_Get_Response_IdAndRegion(value, json, exact) -> json.decodeCase("Pick.Volume.Get.Response", "IdAndRegion", IdAndRegion.serializer(), value)
              admitsPick_Volume_Get_Response_Held(value, json, exact) -> json.decodeCase("Pick.Volume.Get.Response", "Held", Held.serializer(), value)
              admitsPick_Volume_Get_Response_Other(value, json, exact) -> json.decodeCase("Pick.Volume.Get.Response", "Other", Other.serializer(), value)
              else -> null
            }
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "id" in value -> when {
                admitsPick_Volume_Get_Response_IdAndRegion(value, json, true) -> json.decodeCase("Pick.Volume.Get.Response", "IdAndRegion", IdAndRegion.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Volume_Get_Response_IdAndRegion(value, json, false) -> json.decodeCase("Pick.Volume.Get.Response", "IdAndRegion", IdAndRegion.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Volume.Get.Response", "IdAndRegion", IdAndRegion.serializer(), value)
                }
              }
              "held" in value -> when {
                admitsPick_Volume_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Volume.Get.Response", "Held", Held.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Volume_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Volume.Get.Response", "Held", Held.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Volume.Get.Response", "Held", Held.serializer(), value)
                }
              }
              "other" in value -> when {
                admitsPick_Volume_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Volume.Get.Response", "Other", Other.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Volume_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Volume.Get.Response", "Other", Other.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Volume.Get.Response", "Other", Other.serializer(), value)
                }
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [id, held, other]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is IdAndRegion -> encoder.encodeSerializableValue(IdAndRegion.serializer(), value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }

  public class Region internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/region") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @Serializable
        public enum class AmsOrNyc(
          public val `value`: String,
        ) : Response {
          @SerialName("ams")
          Ams("ams"),
          @SerialName("nyc")
          Nyc("nyc"),
          ;
        }

        @Serializable
        public data class Held(
          public val held: Held,
        ) : Response {
          @Serializable
          public enum class Held(
            public val `value`: String,
          ) {
            @SerialName("ams")
            Ams("ams"),
            @SerialName("nyc")
            Nyc("nyc"),
            ;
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
              buildSerialDescriptor("io.github.nomisrev.render.test.client.json.pointer.unshared.response.Pick.Region.Get.Response", PolymorphicKind.SEALED) {
            element("AmsOrNyc", AmsOrNyc.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value is JsonPrimitive && value.isString -> json.decodeCase("Pick.Region.Get.Response", "AmsOrNyc", AmsOrNyc.serializer(), value)
              value is JsonObject -> when {
                "held" in value -> when {
                  admitsPick_Region_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Region.Get.Response", "Held", Held.serializer(), value)
                  admitsPick_Region_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Region.Get.Response", "Other", Other.serializer(), value)
                  admitsPick_Region_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Region.Get.Response", "Held", Held.serializer(), value)
                  admitsPick_Region_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Region.Get.Response", "Other", Other.serializer(), value)
                  else -> json.decodeCase("Pick.Region.Get.Response", "Held", Held.serializer(), value)
                }
                "other" in value -> when {
                  admitsPick_Region_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Region.Get.Response", "Other", Other.serializer(), value)
                  admitsPick_Region_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Region.Get.Response", "Held", Held.serializer(), value)
                  admitsPick_Region_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Region.Get.Response", "Other", Other.serializer(), value)
                  admitsPick_Region_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Region.Get.Response", "Held", Held.serializer(), value)
                  else -> json.decodeCase("Pick.Region.Get.Response", "Other", Other.serializer(), value)
                }
                else -> throw UnionSerializationException(value, "expected one of the keys [held, other]")
              }
              else -> throw UnionSerializationException(value, "expected a string or an object")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is AmsOrNyc -> encoder.encodeSerializableValue(AmsOrNyc.serializer(), value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }

  public class Detail internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/detail") {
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
        public value class CaseNotFoundXmlBody(
          public val `value`: Problems.Get.Response.XmlNotFound.NotFoundXmlBody,
        ) : Response

        @Serializable
        public data class Held(
          public val held: Problems.Get.Response.XmlNotFound.NotFoundXmlBody,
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
              buildSerialDescriptor("io.github.nomisrev.render.test.client.json.pointer.unshared.response.Pick.Detail.Get.Response", PolymorphicKind.SEALED) {
            element("CaseNotFoundXmlBody", Problems.Get.Response.XmlNotFound.NotFoundXmlBody.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            fun admitted(exact: Boolean): Response? = when {
              admitsProblems_Get_Response_XmlNotFound_NotFoundXmlBody(value, json, exact) -> CaseNotFoundXmlBody(json.decodeCase("Pick.Detail.Get.Response", "CaseNotFoundXmlBody", Problems.Get.Response.XmlNotFound.NotFoundXmlBody.serializer(), value))
              admitsPick_Detail_Get_Response_Held(value, json, exact) -> json.decodeCase("Pick.Detail.Get.Response", "Held", Held.serializer(), value)
              admitsPick_Detail_Get_Response_Other(value, json, exact) -> json.decodeCase("Pick.Detail.Get.Response", "Other", Other.serializer(), value)
              else -> null
            }
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "detail" in value -> when {
                admitsProblems_Get_Response_XmlNotFound_NotFoundXmlBody(value, json, true) -> CaseNotFoundXmlBody(json.decodeCase("Pick.Detail.Get.Response", "CaseNotFoundXmlBody", Problems.Get.Response.XmlNotFound.NotFoundXmlBody.serializer(), value))
                else -> admitted(true) ?: when {
                  admitsProblems_Get_Response_XmlNotFound_NotFoundXmlBody(value, json, false) -> CaseNotFoundXmlBody(json.decodeCase("Pick.Detail.Get.Response", "CaseNotFoundXmlBody", Problems.Get.Response.XmlNotFound.NotFoundXmlBody.serializer(), value))
                  else -> admitted(false) ?: CaseNotFoundXmlBody(json.decodeCase("Pick.Detail.Get.Response", "CaseNotFoundXmlBody", Problems.Get.Response.XmlNotFound.NotFoundXmlBody.serializer(), value))
                }
              }
              "held" in value -> when {
                admitsPick_Detail_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Detail.Get.Response", "Held", Held.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Detail_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Detail.Get.Response", "Held", Held.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Detail.Get.Response", "Held", Held.serializer(), value)
                }
              }
              "other" in value -> when {
                admitsPick_Detail_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Detail.Get.Response", "Other", Other.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Detail_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Detail.Get.Response", "Other", Other.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Detail.Get.Response", "Other", Other.serializer(), value)
                }
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [detail, held, other]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CaseNotFoundXmlBody -> encoder.encodeSerializableValue(Problems.Get.Response.XmlNotFound.NotFoundXmlBody.serializer(), value.value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }

  public class Snapshot internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/snapshot") {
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
        public value class CaseResponse(
          public val `value`: Snapshots.Get.Response,
        ) : Response

        @Serializable
        public data class Held(
          public val held: Snapshots.Get.Response,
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
              buildSerialDescriptor("io.github.nomisrev.render.test.client.json.pointer.unshared.response.Pick.Snapshot.Get.Response", PolymorphicKind.SEALED) {
            element("CaseResponse", Snapshots.Get.Response.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            fun admitted(exact: Boolean): Response? = when {
              admitsSnapshots_Get_Response(value, json, exact) -> CaseResponse(json.decodeCase("Pick.Snapshot.Get.Response", "CaseResponse", Snapshots.Get.Response.serializer(), value))
              admitsPick_Snapshot_Get_Response_Held(value, json, exact) -> json.decodeCase("Pick.Snapshot.Get.Response", "Held", Held.serializer(), value)
              admitsPick_Snapshot_Get_Response_Other(value, json, exact) -> json.decodeCase("Pick.Snapshot.Get.Response", "Other", Other.serializer(), value)
              else -> null
            }
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "name" in value -> when {
                admitsSnapshots_Get_Response(value, json, true) -> CaseResponse(json.decodeCase("Pick.Snapshot.Get.Response", "CaseResponse", Snapshots.Get.Response.serializer(), value))
                else -> admitted(true) ?: when {
                  admitsSnapshots_Get_Response(value, json, false) -> CaseResponse(json.decodeCase("Pick.Snapshot.Get.Response", "CaseResponse", Snapshots.Get.Response.serializer(), value))
                  else -> admitted(false) ?: CaseResponse(json.decodeCase("Pick.Snapshot.Get.Response", "CaseResponse", Snapshots.Get.Response.serializer(), value))
                }
              }
              "held" in value -> when {
                admitsPick_Snapshot_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Snapshot.Get.Response", "Held", Held.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Snapshot_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Snapshot.Get.Response", "Held", Held.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Snapshot.Get.Response", "Held", Held.serializer(), value)
                }
              }
              "other" in value -> when {
                admitsPick_Snapshot_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Snapshot.Get.Response", "Other", Other.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Snapshot_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Snapshot.Get.Response", "Other", Other.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Snapshot.Get.Response", "Other", Other.serializer(), value)
                }
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [name, held, other]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CaseResponse -> encoder.encodeSerializableValue(Snapshots.Get.Response.serializer(), value.value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }
}

internal fun admitsPick_Volume_Get_Response_IdAndRegion(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["region"]) { property -> admitsPick_Volume_Get_Response_IdAndRegion_Region(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "region" -> true; else -> false } }

internal fun admitsPick_Volume_Get_Response_IdAndRegion_Region(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Pick.Volume.Get.Response.IdAndRegion.Region.serializer().descriptor)

internal fun admitsPick_Volume_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsPick_Volume_Get_Response_Held_Held(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Volume_Get_Response_Held_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["region"]) { property -> admitsPick_Volume_Get_Response_Held_Held_Region(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "region" -> true; else -> false } }

internal fun admitsPick_Volume_Get_Response_Held_Held_Region(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Pick.Volume.Get.Response.Held.Held.Region.serializer().descriptor)

internal fun admitsPick_Volume_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }

internal fun admitsPick_Region_Get_Response_AmsOrNyc(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Pick.Region.Get.Response.AmsOrNyc.serializer().descriptor)

internal fun admitsPick_Region_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsPick_Region_Get_Response_Held_Held(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Region_Get_Response_Held_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Pick.Region.Get.Response.Held.Held.serializer().descriptor)

internal fun admitsPick_Region_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }

internal fun admitsPick_Detail_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsProblems_Get_Response_XmlNotFound_NotFoundXmlBody(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Detail_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }

internal fun admitsPick_Snapshot_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsSnapshots_Get_Response(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Snapshot_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }
