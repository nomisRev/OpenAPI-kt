package io.github.nomisrev.render.test.client.multipart.nullable.`field`

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlin.Long
import kotlin.String
import kotlinx.serialization.json.Json

public class Payments internal constructor(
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
      meta: Payment.Meta?,
      note: String? = null,
    ) {
      val response = __client.post("payments") {
        setBody(MultiPartFormDataContent(formData {
          append("account", account)
          if (redirect != null) {
            append("redirect", redirect)
          }
          if (amount != null) {
            append("amount", amount)
          }
          if (meta != null) {
            append("meta", Json.encodeToString(meta))
          }
          if (note != null) {
            append("note", note)
          }
        }))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
