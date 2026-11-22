package io.github.nomisrev.render.test.client.request.collection.element

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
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
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

public class Unions internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(body: List<Item>) {
      val response = __client.post("unions") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @Serializable(with = Item.Serializer::class)
    public sealed interface Item {
      @Serializable
      public data class A(
        public val a: String,
      ) : Item

      @Serializable
      public data class B(
        public val b: Long,
      ) : Item

      public object Serializer : KSerializer<Item> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.github.nomisrev.render.test.client.request.collection.element.Unions.Post.Item", PolymorphicKind.SEALED) {
          element("A", A.serializer().descriptor)
          element("B", B.serializer().descriptor)
        }

        override fun deserialize(decoder: Decoder): Item {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
            "a" in value -> when {
              admitsUnions_Post_Item_A(value, json, true) -> json.decodeCase("Unions.Post.Item", "A", A.serializer(), value)
              admitsUnions_Post_Item_B(value, json, true) -> json.decodeCase("Unions.Post.Item", "B", B.serializer(), value)
              admitsUnions_Post_Item_A(value, json, false) -> json.decodeCase("Unions.Post.Item", "A", A.serializer(), value)
              admitsUnions_Post_Item_B(value, json, false) -> json.decodeCase("Unions.Post.Item", "B", B.serializer(), value)
              else -> json.decodeCase("Unions.Post.Item", "A", A.serializer(), value)
            }
            "b" in value -> when {
              admitsUnions_Post_Item_B(value, json, true) -> json.decodeCase("Unions.Post.Item", "B", B.serializer(), value)
              admitsUnions_Post_Item_A(value, json, true) -> json.decodeCase("Unions.Post.Item", "A", A.serializer(), value)
              admitsUnions_Post_Item_B(value, json, false) -> json.decodeCase("Unions.Post.Item", "B", B.serializer(), value)
              admitsUnions_Post_Item_A(value, json, false) -> json.decodeCase("Unions.Post.Item", "A", A.serializer(), value)
              else -> json.decodeCase("Unions.Post.Item", "B", B.serializer(), value)
            }
            else -> throw UnionSerializationException(value, "expected one of the keys [a, b]")
          }
        }

        override fun serialize(encoder: Encoder, `value`: Item) {
          when(value) {
            is A -> encoder.encodeSerializableValue(A.serializer(), value)
            is B -> encoder.encodeSerializableValue(B.serializer(), value)
          }
        }
      }
    }
  }
}

internal fun admitsUnions_Post_Item_A(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["a"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "a" }

internal fun admitsUnions_Post_Item_B(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["b"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> key == "b" }
