package io.github.nomisrev.render.test.client.union.decision

import kotlin.String
import kotlinx.serialization.Serializable

@Serializable
public data class Right(
  public val x: String,
)
