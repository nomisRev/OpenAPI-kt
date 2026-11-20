package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.String
import kotlinx.serialization.Serializable

@Serializable
public data class Unassigned(
  public val assignee: String,
  public val app: String?,
)
