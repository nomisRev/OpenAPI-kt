package io.github.nomisrev.render.test.client.nullable.scalar.component.default

import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.Required
import kotlinx.serialization.Serializable

@JvmInline
@Serializable
public value class L(
  @Required
  public val items: List<String>? = null,
)
