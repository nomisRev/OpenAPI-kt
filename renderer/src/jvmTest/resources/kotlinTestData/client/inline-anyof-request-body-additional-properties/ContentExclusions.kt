package io.github.nomisrev.render.test.client.`inline`.anyof.request.body.additional.properties

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.Set
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

public class ContentExclusions internal constructor(
  private val __client: HttpClient,
) {
  public val put: Put = Put(__client)

  public class Put internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(body: Body) {
      val response = __client.put("content-exclusions") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @OptIn(ExperimentalSerializationApi::class)
    @KeepGeneratedSerializer
    @Serializable(with = Body.Serializer::class)
    public data class Body(
      public val additional: Map<String, List<AdditionalProperties>>? = null,
    ) {
      @Serializable(with = AdditionalProperties.Serializer::class)
      public sealed interface AdditionalProperties {
        @Serializable
        @JvmInline
        public value class CaseString(
          public val `value`: String,
        ) : AdditionalProperties

        @Serializable
        public data class IfAnyMatchStrings(
          public val ifAnyMatch: List<String>,
        ) : AdditionalProperties

        @Serializable
        public data class IfNoneMatchStrings(
          public val ifNoneMatch: List<String>,
        ) : AdditionalProperties

        public object Serializer : KSerializer<AdditionalProperties> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.inline.anyof.request.body.additional.properties.ContentExclusions.Put.Body.AdditionalProperties", PolymorphicKind.SEALED) {
            element("CaseString", String.serializer().descriptor)
            element("IfAnyMatchStrings", IfAnyMatchStrings.serializer().descriptor)
            element("IfNoneMatchStrings", IfNoneMatchStrings.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): AdditionalProperties {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("ContentExclusions.Put.Body.AdditionalProperties", "CaseString", String.serializer(), value))
              value is JsonObject -> when {
                "ifAnyMatch" in value -> when {
                  admitsContentExclusions_Put_Body_AdditionalProperties_IfAnyMatchStrings(value, json, true) -> json.decodeCase("ContentExclusions.Put.Body.AdditionalProperties", "IfAnyMatchStrings", IfAnyMatchStrings.serializer(), value)
                  admitsContentExclusions_Put_Body_AdditionalProperties_IfNoneMatchStrings(value, json, true) -> json.decodeCase("ContentExclusions.Put.Body.AdditionalProperties", "IfNoneMatchStrings", IfNoneMatchStrings.serializer(), value)
                  admitsContentExclusions_Put_Body_AdditionalProperties_IfAnyMatchStrings(value, json, false) -> json.decodeCase("ContentExclusions.Put.Body.AdditionalProperties", "IfAnyMatchStrings", IfAnyMatchStrings.serializer(), value)
                  admitsContentExclusions_Put_Body_AdditionalProperties_IfNoneMatchStrings(value, json, false) -> json.decodeCase("ContentExclusions.Put.Body.AdditionalProperties", "IfNoneMatchStrings", IfNoneMatchStrings.serializer(), value)
                  else -> json.decodeCase("ContentExclusions.Put.Body.AdditionalProperties", "IfAnyMatchStrings", IfAnyMatchStrings.serializer(), value)
                }
                "ifNoneMatch" in value -> when {
                  admitsContentExclusions_Put_Body_AdditionalProperties_IfNoneMatchStrings(value, json, true) -> json.decodeCase("ContentExclusions.Put.Body.AdditionalProperties", "IfNoneMatchStrings", IfNoneMatchStrings.serializer(), value)
                  admitsContentExclusions_Put_Body_AdditionalProperties_IfAnyMatchStrings(value, json, true) -> json.decodeCase("ContentExclusions.Put.Body.AdditionalProperties", "IfAnyMatchStrings", IfAnyMatchStrings.serializer(), value)
                  admitsContentExclusions_Put_Body_AdditionalProperties_IfNoneMatchStrings(value, json, false) -> json.decodeCase("ContentExclusions.Put.Body.AdditionalProperties", "IfNoneMatchStrings", IfNoneMatchStrings.serializer(), value)
                  admitsContentExclusions_Put_Body_AdditionalProperties_IfAnyMatchStrings(value, json, false) -> json.decodeCase("ContentExclusions.Put.Body.AdditionalProperties", "IfAnyMatchStrings", IfAnyMatchStrings.serializer(), value)
                  else -> json.decodeCase("ContentExclusions.Put.Body.AdditionalProperties", "IfNoneMatchStrings", IfNoneMatchStrings.serializer(), value)
                }
                else -> throw UnionSerializationException(value, "expected one of the keys [ifAnyMatch, ifNoneMatch]")
              }
              else -> throw UnionSerializationException(value, "expected a string or an object")
            }
          }

          override fun serialize(encoder: Encoder, `value`: AdditionalProperties) {
            when(value) {
              is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
              is IfAnyMatchStrings -> encoder.encodeSerializableValue(IfAnyMatchStrings.serializer(), value)
              is IfNoneMatchStrings -> encoder.encodeSerializableValue(IfNoneMatchStrings.serializer(), value)
            }
          }
        }
      }

      public object Serializer : KSerializer<Body> {
        override val descriptor: SerialDescriptor = generatedSerializer().descriptor

        private val knownNames: Set<String> = setOf()

        override fun serialize(encoder: Encoder, `value`: Body) {
          val json = (encoder as JsonEncoder).json
          val known = json.encodeToJsonElement(generatedSerializer(), value.copy(additional = null)) as JsonObject
          val content = mutableMapOf<String, JsonElement>()
          known.forEach {
            if (it.key != "additional") {
              content[it.key] = it.value
            }
          }
          value.additional?.forEach {
            require(it.key !in knownNames) {
              "Body.additional contains declared JSON property '" + it.key + "'"
            }
            content[it.key] = json.encodeToJsonElement(ListSerializer(AdditionalProperties.serializer()), it.value)
          }
          encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
        }

        override fun deserialize(decoder: Decoder): Body {
          val json = (decoder as JsonDecoder).json
          val element = decoder.decodeSerializableValue(JsonObject.serializer())
          val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
          val additional = (element - knownNames)
            .mapValues { json.decodeFromJsonElement(ListSerializer(AdditionalProperties.serializer()), it.value) }
            .ifEmpty { null }
          return known.copy(additional = additional)
        }
      }
    }
  }
}

internal fun admitsContentExclusions_Put_Body_AdditionalProperties_IfAnyMatchStrings(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["ifAnyMatch"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> key == "ifAnyMatch" }

internal fun admitsContentExclusions_Put_Body_AdditionalProperties_IfNoneMatchStrings(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["ifNoneMatch"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> key == "ifNoneMatch" }
