package io.github.nomisrev.render.test.client.nullable.scalar.component.default

import kotlin.String
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

@JvmInline
@Serializable
public value class S(
  public val `value`: String,
)
