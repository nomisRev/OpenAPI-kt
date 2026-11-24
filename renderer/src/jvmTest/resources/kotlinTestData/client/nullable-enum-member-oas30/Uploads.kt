package io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.serialization.json.Json

public class Uploads internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      code: Code?,
      requiredDeclared: DeclaredCode?,
      declared: DeclaredCode? = null,
      name: Name? = null,
      declaredName: DeclaredName? = null,
      plainName: PlainName? = null,
      level: Fields.Level? = null,
      kind: Fields.Kind? = null,
    ) {
      val response = __client.post("uploads") {
        setBody(MultiPartFormDataContent(formData {
          if (code != null) {
            append("code", Json.encodeToString(code))
          }
          if (requiredDeclared != null) {
            append("requiredDeclared", Json.encodeToString(requiredDeclared))
          }
          if (declared != null) {
            append("declared", Json.encodeToString(declared))
          }
          if (name != null) {
            append("name", Json.encodeToString(name))
          }
          if (declaredName != null) {
            append("declaredName", Json.encodeToString(declaredName))
          }
          if (plainName != null) {
            append("plainName", Json.encodeToString(plainName))
          }
          if (level != null) {
            append("level", level.value.toString())
          }
          if (kind != null) {
            append("kind", kind.value)
          }
        }))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
