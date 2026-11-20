package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.Long
import kotlinx.serialization.Serializable

@Serializable
public data class Boxed(
  public val `value`: Long,
)
