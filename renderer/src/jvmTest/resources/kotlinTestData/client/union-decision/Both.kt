package io.github.nomisrev.render.test.client.union.decision

import kotlin.Long
import kotlinx.serialization.Serializable

@Serializable
public data class Both(
  public val a: Long,
  public val b: Long,
)
