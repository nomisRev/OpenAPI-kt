package io.github.nomisrev.render.test.client.union.decision.pointer.reference

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class User(
  public val id: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val address: Address? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val prefs: Prefs? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val cat: Cat? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val dog: Dog? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val status: Status? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Address(
    public val street: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val zip: String? = null,
  )

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Cat(
    public val type: Type,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val name: String? = null,
  ) {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("cat")
      Cat("cat"),
      ;
    }
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Dog(
    public val type: Type,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val name: String? = null,
  ) {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("dog")
      Dog("dog"),
      ;
    }
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Prefs(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val theme: String? = null,
  )

  @Serializable
  public enum class Status(
    public val `value`: String,
  ) {
    @SerialName("on")
    On("on"),
    @SerialName("off")
    Off("off"),
    ;
  }
}

internal fun admitsUser_Address(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["street"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["zip"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "street", "zip" -> true; else -> false } }

internal fun admitsUser_Prefs(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["theme"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "theme" }
