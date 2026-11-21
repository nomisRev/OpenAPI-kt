package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Budget(
  public val id: String,
  @SerialName("budget_type")
  public val budgetType: BudgetType,
  @SerialName("budget_amount")
  public val budgetAmount: Long,
  @SerialName("prevent_further_usage")
  public val preventFurtherUsage: Boolean,
  @SerialName("budget_scope")
  public val budgetScope: String,
  @SerialName("budget_entity_name")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val budgetEntityName: String? = null,
  @SerialName("budget_product_sku")
  public val budgetProductSku: String,
  @SerialName("budget_alerting")
  public val budgetAlerting: BudgetAlerting,
) {
  @Serializable
  public data class BudgetAlerting(
    @SerialName("will_alert")
    public val willAlert: Boolean,
    @SerialName("alert_recipients")
    public val alertRecipients: List<String>,
  )

  @Serializable
  public enum class BudgetType {
    SkuPricing,
    ProductPricing,
  }
}
