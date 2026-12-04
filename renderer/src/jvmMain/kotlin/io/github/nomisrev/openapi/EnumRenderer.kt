package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.BOOLEAN
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.DOUBLE
import com.squareup.kotlinpoet.FLOAT
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.INT
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.LONG
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Returns true if this enum has at least one entry whose raw wire value differs from its
 * Kotlin entry name, meaning we need a `value: String` constructor parameter so that the
 * wire value can be retrieved without relying on `@SerialName` (which is only respected by
 * kotlinx.serialization, not by Ktor's `parameter()` / form-data `append()`).
 */
fun Model.Enum.needsValueProperty(): Boolean =
    entryNames().let { names ->
        values.any { enumValue ->
            val v = enumValue.wireValue()
            v != names.nameOf(v).unescapeBackticks()
        }
    }

/**
 * How an enum of JSON numbers or booleans goes over the wire. kotlinx.serialization writes a plain `enum class` as a
 * JSON string, so `{"type": "integer", "enum": [300, 600]}` would send `"300"` and refuse the number `300`
 * (OAS 3.1.1 4.8.24: an instance validates only if it is equal to a member, and `300` is not `"300"`).
 */
internal enum class TypedEnumKind(
    val kotlinType: TypeName,
    val primitiveKind: String,
    val encode: String,
    val decode: String,
) {
    Int(INT, "INT", "encodeInt", "decodeInt"),
    Long(LONG, "LONG", "encodeLong", "decodeLong"),
    Float(FLOAT, "FLOAT", "encodeFloat", "decodeFloat"),
    Double(DOUBLE, "DOUBLE", "encodeDouble", "decodeDouble"),
    Boolean(BOOLEAN, "BOOLEAN", "encodeBoolean", "decodeBoolean"),
}

/**
 * The [TypedEnumKind] of this enum, when it is a set of members all of the declared integer, number or boolean type;
 * `null` for a string enum, rendered as a plain string enum, and for an enum of JSON values ([isJsonPrimitiveEnum]),
 * rendered with its own serializer.
 */
internal fun Model.Enum.typedKind(): TypedEnumKind? {
    val kind = when (inner) {
        is Model.Primitive.Int -> TypedEnumKind.Int
        is Model.Primitive.Long -> TypedEnumKind.Long
        is Model.Primitive.Float -> TypedEnumKind.Float
        is Model.Primitive.Double -> TypedEnumKind.Double
        is Model.Primitive.Boolean -> TypedEnumKind.Boolean
        else -> return null
    }
    val matches = values.isNotEmpty() && values.all { value ->
        when (kind) {
            TypedEnumKind.Int -> value is Model.EnumValue.Int
            TypedEnumKind.Long -> value is Model.EnumValue.Long
            TypedEnumKind.Float -> value is Model.EnumValue.Float
            TypedEnumKind.Double -> value is Model.EnumValue.Double
            TypedEnumKind.Boolean -> value is Model.EnumValue.Boolean
        }
    }
    return kind.takeIf { matches }
}

private val TypedEnumKind?.needsWireText: Boolean
    get() = this == TypedEnumKind.Float || this == TypedEnumKind.Double

private fun Model.EnumValue.typedLiteral(): CodeBlock = when (this) {
    is Model.EnumValue.Int -> CodeBlock.of("%L", value)
    is Model.EnumValue.Long -> value.kotlinLiteral()
    is Model.EnumValue.Float -> CodeBlock.of("%Lf", value)
    is Model.EnumValue.Double -> CodeBlock.of("%L", value)
    is Model.EnumValue.Boolean -> CodeBlock.of("%L", value)
    is Model.EnumValue.String, is Model.EnumValue.Null -> error("Not a typed enum value: $this")
}

/**
 * The `String` form of the enum value [expr] in a path, query, header or form value: the canonical text of a typed
 * enum's number or boolean (`300`, `0.5`, `true`), the wire value of a string enum.
 */
internal fun Model.Enum.wireTextExpr(expr: String): String = when {
    // The content of the JSON value: `a`, `1`, `true`.
    isJsonPrimitiveEnum -> "$expr.value.content"
    typedKind().needsWireText -> "$expr.wireText"
    typedKind() != null -> "$expr.value.toString()"
    needsValueProperty() -> "$expr.value"
    else -> "$expr.toString()"
}

private val PrimitiveSerialDescriptorMember = MemberName("kotlinx.serialization.descriptors", "PrimitiveSerialDescriptor")
private val PrimitiveKindType = ClassName("kotlinx.serialization.descriptors", "PrimitiveKind")
private val SerializationExceptionType =ClassName("kotlinx.serialization", "SerializationException")

/**
 * The nested `Serializer` of a typed enum: it writes and reads the member's `value` as a JSON number or boolean and
 * is strict, a value of another JSON type or one that is not a member is a `SerializationException`.
 */
private fun typedEnumSerializer(enumName: String, kind: TypedEnumKind): TypeSpec {
    val enumClassName = ClassName("", enumName)
    val dollar = "$"
    val deserialize = CodeBlock.builder()
        // Decodes exactly like the primitive it wraps: how lenient that is, is up to the `Json` instance.
        .addStatement("val value = decoder.%L()", kind.decode)
        .addStatement("val member = %L.entries.firstOrNull·{ it.value·==·value }", enumName)
        .addStatement("return member ?: throw %T(%P)", SerializationExceptionType, "$enumName has no member with value ${dollar}value")
        .build()

    return TypeSpec.objectBuilder("Serializer")
        .addModifiers(KModifier.INTERNAL)
        .addSuperinterface(UnionKSerializerType.parameterizedBy(enumClassName))
        .addProperty(
            PropertySpec.builder("descriptor", UnionSerialDescriptorType)
                .addModifiers(KModifier.OVERRIDE)
                .initializer("%M(%S, %T.%L)", PrimitiveSerialDescriptorMember, enumName, PrimitiveKindType, kind.primitiveKind)
                .build()
        )
        .addFunction(
            FunSpec.builder("serialize")
                .addModifiers(KModifier.OVERRIDE)
                .addParameter("encoder", UnionEncoderType)
                .addParameter("value", enumClassName)
                .addStatement("encoder.%L(value.value)", kind.encode)
                .build()
        )
        .addFunction(
            FunSpec.builder("deserialize")
                .addModifiers(KModifier.OVERRIDE)
                .returns(enumClassName)
                .addParameter("decoder", UnionDecoderType)
                .addCode(deserialize)
                .build()
        )
        .build()
}

private val JsonPrimitiveEnumValueType = ClassName("kotlinx.serialization.json", "JsonPrimitive")
private val JsonPrimitiveEnumDecoderType = ClassName("kotlinx.serialization.json", "JsonDecoder")
private val JsonPrimitiveEnumEncoderType = ClassName("kotlinx.serialization.json", "JsonEncoder")
private val JsonPrimitiveEnumNullType = ClassName("kotlinx.serialization.json", "JsonNull")
private val JsonPrimitiveEnumLongOrNull = MemberName("kotlinx.serialization.json", "longOrNull")
private val JsonPrimitiveEnumDoubleOrNull = MemberName("kotlinx.serialization.json", "doubleOrNull")

/** The `JsonPrimitive` of a member of an enum of JSON values, as it is declared: `"a"`, `1`, `1.5`, `true`. */
private fun Model.EnumValue.jsonPrimitiveLiteral(): CodeBlock = when (this) {
    is Model.EnumValue.String -> CodeBlock.of("%T(%S)", JsonPrimitiveEnumValueType, value)
    is Model.EnumValue.Long ->
        if (value in Int.MIN_VALUE..Int.MAX_VALUE) CodeBlock.of("%T(%L)", JsonPrimitiveEnumValueType, value)
        else CodeBlock.of("%T(%L)", JsonPrimitiveEnumValueType, value.kotlinLiteral())
    is Model.EnumValue.Int -> CodeBlock.of("%T(%L)", JsonPrimitiveEnumValueType, value)
    is Model.EnumValue.Double -> CodeBlock.of("%T(%L)", JsonPrimitiveEnumValueType, value)
    is Model.EnumValue.Float -> CodeBlock.of("%T(%Lf)", JsonPrimitiveEnumValueType, value)
    is Model.EnumValue.Boolean -> CodeBlock.of("%T(%L)", JsonPrimitiveEnumValueType, value)
    is Model.EnumValue.Null -> error("A null member is no entry: $this")
}

/**
 * The nested `Serializer` of an enum of JSON values ([isJsonPrimitiveEnum]): it reads a JSON value and finds the entry
 * whose `value` is that value, and writes the entry's `value` as declared. A string member is only that string; a
 * number member is any spelling of its number (`1` is `1.0`); a boolean member only the boolean (`"true"` is no `true`).
 * A value that is no member is a `SerializationException` that names the enum and its members.
 */
private fun jsonPrimitiveEnumSerializer(enumName: String, members: String): TypeSpec {
    val enumClassName = ClassName("", enumName)
    val onlyJson = "Enums of JSON values currently only supported for Json"
    val matches = FunSpec.builder("matches")
        .addModifiers(KModifier.PRIVATE)
        .returns(BOOLEAN)
        .addParameter("member", JsonPrimitiveEnumValueType)
        .addParameter("value", JsonPrimitiveEnumValueType)
        .addCode(
            CodeBlock.builder()
                .beginControlFlow("return when")
                .addStatement("member.isString || value.isString -> member.isString == value.isString && member.content == value.content")
                .addStatement("value is %T -> false", JsonPrimitiveEnumNullType)
                .addStatement("member.content == value.content -> true")
                .beginControlFlow("else ->")
                .addStatement("val memberLong = member.%M", JsonPrimitiveEnumLongOrNull)
                .addStatement("val valueLong = value.%M", JsonPrimitiveEnumLongOrNull)
                .addStatement("if (memberLong != null && valueLong != null) memberLong == valueLong")
                .addStatement("else member.%M?.let { it == value.%M } == true", JsonPrimitiveEnumDoubleOrNull, JsonPrimitiveEnumDoubleOrNull)
                .endControlFlow()
                .endControlFlow()
                .build()
        )
        .build()
    val deserialize = CodeBlock.builder()
        .addStatement("val input = requireNotNull(decoder as? %T) { %S }", JsonPrimitiveEnumDecoderType, onlyJson)
        .addStatement("val value = input.decodeJsonElement()")
        .addStatement(
            "val member = (value as? %T)?.let { primitive -> %L.entries.firstOrNull { matches(it.value, primitive) } }",
            JsonPrimitiveEnumValueType, enumName,
        )
        .addStatement(
            "return member ?: throw %T(%S + value + %S)",
            SerializationExceptionType, "$enumName has no member with value ", "; its members are $members",
        )
        .build()

    return TypeSpec.objectBuilder("Serializer")
        .addSuperinterface(UnionKSerializerType.parameterizedBy(enumClassName))
        .addProperty(
            PropertySpec.builder("descriptor", UnionSerialDescriptorType)
                .addModifiers(KModifier.OVERRIDE)
                // As `JsonPrimitive.serializer().descriptor`, under the name of the enum.
                .initializer("%M(%S, %T.STRING)", PrimitiveSerialDescriptorMember, enumName, PrimitiveKindType)
                .build()
        )
        .addFunction(
            FunSpec.builder("serialize")
                .addModifiers(KModifier.OVERRIDE)
                .addParameter("encoder", UnionEncoderType)
                .addParameter("value", enumClassName)
                .addStatement("val output = requireNotNull(encoder as? %T) { %S }", JsonPrimitiveEnumEncoderType, onlyJson)
                .addStatement("output.encodeJsonElement(value.value)")
                .build()
        )
        .addFunction(
            FunSpec.builder("deserialize")
                .addModifiers(KModifier.OVERRIDE)
                .returns(enumClassName)
                .addParameter("decoder", UnionDecoderType)
                .addCode(deserialize)
                .build()
        )
        .addFunction(matches)
        .build()
}

/**
 * An enum of JSON values ([isJsonPrimitiveEnum]): a closed enum whose `value` is the member as a `JsonPrimitive`
 * (`A(JsonPrimitive("a"))`, `` `1`(JsonPrimitive(1)) ``), read and written by its [jsonPrimitiveEnumSerializer].
 */
private fun Model.Enum.toJsonPrimitiveEnumTypeSpec(
    config: RenderConfig,
    enumName: String,
    parentInterface: ClassName?,
    serialName: String?,
): TypeSpec {
    val entryNames = entryNames()
    return TypeSpec.enumBuilder(enumName)
        .addAnnotation(AnnotationSpec.builder(Serializable::class).addMember("with = %L.Serializer::class", enumName).build())
        .primaryConstructor(FunSpec.constructorBuilder().addParameter("value", JsonPrimitiveEnumValueType).build())
        .addProperty(PropertySpec.builder("value", JsonPrimitiveEnumValueType).initializer("value").build())
        .apply {
            serialName?.let { addAnnotation(AnnotationSpec.builder(SerialName::class).addMember("%S", it).build()) }
            parentInterface?.let(::addSuperinterface)
            values.forEach { enumValue ->
                val entryName = entryNames.nameOf(enumValue)
                val entry = TypeSpec.anonymousClassBuilder().addSuperclassConstructorParameter(enumValue.jsonPrimitiveLiteral())
                if (KmpTarget.JS in config.targets && entryName.needsJsName()) {
                    entry.addAnnotation(
                        AnnotationSpec.builder(ClassName("kotlin.js", "JsName"))
                            .addMember("%S", entryName.toJsNameValue())
                            .build()
                    )
                }
                addEnumConstant(entryName, entry.build())
            }
            addType(jsonPrimitiveEnumSerializer(enumName, values.joinToString(", ") { it.jsonText() }))
        }
        .admits(config, context) { rendered -> enumAdmits(config, rendered) }
        .build()
}

fun Model.Enum.toTypeSpec(
    config: RenderConfig,
    parentInterface: ClassName? = null,
    serialName: String? = null,
    nameOverride: String? = null,
    overrideValueProperty: Boolean = false,
): TypeSpec {
    val className = context.toClassName(config)
    if (isJsonPrimitiveEnum) {
        return toJsonPrimitiveEnumTypeSpec(config, nameOverride ?: className.simpleName, parentInterface, serialName)
    }
    val typed = typedKind().takeIf { !overrideValueProperty }
    val withWireText = typed.needsWireText
    val enumName = nameOverride ?: className.simpleName
    val withValue = typed != null || needsValueProperty() || overrideValueProperty
    val valueType = typed?.kotlinType ?: STRING
    return TypeSpec.enumBuilder(enumName)
        .addAnnotation(
            if (typed != null) {
                AnnotationSpec.builder(Serializable::class).addMember("with = %L.Serializer::class", enumName).build()
            } else {
                AnnotationSpec.builder(Serializable::class).build()
            }
        )
        .apply {
            if (withValue) {
                primaryConstructor(
                    FunSpec.constructorBuilder()
                        .addParameter(ParameterSpec.builder("value", valueType).build())
                        .apply { if (withWireText) addParameter("wireText", STRING) }
                        .build()
                )
                addProperty(
                    PropertySpec.builder("value", valueType)
                        .apply {
                            if (overrideValueProperty) {
                                addModifiers(KModifier.OVERRIDE)
                            }
                        }
                        .initializer("value")
                        .build()
                )
            }

            serialName?.let { value ->
                addAnnotation(
                    AnnotationSpec.builder(SerialName::class)
                        .addMember("%S", value)
                        .build()
                )
            }
            parentInterface?.let(::addSuperinterface)

            val entryNames = entryNames()
            values.distinctBy { it.wireValue() }.forEach { enumValue ->
                val rawValue = enumValue.wireValue()
                val entryName = entryNames.nameOf(rawValue)
                val entry = TypeSpec.anonymousClassBuilder()

                // A typed enum's `Serializer` writes the entry's `value`, so it needs no `@SerialName`.
                if (typed == null && rawValue != entryName.unescapeBackticks()) {
                    entry.addAnnotation(AnnotationSpec.builder(SerialName::class).addMember("%S", rawValue).build())
                }
                // When the enum has a value constructor, every entry must supply the wire value,
                // even those whose rawValue matches their Kotlin entry name.
                if (typed != null) {
                    entry.addSuperclassConstructorParameter(enumValue.typedLiteral())
                    if (withWireText) entry.addSuperclassConstructorParameter("%S", rawValue)
                } else if (withValue) {
                    entry.addSuperclassConstructorParameter("%S", rawValue)
                }

                if (KmpTarget.JS in config.targets && entryName.needsJsName()) {
                    entry.addAnnotation(
                        AnnotationSpec.builder(ClassName("kotlin.js", "JsName"))
                            .addMember("%S", entryName.toJsNameValue())
                            .build()
                    )
                }

                addEnumConstant(entryName, entry.build())
            }

            if (withWireText) addProperty(PropertySpec.builder("wireText", STRING, KModifier.INTERNAL).initializer("wireText").build())
            if (typed != null) addType(typedEnumSerializer(enumName, typed))
        }
        .admits(config, context) { rendered -> enumAdmits(config, rendered, plainString = overrideValueProperty) }
        .build()
}

fun Model.Enum.toFileSpec(config: RenderConfig): FileSpec {
    val className = context.toClassName(config)
    return FileSpec.builder(className.packageName, className.simpleName)
        .addType(toTypeSpec(config))
        .build()
}
