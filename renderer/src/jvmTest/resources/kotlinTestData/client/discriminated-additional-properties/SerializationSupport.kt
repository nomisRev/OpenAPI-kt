package io.github.nomisrev.render.test.client.discriminated.additional.properties

import kotlin.Any
import kotlin.Boolean
import kotlin.String
import kotlin.collections.Set
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.KSerializer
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

/**
 * No case admits [payload]: it is not what the union [expected], such as `expected an object`.
 */
public class UnionSerializationException(
  public val payload: JsonElement,
  expected: String,
) : SerializationException("Failed to deserialize Json: " + payload + ": " + expected)

/**
 * Says that [union] read a value as its [case]. It is never thrown: it is suppressed in the error with which the serializer of the case failed (`suppressedExceptions`), so that the error keeps its type and its message, and its stack trace says which union selected the case.
 */
public class UnionCaseFailure(
  public val union: String,
  public val case: String,
) : SerializationException(union + " was read as its case " + case)

/**
 * Decodes [value] as the [case] that [union] selected for it. An error of the case is thrown as it is, with a suppressed [UnionCaseFailure] that says the union and the case.
 */
internal fun <T> Json.decodeCase(
  union: String,
  case: String,
  serializer: DeserializationStrategy<T>,
  `value`: JsonElement,
): T {
  try {
    return decodeFromJsonElement(serializer, value)
  } catch (e: SerializationException) {
    e.addSuppressed(UnionCaseFailure(union, case))
    throw e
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
