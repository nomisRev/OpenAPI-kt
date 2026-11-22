package io.openai.model

import kotlin.Boolean
import kotlin.Double
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = Filters.Serializer::class)
public sealed interface Filters {
  /**
   * A filter used to compare a specified attribute key to a given value using a defined comparison operation.
   *
   */
  @Serializable
  public data class ComparisonFilter(
    @Required
    public val type: Type = Type.Eq,
    public val key: String,
    public val `value`: Value,
  ) : Filters {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("eq")
      Eq("eq"),
      @SerialName("ne")
      Ne("ne"),
      @SerialName("gt")
      Gt("gt"),
      @SerialName("gte")
      Gte("gte"),
      @SerialName("lt")
      Lt("lt"),
      @SerialName("lte")
      Lte("lte"),
      ;
    }

    /**
     * The value to compare against the attribute key; supports string, number, or boolean types.
     */
    @Serializable(with = Value.Serializer::class)
    public sealed interface Value {
      @Serializable
      @JvmInline
      public value class CaseString(
        public val `value`: String,
      ) : Value

      @Serializable
      @JvmInline
      public value class CaseDouble(
        public val `value`: Double,
      ) : Value

      @Serializable
      @JvmInline
      public value class CaseBoolean(
        public val `value`: Boolean,
      ) : Value

      @Serializable
      @JvmInline
      public value class CaseStringOrDoubleList(
        public val `value`: List<StringOrDouble>,
      ) : Value

      @Serializable(with = StringOrDouble.Serializer::class)
      public sealed interface StringOrDouble {
        @Serializable
        @JvmInline
        public value class CaseString(
          public val `value`: String,
        ) : StringOrDouble

        @Serializable
        @JvmInline
        public value class CaseDouble(
          public val `value`: Double,
        ) : StringOrDouble

        public object Serializer : KSerializer<StringOrDouble> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.openai.model.Filters.ComparisonFilter.Value.StringOrDouble", PolymorphicKind.SEALED) {
            element("CaseString", String.serializer().descriptor)
            element("CaseDouble", Double.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): StringOrDouble {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Filters.ComparisonFilter.Value.StringOrDouble", "CaseString", String.serializer(), value))
              value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseDouble(json.decodeCase("Filters.ComparisonFilter.Value.StringOrDouble", "CaseDouble", Double.serializer(), value))
              else -> throw UnionSerializationException(value, "expected a string or a number")
            }
          }

          override fun serialize(encoder: Encoder, `value`: StringOrDouble) {
            when(value) {
              is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
              is CaseDouble -> encoder.encodeSerializableValue(Double.serializer(), value.value)
            }
          }
        }
      }

      public object Serializer : KSerializer<Value> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.openai.model.Filters.ComparisonFilter.Value", PolymorphicKind.SEALED) {
          element("CaseString", String.serializer().descriptor)
          element("CaseDouble", Double.serializer().descriptor)
          element("CaseBoolean", Boolean.serializer().descriptor)
          element("CaseStringOrDoubleList", ListSerializer(StringOrDouble.serializer()).descriptor)
        }

        override fun deserialize(decoder: Decoder): Value {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Filters.ComparisonFilter.Value", "CaseString", String.serializer(), value))
            value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseDouble(json.decodeCase("Filters.ComparisonFilter.Value", "CaseDouble", Double.serializer(), value))
            value is JsonPrimitive && !value.isString && value.booleanOrNull != null -> CaseBoolean(json.decodeCase("Filters.ComparisonFilter.Value", "CaseBoolean", Boolean.serializer(), value))
            value is JsonArray -> CaseStringOrDoubleList(json.decodeCase("Filters.ComparisonFilter.Value", "CaseStringOrDoubleList", ListSerializer(StringOrDouble.serializer()), value))
            else -> throw UnionSerializationException(value, "expected a string, a number, a boolean or an array")
          }
        }

        override fun serialize(encoder: Encoder, `value`: Value) {
          when(value) {
            is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
            is CaseDouble -> encoder.encodeSerializableValue(Double.serializer(), value.value)
            is CaseBoolean -> encoder.encodeSerializableValue(Boolean.serializer(), value.value)
            is CaseStringOrDoubleList -> encoder.encodeSerializableValue(ListSerializer(StringOrDouble.serializer()), value.value)
          }
        }
      }
    }
  }

  /**
   * Combine multiple filters using `and` or `or`.
   */
  @Serializable
  public data class CompoundFilter(
    public val type: Type,
    public val filters: List<Filters>,
  ) : Filters {
    @Serializable(with = Filters.Serializer::class)
    public sealed interface Filters {
      /**
       * A filter used to compare a specified attribute key to a given value using a defined comparison operation.
       *
       */
      @Serializable
      public data class ComparisonFilter(
        @Required
        public val type: Type = Type.Eq,
        public val key: String,
        public val `value`: Value,
      ) : Filters {
        @Serializable
        public enum class Type(
          public val `value`: String,
        ) {
          @SerialName("eq")
          Eq("eq"),
          @SerialName("ne")
          Ne("ne"),
          @SerialName("gt")
          Gt("gt"),
          @SerialName("gte")
          Gte("gte"),
          @SerialName("lt")
          Lt("lt"),
          @SerialName("lte")
          Lte("lte"),
          ;
        }

        /**
         * The value to compare against the attribute key; supports string, number, or boolean types.
         */
        @Serializable(with = Value.Serializer::class)
        public sealed interface Value {
          @Serializable
          @JvmInline
          public value class CaseString(
            public val `value`: String,
          ) : Value

          @Serializable
          @JvmInline
          public value class CaseDouble(
            public val `value`: Double,
          ) : Value

          @Serializable
          @JvmInline
          public value class CaseBoolean(
            public val `value`: Boolean,
          ) : Value

          @Serializable
          @JvmInline
          public value class CaseStringOrDoubleList(
            public val `value`: List<StringOrDouble>,
          ) : Value

          @Serializable(with = StringOrDouble.Serializer::class)
          public sealed interface StringOrDouble {
            @Serializable
            @JvmInline
            public value class CaseString(
              public val `value`: String,
            ) : StringOrDouble

            @Serializable
            @JvmInline
            public value class CaseDouble(
              public val `value`: Double,
            ) : StringOrDouble

            public object Serializer : KSerializer<StringOrDouble> {
              @OptIn(
                InternalSerializationApi::class,
                ExperimentalSerializationApi::class,
              )
              override val descriptor: SerialDescriptor =
                  buildSerialDescriptor("io.openai.model.Filters.CompoundFilter.Filters.ComparisonFilter.Value.StringOrDouble", PolymorphicKind.SEALED) {
                element("CaseString", String.serializer().descriptor)
                element("CaseDouble", Double.serializer().descriptor)
              }

              override fun deserialize(decoder: Decoder): StringOrDouble {
                val value = decoder.decodeSerializableValue(JsonElement.serializer())
                val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
                return when {
                  value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Filters.CompoundFilter.Filters.ComparisonFilter.Value.StringOrDouble", "CaseString", String.serializer(), value))
                  value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseDouble(json.decodeCase("Filters.CompoundFilter.Filters.ComparisonFilter.Value.StringOrDouble", "CaseDouble", Double.serializer(), value))
                  else -> throw UnionSerializationException(value, "expected a string or a number")
                }
              }

              override fun serialize(encoder: Encoder, `value`: StringOrDouble) {
                when(value) {
                  is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
                  is CaseDouble -> encoder.encodeSerializableValue(Double.serializer(), value.value)
                }
              }
            }
          }

          public object Serializer : KSerializer<Value> {
            @OptIn(
              InternalSerializationApi::class,
              ExperimentalSerializationApi::class,
            )
            override val descriptor: SerialDescriptor =
                buildSerialDescriptor("io.openai.model.Filters.CompoundFilter.Filters.ComparisonFilter.Value", PolymorphicKind.SEALED) {
              element("CaseString", String.serializer().descriptor)
              element("CaseDouble", Double.serializer().descriptor)
              element("CaseBoolean", Boolean.serializer().descriptor)
              element("CaseStringOrDoubleList", ListSerializer(StringOrDouble.serializer()).descriptor)
            }

            override fun deserialize(decoder: Decoder): Value {
              val value = decoder.decodeSerializableValue(JsonElement.serializer())
              val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
              return when {
                value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Filters.CompoundFilter.Filters.ComparisonFilter.Value", "CaseString", String.serializer(), value))
                value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseDouble(json.decodeCase("Filters.CompoundFilter.Filters.ComparisonFilter.Value", "CaseDouble", Double.serializer(), value))
                value is JsonPrimitive && !value.isString && value.booleanOrNull != null -> CaseBoolean(json.decodeCase("Filters.CompoundFilter.Filters.ComparisonFilter.Value", "CaseBoolean", Boolean.serializer(), value))
                value is JsonArray -> CaseStringOrDoubleList(json.decodeCase("Filters.CompoundFilter.Filters.ComparisonFilter.Value", "CaseStringOrDoubleList", ListSerializer(StringOrDouble.serializer()), value))
                else -> throw UnionSerializationException(value, "expected a string, a number, a boolean or an array")
              }
            }

            override fun serialize(encoder: Encoder, `value`: Value) {
              when(value) {
                is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
                is CaseDouble -> encoder.encodeSerializableValue(Double.serializer(), value.value)
                is CaseBoolean -> encoder.encodeSerializableValue(Boolean.serializer(), value.value)
                is CaseStringOrDoubleList -> encoder.encodeSerializableValue(ListSerializer(StringOrDouble.serializer()), value.value)
              }
            }
          }
        }
      }

      @Serializable
      @JvmInline
      public value class CaseCompoundFilter(
        public val `value`: io.openai.model.CompoundFilter,
      ) : Filters

      public object Serializer : KSerializer<Filters> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.openai.model.Filters.CompoundFilter.Filters", PolymorphicKind.SEALED) {
          element("ComparisonFilter", ComparisonFilter.serializer().descriptor)
          element("CaseCompoundFilter", io.openai.model.CompoundFilter.serializer().descriptor)
        }

        override fun deserialize(decoder: Decoder): Filters {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
          return when ((value["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
            "eq", "ne", "gt", "gte", "lt", "lte" -> json.decodeCase("Filters.CompoundFilter.Filters", "ComparisonFilter", ComparisonFilter.serializer(), value)
            "and", "or" -> CaseCompoundFilter(json.decodeCase("Filters.CompoundFilter.Filters", "CaseCompoundFilter", io.openai.model.CompoundFilter.serializer(), value))
            else -> throw UnionSerializationException(value, "expected 'type' to be one of [eq, ne, gt, gte, lt, lte, and, or]")
          }
        }

        override fun serialize(encoder: Encoder, `value`: Filters) {
          when(value) {
            is ComparisonFilter -> encoder.encodeSerializableValue(ComparisonFilter.serializer(), value)
            is CaseCompoundFilter -> encoder.encodeSerializableValue(io.openai.model.CompoundFilter.serializer(), value.value)
          }
        }
      }
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("and")
      And("and"),
      @SerialName("or")
      Or("or"),
      ;
    }
  }

  public object Serializer : KSerializer<Filters> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.openai.model.Filters", PolymorphicKind.SEALED) {
      element("ComparisonFilter", ComparisonFilter.serializer().descriptor)
      element("CompoundFilter", CompoundFilter.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Filters {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when ((value["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
        "eq", "ne", "gt", "gte", "lt", "lte" -> json.decodeCase("Filters", "ComparisonFilter", ComparisonFilter.serializer(), value)
        "and", "or" -> json.decodeCase("Filters", "CompoundFilter", CompoundFilter.serializer(), value)
        else -> throw UnionSerializationException(value, "expected 'type' to be one of [eq, ne, gt, gte, lt, lte, and, or]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Filters) {
      when(value) {
        is ComparisonFilter -> encoder.encodeSerializableValue(ComparisonFilter.serializer(), value)
        is CompoundFilter -> encoder.encodeSerializableValue(CompoundFilter.serializer(), value)
      }
    }
  }
}

internal fun admitsFilters(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (value !is JsonObject) return false
  return when ((value["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
    "eq", "ne", "gt", "gte", "lt", "lte" -> admitsFilters_ComparisonFilter(value, json, exact)
    "and", "or" -> admitsFilters_CompoundFilter(value, json, exact)
    else -> false
  }
}

internal fun admitsFilters_ComparisonFilter(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsFilters_ComparisonFilter_Type(property, json, exact) }
  && admitsRequired(value["key"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["value"]) { property -> admitsFilters_ComparisonFilter_Value(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "key", "value" -> true; else -> false } }

internal fun admitsFilters_ComparisonFilter_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Filters.ComparisonFilter.Type.serializer().descriptor)

internal fun admitsFilters_ComparisonFilter_Value(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value is JsonPrimitive && value.isString -> admitsString(value, json, exact)
  value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> admitsDouble(value, json, exact)
  value is JsonPrimitive && !value.isString && value.booleanOrNull != null -> admitsBoolean(value, exact)
  value is JsonArray -> (value as? JsonArray)?.all { item -> admitsFilters_ComparisonFilter_Value_StringOrDouble(item, json, exact) } == true
  else -> false
}

internal fun admitsFilters_ComparisonFilter_Value_StringOrDouble(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value is JsonPrimitive && value.isString -> admitsString(value, json, exact)
  value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> admitsDouble(value, json, exact)
  else -> false
}

internal fun admitsFilters_CompoundFilter(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsFilters_CompoundFilter_Type(property, json, exact) }
  && admitsRequired(value["filters"]) { property -> (property as? JsonArray)?.all { item -> admitsFilters_CompoundFilter_Filters(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "type", "filters" -> true; else -> false } }

internal fun admitsFilters_CompoundFilter_Filters(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (value !is JsonObject) return false
  return when ((value["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
    "eq", "ne", "gt", "gte", "lt", "lte" -> admitsFilters_CompoundFilter_Filters_ComparisonFilter(value, json, exact)
    "and", "or" -> admitsCompoundFilter(value, json, exact)
    else -> false
  }
}

internal fun admitsFilters_CompoundFilter_Filters_ComparisonFilter(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsFilters_CompoundFilter_Filters_ComparisonFilter_Type(property, json, exact) }
  && admitsRequired(value["key"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["value"]) { property -> admitsFilters_CompoundFilter_Filters_ComparisonFilter_Value(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "key", "value" -> true; else -> false } }

internal fun admitsFilters_CompoundFilter_Filters_ComparisonFilter_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Filters.CompoundFilter.Filters.ComparisonFilter.Type.serializer().descriptor)

internal fun admitsFilters_CompoundFilter_Filters_ComparisonFilter_Value(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value is JsonPrimitive && value.isString -> admitsString(value, json, exact)
  value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> admitsDouble(value, json, exact)
  value is JsonPrimitive && !value.isString && value.booleanOrNull != null -> admitsBoolean(value, exact)
  value is JsonArray -> (value as? JsonArray)?.all { item -> admitsFilters_CompoundFilter_Filters_ComparisonFilter_Value_StringOrDouble(item, json, exact) } == true
  else -> false
}

internal fun admitsFilters_CompoundFilter_Filters_ComparisonFilter_Value_StringOrDouble(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value is JsonPrimitive && value.isString -> admitsString(value, json, exact)
  value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> admitsDouble(value, json, exact)
  else -> false
}

internal fun admitsFilters_CompoundFilter_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Filters.CompoundFilter.Type.serializer().descriptor)
