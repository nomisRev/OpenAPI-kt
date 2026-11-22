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

internal fun admitsEverything(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["pet"]) { property -> admitsPet(property, json, exact) }
  && admitsOptional(value["owner"]) { property -> admitsOwner(property, json, exact) }
  && admitsOptional(value["open"]) { property -> admitsOpen(property, json, exact) }
  && admitsOptional(value["counted"]) { property -> admitsCounted(property, json, exact) }
  && admitsOptional(value["empty"]) { property -> admitsEmpty(property, json, exact) }
  && admitsOptional(value["labels"]) { property -> admitsLabels(property, json, exact) }
  && admitsOptional(value["pets"]) { property -> admitsPets(property, json, exact) }
  && admitsOptional(value["rows"]) { property -> admitsRows(property, json, exact) }
  && admitsOptional(value["blob"]) { property -> admitsBlob(property, json, exact) }
  && admitsOptionalEnum(value["color"], json, exact) { property -> admitsColor(property, json, exact) }
  && admitsOptionalEnum(value["nully"], json, exact) { property -> admitsNully(property, json, exact) }
  && admitsOptionalEnum(value["maybeColor"], json, exact) { property -> admitsMaybeColor(property, json, exact) }
  && admitsOptional(value["level"]) { property -> admitsLevel(property, json, exact) }
  && admitsOptional(value["big"]) { property -> admitsBig(property, json, exact) }
  && admitsOptional(value["ratio"]) { property -> admitsRatio(property, json, exact) }
  && admitsOptional(value["portion"]) { property -> admitsPortion(property, json, exact) }
  && admitsOptional(value["flag"]) { property -> admitsFlag(property, json, exact) }
  && admitsOptional(value["loose"]) { property -> admitsLoose(property, json, exact) }
  && admitsOptional(value["name"]) { property -> admitsName(property, json, exact) }
  && admitsOptional(value["count"]) { property -> admitsCount(property, json, exact) }
  && admitsOptional(value["total"]) { property -> admitsTotal(property, json, exact) }
  && admitsOptional(value["amount"]) { property -> admitsAmount(property, json, exact) }
  && admitsOptional(value["fraction"]) { property -> admitsFraction(property, json, exact) }
  && admitsOptional(value["truth"]) { property -> admitsTruth(property, json, exact) }
  && admitsOptional(value["moment"]) { property -> admitsMoment(property, json, exact) }
  && admitsOptional(value["day"]) { property -> admitsDay(property, json, exact) }
  && admitsOptional(value["key"]) { property -> admitsKey(property, json, exact) }
  && admitsOptional(value["maybeName"]) { property -> admitsMaybeName(property, json, exact) }
  && admitsOptional(value["id"]) { property -> admitsId(property, json, exact) }
  && admitsOptional(value["openColor"]) { property -> admitsOpenColor(property, json, exact) }
  && admitsOptional(value["payment"]) { property -> admitsPayment(property, json, exact) }
  && admitsOptional(value["animal"]) { property -> admitsAnimal(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "pet", "owner", "open", "counted", "empty", "labels", "pets", "rows", "blob", "color", "nully", "maybeColor", "level", "big", "ratio", "portion", "flag", "loose", "name", "count", "total", "amount", "fraction", "truth", "moment", "day", "key", "maybeName", "id", "openColor", "payment", "animal" -> true; else -> false } }
