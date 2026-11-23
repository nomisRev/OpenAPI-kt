package io.github.nomisrev.render.test.client.json.pointer.copied.schema

import kotlin.Long
import kotlin.String
import kotlinx.serialization.Serializable

@Serializable
public data class Admin(
  public val id: String,
  public val office: Office,
) {
  @Serializable
  public data class Office(
    public val floor: Long,
  )
}
