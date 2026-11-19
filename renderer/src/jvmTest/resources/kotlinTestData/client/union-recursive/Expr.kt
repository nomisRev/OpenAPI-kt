package io.github.nomisrev.render.test.client.union.recursive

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
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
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
      val obj = value as? JsonObject
      val tag = (obj?.get("kind") as? JsonPrimitive)?.content
      when(tag) {
        "lit" -> return json.decodeFromJsonElement(Lit.serializer(), value)
        else -> {
          return json.attemptDeserialize(
            value,
            CaseExprList::class to { CaseExprList(decodeFromJsonElement(ListSerializer(Expr.serializer()), it)) },
          )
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
