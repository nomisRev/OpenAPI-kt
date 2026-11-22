package io.github.nomisrev.render.test.client.union.decision.asked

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
public data class Asked(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val stage: Stage? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val problem: Problem? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val trouble: Trouble? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val reading: Reading? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val rows: Rows? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val lists: Lists? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val event: Event? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val chain: Chain? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val deep: Deep? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val bag: Bag? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val precision: Precision? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val stamp: Stamp? = null,
)

internal fun admitsAsked(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["stage"]) { property -> admitsStage(property, json, exact) }
  && admitsOptional(value["problem"]) { property -> admitsProblem(property, json, exact) }
  && admitsOptional(value["trouble"]) { property -> admitsTrouble(property, json, exact) }
  && admitsOptional(value["reading"]) { property -> admitsReading(property, json, exact) }
  && admitsOptional(value["rows"]) { property -> admitsRows(property, json, exact) }
  && admitsOptional(value["lists"]) { property -> admitsLists(property, json, exact) }
  && admitsOptional(value["event"]) { property -> admitsEvent(property, json, exact) }
  && admitsOptional(value["chain"]) { property -> admitsChain(property, json, exact) }
  && admitsOptional(value["deep"]) { property -> admitsDeep(property, json, exact) }
  && admitsOptional(value["bag"]) { property -> admitsBag(property, json, exact) }
  && admitsOptional(value["precision"]) { property -> admitsPrecision(property, json, exact) }
  && admitsOptional(value["stamp"]) { property -> admitsStamp(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "stage", "problem", "trouble", "reading", "rows", "lists", "event", "chain", "deep", "bag", "precision", "stamp" -> true; else -> false } }
