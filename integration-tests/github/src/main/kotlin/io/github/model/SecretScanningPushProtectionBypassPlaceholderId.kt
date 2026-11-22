package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * The ID of the push protection bypass placeholder. This value is returned on any push protected routes.
 */
@JvmInline
@Serializable
public value class SecretScanningPushProtectionBypassPlaceholderId(
  public val `value`: String,
)

internal fun admitsSecretScanningPushProtectionBypassPlaceholderId(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsString(value, json, exact)
