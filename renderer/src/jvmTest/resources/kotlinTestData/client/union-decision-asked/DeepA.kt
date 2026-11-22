package io.github.nomisrev.render.test.client.union.decision.asked

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class DeepA(
  public val p: P,
) {
  @Serializable
  public data class P(
    public val p: P,
  ) {
    @Serializable
    public data class P(
      public val p: P,
    ) {
      @Serializable
      public data class P(
        public val p: P,
      ) {
        @Serializable
        public data class P(
          public val a: String,
        )
      }
    }
  }
}

internal fun admitsDeepA(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["p"]) { property -> admitsDeepA_P(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "p" }

internal fun admitsDeepA_P(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["p"]) { property -> admitsDeepA_P_P(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "p" }

internal fun admitsDeepA_P_P(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["p"]) { property -> admitsDeepA_P_P_P(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "p" }

internal fun admitsDeepA_P_P_P(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["p"]) { property -> admitsDeepA_P_P_P_P(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "p" }

internal fun admitsDeepA_P_P_P_P(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["a"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "a" }
