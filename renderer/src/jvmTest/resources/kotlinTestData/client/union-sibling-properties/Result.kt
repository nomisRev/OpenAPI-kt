package io.github.nomisrev.render.test.client.union.sibling.properties

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable(with = Result.Serializer::class)
public sealed interface Result {
  public val issue: String

  public val fixed: Boolean?

  public val detail: Detail?

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class ForProjects(
    override val issue: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val fixed: Boolean? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val detail: Detail? = null,
    public val projects: List<String>,
  ) : Result

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class ForProject(
    override val issue: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val fixed: Boolean? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val detail: Detail? = null,
    public val project: String,
  ) : Result

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Detail(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val url: String? = null,
  )

  public object Serializer : KSerializer<Result> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.sibling.properties.Result", PolymorphicKind.SEALED) {
      element("ForProjects", ForProjects.serializer().descriptor)
      element("ForProject", ForProject.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Result {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "projects" in value -> when {
          admitsResult_ForProjects(value, json, true) -> json.decodeCase("Result", "ForProjects", ForProjects.serializer(), value)
          admitsResult_ForProject(value, json, true) -> json.decodeCase("Result", "ForProject", ForProject.serializer(), value)
          admitsResult_ForProjects(value, json, false) -> json.decodeCase("Result", "ForProjects", ForProjects.serializer(), value)
          admitsResult_ForProject(value, json, false) -> json.decodeCase("Result", "ForProject", ForProject.serializer(), value)
          else -> json.decodeCase("Result", "ForProjects", ForProjects.serializer(), value)
        }
        "project" in value -> when {
          admitsResult_ForProject(value, json, true) -> json.decodeCase("Result", "ForProject", ForProject.serializer(), value)
          admitsResult_ForProjects(value, json, true) -> json.decodeCase("Result", "ForProjects", ForProjects.serializer(), value)
          admitsResult_ForProject(value, json, false) -> json.decodeCase("Result", "ForProject", ForProject.serializer(), value)
          admitsResult_ForProjects(value, json, false) -> json.decodeCase("Result", "ForProjects", ForProjects.serializer(), value)
          else -> json.decodeCase("Result", "ForProject", ForProject.serializer(), value)
        }
        else -> throw UnionSerializationException(value, "expected one of the keys [projects, project]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Result) {
      when(value) {
        is ForProjects -> encoder.encodeSerializableValue(ForProjects.serializer(), value)
        is ForProject -> encoder.encodeSerializableValue(ForProject.serializer(), value)
      }
    }
  }
}

internal fun admitsResult_ForProjects(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["issue"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["fixed"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["detail"]) { property -> admitsResult_Detail(property, json, exact) }
  && admitsRequired(value["projects"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "issue", "fixed", "detail", "projects" -> true; else -> false } }

internal fun admitsResult_ForProject(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["issue"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["fixed"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["detail"]) { property -> admitsResult_Detail(property, json, exact) }
  && admitsRequired(value["project"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "issue", "fixed", "detail", "project" -> true; else -> false } }

internal fun admitsResult_Detail(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "url" }
