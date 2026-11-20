package io.github.nomisrev.render.test.client.union.sibling.properties

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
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
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable(with = EntityData.Serializer::class)
public sealed interface EntityData {
  public val success: Boolean

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Portfolios(
    override val success: Boolean,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val portfolios: List<String>? = null,
  ) : EntityData

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Accounts(
    override val success: Boolean,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val accounts: List<String>? = null,
  ) : EntityData

  public object Serializer : KSerializer<EntityData> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.sibling.properties.EntityData", PolymorphicKind.SEALED) {
      element("Portfolios", Portfolios.serializer().descriptor)
      element("Accounts", Accounts.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): EntityData {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "portfolios" in value -> json.decodeFromJsonElement(Portfolios.serializer(), value)
        "accounts" in value -> json.decodeFromJsonElement(Accounts.serializer(), value)
        else -> json.decodeFromJsonElement(Portfolios.serializer(), value)
      }
    }

    override fun serialize(encoder: Encoder, `value`: EntityData) {
      when(value) {
        is Portfolios -> encoder.encodeSerializableValue(Portfolios.serializer(), value)
        is Accounts -> encoder.encodeSerializableValue(Accounts.serializer(), value)
      }
    }
  }
}
