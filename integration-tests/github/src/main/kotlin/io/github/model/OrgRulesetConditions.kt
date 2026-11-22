package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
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

/**
 * Conditions for an organization ruleset.
 * The branch and tag rulesets conditions object should contain both `repository_name` and `ref_name` properties, or both `repository_id` and `ref_name` properties, or both `repository_property` and `ref_name` properties.
 * The push rulesets conditions object does not require the `ref_name` property.
 * For repository policy rulesets, the conditions object should only contain the `repository_name`, the `repository_id`, or the `repository_property`.
 */
@Serializable(with = OrgRulesetConditions.Serializer::class)
public sealed interface OrgRulesetConditions {
  /**
   * Parameters for a repository ruleset ref name condition
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class RepositoryNameAndRefName(
    @SerialName("ref_name")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val refName: RefName? = null,
    @SerialName("repository_name")
    public val repositoryName: RepositoryName,
  ) : OrgRulesetConditions {
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class RefName(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val include: List<String>? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val exclude: List<String>? = null,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class RepositoryName(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val include: List<String>? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val exclude: List<String>? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val `protected`: Boolean? = null,
    )
  }

  /**
   * Parameters for a repository ruleset ref name condition
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class RepositoryIdAndRefName(
    @SerialName("ref_name")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val refName: RefName? = null,
    @SerialName("repository_id")
    public val repositoryId: RepositoryId,
  ) : OrgRulesetConditions {
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class RefName(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val include: List<String>? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val exclude: List<String>? = null,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class RepositoryId(
      @SerialName("repository_ids")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val repositoryIds: List<Long>? = null,
    )
  }

  /**
   * Parameters for a repository ruleset ref name condition
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class RepositoryPropertyAndRefName(
    @SerialName("ref_name")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val refName: RefName? = null,
    @SerialName("repository_property")
    public val repositoryProperty: RepositoryProperty,
  ) : OrgRulesetConditions {
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class RefName(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val include: List<String>? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val exclude: List<String>? = null,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class RepositoryProperty(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val include: List<RepositoryRulesetConditionsRepositoryPropertySpec>? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val exclude: List<RepositoryRulesetConditionsRepositoryPropertySpec>? = null,
    )
  }

  public object Serializer : KSerializer<OrgRulesetConditions> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.model.OrgRulesetConditions", PolymorphicKind.SEALED) {
      element("RepositoryNameAndRefName", RepositoryNameAndRefName.serializer().descriptor)
      element("RepositoryIdAndRefName", RepositoryIdAndRefName.serializer().descriptor)
      element("RepositoryPropertyAndRefName", RepositoryPropertyAndRefName.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): OrgRulesetConditions {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      fun admitted(exact: Boolean): OrgRulesetConditions? = when {
        admitsOrgRulesetConditions_RepositoryNameAndRefName(value, json, exact) -> json.decodeCase("OrgRulesetConditions", "RepositoryNameAndRefName", RepositoryNameAndRefName.serializer(), value)
        admitsOrgRulesetConditions_RepositoryIdAndRefName(value, json, exact) -> json.decodeCase("OrgRulesetConditions", "RepositoryIdAndRefName", RepositoryIdAndRefName.serializer(), value)
        admitsOrgRulesetConditions_RepositoryPropertyAndRefName(value, json, exact) -> json.decodeCase("OrgRulesetConditions", "RepositoryPropertyAndRefName", RepositoryPropertyAndRefName.serializer(), value)
        else -> null
      }
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "repository_name" in value -> when {
          admitsOrgRulesetConditions_RepositoryNameAndRefName(value, json, true) -> json.decodeCase("OrgRulesetConditions", "RepositoryNameAndRefName", RepositoryNameAndRefName.serializer(), value)
          else -> admitted(true) ?: when {
            admitsOrgRulesetConditions_RepositoryNameAndRefName(value, json, false) -> json.decodeCase("OrgRulesetConditions", "RepositoryNameAndRefName", RepositoryNameAndRefName.serializer(), value)
            else -> admitted(false) ?: json.decodeCase("OrgRulesetConditions", "RepositoryNameAndRefName", RepositoryNameAndRefName.serializer(), value)
          }
        }
        "repository_id" in value -> when {
          admitsOrgRulesetConditions_RepositoryIdAndRefName(value, json, true) -> json.decodeCase("OrgRulesetConditions", "RepositoryIdAndRefName", RepositoryIdAndRefName.serializer(), value)
          else -> admitted(true) ?: when {
            admitsOrgRulesetConditions_RepositoryIdAndRefName(value, json, false) -> json.decodeCase("OrgRulesetConditions", "RepositoryIdAndRefName", RepositoryIdAndRefName.serializer(), value)
            else -> admitted(false) ?: json.decodeCase("OrgRulesetConditions", "RepositoryIdAndRefName", RepositoryIdAndRefName.serializer(), value)
          }
        }
        "repository_property" in value -> when {
          admitsOrgRulesetConditions_RepositoryPropertyAndRefName(value, json, true) -> json.decodeCase("OrgRulesetConditions", "RepositoryPropertyAndRefName", RepositoryPropertyAndRefName.serializer(), value)
          else -> admitted(true) ?: when {
            admitsOrgRulesetConditions_RepositoryPropertyAndRefName(value, json, false) -> json.decodeCase("OrgRulesetConditions", "RepositoryPropertyAndRefName", RepositoryPropertyAndRefName.serializer(), value)
            else -> admitted(false) ?: json.decodeCase("OrgRulesetConditions", "RepositoryPropertyAndRefName", RepositoryPropertyAndRefName.serializer(), value)
          }
        }
        else -> throw UnionSerializationException(value, "expected one of the keys [repository_name, repository_id, repository_property]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: OrgRulesetConditions) {
      when(value) {
        is RepositoryNameAndRefName -> encoder.encodeSerializableValue(RepositoryNameAndRefName.serializer(), value)
        is RepositoryIdAndRefName -> encoder.encodeSerializableValue(RepositoryIdAndRefName.serializer(), value)
        is RepositoryPropertyAndRefName -> encoder.encodeSerializableValue(RepositoryPropertyAndRefName.serializer(), value)
      }
    }
  }
}

internal fun admitsOrgRulesetConditions(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  fun anyAdmits(): Boolean = admitsOrgRulesetConditions_RepositoryNameAndRefName(value, json, exact) || admitsOrgRulesetConditions_RepositoryIdAndRefName(value, json, exact) || admitsOrgRulesetConditions_RepositoryPropertyAndRefName(value, json, exact)
  return when {
    value !is JsonObject -> false
    "repository_name" in value -> when {
      admitsOrgRulesetConditions_RepositoryNameAndRefName(value, json, exact) -> true
      else -> anyAdmits()
    }
    "repository_id" in value -> when {
      admitsOrgRulesetConditions_RepositoryIdAndRefName(value, json, exact) -> true
      else -> anyAdmits()
    }
    "repository_property" in value -> when {
      admitsOrgRulesetConditions_RepositoryPropertyAndRefName(value, json, exact) -> true
      else -> anyAdmits()
    }
    else -> false
  }
}

internal fun admitsOrgRulesetConditions_RepositoryNameAndRefName(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["ref_name"]) { property -> admitsOrgRulesetConditions_RepositoryNameAndRefName_RefName(property, json, exact) }
  && admitsRequired(value["repository_name"]) { property -> admitsOrgRulesetConditions_RepositoryNameAndRefName_RepositoryName(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "ref_name", "repository_name" -> true; else -> false } }

internal fun admitsOrgRulesetConditions_RepositoryNameAndRefName_RefName(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["include"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["exclude"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "include", "exclude" -> true; else -> false } }

internal fun admitsOrgRulesetConditions_RepositoryNameAndRefName_RepositoryName(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["include"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["exclude"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["protected"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "include", "exclude", "protected" -> true; else -> false } }

internal fun admitsOrgRulesetConditions_RepositoryIdAndRefName(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["ref_name"]) { property -> admitsOrgRulesetConditions_RepositoryIdAndRefName_RefName(property, json, exact) }
  && admitsRequired(value["repository_id"]) { property -> admitsOrgRulesetConditions_RepositoryIdAndRefName_RepositoryId(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "ref_name", "repository_id" -> true; else -> false } }

internal fun admitsOrgRulesetConditions_RepositoryIdAndRefName_RefName(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["include"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["exclude"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "include", "exclude" -> true; else -> false } }

internal fun admitsOrgRulesetConditions_RepositoryIdAndRefName_RepositoryId(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["repository_ids"]) { property -> (property as? JsonArray)?.all { item -> admitsLong(item, exact) } == true }
  && admitsKeys(value, json) { key -> key == "repository_ids" }

internal fun admitsOrgRulesetConditions_RepositoryPropertyAndRefName(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["ref_name"]) { property -> admitsOrgRulesetConditions_RepositoryPropertyAndRefName_RefName(property, json, exact) }
  && admitsRequired(value["repository_property"]) { property -> admitsOrgRulesetConditions_RepositoryPropertyAndRefName_RepositoryProperty(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "ref_name", "repository_property" -> true; else -> false } }

internal fun admitsOrgRulesetConditions_RepositoryPropertyAndRefName_RefName(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["include"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["exclude"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "include", "exclude" -> true; else -> false } }

internal fun admitsOrgRulesetConditions_RepositoryPropertyAndRefName_RepositoryProperty(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["include"]) { property -> (property as? JsonArray)?.all { item -> admitsRepositoryRulesetConditionsRepositoryPropertySpec(item, json, exact) } == true }
  && admitsOptional(value["exclude"]) { property -> (property as? JsonArray)?.all { item -> admitsRepositoryRulesetConditionsRepositoryPropertySpec(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "include", "exclude" -> true; else -> false } }
