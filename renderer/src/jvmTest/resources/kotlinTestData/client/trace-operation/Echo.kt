package io.github.nomisrev.render.test.client.trace.operation

import kotlin.String
import kotlinx.serialization.Serializable

@Serializable
public data class Echo(
  public val message: String,
)
