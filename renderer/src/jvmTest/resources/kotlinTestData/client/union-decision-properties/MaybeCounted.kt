package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class MaybeCounted(
  public val amount: Long?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val note: String? = null,
)

internal fun admitsMaybeCounted(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsNullable(value["amount"], json, exact) { property -> admitsLong(property, exact) }
  && admitsOptional(value["note"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "amount", "note" -> true; else -> false } }
