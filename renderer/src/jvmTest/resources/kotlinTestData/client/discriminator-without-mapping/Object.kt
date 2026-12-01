package io.github.nomisrev.render.test.client.discriminator.without.mapping

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.Set
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonContentPolymorphicSerializer
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject

@Serializable(with = Object.Serializer::class)
public sealed interface Object {
  @SerialName("Default")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Default.Serializer::class)
  public data class Default(
    public val type: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val links: JsonElement? = null,
    public val additional: JsonObject? = null,
  ) : Object {
    public object Serializer : KSerializer<Default> {
      override val descriptor: SerialDescriptor = generatedSerializer().descriptor

      private val knownNames: Set<String> = setOf("type", "links")

      override fun serialize(encoder: Encoder, `value`: Default) {
        val json = (encoder as JsonEncoder).json
        val known = json.encodeToJsonElement(generatedSerializer(), value.copy(additional = null)) as JsonObject
        val content = mutableMapOf<String, JsonElement>()
        known.forEach {
          if (it.key != "additional") {
            content[it.key] = it.value
          }
        }
        value.additional?.forEach {
          require(it.key !in knownNames) {
            "Default.additional contains declared JSON property '" + it.key + "'"
          }
          content[it.key] = it.value
        }
        encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
      }

      override fun deserialize(decoder: Decoder): Default {
        val json = (decoder as JsonDecoder).json
        val element = decoder.decodeSerializableValue(JsonObject.serializer())
        val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
        val additional = JsonObject(element - knownNames).ifEmpty { null }
        return known.copy(additional = additional)
      }
    }
  }

  @SerialName("account")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Account.Serializer::class)
  public data class Account(
    public val type: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val links: JsonElement? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val username: String? = null,
    public val additional: JsonObject? = null,
  ) : Object {
    public object Serializer : KSerializer<Account> {
      override val descriptor: SerialDescriptor = generatedSerializer().descriptor

      private val knownNames: Set<String> = setOf("type", "links", "username")

      override fun serialize(encoder: Encoder, `value`: Account) {
        val json = (encoder as JsonEncoder).json
        val known = json.encodeToJsonElement(generatedSerializer(), value.copy(additional = null)) as JsonObject
        val content = mutableMapOf<String, JsonElement>()
        known.forEach {
          if (it.key != "additional") {
            content[it.key] = it.value
          }
        }
        value.additional?.forEach {
          require(it.key !in knownNames) {
            "Account.additional contains declared JSON property '" + it.key + "'"
          }
          content[it.key] = it.value
        }
        encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
      }

      override fun deserialize(decoder: Decoder): Account {
        val json = (decoder as JsonDecoder).json
        val element = decoder.decodeSerializableValue(JsonObject.serializer())
        val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
        val additional = JsonObject(element - knownNames).ifEmpty { null }
        return known.copy(additional = additional)
      }
    }
  }

  @SerialName("team")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Team.Serializer::class)
  public data class Team(
    public val type: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val links: JsonElement? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val username: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val members: Long? = null,
    public val additional: JsonObject? = null,
  ) : Object {
    public object Serializer : KSerializer<Team> {
      override val descriptor: SerialDescriptor = generatedSerializer().descriptor

      private val knownNames: Set<String> = setOf("type", "links", "username", "members")

      override fun serialize(encoder: Encoder, `value`: Team) {
        val json = (encoder as JsonEncoder).json
        val known = json.encodeToJsonElement(generatedSerializer(), value.copy(additional = null)) as JsonObject
        val content = mutableMapOf<String, JsonElement>()
        known.forEach {
          if (it.key != "additional") {
            content[it.key] = it.value
          }
        }
        value.additional?.forEach {
          require(it.key !in knownNames) {
            "Team.additional contains declared JSON property '" + it.key + "'"
          }
          content[it.key] = it.value
        }
        encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
      }

      override fun deserialize(decoder: Decoder): Team {
        val json = (decoder as JsonDecoder).json
        val element = decoder.decodeSerializableValue(JsonObject.serializer())
        val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
        val additional = JsonObject(element - knownNames).ifEmpty { null }
        return known.copy(additional = additional)
      }
    }
  }

  @SerialName("pipeline_selector")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = PipelineSelector.Serializer::class)
  public data class PipelineSelector(
    public val type: Type,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val links: JsonElement? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val pattern: String? = null,
    public val additional: JsonObject? = null,
  ) : Object {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("branches")
      Branches("branches"),
      @SerialName("tags")
      Tags("tags"),
      @SerialName("default")
      Default("default"),
      ;
    }

    public object Serializer : KSerializer<PipelineSelector> {
      override val descriptor: SerialDescriptor = generatedSerializer().descriptor

      private val knownNames: Set<String> = setOf("type", "links", "pattern")

      override fun serialize(encoder: Encoder, `value`: PipelineSelector) {
        val json = (encoder as JsonEncoder).json
        val known = json.encodeToJsonElement(generatedSerializer(), value.copy(additional = null)) as JsonObject
        val content = mutableMapOf<String, JsonElement>()
        known.forEach {
          if (it.key != "additional") {
            content[it.key] = it.value
          }
        }
        value.additional?.forEach {
          require(it.key !in knownNames) {
            "PipelineSelector.additional contains declared JSON property '" + it.key + "'"
          }
          content[it.key] = it.value
        }
        encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
      }

      override fun deserialize(decoder: Decoder): PipelineSelector {
        val json = (decoder as JsonDecoder).json
        val element = decoder.decodeSerializableValue(JsonObject.serializer())
        val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
        val additional = JsonObject(element - knownNames).ifEmpty { null }
        return known.copy(additional = additional)
      }
    }
  }

  public object Serializer : JsonContentPolymorphicSerializer<Object>(Object::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<Object> = when (element.discriminatorValue("type")) {
      "account" -> Account.serializer()
      "team" -> Team.serializer()
      "pipeline_selector" -> PipelineSelector.serializer()
      else -> Default.serializer()
    }
  }
}
