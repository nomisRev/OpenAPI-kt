package io.github.nomisrev.render.test.client.union.decision.maps

import kotlin.OptIn
import kotlin.String
import kotlin.collections.Map
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class MapVariable(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val values: Map<String, String>? = null,
)
