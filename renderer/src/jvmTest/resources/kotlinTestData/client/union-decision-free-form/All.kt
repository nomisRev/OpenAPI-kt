package io.github.nomisrev.render.test.client.union.decision.free.form

import kotlin.Boolean
import kotlin.OptIn
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class All(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val owner: Owner? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val profile: Profile? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val names: Names? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val parcel: Parcel? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val shape: Shape? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val figure: Figure? = null,
)

internal fun admitsAll(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["owner"]) { property -> admitsOwner(property, json, exact) }
  && admitsOptional(value["profile"]) { property -> admitsProfile(property, json, exact) }
  && admitsOptional(value["names"]) { property -> admitsNames(property, json, exact) }
  && admitsOptional(value["parcel"]) { property -> admitsParcel(property, json, exact) }
  && admitsOptional(value["shape"]) { property -> admitsShape(property, json, exact) }
  && admitsOptional(value["figure"]) { property -> admitsFigure(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "owner", "profile", "names", "parcel", "shape", "figure" -> true; else -> false } }
