package io.github.nomisrev.render.test.client.union.decision.asked

import kotlin.Boolean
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
public data class Words(
  public val name: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val next: Words? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val word: String? = null,
)

internal fun admitsWords(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json) }
  && admitsOptional(value["next"]) { property -> admitsWords(property, json) }
  && admitsOptional(value["word"]) { property -> admitsString(property, json) }
  && admitsKeys(value, json) { key -> when (key) { "name", "next", "word" -> true; else -> false } }
