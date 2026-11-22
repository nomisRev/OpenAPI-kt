package io.github.nomisrev.render.test.client.union.recursive

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = Expr.Serializer::class)
public sealed interface Expr {
  @Serializable
  public data class Lit(
    public val kind: String,
    public val `value`: String,
  ) : Expr

  @Serializable
  @JvmInline
  public value class CaseExprList(
    public val `value`: List<Expr>,
  ) : Expr

  public object Serializer : KSerializer<Expr> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.recursive.Expr", PolymorphicKind.SEALED) {
      element("Lit", Lit.serializer().descriptor)
      element("CaseExprList", deferredDescriptor { ListSerializer(Expr.serializer()).descriptor })
    }

    override fun deserialize(decoder: Decoder): Expr {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonArray || value is JsonObject)) throw UnionSerializationException(value, "expected an array or an object")
      return when {
        value !is JsonObject -> CaseExprList(json.decodeCase("Expr", "CaseExprList", ListSerializer(Expr.serializer()), value))
        else -> when ((value["kind"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
          "lit" -> json.decodeCase("Expr", "Lit", Lit.serializer(), value)
          else -> when {
            "kind" !in value || (value as? JsonArray)?.all { item -> admitsExpr(item, json, false) } == true -> CaseExprList(json.decodeCase("Expr", "CaseExprList", ListSerializer(Expr.serializer()), value))
            else -> throw UnionSerializationException(value, "expected 'kind' to be one of [lit]")
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Expr) {
      when(value) {
        is Lit -> encoder.encodeSerializableValue(Lit.serializer(), value)
        is CaseExprList -> encoder.encodeSerializableValue(ListSerializer(Expr.serializer()), value.value)
      }
    }
  }
}

internal fun admitsExpr(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (!(value is JsonArray || value is JsonObject)) return false
  return when {
    value !is JsonObject -> (value as? JsonArray)?.all { item -> admitsExpr(item, json, exact) } == true
    else -> when ((value["kind"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
      "lit" -> admitsExpr_Lit(value, json, exact)
      else -> when {
        "kind" !in value || (value as? JsonArray)?.all { item -> admitsExpr(item, json, exact) } == true -> (value as? JsonArray)?.all { item -> admitsExpr(item, json, exact) } == true
        else -> false
      }
    }
  }
}

internal fun admitsExpr_Lit(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["kind"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["value"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "kind", "value" -> true; else -> false } }
