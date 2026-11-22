// Whether a JSON value is read by a serializer, without decoding it: the helpers of the generated `admits` checks.
@file:OptIn(
  ExperimentalSerializationApi::class,
  ExperimentalUuidApi::class,
  ExperimentalTime::class,
)

package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.datetime.LocalDate
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.CompositeDecoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

/**
 * A string, as `String.serializer()` reads it.
 */
internal fun admitsString(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonPrimitive && value !is JsonNull && (value.isString || !exact && json.configuration.isLenient)

/**
 * An integer of 32 bits, as `Int.serializer()` reads it.
 */
internal fun admitsInt(`value`: JsonElement, exact: Boolean): Boolean = value is JsonPrimitive && !(exact && value.isString) && value.intOrNull != null

/**
 * An integer of 64 bits, as `Long.serializer()` reads it.
 */
internal fun admitsLong(`value`: JsonElement, exact: Boolean): Boolean = value is JsonPrimitive && !(exact && value.isString) && value.longOrNull != null

/**
 * A number, as `Float.serializer()` reads it.
 */
internal fun admitsFloat(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  val number = (value as? JsonPrimitive)?.takeUnless { exact && it.isString }?.floatOrNull ?: return false
  return json.configuration.allowSpecialFloatingPointValues || number.isFinite()
}

/**
 * A number, as `Double.serializer()` reads it.
 */
internal fun admitsDouble(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  val number = (value as? JsonPrimitive)?.takeUnless { exact && it.isString }?.doubleOrNull ?: return false
  return json.configuration.allowSpecialFloatingPointValues || number.isFinite()
}

/**
 * A boolean, as `Boolean.serializer()` reads it.
 */
internal fun admitsBoolean(`value`: JsonElement, exact: Boolean): Boolean = value is JsonPrimitive && !(exact && value.isString) && value.booleanOrNull != null

/**
 * An object without keys, as the serializer of an `object` reads it.
 */
internal fun admitsUnit(`value`: JsonElement, json: Json): Boolean = value is JsonObject && (json.configuration.ignoreUnknownKeys || value.isEmpty())

/**
 * An array of bytes, as `ByteArraySerializer()` reads it.
 */
internal fun admitsByteArray(`value`: JsonElement): Boolean = value is JsonArray && value.all { it is JsonPrimitive && it.longOrNull?.let { byte -> byte in Byte.MIN_VALUE..Byte.MAX_VALUE } == true }

/**
 * A string that `Uuid.serializer()` parses.
 */
internal fun admitsUuid(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsString(value, json, exact) && Uuid.parseOrNull((value as JsonPrimitive).content) != null

/**
 * A string that `Instant.serializer()` parses.
 */
internal fun admitsInstant(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsString(value, json, exact) && Instant.parseOrNull((value as JsonPrimitive).content) != null

/**
 * A string that `LocalDate.serializer()` parses.
 */
internal fun admitsLocalDate(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsString(value, json, exact) && LocalDate.Formats.ISO.parseOrNull((value as JsonPrimitive).content) != null

/**
 * A name of the enum of [descriptor], as the serializer of an `enum class` reads it: the content of any primitive.
 */
internal fun admitsEnum(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
  descriptor: SerialDescriptor,
): Boolean {
  if (value !is JsonPrimitive) return false
  if (exact || !json.configuration.decodeEnumsCaseInsensitive) {
    return descriptor.getElementIndex(value.content) != CompositeDecoder.UNKNOWN_NAME
  }
  val name = value.content.lowercase()
  return (0 until descriptor.elementsCount).any { descriptor.getElementName(it).lowercase() == name }
}

/**
 * Whether [value] is the [member] of an enum of JSON values, as its serializer compares them: a string is only that string, a number any spelling of its number, a boolean only the boolean.
 */
internal fun admitsJsonMember(member: JsonPrimitive, `value`: JsonPrimitive): Boolean = when {
  member.isString || value.isString -> member.isString == value.isString && member.content == value.content
  value is JsonNull -> false
  member.content == value.content -> true
  else -> {
    val memberLong = member.longOrNull
    val valueLong = value.longOrNull
    if (memberLong != null && valueLong != null) memberLong == valueLong
    else member.doubleOrNull?.let { it == value.doubleOrNull } == true
  }
}

/**
 * The tag of an object: the content of the primitive in its key [discriminator], `null` without one.
 */
internal fun admitsTag(`value`: JsonObject, discriminator: String): String? = (value[discriminator] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content

/**
 * Whether every key of [value] is [known], or the `Json` ignores the keys that are not.
 */
internal inline fun admitsKeys(
  `value`: JsonObject,
  json: Json,
  known: (String) -> Boolean,
): Boolean = json.configuration.ignoreUnknownKeys || value.keys.all(known)

/**
 * A property that is required and not nullable: a value that passes [check].
 */
internal inline fun admitsRequired(`value`: JsonElement?, check: (JsonElement) -> Boolean): Boolean = value != null && check(value)

/**
 * A property that is required and nullable: `null` or a value that passes [check]; a missing key is `null` unless the `Json` has explicit nulls.
 */
internal inline fun admitsNullable(
  `value`: JsonElement?,
  json: Json,
  exact: Boolean,
  check: (JsonElement) -> Boolean,
): Boolean = if (value == null) !exact && !json.configuration.explicitNulls else value is JsonNull || check(value)

/**
 * A property that is not required: missing, `null` or a value that passes [check].
 */
internal inline fun admitsOptional(`value`: JsonElement?, check: (JsonElement) -> Boolean): Boolean = value == null || value is JsonNull || check(value)

/**
 * [admitsNullable] for an enum: with `coerceInputValues` and without explicit nulls, a primitive that is no name of the enum is read as `null`.
 */
internal inline fun admitsNullableEnum(
  `value`: JsonElement?,
  json: Json,
  exact: Boolean,
  check: (JsonElement) -> Boolean,
): Boolean {
  if (value == null) return !exact && !json.configuration.explicitNulls
  return value is JsonNull || check(value) || (!exact && json.configuration.coerceInputValues && !json.configuration.explicitNulls && value is JsonPrimitive)
}

/**
 * [admitsOptional] for an enum: with `coerceInputValues`, a primitive that is no name of the enum is dropped.
 */
internal inline fun admitsOptionalEnum(
  `value`: JsonElement?,
  json: Json,
  exact: Boolean,
  check: (JsonElement) -> Boolean,
): Boolean = value == null || value is JsonNull || check(value) || (!exact && json.configuration.coerceInputValues && value is JsonPrimitive)
