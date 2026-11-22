package io.openai.model

import kotlin.Boolean
import kotlin.Double
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class CreateFineTuningJobRequest(
  public val model: Model,
  @SerialName("training_file")
  public val trainingFile: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val hyperparameters: Hyperparameters? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val suffix: Optional<String> = Optional.Absent,
  @SerialName("validation_file")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val validationFile: Optional<String> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val integrations: Optional<List<Integrations>> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val seed: Optional<Long> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val method: FineTuneMethod? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val metadata: Optional<Metadata> = Optional.Absent,
) {
  /**
   * The hyperparameters used for the fine-tuning job.
   * This value is now deprecated in favor of `method`, and should be passed in under the `method` parameter.
   *
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Hyperparameters(
    @SerialName("batch_size")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val batchSize: BatchSize? = null,
    @SerialName("learning_rate_multiplier")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val learningRateMultiplier: LearningRateMultiplier? = null,
    @SerialName("n_epochs")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val nEpochs: NEpochs? = null,
  ) {
    /**
     * Number of examples in each batch. A larger batch size means that model parameters
     * are updated less frequently, but with lower variance.
     *
     */
    @Serializable(with = BatchSize.Serializer::class)
    public sealed interface BatchSize {
      @Serializable
      public enum class Auto(
        public val `value`: String,
      ) : BatchSize {
        @SerialName("auto")
        Auto("auto"),
        ;
      }

      @Serializable
      @JvmInline
      public value class CaseLong(
        public val `value`: Long,
      ) : BatchSize

      public object Serializer : KSerializer<BatchSize> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.openai.model.CreateFineTuningJobRequest.Hyperparameters.BatchSize", PolymorphicKind.SEALED) {
          element("Auto", Auto.serializer().descriptor)
          element("CaseLong", Long.serializer().descriptor)
        }

        override fun deserialize(decoder: Decoder): BatchSize {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value is JsonPrimitive && value.isString -> json.decodeCase("CreateFineTuningJobRequest.Hyperparameters.BatchSize", "Auto", Auto.serializer(), value)
            value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseLong(json.decodeCase("CreateFineTuningJobRequest.Hyperparameters.BatchSize", "CaseLong", Long.serializer(), value))
            else -> throw UnionSerializationException(value, "expected a string or a number")
          }
        }

        override fun serialize(encoder: Encoder, `value`: BatchSize) {
          when(value) {
            is Auto -> encoder.encodeSerializableValue(Auto.serializer(), value)
            is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
          }
        }
      }
    }

    /**
     * Scaling factor for the learning rate. A smaller learning rate may be useful to avoid
     * overfitting.
     *
     */
    @Serializable(with = LearningRateMultiplier.Serializer::class)
    public sealed interface LearningRateMultiplier {
      @Serializable
      public enum class Auto(
        public val `value`: String,
      ) : LearningRateMultiplier {
        @SerialName("auto")
        Auto("auto"),
        ;
      }

      @Serializable
      @JvmInline
      public value class CaseDouble(
        public val `value`: Double,
      ) : LearningRateMultiplier

      public object Serializer : KSerializer<LearningRateMultiplier> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.openai.model.CreateFineTuningJobRequest.Hyperparameters.LearningRateMultiplier", PolymorphicKind.SEALED) {
          element("Auto", Auto.serializer().descriptor)
          element("CaseDouble", Double.serializer().descriptor)
        }

        override fun deserialize(decoder: Decoder): LearningRateMultiplier {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value is JsonPrimitive && value.isString -> json.decodeCase("CreateFineTuningJobRequest.Hyperparameters.LearningRateMultiplier", "Auto", Auto.serializer(), value)
            value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseDouble(json.decodeCase("CreateFineTuningJobRequest.Hyperparameters.LearningRateMultiplier", "CaseDouble", Double.serializer(), value))
            else -> throw UnionSerializationException(value, "expected a string or a number")
          }
        }

        override fun serialize(encoder: Encoder, `value`: LearningRateMultiplier) {
          when(value) {
            is Auto -> encoder.encodeSerializableValue(Auto.serializer(), value)
            is CaseDouble -> encoder.encodeSerializableValue(Double.serializer(), value.value)
          }
        }
      }
    }

    /**
     * The number of epochs to train the model for. An epoch refers to one full cycle
     * through the training dataset.
     *
     */
    @Serializable(with = NEpochs.Serializer::class)
    public sealed interface NEpochs {
      @Serializable
      public enum class Auto(
        public val `value`: String,
      ) : NEpochs {
        @SerialName("auto")
        Auto("auto"),
        ;
      }

      @Serializable
      @JvmInline
      public value class CaseLong(
        public val `value`: Long,
      ) : NEpochs

      public object Serializer : KSerializer<NEpochs> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.openai.model.CreateFineTuningJobRequest.Hyperparameters.NEpochs", PolymorphicKind.SEALED) {
          element("Auto", Auto.serializer().descriptor)
          element("CaseLong", Long.serializer().descriptor)
        }

        override fun deserialize(decoder: Decoder): NEpochs {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value is JsonPrimitive && value.isString -> json.decodeCase("CreateFineTuningJobRequest.Hyperparameters.NEpochs", "Auto", Auto.serializer(), value)
            value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseLong(json.decodeCase("CreateFineTuningJobRequest.Hyperparameters.NEpochs", "CaseLong", Long.serializer(), value))
            else -> throw UnionSerializationException(value, "expected a string or a number")
          }
        }

        override fun serialize(encoder: Encoder, `value`: NEpochs) {
          when(value) {
            is Auto -> encoder.encodeSerializableValue(Auto.serializer(), value)
            is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
          }
        }
      }
    }
  }

  @Serializable
  public data class Integrations(
    public val type: Type,
    public val wandb: Wandb,
  ) {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("wandb")
      Wandb("wandb"),
      ;
    }

    /**
     * The settings for your integration with Weights and Biases. This payload specifies the project that
     * metrics will be sent to. Optionally, you can set an explicit display name for your run, add tags
     * to your run, and set a default entity (team, username, etc) to be associated with your run.
     *
     */
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Wandb(
      public val project: String,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val name: Optional<String> = Optional.Absent,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val entity: Optional<String> = Optional.Absent,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val tags: List<String>? = null,
    )
  }

  @Serializable(with = Model.Serializer::class)
  public sealed interface Model {
    public val `value`: String

    @Serializable
    @JvmInline
    public value class CaseString(
      override val `value`: String,
    ) : Model

    @Serializable
    public enum class Babbage002OrDavinci002OrGpt35TurboOrGpt4oMini(
      override val `value`: String,
    ) : Model {
      @SerialName("babbage-002")
      Babbage002("babbage-002"),
      @SerialName("davinci-002")
      Davinci002("davinci-002"),
      @SerialName("gpt-3.5-turbo")
      Gpt35Turbo("gpt-3.5-turbo"),
      @SerialName("gpt-4o-mini")
      Gpt4oMini("gpt-4o-mini"),
      ;
    }

    public object Serializer : KSerializer<Model> {
      override val descriptor: SerialDescriptor = String.serializer().descriptor

      override fun serialize(encoder: Encoder, `value`: Model) {
        when(value) {
          Babbage002OrDavinci002OrGpt35TurboOrGpt4oMini.Babbage002 -> encoder.encodeString("babbage-002")
          Babbage002OrDavinci002OrGpt35TurboOrGpt4oMini.Davinci002 -> encoder.encodeString("davinci-002")
          Babbage002OrDavinci002OrGpt35TurboOrGpt4oMini.Gpt35Turbo -> encoder.encodeString("gpt-3.5-turbo")
          Babbage002OrDavinci002OrGpt35TurboOrGpt4oMini.Gpt4oMini -> encoder.encodeString("gpt-4o-mini")
          is CaseString -> encoder.encodeString(value.value)
        }
      }

      override fun deserialize(decoder: Decoder): Model = when(val value = decoder.decodeString()) {
        "babbage-002" -> Babbage002OrDavinci002OrGpt35TurboOrGpt4oMini.Babbage002
        "davinci-002" -> Babbage002OrDavinci002OrGpt35TurboOrGpt4oMini.Davinci002
        "gpt-3.5-turbo" -> Babbage002OrDavinci002OrGpt35TurboOrGpt4oMini.Gpt35Turbo
        "gpt-4o-mini" -> Babbage002OrDavinci002OrGpt35TurboOrGpt4oMini.Gpt4oMini
        else -> CaseString(value)
      }
    }
  }
}

internal fun admitsCreateFineTuningJobRequest_Model_Babbage002OrDavinci002OrGpt35TurboOrGpt4oMini(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, CreateFineTuningJobRequest.Model.Babbage002OrDavinci002OrGpt35TurboOrGpt4oMini.serializer().descriptor)
