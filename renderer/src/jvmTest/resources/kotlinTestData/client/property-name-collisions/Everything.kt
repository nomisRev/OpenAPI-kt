package io.github.nomisrev.render.test.client.`property`.name.collisions

import kotlin.OptIn
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Everything(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val atId: AtId? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val callerName: CallerName? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val version: Version? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val axis: Axis? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val underscoreId: UnderscoreId? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val prefs: Prefs? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val threeWay: ThreeWay? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val alert: Alert? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val caller: Caller? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val shape: Shape? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val control: Control? = null,
)
