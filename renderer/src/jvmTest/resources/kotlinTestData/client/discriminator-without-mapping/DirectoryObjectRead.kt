package io.github.nomisrev.render.test.client.discriminator.without.mapping

import kotlin.Boolean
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

@Serializable(with = DirectoryObjectRead.Serializer::class)
public sealed interface DirectoryObjectRead {
  public val objectId: String?

  public val deletionTimestamp: String?

  @SerialName("Default")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Default.Serializer::class)
  public data class Default(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val objectId: String? = null,
    public val objectType: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val deletionTimestamp: String? = null,
    public val additional: JsonObject? = null,
  ) : DirectoryObjectRead {
    public object Serializer : KSerializer<Default> {
      override val descriptor: SerialDescriptor = generatedSerializer().descriptor

      private val knownNames: Set<String> = setOf("objectId", "objectType", "deletionTimestamp")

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

  @SerialName("User")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = User.Serializer::class)
  public data class User(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val objectId: String? = null,
    public val objectType: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val deletionTimestamp: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val mail: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val displayName: String? = null,
    public val additional: JsonObject? = null,
  ) : DirectoryObjectRead {
    public object Serializer : KSerializer<User> {
      override val descriptor: SerialDescriptor = generatedSerializer().descriptor

      private val knownNames: Set<String> =
          setOf("objectId", "objectType", "deletionTimestamp", "mail", "displayName")

      override fun serialize(encoder: Encoder, `value`: User) {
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
            "User.additional contains declared JSON property '" + it.key + "'"
          }
          content[it.key] = it.value
        }
        encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
      }

      override fun deserialize(decoder: Decoder): User {
        val json = (decoder as JsonDecoder).json
        val element = decoder.decodeSerializableValue(JsonObject.serializer())
        val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
        val additional = JsonObject(element - knownNames).ifEmpty { null }
        return known.copy(additional = additional)
      }
    }
  }

  @SerialName("Group")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = ADGroup.Serializer::class)
  public data class ADGroup(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val objectId: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val deletionTimestamp: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val displayName: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val mailEnabled: Boolean? = null,
    public val additional: JsonObject? = null,
  ) : DirectoryObjectRead {
    public object AdditionalPropertiesSerializer : KSerializer<ADGroup> {
      override val descriptor: SerialDescriptor = generatedSerializer().descriptor

      private val knownNames: Set<String> =
          setOf("objectId", "deletionTimestamp", "displayName", "mailEnabled")

      override fun serialize(encoder: Encoder, `value`: ADGroup) {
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
            "ADGroup.additional contains declared JSON property '" + it.key + "'"
          }
          content[it.key] = it.value
        }
        encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
      }

      override fun deserialize(decoder: Decoder): ADGroup {
        val json = (decoder as JsonDecoder).json
        val element = decoder.decodeSerializableValue(JsonObject.serializer())
        val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
        val additional = JsonObject(element - knownNames).ifEmpty { null }
        return known.copy(additional = additional)
      }
    }

    public object Serializer : TaggedCaseSerializer<ADGroup>(AdditionalPropertiesSerializer, "objectType", "Group")
  }

  @SerialName("App")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Application.Serializer::class)
  public data class Application(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val objectId: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val deletionTimestamp: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val appId: String? = null,
    public val additional: JsonObject? = null,
  ) : DirectoryObjectRead {
    public object AdditionalPropertiesSerializer : KSerializer<Application> {
      override val descriptor: SerialDescriptor = generatedSerializer().descriptor

      private val knownNames: Set<String> = setOf("objectId", "deletionTimestamp", "appId")

      override fun serialize(encoder: Encoder, `value`: Application) {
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
            "Application.additional contains declared JSON property '" + it.key + "'"
          }
          content[it.key] = it.value
        }
        encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
      }

      override fun deserialize(decoder: Decoder): Application {
        val json = (decoder as JsonDecoder).json
        val element = decoder.decodeSerializableValue(JsonObject.serializer())
        val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
        val additional = JsonObject(element - knownNames).ifEmpty { null }
        return known.copy(additional = additional)
      }
    }

    public object Serializer : TaggedCaseSerializer<Application>(AdditionalPropertiesSerializer, "objectType", "App")
  }

  public object Serializer : JsonContentPolymorphicSerializer<DirectoryObjectRead>(DirectoryObjectRead::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<DirectoryObjectRead> = when (element.discriminatorValue("objectType")) {
      "Group" -> ADGroup.serializer()
      "App" -> Application.serializer()
      "User" -> User.serializer()
      else -> Default.serializer()
    }
  }
}
