package io.github.nomisrev.render.test.client.union.admits

import kotlin.Boolean
import kotlin.OptIn
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Everything(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val pet: Pet? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val owner: Owner? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val `open`: Open? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val counted: Counted? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val empty: Empty? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val labels: Labels? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val pets: Pets? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val rows: Rows? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val blob: Blob? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val color: Color? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val nully: Nully? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val maybeColor: Optional<MaybeColor> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val level: Level? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val big: Big? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val ratio: Ratio? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val portion: Portion? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val flag: Flag? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val loose: Loose? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val name: Name? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val count: Count? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val total: Total? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val amount: Amount? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val fraction: Fraction? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val truth: Truth? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val moment: Moment? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val day: Day? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val key: Key? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val maybeName: Optional<MaybeName> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val id: Id? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val openColor: OpenColor? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val payment: Payment? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val animal: Animal? = null,
)

internal fun admitsEverything(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsOptional(value["pet"]) { property -> admitsPet(property, json) }
  && admitsOptional(value["owner"]) { property -> admitsOwner(property, json) }
  && admitsOptional(value["open"]) { property -> admitsOpen(property, json) }
  && admitsOptional(value["counted"]) { property -> admitsCounted(property, json) }
  && admitsOptional(value["empty"]) { property -> admitsEmpty(property, json) }
  && admitsOptional(value["labels"]) { property -> admitsLabels(property, json) }
  && admitsOptional(value["pets"]) { property -> admitsPets(property, json) }
  && admitsOptional(value["rows"]) { property -> admitsRows(property, json) }
  && admitsOptional(value["blob"]) { property -> admitsBlob(property, json) }
  && admitsOptionalEnum(value["color"], json) { property -> admitsColor(property, json) }
  && admitsOptionalEnum(value["nully"], json) { property -> admitsNully(property, json) }
  && admitsOptionalEnum(value["maybeColor"], json) { property -> admitsMaybeColor(property, json) }
  && admitsOptional(value["level"]) { property -> admitsLevel(property, json) }
  && admitsOptional(value["big"]) { property -> admitsBig(property, json) }
  && admitsOptional(value["ratio"]) { property -> admitsRatio(property, json) }
  && admitsOptional(value["portion"]) { property -> admitsPortion(property, json) }
  && admitsOptional(value["flag"]) { property -> admitsFlag(property, json) }
  && admitsOptional(value["loose"]) { property -> admitsLoose(property, json) }
  && admitsOptional(value["name"]) { property -> admitsName(property, json) }
  && admitsOptional(value["count"]) { property -> admitsCount(property, json) }
  && admitsOptional(value["total"]) { property -> admitsTotal(property, json) }
  && admitsOptional(value["amount"]) { property -> admitsAmount(property, json) }
  && admitsOptional(value["fraction"]) { property -> admitsFraction(property, json) }
  && admitsOptional(value["truth"]) { property -> admitsTruth(property, json) }
  && admitsOptional(value["moment"]) { property -> admitsMoment(property, json) }
  && admitsOptional(value["day"]) { property -> admitsDay(property, json) }
  && admitsOptional(value["key"]) { property -> admitsKey(property, json) }
  && admitsOptional(value["maybeName"]) { property -> admitsMaybeName(property, json) }
  && admitsOptional(value["id"]) { property -> admitsId(property, json) }
  && admitsOptional(value["openColor"]) { property -> admitsOpenColor(property, json) }
  && admitsOptional(value["payment"]) { property -> admitsPayment(property, json) }
  && admitsOptional(value["animal"]) { property -> admitsAnimal(property, json) }
  && admitsKeys(value, json) { key -> when (key) { "pet", "owner", "open", "counted", "empty", "labels", "pets", "rows", "blob", "color", "nully", "maybeColor", "level", "big", "ratio", "portion", "flag", "loose", "name", "count", "total", "amount", "fraction", "truth", "moment", "day", "key", "maybeName", "id", "openColor", "payment", "animal" -> true; else -> false } }
