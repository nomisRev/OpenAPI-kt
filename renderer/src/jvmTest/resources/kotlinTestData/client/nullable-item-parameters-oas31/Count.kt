package io.github.nomisrev.render.test.client.nullable.item.parameters.oas31

import kotlin.Long
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

@JvmInline
@Serializable
public value class Count(
  public val `value`: Long,
)
