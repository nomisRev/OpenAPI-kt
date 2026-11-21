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

  @Serializable
  public enum class BudgetType {
    ProductPricing,
    SkuPricing,
  }
}
