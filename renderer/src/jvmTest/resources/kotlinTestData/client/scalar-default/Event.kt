package io.github.nomisrev.render.test.client.scalar.default

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.Map
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.datetime.LocalDate
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Required
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@OptIn(
  ExperimentalUuidApi::class,
  ExperimentalSerializationApi::class,
)
@Serializable
public data class Event(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val day: LocalDate? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val at: Instant? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val id: Uuid? = null,
  @Required
  public val start: LocalDate = LocalDate.parse("2020-01-31"),
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val end: Optional<Instant> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val leap: LocalDate? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val origin: Origin? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val labels: Map<String, Long>? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val meta: JsonElement? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Origin(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val x: Long? = null,
  )
}
