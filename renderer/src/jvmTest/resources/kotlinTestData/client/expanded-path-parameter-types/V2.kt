package io.github.nomisrev.render.test.client.expanded.path.parameter.types

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

public class V2 internal constructor(
  private val __client: HttpClient,
) {
  public val payments: Payments = Payments(__client)

  public val bulkPayments: BulkPayments = BulkPayments(__client)

  public class Payments internal constructor(
    private val __client: HttpClient,
  ) {
    public val sepa: Sepa = Sepa(__client)

    public val target2: Target2 = Target2(__client)

    public class Sepa internal constructor(
      private val __client: HttpClient,
    ) {
      public val post: Post = Post(__client)

      public class Post internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend fun json(body: PaymentService.PaymentProduct.Post.Body) {
          val response = __client.post("v2/payments/sepa") {
            contentType(ContentType.Application.Json)
            setBody(body)
          }
          if (response.status.value != 204) throw ResponseException(response, "")
        }

        public suspend fun xml(body: PaymentService.PaymentProduct.Post.Body) {
          val response = __client.post("v2/payments/sepa") {
            contentType(ContentType.Application.Xml)
            setBody(body)
          }
          if (response.status.value != 204) throw ResponseException(response, "")
        }
      }
    }

    public class Target2 internal constructor(
      private val __client: HttpClient,
    ) {
      public val post: Post = Post(__client)

      public class Post internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend fun json(body: PaymentService.PaymentProduct.Post.Body) {
          val response = __client.post("v2/payments/target-2") {
            contentType(ContentType.Application.Json)
            setBody(body)
          }
          if (response.status.value != 204) throw ResponseException(response, "")
        }

        public suspend fun xml(body: PaymentService.PaymentProduct.Post.Body) {
          val response = __client.post("v2/payments/target-2") {
            contentType(ContentType.Application.Xml)
            setBody(body)
          }
          if (response.status.value != 204) throw ResponseException(response, "")
        }
      }
    }
  }

  public class BulkPayments internal constructor(
    private val __client: HttpClient,
  ) {
    public val sepa: Sepa = Sepa(__client)

    public val target2: Target2 = Target2(__client)

    public class Sepa internal constructor(
      private val __client: HttpClient,
    ) {
      public val post: Post = Post(__client)

      public class Post internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend fun json(body: PaymentService.PaymentProduct.Post.Body) {
          val response = __client.post("v2/bulk-payments/sepa") {
            contentType(ContentType.Application.Json)
            setBody(body)
          }
          if (response.status.value != 204) throw ResponseException(response, "")
        }

        public suspend fun xml(body: PaymentService.PaymentProduct.Post.Body) {
          val response = __client.post("v2/bulk-payments/sepa") {
            contentType(ContentType.Application.Xml)
            setBody(body)
          }
          if (response.status.value != 204) throw ResponseException(response, "")
        }
      }
    }

    public class Target2 internal constructor(
      private val __client: HttpClient,
    ) {
      public val post: Post = Post(__client)

      public class Post internal constructor(
        private val __client: HttpClient,
      ) {
        public suspend fun json(body: PaymentService.PaymentProduct.Post.Body) {
          val response = __client.post("v2/bulk-payments/target-2") {
            contentType(ContentType.Application.Json)
            setBody(body)
          }
          if (response.status.value != 204) throw ResponseException(response, "")
        }

        public suspend fun xml(body: PaymentService.PaymentProduct.Post.Body) {
          val response = __client.post("v2/bulk-payments/target-2") {
            contentType(ContentType.Application.Xml)
            setBody(body)
          }
          if (response.status.value != 204) throw ResponseException(response, "")
        }
      }
    }
  }

  public object PaymentService {
    public object PaymentProduct {
      public object Post {
        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class Body(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val a: String? = null,
        )
      }
    }
  }
}
