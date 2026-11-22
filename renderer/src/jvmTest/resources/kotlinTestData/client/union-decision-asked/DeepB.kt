package io.github.nomisrev.render.test.client.union.decision.asked

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class DeepB(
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
          public val b: String,
        )
      }
    }
  }
}

internal fun admitsDeepB(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["p"]) { property -> admitsDeepB_P(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "p" }

internal fun admitsDeepB_P(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["p"]) { property -> admitsDeepB_P_P(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "p" }

internal fun admitsDeepB_P_P(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["p"]) { property -> admitsDeepB_P_P_P(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "p" }

internal fun admitsDeepB_P_P_P(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["p"]) { property -> admitsDeepB_P_P_P_P(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "p" }

internal fun admitsDeepB_P_P_P_P(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["b"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "b" }
