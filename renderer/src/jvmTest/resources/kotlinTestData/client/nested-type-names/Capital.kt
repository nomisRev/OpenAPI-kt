package io.github.nomisrev.render.test.client.nested.type.names

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Capital(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val Foo: Foo2? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val FOO: String? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Foo2(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val a: String? = null,
  )
}
