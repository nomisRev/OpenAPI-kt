package io.github.nomisrev.render.test.client.union.sibling.properties

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Transaction(
  public val uuid: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val isin: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val dgs: String? = null,
)
