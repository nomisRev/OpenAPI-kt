package io.github.nomisrev.render.test.client.nullable.scalar.component.default

import kotlin.OptIn
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Holder(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val w: Optional<W> = Optional.Absent,
  public val req: W?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val s: Optional<S> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val n: Optional<N> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val f: Optional<F> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val l: Optional<L> = Optional.Absent,
)
