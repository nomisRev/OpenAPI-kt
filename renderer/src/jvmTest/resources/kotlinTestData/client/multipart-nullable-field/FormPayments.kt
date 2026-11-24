package io.github.nomisrev.render.test.client.multipart.nullable.`field`

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.http.formUrlEncode
import kotlin.Long
import kotlin.String

public class FormPayments internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      account: String,
      redirect: String?,
      amount: Long?,
      note: String? = null,
    ) {
      val response = __client.post("form-payments") {
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(Parameters.build {
          append("account", account)
          if (redirect != null) {
            append("redirect", redirect)
          }
          if (amount != null) {
            append("amount", amount.toString())
          }
          if (note != null) {
            append("note", note)
          }
        }.formUrlEncode())
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
