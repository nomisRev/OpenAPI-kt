package io.github.nomisrev.render.test.client.overloaded.union.body

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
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

public class Query internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(body: SMS) {
      val response = __client.post("query") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
    }

    public suspend operator fun invoke(body: MMS) {
      val response = __client.post("query") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
    }

    @Serializable
    public data class SMS(
      public val a: String,
    )

    @Serializable(with = MMS.Serializer::class)
    public sealed interface MMS {
      @Serializable
      public data class B(
        public val b: String,
      ) : MMS

      @Serializable
      public data class C(
        public val c: String,
      ) : MMS

      public object Serializer : KSerializer<MMS> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.github.nomisrev.render.test.client.overloaded.union.body.Query.Post.MMS", PolymorphicKind.SEALED) {
          element("B", B.serializer().descriptor)
          element("C", C.serializer().descriptor)
        }

        override fun deserialize(decoder: Decoder): MMS {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
            "b" in value -> when {
              admitsQuery_Post_MMS_B(value, json, true) -> json.decodeCase("Query.Post.MMS", "B", B.serializer(), value)
              admitsQuery_Post_MMS_C(value, json, true) -> json.decodeCase("Query.Post.MMS", "C", C.serializer(), value)
              admitsQuery_Post_MMS_B(value, json, false) -> json.decodeCase("Query.Post.MMS", "B", B.serializer(), value)
              admitsQuery_Post_MMS_C(value, json, false) -> json.decodeCase("Query.Post.MMS", "C", C.serializer(), value)
              else -> json.decodeCase("Query.Post.MMS", "B", B.serializer(), value)
            }
            "c" in value -> when {
              admitsQuery_Post_MMS_C(value, json, true) -> json.decodeCase("Query.Post.MMS", "C", C.serializer(), value)
              admitsQuery_Post_MMS_B(value, json, true) -> json.decodeCase("Query.Post.MMS", "B", B.serializer(), value)
              admitsQuery_Post_MMS_C(value, json, false) -> json.decodeCase("Query.Post.MMS", "C", C.serializer(), value)
              admitsQuery_Post_MMS_B(value, json, false) -> json.decodeCase("Query.Post.MMS", "B", B.serializer(), value)
              else -> json.decodeCase("Query.Post.MMS", "C", C.serializer(), value)
            }
            else -> throw UnionSerializationException(value, "expected one of the keys [b, c]")
          }
        }

        override fun serialize(encoder: Encoder, `value`: MMS) {
          when(value) {
            is B -> encoder.encodeSerializableValue(B.serializer(), value)
            is C -> encoder.encodeSerializableValue(C.serializer(), value)
          }
        }
      }
    }
  }
}

internal fun admitsQuery_Post_SMS(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["a"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "a" }

internal fun admitsQuery_Post_MMS(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value !is JsonObject -> false
  "b" in value -> when {
    admitsQuery_Post_MMS_B(value, json, exact) -> true
    admitsQuery_Post_MMS_C(value, json, exact) -> true
    else -> false
  }
  "c" in value -> when {
    admitsQuery_Post_MMS_C(value, json, exact) -> true
    admitsQuery_Post_MMS_B(value, json, exact) -> true
    else -> false
  }
  else -> false
}

internal fun admitsQuery_Post_MMS_B(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["b"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "b" }

internal fun admitsQuery_Post_MMS_C(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["c"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "c" }
