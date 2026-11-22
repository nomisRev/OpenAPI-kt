package io.github.nomisrev.render.test.client.path.parameter.step.type

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.encodeURLParameter
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Two internal constructor(
  private val __client: HttpClient,
) {
  public fun first(first: List<FirstPath.First>): FirstPath = FirstPath(__client, first)

  public class FirstPath internal constructor(
    private val __client: HttpClient,
    private val _first: List<First>,
  ) {
    public fun second(second: List<SecondPath.Second>): SecondPath = SecondPath(__client, _first, second)

    @Serializable
    public enum class First(
      public val `value`: String,
    ) {
      @SerialName("a")
      A("a"),
      @SerialName("b")
      B("b"),
      ;
    }

    public class SecondPath internal constructor(
      private val __client: HttpClient,
      private val _first: List<First>,
      private val _second: List<Second>,
    ) {
      public val x: X = X(__client, _first, _second)

      @Serializable
      public enum class Second(
        public val `value`: String,
      ) {
        @SerialName("c")
        C("c"),
        @SerialName("d")
        D("d"),
        ;
      }

      public class X internal constructor(
        private val __client: HttpClient,
        private val _first: List<First>,
        private val _second: List<Second>,
      ) {
        public val `get`: Get = Get(__client, _first, _second)

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _first: List<First>,
          private val _second: List<Second>,
        ) {
          public suspend operator fun invoke() {
            val response = __client.get("two/${this._first.joinToString(",") { it.value.encodeURLParameter() }}/${this._second.joinToString(",") { it.value.encodeURLParameter() }}/x")
            if (response.status.value != 204) throw ResponseException(response, "")
          }
        }
      }
    }
  }
}
