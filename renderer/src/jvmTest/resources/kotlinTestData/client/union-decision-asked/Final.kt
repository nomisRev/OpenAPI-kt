package io.github.nomisrev.render.test.client.union.decision.asked

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Final(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val status: Status? = null,
) {
  @Serializable
  public enum class Status(
    public val `value`: String,
  ) {
    @SerialName("b")
    B("b"),
    @SerialName("c")
    C("c"),
    ;
  }
}

internal fun admitsFinal(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsOptionalEnum(value["status"], json) { property -> admitsFinal_Status(property, json) }
  && admitsKeys(value, json) { key -> key == "status" }

internal fun admitsFinal_Status(`value`: JsonElement, json: Json): Boolean = admitsEnum(value, json, Final.Status.serializer().descriptor)
