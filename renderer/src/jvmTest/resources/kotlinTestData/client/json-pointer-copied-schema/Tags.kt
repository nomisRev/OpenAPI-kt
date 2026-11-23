package io.github.nomisrev.render.test.client.json.pointer.copied.schema

import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

@JvmInline
@Serializable
public value class Tags(
  public val items: List<Item>,
) {
  @Serializable
  public data class Item(
    public val label: String,
  )
}
