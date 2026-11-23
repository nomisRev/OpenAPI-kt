package io.github.nomisrev.render.test.client.nested.type.names

import kotlin.OptIn
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Everything(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val hours: Hours? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val openingHours: OpeningHours? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val collection: Collection? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val linked: Linked? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val classification: Classification? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val vrrp: Vrrp? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val bothContexts: BothContexts? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val dollarId: DollarId? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val slot: Slot? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val capital: Capital? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val control: Control? = null,
)
