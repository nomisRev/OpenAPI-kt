package io.github.nomisrev.render.test.client.discriminator.without.mapping

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonContentPolymorphicSerializer
import kotlinx.serialization.json.JsonElement

@Serializable(with = Report.Serializer::class)
public sealed interface Report {
  public val accountId: String

  @SerialName("Default")
  @Serializable
  public data class Default(
    public val product: Product,
    @SerialName("account_id")
    override val accountId: String,
  ) : Report

  @SerialName("SmsReport")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = SmsReport.Serializer::class)
  public data class SmsReport(
    @SerialName("account_id")
    override val accountId: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val direction: String? = null,
  ) : Report {
    public object Serializer : TaggedCaseSerializer<SmsReport>(SmsReport.generatedSerializer(), "product", "SmsReport")
  }

  @SerialName("VoiceReport")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = VoiceReport.Serializer::class)
  public data class VoiceReport(
    @SerialName("account_id")
    override val accountId: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val callDuration: Long? = null,
  ) : Report {
    public object Serializer : TaggedCaseSerializer<VoiceReport>(VoiceReport.generatedSerializer(), "product", "VoiceReport")
  }

  public object Serializer : JsonContentPolymorphicSerializer<Report>(Report::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<Report> = when (element.discriminatorValue("product")) {
      "SmsReport" -> SmsReport.serializer()
      "VoiceReport" -> VoiceReport.serializer()
      else -> Default.serializer()
    }
  }
}
