package io.github.nomisrev.render.test.client.discriminated.subtype.redeclaration

import java.lang.IllegalArgumentException
import kotlin.Any
import kotlin.Boolean
import kotlin.Pair
import kotlin.String
import kotlin.collections.Map
import kotlin.collections.Set
import kotlin.reflect.KClass
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.KSerializer
import kotlinx.serialization.MissingFieldException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonTransformingSerializer

public class UnionSerializationException private constructor(
  public val payload: JsonElement,
  public val errors: Map<KClass<*>, IllegalArgumentException>,
  message: String,
) : SerializationException(message) {
  /**
   * No case decodes [payload]: [errors] are what each case tried threw.
   */
  public constructor(payload: JsonElement, errors: Map<KClass<*>, IllegalArgumentException>) : this(payload, errors, "Failed to deserialize Json: " + payload + """
  |.
  |Errors:
  |""".trimMargin() + errors.entries.joinToString("""
  |
  |""".trimMargin()) { it.key.toString() + " - failed to deserialize: " + it.value.stackTraceToString() })

  /**
   * No case admits [payload]: it is not what the union [expected], such as `expected an object`.
   */
  public constructor(payload: JsonElement, expected: String) : this(payload, emptyMap(), "Failed to deserialize Json: " + payload + ": " + expected)
}

public fun <A> Json.attemptDeserialize(json: JsonElement, vararg block: Pair<KClass<*>, Json.(JsonElement) -> A>): A {
  val errors = linkedMapOf<KClass<*>, IllegalArgumentException>()
  block.forEach {
    try {
      return it.second.invoke(this@attemptDeserialize, json)
    } catch (e: IllegalArgumentException) {
      errors[it.first] = e
    }
  }
  throw UnionSerializationException(json, errors)
}

/**
 * Decodes [value] as the [case] that [union] selected for it. An error of the case is thrown with the union and the case in its message, and the error as its cause; a missing field as it is.
 */
internal fun <T> Json.decodeCase(
  union: String,
  case: String,
  serializer: DeserializationStrategy<T>,
  `value`: JsonElement,
): T {
  try {
    return decodeFromJsonElement(serializer, value)
  } catch (e: MissingFieldException) {
    throw e
  } catch (e: SerializationException) {
    throw SerializationException(union + ": its case " + case + " does not read the value: " + e.message, e)
  }
}

public fun JsonObjectBuilder.putAll(jsonObject: JsonObject?) {
  jsonObject.orEmpty().forEach { (key, value) -> put(key, value) }
}

public fun <Wrapped, Value> ValueClassSerializer(
  unwrap: (Wrapped) -> Value,
  wrap: (Value) -> Wrapped,
  valueSerializer: KSerializer<Value>,
): KSerializer<Wrapped> = object : KSerializer<Wrapped> {
  override val descriptor: SerialDescriptor = valueSerializer.descriptor
  override fun deserialize(decoder: Decoder): Wrapped = wrap(decoder.decodeSerializableValue(valueSerializer))
  override fun serialize(encoder: Encoder, value: Wrapped) = encoder.encodeSerializableValue(valueSerializer, unwrap(value))
}

/**
 * The serializer of a case of a discriminated base: [serializer], with the property [discriminator] set to one of [tags]. A value of another case, or without its tag, is an error.
 */
public open class TaggedCaseSerializer<T : Any> private constructor(
  serializer: KSerializer<T>,
  private val discriminator: String,
  private val tags: Set<String>,
  private val inProperty: Boolean,
) : JsonTransformingSerializer<T>(serializer) {
  /**
   * A case of one [tag]: the tag is written and read here, the case has no property for it.
   */
  public constructor(
    serializer: KSerializer<T>,
    discriminator: String,
    tag: String,
  ) : this(serializer, discriminator, setOf(tag), false)

  /**
   * A case of several [tags]: its [discriminator] property holds the tag, which must be one of them.
   */
  public constructor(
    serializer: KSerializer<T>,
    discriminator: String,
    tags: Set<String>,
  ) : this(serializer, discriminator, tags, true)

  override fun transformSerialize(element: JsonElement): JsonElement = if (inProperty) element else JsonObject(mapOf(discriminator to JsonPrimitive(tags.single())) + (element as JsonObject))

  override fun transformDeserialize(element: JsonElement): JsonElement {
    val found = element.discriminatorValue(discriminator)
    if (found !in tags) {
      val expected = tags.joinToString(", ") { """'$it'""" }
      throw SerializationException("""Expected '$discriminator' to be ${if (tags.size == 1) "" else "one of "}$expected, but it was ${found?.let { "'$it'" } ?: "absent"}""")
    }
    return if (inProperty) element else JsonObject(element as JsonObject - discriminator)
  }
}

internal fun JsonElement.discriminatorValue(discriminator: String): String? {
  val value = (this as? JsonObject ?: throw SerializationException("""Expected a JSON object with '$discriminator', but was $this"""))[discriminator]
  return (value as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content
}
