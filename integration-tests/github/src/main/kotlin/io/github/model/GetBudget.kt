package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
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
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

@Serializable
public data class GetBudget(
  public val id: String,
  @SerialName("budget_scope")
  public val budgetScope: BudgetScope,
  @SerialName("budget_entity_name")
  public val budgetEntityName: String,
  @SerialName("budget_amount")
  public val budgetAmount: Long,
  @SerialName("prevent_further_usage")
  public val preventFurtherUsage: Boolean,
  @SerialName("budget_product_sku")
  public val budgetProductSku: String,
  @SerialName("budget_type")
  public val budgetType: BudgetType,
  @SerialName("budget_alerting")
  public val budgetAlerting: BudgetAlerting,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class BudgetAlerting(
    @SerialName("will_alert")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val willAlert: Boolean? = null,
    @SerialName("alert_recipients")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val alertRecipients: List<String>? = null,
  )

  @Serializable
  public enum class BudgetScope(
    public val `value`: String,
  ) {
    @SerialName("enterprise")
    Enterprise("enterprise"),
    @SerialName("organization")
    Organization("organization"),
    @SerialName("repository")
    Repository("repository"),
    @SerialName("cost_center")
    CostCenter("cost_center"),
    ;
  }

  /**
   * The type of pricing for the budget
   */
  @Serializable(with = BudgetType.Serializer::class)
  public sealed interface BudgetType {
    @Serializable
    public enum class ProductPricing : BudgetType {
      ProductPricing,
    }

    @Serializable
    public enum class SkuPricing : BudgetType {
      SkuPricing,
    }

    public object Serializer : KSerializer<BudgetType> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.model.GetBudget.BudgetType", PolymorphicKind.SEALED) {
        element("ProductPricing", ProductPricing.serializer().descriptor)
        element("SkuPricing", SkuPricing.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): BudgetType {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        if (!(value is JsonPrimitive && value.isString)) throw UnionSerializationException(value, "expected a string")
        return when (value.content) {
          "ProductPricing" -> json.decodeFromJsonElement(ProductPricing.serializer(), value)
          "SkuPricing" -> json.decodeFromJsonElement(SkuPricing.serializer(), value)
          else -> throw UnionSerializationException(value, "expected one of [ProductPricing, SkuPricing]")
        }
      }

      override fun serialize(encoder: Encoder, `value`: BudgetType) {
        when(value) {
          is ProductPricing -> encoder.encodeSerializableValue(ProductPricing.serializer(), value)
          is SkuPricing -> encoder.encodeSerializableValue(SkuPricing.serializer(), value)
        }
      }
    }
  }
}
