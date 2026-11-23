package io.github.nomisrev.render.test.client.nested.type.names

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Classification(
  @SerialName("${'$'}template")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val template: Template? = null,
) {
  @Serializable
  public enum class Template(
    public val `value`: String,
  ) {
    @SerialName("securityClassification")
    SecurityClassification("securityClassification"),
    @SerialName("other")
    Other("other"),
    ;
  }
}
