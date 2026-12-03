package io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody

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
            append("code", code.value.toString())
          }
          if (requiredDeclared != null) {
            append("requiredDeclared", requiredDeclared.value.toString())
          }
          if (declared != null) {
            append("declared", declared.value.toString())
          }
          if (name != null) {
            append("name", name.value)
          }
          if (declaredName != null) {
            append("declaredName", declaredName.value)
          }
          if (plainName != null) {
            append("plainName", plainName.value)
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
