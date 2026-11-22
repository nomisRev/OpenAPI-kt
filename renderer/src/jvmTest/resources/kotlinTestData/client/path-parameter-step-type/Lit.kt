package io.github.nomisrev.render.test.client.path.parameter.step.type

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.encodeURLParameter
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Lit internal constructor(
  private val __client: HttpClient,
) {
  public fun pkg(pkg: List<PkgPath.Pkg>): PkgPath = PkgPath(__client, pkg)

  public class PkgPath internal constructor(
    private val __client: HttpClient,
    private val _pkg: List<Pkg>,
  ) {
    public val f: F = F(__client, _pkg)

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

    public class F internal constructor(
      private val __client: HttpClient,
      private val _pkg: List<Pkg>,
    ) {
      public val `get`: Get = Get(__client, _pkg)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _pkg: List<Pkg>,
      ) {
        public suspend operator fun invoke() {
          val response = __client.get("lit/${this._pkg.joinToString(",") { it.value.encodeURLParameter() }}/f")
          if (response.status.value != 204) throw ResponseException(response, "")
        }
      }
    }
  }
}
