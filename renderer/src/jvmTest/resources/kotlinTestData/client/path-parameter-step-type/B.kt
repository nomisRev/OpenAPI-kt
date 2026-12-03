package io.github.nomisrev.render.test.client.path.parameter.step.type

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.put
import io.ktor.http.encodeURLParameter
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class B internal constructor(
  private val __client: HttpClient,
) {
  public fun pkg(pkg: List<PkgPath.Pkg>): PkgPath = PkgPath(__client, pkg)

  public class PkgPath internal constructor(
    private val __client: HttpClient,
    private val _pkg: List<Pkg>,
  ) {
    public fun `file`(`file`: String): FilePath = FilePath(__client, _pkg, `file`)

    @Serializable
    public enum class Pkg(
      public val `value`: String,
    ) {
      @SerialName("x")
      X("x"),
      @SerialName("y")
      Y("y"),
      ;
    }

    public class FilePath internal constructor(
      private val __client: HttpClient,
      private val _pkg: List<Pkg>,
      private val _file: String,
    ) {
      public val put: Put = Put(__client, _pkg, _file)

      public class Put internal constructor(
        private val __client: HttpClient,
        private val _pkg: List<Pkg>,
        private val _file: String,
      ) {
        public suspend operator fun invoke() {
          val response = __client.put("b/${this._pkg.joinToString(",") { it.value.encodeURLParameter() }}/${checkedPathSegment(this._file.encodeURLParameter())}")
          if (response.status.value != 204) throw ResponseException(response, "")
        }
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
