package io.github.nomisrev.render.test.client.nulltype

import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Holder(
  public val always: JsonNull,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val maybe: JsonNull? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val viaRef: JsonNull? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val list: List<JsonNull>? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val spelled: JsonNull? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val id: String? = null,
)
