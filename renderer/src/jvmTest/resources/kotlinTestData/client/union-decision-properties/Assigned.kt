package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.String
import kotlinx.serialization.Serializable

@Serializable
public data class Assigned(
  public val assignee: String,
  public val app: String,
)
