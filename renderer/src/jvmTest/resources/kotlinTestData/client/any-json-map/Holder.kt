package io.github.nomisrev.render.test.client.any.json.map

import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Holder(
  public val anything: JsonObject,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val labels: Map<String, String>? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val maybe: Optional<JsonObject> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val nullables: JsonObject? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val items: List<JsonObject>? = null,
)
