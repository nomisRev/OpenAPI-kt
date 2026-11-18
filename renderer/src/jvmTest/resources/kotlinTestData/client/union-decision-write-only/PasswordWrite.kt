package io.github.nomisrev.render.test.client.union.decision.write.only

import kotlin.String
import kotlinx.serialization.Serializable

@Serializable
public data class PasswordWrite(
  public val secret: String,
  public val login: String,
)
