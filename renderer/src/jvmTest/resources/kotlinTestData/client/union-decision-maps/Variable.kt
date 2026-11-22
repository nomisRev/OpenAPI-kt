package io.github.nomisrev.render.test.client.union.decision.maps

import kotlin.OptIn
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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = Variable.Serializer::class)
public sealed interface Variable {
  @Serializable
  @JvmInline
  public value class CaseQueryVariable(
    public val `value`: QueryVariable,
  ) : Variable

  @Serializable
  @JvmInline
  public value class CaseConstantVariable(
    public val `value`: ConstantVariable,
  ) : Variable

  @Serializable
  @JvmInline
  public value class CaseMapVariable(
    public val `value`: MapVariable,
  ) : Variable

  public object Serializer : KSerializer<Variable> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.maps.Variable", PolymorphicKind.SEALED) {
      element("CaseQueryVariable", QueryVariable.serializer().descriptor)
      element("CaseConstantVariable", ConstantVariable.serializer().descriptor)
      element("CaseMapVariable", MapVariable.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Variable {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val values = value["values"]) {
        null, JsonNull -> when {
          admitsQueryVariable(value, json, true) -> CaseQueryVariable(json.decodeCase("Variable", "CaseQueryVariable", QueryVariable.serializer(), value))
          admitsConstantVariable(value, json, true) -> CaseConstantVariable(json.decodeCase("Variable", "CaseConstantVariable", ConstantVariable.serializer(), value))
          admitsMapVariable(value, json, true) -> CaseMapVariable(json.decodeCase("Variable", "CaseMapVariable", MapVariable.serializer(), value))
          admitsQueryVariable(value, json, false) -> CaseQueryVariable(json.decodeCase("Variable", "CaseQueryVariable", QueryVariable.serializer(), value))
          admitsConstantVariable(value, json, false) -> CaseConstantVariable(json.decodeCase("Variable", "CaseConstantVariable", ConstantVariable.serializer(), value))
          admitsMapVariable(value, json, false) -> CaseMapVariable(json.decodeCase("Variable", "CaseMapVariable", MapVariable.serializer(), value))
          else -> CaseQueryVariable(json.decodeCase("Variable", "CaseQueryVariable", QueryVariable.serializer(), value))
        }
        else -> when {
          values is JsonArray -> CaseConstantVariable(json.decodeCase("Variable", "CaseConstantVariable", ConstantVariable.serializer(), value))
          values is JsonObject -> when {
            "query" in values || "language" in values -> when {
              admitsQueryVariable(value, json, true) -> CaseQueryVariable(json.decodeCase("Variable", "CaseQueryVariable", QueryVariable.serializer(), value))
              admitsMapVariable(value, json, true) -> CaseMapVariable(json.decodeCase("Variable", "CaseMapVariable", MapVariable.serializer(), value))
              admitsQueryVariable(value, json, false) -> CaseQueryVariable(json.decodeCase("Variable", "CaseQueryVariable", QueryVariable.serializer(), value))
              admitsMapVariable(value, json, false) -> CaseMapVariable(json.decodeCase("Variable", "CaseMapVariable", MapVariable.serializer(), value))
              else -> CaseQueryVariable(json.decodeCase("Variable", "CaseQueryVariable", QueryVariable.serializer(), value))
            }
            else -> when (val firstOfValues = values.values.firstOrNull()) {
              null -> when {
                admitsQueryVariable(value, json, true) -> CaseQueryVariable(json.decodeCase("Variable", "CaseQueryVariable", QueryVariable.serializer(), value))
                admitsMapVariable(value, json, true) -> CaseMapVariable(json.decodeCase("Variable", "CaseMapVariable", MapVariable.serializer(), value))
                admitsQueryVariable(value, json, false) -> CaseQueryVariable(json.decodeCase("Variable", "CaseQueryVariable", QueryVariable.serializer(), value))
                admitsMapVariable(value, json, false) -> CaseMapVariable(json.decodeCase("Variable", "CaseMapVariable", MapVariable.serializer(), value))
                else -> CaseQueryVariable(json.decodeCase("Variable", "CaseQueryVariable", QueryVariable.serializer(), value))
              }
              else -> when {
                !(firstOfValues is JsonPrimitive && firstOfValues.isString) -> throw UnionSerializationException(value, "expected the first value of 'values' to be a string")
                else -> when {
                  admitsMapVariable(value, json, true) -> CaseMapVariable(json.decodeCase("Variable", "CaseMapVariable", MapVariable.serializer(), value))
                  admitsQueryVariable(value, json, true) -> CaseQueryVariable(json.decodeCase("Variable", "CaseQueryVariable", QueryVariable.serializer(), value))
                  admitsMapVariable(value, json, false) -> CaseMapVariable(json.decodeCase("Variable", "CaseMapVariable", MapVariable.serializer(), value))
                  admitsQueryVariable(value, json, false) -> CaseQueryVariable(json.decodeCase("Variable", "CaseQueryVariable", QueryVariable.serializer(), value))
                  else -> CaseMapVariable(json.decodeCase("Variable", "CaseMapVariable", MapVariable.serializer(), value))
                }
              }
            }
          }
          else -> throw UnionSerializationException(value, "expected 'values' to be an array or an object")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Variable) {
      when(value) {
        is CaseQueryVariable -> encoder.encodeSerializableValue(QueryVariable.serializer(), value.value)
        is CaseConstantVariable -> encoder.encodeSerializableValue(ConstantVariable.serializer(), value.value)
        is CaseMapVariable -> encoder.encodeSerializableValue(MapVariable.serializer(), value.value)
      }
    }
  }
}
