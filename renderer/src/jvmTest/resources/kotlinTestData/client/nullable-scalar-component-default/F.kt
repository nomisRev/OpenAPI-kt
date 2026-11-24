package io.github.nomisrev.render.test.client.nullable.scalar.component.default

import kotlin.Long
import kotlin.jvm.JvmInline
import kotlinx.serialization.Required
import kotlinx.serialization.Serializable

@JvmInline
@Serializable
public value class F(
  @Required
  public val `value`: Long = 5L,
)
