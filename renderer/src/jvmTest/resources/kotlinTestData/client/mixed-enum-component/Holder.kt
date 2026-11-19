package io.github.nomisrev.render.test.client.mixed.`enum`.component

import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Holder(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val loose: Loose? = null,
  public val requiredLoose: Loose,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val nullableLoose: Optional<Loose> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val list: List<Loose>? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val map: Map<String, Loose>? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val u: U? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val ts: TS? = null,
)
