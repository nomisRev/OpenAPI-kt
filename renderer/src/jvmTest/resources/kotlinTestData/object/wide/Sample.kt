package io.github.nomisrev.render.test.object_.wide

import kotlin.Any
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.MissingFieldException
import kotlinx.serialization.SealedSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.CompositeDecoder
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.encoding.decodeStructure
import kotlinx.serialization.encoding.encodeStructure
import kotlinx.serialization.serializer

@OptIn(ExperimentalSerializationApi::class)
@Suppress("UNCHECKED_CAST")
@Serializable(with = Sample.Serializer::class)
public class Sample private constructor(
  private val fieldValues: List<Any?>,
) {
  public val displayName: String?
    get() = this.fieldValues[0] as String?

  public val note: Optional<String>
    get() = this.fieldValues[1] as Optional<String>

  public val child: Sample?
    get() = this.fieldValues[2] as Sample?

  public val count: Long
    get() = this.fieldValues[3] as Long

  public constructor(`init`: Builder.() -> Unit) : this(Fields.build(Fields.defaults(), init))

  public fun copy(`init`: Builder.() -> Unit = {}): Sample = Sample(Fields.build(this.fieldValues.toMutableList(), init))

  override fun equals(other: Any?): Boolean = other is Sample && this.fieldValues == other.fieldValues

  override fun hashCode(): Int = this.fieldValues.hashCode()

  override fun toString(): String = this.fieldValues.mapIndexed { i, value -> Fields.kotlinName(i) + "=" + value }.joinToString(prefix = "Sample(", postfix = ")")

  public class Builder internal constructor(
    private val fieldValues: MutableList<Any?>,
  ) {
    public var displayName: String?
      get() = Fields.assigned(0, this.fieldValues[0]) as String?
      set(`value`) {
        this.fieldValues[0] = value
      }

    public var note: Optional<String>
      get() = Fields.assigned(1, this.fieldValues[1]) as Optional<String>
      set(`value`) {
        this.fieldValues[1] = value
      }

    public var child: Sample?
      get() = Fields.assigned(2, this.fieldValues[2]) as Sample?
      set(`value`) {
        this.fieldValues[2] = value
      }

    public var count: Long
      get() = Fields.assigned(3, this.fieldValues[3]) as Long
      set(`value`) {
        this.fieldValues[3] = value
      }
  }

  private object Fields : KSerializer<Sample> {
    private val fields: List<Field> = buildList {
      addAll(fields0())
    }

    @OptIn(SealedSerializationApi::class)
    override val descriptor: SerialDescriptor =
        object : SerialDescriptor by buildClassSerialDescriptor("io.github.nomisrev.render.test.object_.wide.Sample", builderAction = {
      fields.forEach { element(it.wireName, serializer<Unit>().descriptor, isOptional = it.optional) }
    }) {
      override fun getElementDescriptor(index: Int): SerialDescriptor = fields[index].codec.descriptor
    }

    private fun fields0(): List<Field> = listOf(
      Field("display_name", "displayName", false, true, { this }, { serializer<String?>() as KSerializer<Any?> }),
      Field("note", "note", true, false, { Optional.Absent }, { serializer<Optional<String>>() as KSerializer<Any?> }),
      Field("child", "child", true, true, { null }, { serializer<Sample?>() as KSerializer<Any?> }),
      Field("count", "count", false, false, { 42L }, { serializer<Long>() as KSerializer<Any?> }),
    )

    public fun kotlinName(index: Int): String = fields[index].kotlinName

    public fun defaults(): MutableList<Any?> = fields.mapTo(mutableListOf()) { it.initial() }

    public fun assigned(index: Int, `value`: Any?): Any? {
      require(value !== this) { "Missing required property: " + fields[index].wireName }
      return value
    }

    public fun build(values: MutableList<Any?>, `init`: Builder.() -> Unit): List<Any?> {
      Builder(values).init()
      return values.mapIndexed(::assigned)
    }

    override fun serialize(encoder: Encoder, `value`: Sample) {
      encoder.encodeStructure(descriptor) {
          for (index in value.fieldValues.indices) {
              val field = fields[index]
              val item = value.fieldValues[index]
              if (field.optional && item == field.initial()) continue
              if (field.nullable) {
                  encodeNullableSerializableElement(descriptor, index, field.codec, item)
              } else {
                  encodeSerializableElement(descriptor, index, field.codec, item)
              }
          }
      }
    }

    override fun deserialize(decoder: Decoder): Sample {
      val values = defaults()
      val seen = BooleanArray(values.size)
      decoder.decodeStructure(descriptor) {
          fun read(index: Int) {
              val field = fields[index]
              values[index] = if (field.nullable) {
                  decodeNullableSerializableElement(descriptor, index, field.codec)
              } else {
                  decodeSerializableElement(descriptor, index, field.codec)
              }
              seen[index] = true
          }
          if (decodeSequentially()) {
              for (index in values.indices) read(index)
          } else {
              while (true) {
                  val index = decodeElementIndex(descriptor)
                  if (index == CompositeDecoder.DECODE_DONE) break
                  read(index)
              }
          }
      }
      val missing = values.indices.filter { !seen[it] && !fields[it].optional }.map { fields[it].wireName }
      if (missing.isNotEmpty()) throw MissingFieldException(missing, descriptor.serialName)
      return Sample(values)
    }

    private class Field(
      public val wireName: String,
      public val kotlinName: String,
      public val optional: Boolean,
      public val nullable: Boolean,
      public val initial: () -> Any?,
      codec: () -> KSerializer<Any?>,
    ) {
      public val codec: KSerializer<Any?> by lazy(codec)
    }
  }

  public object Serializer : KSerializer<Sample> by Sample.Fields
}
