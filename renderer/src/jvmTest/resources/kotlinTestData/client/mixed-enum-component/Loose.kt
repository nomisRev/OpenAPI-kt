package io.github.nomisrev.render.test.client.mixed.`enum`.component

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@JvmInline
@Serializable
public value class Loose(
  public val `value`: JsonElement,
)
