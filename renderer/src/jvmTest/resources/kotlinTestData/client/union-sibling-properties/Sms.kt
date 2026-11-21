package io.github.nomisrev.render.test.client.union.sibling.properties

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable

@Serializable
public data class Sms(
  public val id: String,
  public val sent: Boolean,
  public val number: String,
)
