package io.github.nomisrev.render.test.client.nullable.scalar.component.default

import kotlin.Long
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

@JvmInline
@Serializable
public value class N(
  public val `value`: Long,
)
