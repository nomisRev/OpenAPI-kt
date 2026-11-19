package io.github.nomisrev.render.test.client.nullable.item.parameters.oas30

import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

@JvmInline
@Serializable
public value class Labels(
  public val items: List<String?>,
)
