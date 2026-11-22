package io.github.nomisrev.render.test.client.`inline`.anyof.request.body.additional.properties

import kotlin.String
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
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
