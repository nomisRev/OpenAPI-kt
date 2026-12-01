package io.github.nomisrev.render.test.client.union.decision.asked

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.Map
import kotlin.collections.Set
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@KeepGeneratedSerializer
@Serializable(with = CountBag.Serializer::class)
public data class CountBag(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val name: String? = null,
  public val additional: Map<String, Long>? = null,
) {
  public object Serializer : KSerializer<CountBag> {
    override val descriptor: SerialDescriptor = generatedSerializer().descriptor

    private val knownNames: Set<String> = setOf("name")

    override fun serialize(encoder: Encoder, `value`: CountBag) {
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
          "CountBag.additional contains declared JSON property '" + it.key + "'"
        }
        content[it.key] = json.encodeToJsonElement(Long.serializer(), it.value)
      }
      encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
    }

    override fun deserialize(decoder: Decoder): CountBag {
      val json = (decoder as JsonDecoder).json
      val element = decoder.decodeSerializableValue(JsonObject.serializer())
      val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
      val additional = (element - knownNames)
        .mapValues { json.decodeFromJsonElement(Long.serializer(), it.value) }
        .ifEmpty { null }
      return known.copy(additional = additional)
    }
  }
}

internal fun admitsCountBag(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["name"]) { property -> admitsString(property, json, exact) }
  && value.all { entry -> entry.key == "name" || admitsLong(entry.value, exact) }
