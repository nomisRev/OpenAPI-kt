package io.github.nomisrev.render.test.client.operations.`inline`.complex.body.response.multipart

import io.ktor.client.request.forms.FormBuilder
import io.ktor.client.request.forms.append
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlin.ByteArray
import kotlin.String

/**
 * One binary multipart field, with optional per-file HTTP metadata.
 */
public class FilePart(
  public val bytes: ByteArray,
  public val filename: String? = null,
  public val contentType: ContentType? = null,
) {
  internal fun appendTo(
    form: FormBuilder,
    name: String,
    vararg accepted: ContentType,
  ) {
    val mediaType = contentType ?: accepted.firstOrNull { it.contentType != "*" && it.contentSubtype != "*" } ?: ContentType.Application.OctetStream
    require(mediaType.contentType != "*" && mediaType.contentSubtype != "*") { "A file part needs a concrete content type" }
    require(accepted.isEmpty() || accepted.any { mediaType.match(it) }) { """Content type $mediaType is not accepted for multipart field $name""" }
    if (filename == null) {
      form.append(name, bytes, headersOf(HttpHeaders.ContentType, mediaType.toString()))
    } else {
      require(filename.none { it.isISOControl() }) { "A multipart filename cannot contain control characters" }
      form.append(name, filename, mediaType, bytes.size.toLong()) { write(bytes) }
    }
  }
}
