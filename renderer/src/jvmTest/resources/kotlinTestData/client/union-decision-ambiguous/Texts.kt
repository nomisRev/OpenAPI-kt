package io.github.nomisrev.render.test.client.union.decision.ambiguous

import kotlin.String
import kotlin.collections.Map
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

@JvmInline
@Serializable
public value class Texts(
  public val values: Map<String, String>,
)
