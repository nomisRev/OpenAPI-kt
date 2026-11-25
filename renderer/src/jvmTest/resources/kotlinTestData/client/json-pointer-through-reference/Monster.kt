package io.github.nomisrev.render.test.client.json.pointer.through.reference

import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Monster(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val name: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val actions: List<Actions>? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val special: List<Special>? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Actions(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val damage: List<Damage>? = null,
  ) {
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Damage(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val dice: String? = null,
    )
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Special(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val damage: List<Actions.Damage>? = null,
  )
}
