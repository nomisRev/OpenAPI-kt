package io.github.nomisrev.render.test.client.union.admits.pointer.reference

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
import kotlinx.serialization.EncodeDefault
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

public class Pick internal constructor(
  private val __client: HttpClient,
) {
  public val component: Component = Component(__client)

  public val definition: Definition = Definition(__client)

  public val single: Single = Single(__client)

  public val response: Response = Response(__client)

  public val part: Part = Part(__client)

  public val item: Item = Item(__client)

  public val argument: Argument = Argument(__client)

  public val copy: Copy = Copy(__client)

  public class Component internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/component") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @Serializable
        @JvmInline
        public value class CaseAddress(
          public val `value`: User.Address,
        ) : Response

        @Serializable
        public data class Held(
          public val held: User.Address,
        ) : Response

        @Serializable
        public data class Other(
          public val other: String,
        ) : Response

        public object Serializer : KSerializer<Response> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.union.admits.pointer.reference.Pick.Component.Get.Response", PolymorphicKind.SEALED) {
            element("CaseAddress", User.Address.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            fun admitted(exact: Boolean): Response? = when {
              admitsUser_Address(value, json, exact) -> CaseAddress(json.decodeCase("Pick.Component.Get.Response", "CaseAddress", User.Address.serializer(), value))
              admitsPick_Component_Get_Response_Held(value, json, exact) -> json.decodeCase("Pick.Component.Get.Response", "Held", Held.serializer(), value)
              admitsPick_Component_Get_Response_Other(value, json, exact) -> json.decodeCase("Pick.Component.Get.Response", "Other", Other.serializer(), value)
              else -> null
            }
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "street" in value -> when {
                admitsUser_Address(value, json, true) -> CaseAddress(json.decodeCase("Pick.Component.Get.Response", "CaseAddress", User.Address.serializer(), value))
                else -> admitted(true) ?: when {
                  admitsUser_Address(value, json, false) -> CaseAddress(json.decodeCase("Pick.Component.Get.Response", "CaseAddress", User.Address.serializer(), value))
                  else -> admitted(false) ?: CaseAddress(json.decodeCase("Pick.Component.Get.Response", "CaseAddress", User.Address.serializer(), value))
                }
              }
              "held" in value -> when {
                admitsPick_Component_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Component.Get.Response", "Held", Held.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Component_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Component.Get.Response", "Held", Held.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Component.Get.Response", "Held", Held.serializer(), value)
                }
              }
              "other" in value -> when {
                admitsPick_Component_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Component.Get.Response", "Other", Other.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Component_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Component.Get.Response", "Other", Other.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Component.Get.Response", "Other", Other.serializer(), value)
                }
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [street, held, other]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CaseAddress -> encoder.encodeSerializableValue(User.Address.serializer(), value.value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }

  public class Definition internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/definition") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @Serializable
        @JvmInline
        public value class CaseAddress(
          public val `value`: Customer.Address,
        ) : Response

        @Serializable
        public data class Held(
          public val held: Customer.Address,
        ) : Response

        @Serializable
        public data class Other(
          public val other: String,
        ) : Response

        public object Serializer : KSerializer<Response> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.union.admits.pointer.reference.Pick.Definition.Get.Response", PolymorphicKind.SEALED) {
            element("CaseAddress", Customer.Address.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            fun admitted(exact: Boolean): Response? = when {
              admitsCustomer_Address(value, json, exact) -> CaseAddress(json.decodeCase("Pick.Definition.Get.Response", "CaseAddress", Customer.Address.serializer(), value))
              admitsPick_Definition_Get_Response_Held(value, json, exact) -> json.decodeCase("Pick.Definition.Get.Response", "Held", Held.serializer(), value)
              admitsPick_Definition_Get_Response_Other(value, json, exact) -> json.decodeCase("Pick.Definition.Get.Response", "Other", Other.serializer(), value)
              else -> null
            }
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "city" in value -> when {
                admitsCustomer_Address(value, json, true) -> CaseAddress(json.decodeCase("Pick.Definition.Get.Response", "CaseAddress", Customer.Address.serializer(), value))
                else -> admitted(true) ?: when {
                  admitsCustomer_Address(value, json, false) -> CaseAddress(json.decodeCase("Pick.Definition.Get.Response", "CaseAddress", Customer.Address.serializer(), value))
                  else -> admitted(false) ?: CaseAddress(json.decodeCase("Pick.Definition.Get.Response", "CaseAddress", Customer.Address.serializer(), value))
                }
              }
              "held" in value -> when {
                admitsPick_Definition_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Definition.Get.Response", "Held", Held.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Definition_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Definition.Get.Response", "Held", Held.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Definition.Get.Response", "Held", Held.serializer(), value)
                }
              }
              "other" in value -> when {
                admitsPick_Definition_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Definition.Get.Response", "Other", Other.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Definition_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Definition.Get.Response", "Other", Other.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Definition.Get.Response", "Other", Other.serializer(), value)
                }
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [city, held, other]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CaseAddress -> encoder.encodeSerializableValue(Customer.Address.serializer(), value.value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }

  public class Single internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/single") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @Serializable
        @JvmInline
        public value class CaseResponse(
          public val `value`: Projects.Get.Response,
        ) : Response

        @Serializable
        public data class Held(
          public val held: Projects.Get.Response,
        ) : Response

        @Serializable
        public data class Other(
          public val other: String,
        ) : Response

        public object Serializer : KSerializer<Response> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.union.admits.pointer.reference.Pick.Single.Get.Response", PolymorphicKind.SEALED) {
            element("CaseResponse", Projects.Get.Response.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            fun admitted(exact: Boolean): Response? = when {
              admitsProjects_Get_Response(value, json, exact) -> CaseResponse(json.decodeCase("Pick.Single.Get.Response", "CaseResponse", Projects.Get.Response.serializer(), value))
              admitsPick_Single_Get_Response_Held(value, json, exact) -> json.decodeCase("Pick.Single.Get.Response", "Held", Held.serializer(), value)
              admitsPick_Single_Get_Response_Other(value, json, exact) -> json.decodeCase("Pick.Single.Get.Response", "Other", Other.serializer(), value)
              else -> null
            }
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "title" in value -> when {
                admitsProjects_Get_Response(value, json, true) -> CaseResponse(json.decodeCase("Pick.Single.Get.Response", "CaseResponse", Projects.Get.Response.serializer(), value))
                else -> admitted(true) ?: when {
                  admitsProjects_Get_Response(value, json, false) -> CaseResponse(json.decodeCase("Pick.Single.Get.Response", "CaseResponse", Projects.Get.Response.serializer(), value))
                  else -> admitted(false) ?: CaseResponse(json.decodeCase("Pick.Single.Get.Response", "CaseResponse", Projects.Get.Response.serializer(), value))
                }
              }
              "held" in value -> when {
                admitsPick_Single_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Single.Get.Response", "Held", Held.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Single_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Single.Get.Response", "Held", Held.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Single.Get.Response", "Held", Held.serializer(), value)
                }
              }
              "other" in value -> when {
                admitsPick_Single_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Single.Get.Response", "Other", Other.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Single_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Single.Get.Response", "Other", Other.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Single.Get.Response", "Other", Other.serializer(), value)
                }
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [title, held, other]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CaseResponse -> encoder.encodeSerializableValue(Projects.Get.Response.serializer(), value.value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }

  public class Response internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/response") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @Serializable
        @JvmInline
        public value class CaseCreatedBody(
          public val `value`: Orders.Post.Response.CreatedBody,
        ) : Response

        @Serializable
        public data class Held(
          public val held: Orders.Post.Response.CreatedBody,
        ) : Response

        @Serializable
        public data class Other(
          public val other: String,
        ) : Response

        public object Serializer : KSerializer<Response> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.union.admits.pointer.reference.Pick.Response.Get.Response", PolymorphicKind.SEALED) {
            element("CaseCreatedBody", Orders.Post.Response.CreatedBody.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            fun admitted(exact: Boolean): Response? = when {
              admitsOrders_Post_Response_CreatedBody(value, json, exact) -> CaseCreatedBody(json.decodeCase("Pick.Response.Get.Response", "CaseCreatedBody", Orders.Post.Response.CreatedBody.serializer(), value))
              admitsPick_Response_Get_Response_Held(value, json, exact) -> json.decodeCase("Pick.Response.Get.Response", "Held", Held.serializer(), value)
              admitsPick_Response_Get_Response_Other(value, json, exact) -> json.decodeCase("Pick.Response.Get.Response", "Other", Other.serializer(), value)
              else -> null
            }
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "id" in value -> when {
                admitsOrders_Post_Response_CreatedBody(value, json, true) -> CaseCreatedBody(json.decodeCase("Pick.Response.Get.Response", "CaseCreatedBody", Orders.Post.Response.CreatedBody.serializer(), value))
                else -> admitted(true) ?: when {
                  admitsOrders_Post_Response_CreatedBody(value, json, false) -> CaseCreatedBody(json.decodeCase("Pick.Response.Get.Response", "CaseCreatedBody", Orders.Post.Response.CreatedBody.serializer(), value))
                  else -> admitted(false) ?: CaseCreatedBody(json.decodeCase("Pick.Response.Get.Response", "CaseCreatedBody", Orders.Post.Response.CreatedBody.serializer(), value))
                }
              }
              "held" in value -> when {
                admitsPick_Response_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Response.Get.Response", "Held", Held.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Response_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Response.Get.Response", "Held", Held.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Response.Get.Response", "Held", Held.serializer(), value)
                }
              }
              "other" in value -> when {
                admitsPick_Response_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Response.Get.Response", "Other", Other.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Response_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Response.Get.Response", "Other", Other.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Response.Get.Response", "Other", Other.serializer(), value)
                }
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [id, held, other]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CaseCreatedBody -> encoder.encodeSerializableValue(Orders.Post.Response.CreatedBody.serializer(), value.value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }

  public class Part internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/part") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @Serializable
        @JvmInline
        public value class CaseConsignee(
          public val `value`: Orders.Post.Response.CreatedBody.Consignee,
        ) : Response

        @Serializable
        public data class Held(
          public val held: Orders.Post.Response.CreatedBody.Consignee,
        ) : Response

        @Serializable
        public data class Other(
          public val other: String,
        ) : Response

        public object Serializer : KSerializer<Response> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.union.admits.pointer.reference.Pick.Part.Get.Response", PolymorphicKind.SEALED) {
            element("CaseConsignee", Orders.Post.Response.CreatedBody.Consignee.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            fun admitted(exact: Boolean): Response? = when {
              admitsOrders_Post_Response_CreatedBody_Consignee(value, json, exact) -> CaseConsignee(json.decodeCase("Pick.Part.Get.Response", "CaseConsignee", Orders.Post.Response.CreatedBody.Consignee.serializer(), value))
              admitsPick_Part_Get_Response_Held(value, json, exact) -> json.decodeCase("Pick.Part.Get.Response", "Held", Held.serializer(), value)
              admitsPick_Part_Get_Response_Other(value, json, exact) -> json.decodeCase("Pick.Part.Get.Response", "Other", Other.serializer(), value)
              else -> null
            }
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "name" in value -> when {
                admitsOrders_Post_Response_CreatedBody_Consignee(value, json, true) -> CaseConsignee(json.decodeCase("Pick.Part.Get.Response", "CaseConsignee", Orders.Post.Response.CreatedBody.Consignee.serializer(), value))
                else -> admitted(true) ?: when {
                  admitsOrders_Post_Response_CreatedBody_Consignee(value, json, false) -> CaseConsignee(json.decodeCase("Pick.Part.Get.Response", "CaseConsignee", Orders.Post.Response.CreatedBody.Consignee.serializer(), value))
                  else -> admitted(false) ?: CaseConsignee(json.decodeCase("Pick.Part.Get.Response", "CaseConsignee", Orders.Post.Response.CreatedBody.Consignee.serializer(), value))
                }
              }
              "held" in value -> when {
                admitsPick_Part_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Part.Get.Response", "Held", Held.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Part_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Part.Get.Response", "Held", Held.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Part.Get.Response", "Held", Held.serializer(), value)
                }
              }
              "other" in value -> when {
                admitsPick_Part_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Part.Get.Response", "Other", Other.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Part_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Part.Get.Response", "Other", Other.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Part.Get.Response", "Other", Other.serializer(), value)
                }
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [name, held, other]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CaseConsignee -> encoder.encodeSerializableValue(Orders.Post.Response.CreatedBody.Consignee.serializer(), value.value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }

  public class Item internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/item") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @Serializable
        @JvmInline
        public value class CaseBody(
          public val `value`: Tags.Post.Item,
        ) : Response

        @Serializable
        public data class Held(
          public val held: Tags.Post.Item,
        ) : Response

        @Serializable
        public data class Other(
          public val other: String,
        ) : Response

        public object Serializer : KSerializer<Response> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.union.admits.pointer.reference.Pick.Item.Get.Response", PolymorphicKind.SEALED) {
            element("CaseBody", Tags.Post.Item.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            fun admitted(exact: Boolean): Response? = when {
              admitsTags_Post_Item(value, json, exact) -> CaseBody(json.decodeCase("Pick.Item.Get.Response", "CaseBody", Tags.Post.Item.serializer(), value))
              admitsPick_Item_Get_Response_Held(value, json, exact) -> json.decodeCase("Pick.Item.Get.Response", "Held", Held.serializer(), value)
              admitsPick_Item_Get_Response_Other(value, json, exact) -> json.decodeCase("Pick.Item.Get.Response", "Other", Other.serializer(), value)
              else -> null
            }
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "label" in value -> when {
                admitsTags_Post_Item(value, json, true) -> CaseBody(json.decodeCase("Pick.Item.Get.Response", "CaseBody", Tags.Post.Item.serializer(), value))
                else -> admitted(true) ?: when {
                  admitsTags_Post_Item(value, json, false) -> CaseBody(json.decodeCase("Pick.Item.Get.Response", "CaseBody", Tags.Post.Item.serializer(), value))
                  else -> admitted(false) ?: CaseBody(json.decodeCase("Pick.Item.Get.Response", "CaseBody", Tags.Post.Item.serializer(), value))
                }
              }
              "held" in value -> when {
                admitsPick_Item_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Item.Get.Response", "Held", Held.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Item_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Item.Get.Response", "Held", Held.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Item.Get.Response", "Held", Held.serializer(), value)
                }
              }
              "other" in value -> when {
                admitsPick_Item_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Item.Get.Response", "Other", Other.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Item_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Item.Get.Response", "Other", Other.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Item.Get.Response", "Other", Other.serializer(), value)
                }
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [label, held, other]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CaseBody -> encoder.encodeSerializableValue(Tags.Post.Item.serializer(), value.value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }

  public class Argument internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/argument") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @Serializable
        @JvmInline
        public value class CaseRecipient(
          public val `value`: Orders.Post.Recipient,
        ) : Response

        @Serializable
        public data class Held(
          public val held: Orders.Post.Recipient,
        ) : Response

        @Serializable
        public data class Other(
          public val other: String,
        ) : Response

        public object Serializer : KSerializer<Response> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.union.admits.pointer.reference.Pick.Argument.Get.Response", PolymorphicKind.SEALED) {
            element("CaseRecipient", Orders.Post.Recipient.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            fun admitted(exact: Boolean): Response? = when {
              admitsOrders_Post_Recipient(value, json, exact) -> CaseRecipient(json.decodeCase("Pick.Argument.Get.Response", "CaseRecipient", Orders.Post.Recipient.serializer(), value))
              admitsPick_Argument_Get_Response_Held(value, json, exact) -> json.decodeCase("Pick.Argument.Get.Response", "Held", Held.serializer(), value)
              admitsPick_Argument_Get_Response_Other(value, json, exact) -> json.decodeCase("Pick.Argument.Get.Response", "Other", Other.serializer(), value)
              else -> null
            }
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "name" in value -> when {
                admitsOrders_Post_Recipient(value, json, true) -> CaseRecipient(json.decodeCase("Pick.Argument.Get.Response", "CaseRecipient", Orders.Post.Recipient.serializer(), value))
                else -> admitted(true) ?: when {
                  admitsOrders_Post_Recipient(value, json, false) -> CaseRecipient(json.decodeCase("Pick.Argument.Get.Response", "CaseRecipient", Orders.Post.Recipient.serializer(), value))
                  else -> admitted(false) ?: CaseRecipient(json.decodeCase("Pick.Argument.Get.Response", "CaseRecipient", Orders.Post.Recipient.serializer(), value))
                }
              }
              "held" in value -> when {
                admitsPick_Argument_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Argument.Get.Response", "Held", Held.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Argument_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Argument.Get.Response", "Held", Held.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Argument.Get.Response", "Held", Held.serializer(), value)
                }
              }
              "other" in value -> when {
                admitsPick_Argument_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Argument.Get.Response", "Other", Other.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Argument_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Argument.Get.Response", "Other", Other.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Argument.Get.Response", "Other", Other.serializer(), value)
                }
              }
              else -> throw UnionSerializationException(value, "expected one of the keys [name, held, other]")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is CaseRecipient -> encoder.encodeSerializableValue(Orders.Post.Recipient.serializer(), value.value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }

  public class Copy internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("pick/copy") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = Response.Serializer::class)
      public sealed interface Response {
        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class ItemAndRecipient(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val item: String? = null,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val recipient: Recipient? = null,
        ) : Response {
          @Serializable
          public data class Recipient(
            public val name: String,
          )
        }

        @Serializable
        public data class Held(
          public val held: Held,
        ) : Response {
          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          public data class Held(
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val item: String? = null,
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val recipient: Recipient? = null,
          ) {
            @Serializable
            public data class Recipient(
              public val name: String,
            )
          }
        }

        @Serializable
        public data class Other(
          public val other: String,
        ) : Response

        public object Serializer : KSerializer<Response> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.github.nomisrev.render.test.client.union.admits.pointer.reference.Pick.Copy.Get.Response", PolymorphicKind.SEALED) {
            element("ItemAndRecipient", ItemAndRecipient.serializer().descriptor)
            element("Held", Held.serializer().descriptor)
            element("Other", Other.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Response {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            fun admitted(exact: Boolean): Response? = when {
              admitsPick_Copy_Get_Response_Held(value, json, exact) -> json.decodeCase("Pick.Copy.Get.Response", "Held", Held.serializer(), value)
              admitsPick_Copy_Get_Response_Other(value, json, exact) -> json.decodeCase("Pick.Copy.Get.Response", "Other", Other.serializer(), value)
              admitsPick_Copy_Get_Response_ItemAndRecipient(value, json, exact) -> json.decodeCase("Pick.Copy.Get.Response", "ItemAndRecipient", ItemAndRecipient.serializer(), value)
              else -> null
            }
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "held" in value -> when {
                admitsPick_Copy_Get_Response_Held(value, json, true) -> json.decodeCase("Pick.Copy.Get.Response", "Held", Held.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Copy_Get_Response_Held(value, json, false) -> json.decodeCase("Pick.Copy.Get.Response", "Held", Held.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Copy.Get.Response", "Held", Held.serializer(), value)
                }
              }
              "other" in value -> when {
                admitsPick_Copy_Get_Response_Other(value, json, true) -> json.decodeCase("Pick.Copy.Get.Response", "Other", Other.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Copy_Get_Response_Other(value, json, false) -> json.decodeCase("Pick.Copy.Get.Response", "Other", Other.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Copy.Get.Response", "Other", Other.serializer(), value)
                }
              }
              else -> when {
                admitsPick_Copy_Get_Response_ItemAndRecipient(value, json, true) -> json.decodeCase("Pick.Copy.Get.Response", "ItemAndRecipient", ItemAndRecipient.serializer(), value)
                else -> admitted(true) ?: when {
                  admitsPick_Copy_Get_Response_ItemAndRecipient(value, json, false) -> json.decodeCase("Pick.Copy.Get.Response", "ItemAndRecipient", ItemAndRecipient.serializer(), value)
                  else -> admitted(false) ?: json.decodeCase("Pick.Copy.Get.Response", "ItemAndRecipient", ItemAndRecipient.serializer(), value)
                }
              }
            }
          }

          override fun serialize(encoder: Encoder, `value`: Response) {
            when(value) {
              is ItemAndRecipient -> encoder.encodeSerializableValue(ItemAndRecipient.serializer(), value)
              is Held -> encoder.encodeSerializableValue(Held.serializer(), value)
              is Other -> encoder.encodeSerializableValue(Other.serializer(), value)
            }
          }
        }
      }
    }
  }
}

internal fun admitsPick_Component_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsUser_Address(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Component_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }

internal fun admitsPick_Definition_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsCustomer_Address(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Definition_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }

internal fun admitsPick_Single_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsProjects_Get_Response(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Single_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }

internal fun admitsPick_Response_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsOrders_Post_Response_CreatedBody(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Response_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }

internal fun admitsPick_Part_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsOrders_Post_Response_CreatedBody_Consignee(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Part_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }

internal fun admitsPick_Item_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsTags_Post_Item(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Item_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }

internal fun admitsPick_Argument_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsOrders_Post_Recipient(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Argument_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }

internal fun admitsPick_Copy_Get_Response_ItemAndRecipient(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["item"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["recipient"]) { property -> admitsPick_Copy_Get_Response_ItemAndRecipient_Recipient(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "item", "recipient" -> true; else -> false } }

internal fun admitsPick_Copy_Get_Response_ItemAndRecipient_Recipient(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "name" }

internal fun admitsPick_Copy_Get_Response_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["held"]) { property -> admitsPick_Copy_Get_Response_Held_Held(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "held" }

internal fun admitsPick_Copy_Get_Response_Held_Held(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["item"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["recipient"]) { property -> admitsPick_Copy_Get_Response_Held_Held_Recipient(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "item", "recipient" -> true; else -> false } }

internal fun admitsPick_Copy_Get_Response_Held_Held_Recipient(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "name" }

internal fun admitsPick_Copy_Get_Response_Other(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["other"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "other" }
