package io.github.nomisrev.render.test.client.anyof.combined

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Account(
  public val id: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val number: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val iban: String? = null,
)
