package io.github.nomisrev.render.test.client.union.sibling.properties

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class EntityData(
  public val success: Boolean,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val portfolios: List<String>? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val accounts: List<String>? = null,
)
