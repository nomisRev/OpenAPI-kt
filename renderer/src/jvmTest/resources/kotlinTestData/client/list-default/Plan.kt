package io.github.nomisrev.render.test.client.list.default

import kotlin.Long
import kotlin.OptIn
import kotlin.collections.List
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.datetime.LocalDate
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Required
import kotlinx.serialization.Serializable

@OptIn(ExperimentalUuidApi::class)
@Serializable
public data class Plan(
  @Required
  public val days: List<LocalDate> = listOf(LocalDate.parse("2020-01-31")),
  @Required
  public val moments: List<Instant> = listOf(Instant.parse("2020-01-31T10:00:00Z")),
  @Required
  public val ids: List<Uuid> = listOf(Uuid.parse("123e4567-e89b-12d3-a456-426614174000")),
  @Required
  public val states: List<State> = listOf(State.Off),
  @Required
  public val none: List<None> = emptyList(),
  public val pets: List<Pet>,
  public val points: List<Points>,
  public val leap: List<LocalDate>,
  public val single: List<Single>,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class None(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val x: Long? = null,
  )

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Points(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val x: Long? = null,
  )

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Single(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val x: Long? = null,
  )
}
