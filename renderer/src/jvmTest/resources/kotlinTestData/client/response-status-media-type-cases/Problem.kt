package io.github.nomisrev.render.test.client.response.status.media.type.cases

import kotlin.String
import kotlinx.serialization.Serializable

@Serializable
public data class Problem(
  public val detail: String,
)
