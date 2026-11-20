package io.github.nomisrev.render.test.client.union.decision.properties

import kotlinx.serialization.Serializable

@Serializable
public data class ByName(
  public val owner: NamedOwner,
)
