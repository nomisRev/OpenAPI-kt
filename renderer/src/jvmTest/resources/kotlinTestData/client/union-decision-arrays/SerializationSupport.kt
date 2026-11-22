package io.github.nomisrev.render.test.client.union.decision.arrays

import kotlin.Annotation
import kotlin.Boolean
import kotlin.Int
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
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
