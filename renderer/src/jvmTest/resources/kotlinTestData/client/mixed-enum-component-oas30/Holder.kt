package io.github.nomisrev.render.test.client.mixed.`enum`.component.oas30

import kotlin.OptIn
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Holder(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val nullableLoose: Optional<Loose> = Optional.Absent,
  public val requiredNullableLoose: Loose?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val nullableTs: Optional<TS> = Optional.Absent,
)
