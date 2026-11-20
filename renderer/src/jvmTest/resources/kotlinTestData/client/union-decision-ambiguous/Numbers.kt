package io.github.nomisrev.render.test.client.union.decision.ambiguous

import kotlin.Double
import kotlin.String
import kotlin.collections.Map
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

@JvmInline
@Serializable
public value class Numbers(
  public val values: Map<String, Double>,
)
