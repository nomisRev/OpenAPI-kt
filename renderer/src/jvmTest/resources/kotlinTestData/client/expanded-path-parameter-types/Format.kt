package io.github.nomisrev.render.test.client.expanded.path.parameter.types

import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public object Format {
  public object Post {
    public object Body {
      @Serializable
      public enum class Type(
        public val `value`: String,
      ) {
        @SerialName("text")
        Text("text"),
        @SerialName("binary")
        Binary("binary"),
        ;
      }
    }
  }
}
