package io.github.nomisrev.render.test.client.union.decision.arrays

import java.lang.IllegalArgumentException
import kotlin.Annotation
import kotlin.Boolean
import kotlin.Int
import kotlin.OptIn
import kotlin.Pair
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.reflect.KClass
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.MissingFieldException
import kotlinx.serialization.SealedSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder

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

@OptIn(
  ExperimentalSerializationApi::class,
  SealedSerializationApi::class,
)
internal fun deferredDescriptor(original: () -> SerialDescriptor): SerialDescriptor = object : SerialDescriptor {
  private val descriptor: SerialDescriptor by lazy(original)

  override val serialName: String
    get() = descriptor.serialName

  override val kind: SerialKind
    get() = descriptor.kind

  override val isNullable: Boolean
    get() = descriptor.isNullable

  override val isInline: Boolean
    get() = descriptor.isInline

  override val annotations: List<Annotation>
    get() = descriptor.annotations

  override val elementsCount: Int
    get() = descriptor.elementsCount

  override fun getElementName(index: Int): String = descriptor.getElementName(index)

  override fun getElementIndex(name: String): Int = descriptor.getElementIndex(name)

  override fun getElementAnnotations(index: Int): List<Annotation> = descriptor.getElementAnnotations(index)

  override fun getElementDescriptor(index: Int): SerialDescriptor = descriptor.getElementDescriptor(index)

  override fun isElementOptional(index: Int): Boolean = descriptor.isElementOptional(index)

  override fun toString(): String = descriptor.toString()
}
