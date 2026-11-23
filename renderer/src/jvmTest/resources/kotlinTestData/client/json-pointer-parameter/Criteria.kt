package io.github.nomisrev.render.test.client.json.pointer.parameter

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Criteria(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val status: Status? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val range: Range? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val kinds: List<Kinds>? = null,
) {
  @Serializable
  public enum class Kinds(
    public val `value`: String,
  ) {
    @SerialName("a")
    A("a"),
    @SerialName("b")
    B("b"),
    ;
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Range(
    public val from: Long,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val to: Long? = null,
  )

  @Serializable
  public enum class Status(
    public val `value`: String,
  ) {
    @SerialName("active")
    Active("active"),
    @SerialName("archived")
    Archived("archived"),
    ;
  }
}

internal fun admitsCriteria_Range(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["from"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["to"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "from", "to" -> true; else -> false } }

internal fun admitsCriteria_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Criteria.Status.serializer().descriptor)
