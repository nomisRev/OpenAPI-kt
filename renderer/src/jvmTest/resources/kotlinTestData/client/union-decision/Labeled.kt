package io.github.nomisrev.render.test.client.union.decision

import kotlin.String
import kotlinx.serialization.Serializable

@Serializable
public data class Labeled(
  public val event: String,
  public val label: String,
  public val color: String,
)
