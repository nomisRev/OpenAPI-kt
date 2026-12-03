package io.github.nomisrev.render.test.client.long.array.item.name

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.Long
import kotlin.OptIn
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Many internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): List<Item> {
      val response = __client.get("many") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Item(
      @SerialName("property_number_1")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber1: Long? = null,
      @SerialName("property_number_2")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber2: Long? = null,
      @SerialName("property_number_3")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber3: Long? = null,
      @SerialName("property_number_4")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber4: Long? = null,
      @SerialName("property_number_5")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber5: Long? = null,
      @SerialName("property_number_6")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber6: Long? = null,
      @SerialName("property_number_7")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber7: Long? = null,
      @SerialName("property_number_8")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber8: Long? = null,
      @SerialName("property_number_9")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber9: Long? = null,
      @SerialName("property_number_10")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber10: Long? = null,
      @SerialName("property_number_11")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber11: Long? = null,
      @SerialName("property_number_12")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber12: Long? = null,
      @SerialName("property_number_13")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber13: Long? = null,
      @SerialName("property_number_14")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber14: Long? = null,
      @SerialName("property_number_15")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber15: Long? = null,
      @SerialName("property_number_16")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber16: Long? = null,
      @SerialName("property_number_17")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber17: Long? = null,
      @SerialName("property_number_18")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber18: Long? = null,
      @SerialName("property_number_19")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber19: Long? = null,
      @SerialName("property_number_20")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber20: Long? = null,
      @SerialName("property_number_21")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber21: Long? = null,
      @SerialName("property_number_22")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber22: Long? = null,
      @SerialName("property_number_23")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber23: Long? = null,
      @SerialName("property_number_24")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber24: Long? = null,
      @SerialName("property_number_25")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber25: Long? = null,
      @SerialName("property_number_26")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber26: Long? = null,
      @SerialName("property_number_27")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber27: Long? = null,
      @SerialName("property_number_28")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber28: Long? = null,
      @SerialName("property_number_29")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber29: Long? = null,
      @SerialName("property_number_30")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val propertyNumber30: Long? = null,
    )
  }
}
