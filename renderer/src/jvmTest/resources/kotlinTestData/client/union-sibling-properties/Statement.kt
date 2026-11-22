package io.github.nomisrev.render.test.client.union.sibling.properties

import kotlin.Boolean
import kotlin.Double
import kotlin.OptIn
import kotlin.String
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

@Serializable(with = Statement.Serializer::class)
public sealed interface Statement {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Balance(
    public val documentId: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val balance: Double? = null,
  ) : Statement

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Authored(
    public val documentId: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val author: String? = null,
  ) : Statement

  public object Serializer : KSerializer<Statement> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.sibling.properties.Statement", PolymorphicKind.SEALED) {
      element("Balance", Balance.serializer().descriptor)
      element("Authored", Authored.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Statement {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "balance" in value -> when {
          admitsStatement_Balance(value, json, true) -> json.decodeCase("Statement", "Balance", Balance.serializer(), value)
          admitsStatement_Authored(value, json, true) -> json.decodeCase("Statement", "Authored", Authored.serializer(), value)
          admitsStatement_Balance(value, json, false) -> json.decodeCase("Statement", "Balance", Balance.serializer(), value)
          admitsStatement_Authored(value, json, false) -> json.decodeCase("Statement", "Authored", Authored.serializer(), value)
          else -> json.decodeCase("Statement", "Balance", Balance.serializer(), value)
        }
        "author" in value -> when {
          admitsStatement_Authored(value, json, true) -> json.decodeCase("Statement", "Authored", Authored.serializer(), value)
          admitsStatement_Balance(value, json, true) -> json.decodeCase("Statement", "Balance", Balance.serializer(), value)
          admitsStatement_Authored(value, json, false) -> json.decodeCase("Statement", "Authored", Authored.serializer(), value)
          admitsStatement_Balance(value, json, false) -> json.decodeCase("Statement", "Balance", Balance.serializer(), value)
          else -> json.decodeCase("Statement", "Authored", Authored.serializer(), value)
        }
        else -> when {
          admitsStatement_Balance(value, json, true) -> json.decodeCase("Statement", "Balance", Balance.serializer(), value)
          admitsStatement_Authored(value, json, true) -> json.decodeCase("Statement", "Authored", Authored.serializer(), value)
          admitsStatement_Balance(value, json, false) -> json.decodeCase("Statement", "Balance", Balance.serializer(), value)
          admitsStatement_Authored(value, json, false) -> json.decodeCase("Statement", "Authored", Authored.serializer(), value)
          else -> json.decodeCase("Statement", "Balance", Balance.serializer(), value)
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Statement) {
      when(value) {
        is Balance -> encoder.encodeSerializableValue(Balance.serializer(), value)
        is Authored -> encoder.encodeSerializableValue(Authored.serializer(), value)
      }
    }
  }
}

internal fun admitsStatement_Balance(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["documentId"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["balance"]) { property -> admitsDouble(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "documentId", "balance" -> true; else -> false } }

internal fun admitsStatement_Authored(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["documentId"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["author"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "documentId", "author" -> true; else -> false } }
