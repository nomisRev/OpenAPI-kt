package io.openai.model

import kotlin.Boolean
import kotlin.Double
import kotlin.OptIn
import kotlin.String
import kotlin.collections.Set
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject

/**
 * A single grader result for an evaluation run output item.
 *
 */
@OptIn(ExperimentalSerializationApi::class)
@KeepGeneratedSerializer
@Serializable(with = EvalRunOutputItemResult.Serializer::class)
public data class EvalRunOutputItemResult(
  public val name: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val type: String? = null,
  public val score: Double,
  public val passed: Boolean,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val sample: Optional<JsonElement> = Optional.Absent,
  public val additional: JsonObject? = null,
) {
  public object Serializer : KSerializer<EvalRunOutputItemResult> {
    override val descriptor: SerialDescriptor = generatedSerializer().descriptor

    private val knownNames: Set<String> = setOf("name", "type", "score", "passed", "sample")

    override fun serialize(encoder: Encoder, `value`: EvalRunOutputItemResult) {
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
          "EvalRunOutputItemResult.additional contains declared JSON property '" + it.key + "'"
        }
        content[it.key] = it.value
      }
      encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
    }

    override fun deserialize(decoder: Decoder): EvalRunOutputItemResult {
      val json = (decoder as JsonDecoder).json
      val element = decoder.decodeSerializableValue(JsonObject.serializer())
      val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
      val additional = JsonObject(element - knownNames).ifEmpty { null }
      return known.copy(additional = additional)
    }
  }
}
