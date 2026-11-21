package io.openai.model

import kotlin.Boolean
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class ContainerMemoryLimit {
  `1g`,
  `4g`,
  `16g`,
  `64g`,
}

internal fun admitsContainerMemoryLimit(`value`: JsonElement, json: Json): Boolean = admitsEnum(value, json, ContainerMemoryLimit.serializer().descriptor)
