package io.github.nomisrev.render.test.client.union.sibling.properties

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Email(
  public val id: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val sent: Boolean? = null,
  public val address: String,
)
