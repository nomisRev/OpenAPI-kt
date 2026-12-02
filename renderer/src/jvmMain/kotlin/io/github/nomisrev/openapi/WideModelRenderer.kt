package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ANY
import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.BOOLEAN
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.INT
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.LIST
import com.squareup.kotlinpoet.LambdaTypeName
import com.squareup.kotlinpoet.MUTABLE_LIST
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.UNIT
import com.squareup.kotlinpoet.joinToCode
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy

private val anyValue = ANY.copy(nullable = true)
private val valuesType = LIST.parameterizedBy(anyValue)
private val mutableValuesType = MUTABLE_LIST.parameterizedBy(anyValue)
private const val serialization = "kotlinx.serialization"
private val descriptorType = ClassName("$serialization.descriptors", "SerialDescriptor")
private val kSerializer = ClassName(serialization, "KSerializer")
private val codecType = kSerializer.parameterizedBy(anyValue)
private val serializer = MemberName(serialization, "serializer")

/**
 * Count the two widest methods of a Kotlin/JVM serializable data class. Both include the receiver
 * and a marker. The serialization plugin allocates an extra seen mask at multiples of 32.
 * A value-class property can unbox in copy-default, but the serialization constructor accepts
 * its nullable representation and has a public bridge with one more marker.
 */
internal fun Model.Object.usesWideModel(config: RenderConfig): Boolean {
    val limit = config.maxDataClassJvmSlots ?: if (KmpTarget.JVM in config.targets) 255 else return false
    val hasAdditional = additionalProperties != Model.Object.AdditionalProperties.False
    val count = properties.size + if (hasAdditional) 1 else 0
    if (count == 0 || isTransparentWrapper && count == 1 && !hasAdditional) return false
    val seenMasks = count / 32 + 1
    if (count * 2L + seenMasks + 3 <= limit) return false

    var copySlots = count + (count + 31) / 32 + 2
    var serializerSlots = count + seenMasks + 2
    var hasValueClass = false
    for (property in properties.values) {
        if (property.isOptionalNullable) continue // Optional<T> is a reference in both methods.
        val type = property.model
        val unboxed = property.isRequired && !type.isNullable
        val wrapper = type.valueClassOrNull(config)
        if (wrapper != null) {
            hasValueClass = true
            if (unboxed && wrapper.hasWideUnderlyingValue(config)) copySlots++
        } else if (unboxed && (type is Model.Primitive.Long || type is Model.Primitive.Double)) {
            copySlots++
            serializerSlots++
        }
    }
    if (hasValueClass) serializerSlots++
    return maxOf(copySlots, serializerSlots) > limit
}

private fun Model.valueClassOrNull(config: RenderConfig): Model.Object? =
    ((if (this is Model.Reference) config.resolve(this) else this) as? Model.Object)?.takeIf { it.isTransparentWrapper }

internal fun Model.Object.hasWideUnderlyingValue(config: RenderConfig): Boolean {
    val property = properties.values.single()
    if (!property.isRequired || property.model.isNullable) return false
    val type = property.model
    return type is Model.Primitive.Long || type is Model.Primitive.Double ||
        type.valueClassOrNull(config)?.hasWideUnderlyingValue(config) == true
}

/** Use the same typed field order for storage, the public accessors, and the serializer.
 * Only generated accessors can place values in the list. Building or copying snapshots it. */
internal fun TypeSpec.Builder.addWideModel(
    owner: ClassName, properties: List<RenderedProperty>, layoutName: String, reserved: Set<String>, serialName: String?,
) {
    val layout = owner.nestedClass(layoutName)
    val builder = owner.nestedClass(freeNestedName("Builder", reserved + layoutName))
    val storage = freeNestedName("fieldValues", reserved)
    val configure = LambdaTypeName.get(receiver = builder, returnType = UNIT)
    primaryConstructor(FunSpec.constructorBuilder().addModifiers(KModifier.PRIVATE).addParameter(storage, valuesType).build())
    addProperty(PropertySpec.builder(storage, valuesType, KModifier.PRIVATE).initializer("%N", storage).build())
    addFunction(FunSpec.constructorBuilder().addParameter("init", configure)
        .callThisConstructor(CodeBlock.of("%T.build(%T.defaults(), init)", layout, layout)).build())
    addFunction(FunSpec.builder("copy").addParameter(ParameterSpec.builder("init", configure).defaultValue("{}").build())
        .returns(owner).addStatement("return %T(%T.build(this.%N.toMutableList(), init))", owner, layout, storage).build())

    val draft = TypeSpec.classBuilder(builder)
        .primaryConstructor(FunSpec.constructorBuilder().addModifiers(KModifier.INTERNAL).addParameter(storage, mutableValuesType).build())
        .addProperty(PropertySpec.builder(storage, mutableValuesType, KModifier.PRIVATE).initializer("%N", storage).build())
    val unchecked = AnnotationSpec.builder(Suppress::class).addMember("%S", "UNCHECKED_CAST").build()
    addAnnotation(unchecked)
    properties.forEachIndexed { index, field ->
        val prop = field.property
        val jsNames = field.parameter.annotations.filter { it.typeName == ClassName("kotlin.js", "JsName") }
        addProperty(PropertySpec.builder(prop.name, prop.type, *prop.modifiers.toTypedArray())
            .addAnnotations(jsNames)
            .getter(FunSpec.getterBuilder().addStatement("return this.%N[%L] as %T", storage, index, prop.type).build()).build())
        draft.addProperty(PropertySpec.builder(prop.name, prop.type).mutable().addAnnotations(jsNames)
            .getter(FunSpec.getterBuilder().addStatement("return %T.assigned(%L, this.%N[%L]) as %T", layout, index, storage, index, prop.type).build())
            .setter(FunSpec.setterBuilder().addParameter("value", prop.type)
                .addStatement("this.%N[%L] = value", storage, index).build()).build())
    }
    addType(draft.build())
    addFunction(FunSpec.builder("equals").addModifiers(KModifier.OVERRIDE).addParameter("other", anyValue)
        .returns(BOOLEAN).addStatement("return other is %T && this.%N == other.%N", owner, storage, storage).build())
    addFunction(FunSpec.builder("hashCode").addModifiers(KModifier.OVERRIDE).returns(INT)
        .addStatement("return this.%N.hashCode()", storage).build())
    addFunction(FunSpec.builder("toString").addModifiers(KModifier.OVERRIDE).returns(STRING)
        .addStatement("return this.%N.mapIndexed { i, value -> %T.kotlinName(i) + %S + value }.joinToString(prefix = %S, postfix = %S)",
            storage, layout, "=", owner.simpleName + "(", ")").build())
    addType(wideSerializer(owner, layout, builder, properties, storage, serialName ?: owner.canonicalName))
}

/** Field metadata is emitted in batches so the JVM method-size limit also holds for large schemas. */
private fun TypeSpec.Builder.addFieldTable(layout: ClassName, fields: List<RenderedProperty>) {
    val field = layout.nestedClass("Field")
    val metadata = TypeSpec.classBuilder(field).addModifiers(KModifier.PRIVATE)
    val constructor = FunSpec.constructorBuilder()
    fun member(name: String, type: TypeName) {
        constructor.addParameter(name, type)
        metadata.addProperty(PropertySpec.builder(name, type).initializer(name).build())
    }
    member("wireName", STRING)
    member("kotlinName", STRING)
    member("optional", BOOLEAN)
    member("nullable", BOOLEAN)
    member("initial", LambdaTypeName.get(returnType = anyValue))
    val codecFactory = LambdaTypeName.get(returnType = codecType)
    constructor.addParameter("codec", codecFactory)
    metadata.addProperty(PropertySpec.builder("codec", codecType).delegate("lazy(codec)").build())
    addType(metadata.primaryConstructor(constructor.build()).build())

    val tableType = LIST.parameterizedBy(field)
    val table = CodeBlock.builder().beginControlFlow("buildList")
    fields.chunked(32).forEachIndexed { index, group ->
        val entries = group.map { property ->
            val optional = property.parameter.defaultValue != null &&
                property.parameter.annotations.none { it.typeName == ClassName(serialization, "Required") }
            CodeBlock.of("%T(%S, %S, %L, %L, { %L }, { %M<%T>() as %T })", field,
                property.jsonName, property.property.name.unescapeBackticks(), optional, property.property.type.isNullable,
                property.parameter.defaultValue ?: CodeBlock.of("this"), serializer, property.property.type, codecType)
        }
        val name = "fields$index"
        addFunction(FunSpec.builder(name).addModifiers(KModifier.PRIVATE).returns(tableType)
            .addCode(CodeBlock.builder().add("return listOf(\n").indent()
                .add("%L,\n", entries.joinToCode(",\n")).unindent().add(")\n").build()).build())
        table.addStatement("addAll(%N())", name)
    }
    addProperty(PropertySpec.builder("fields", tableType, KModifier.PRIVATE).initializer(table.endControlFlow().build()).build())
}

private fun wideSerializer(owner: ClassName, layout: ClassName, builder: ClassName, fields: List<RenderedProperty>, storage: String, serialName: String): TypeSpec {
    val result = TypeSpec.objectBuilder(layout).addModifiers(KModifier.PRIVATE).addSuperinterface(kSerializer.parameterizedBy(owner))
    result.addFieldTable(layout, fields)
    result.addFunction(FunSpec.builder("kotlinName").addParameter("index", INT).returns(STRING)
        .addStatement("return fields[index].kotlinName").build())
    result.addFunction(FunSpec.builder("defaults").returns(mutableValuesType)
        .addStatement("return fields.mapTo(mutableListOf()) { it.initial() }").build())
    result.addFunction(FunSpec.builder("assigned").addParameter("index", INT).addParameter("value", anyValue).returns(anyValue)
        .addStatement("require(value !== this) { %S + fields[index].wireName }", "Missing required property: ").addStatement("return value").build())
    result.addFunction(FunSpec.builder("build").addParameter("values", mutableValuesType)
        .addParameter("init", LambdaTypeName.get(receiver = builder, returnType = UNIT)).returns(valuesType)
        .addStatement("%T(values).init()", builder)
        .addStatement("return values.mapIndexed(::assigned)").build())
    // Resolve child descriptors on demand. A field may refer to this model, including through a collection.
    val skeleton = MemberName("$serialization.descriptors", "buildClassSerialDescriptor")
    result.addProperty(PropertySpec.builder("descriptor", descriptorType, KModifier.OVERRIDE)
        .addAnnotation(AnnotationSpec.builder(ClassName("kotlin", "OptIn")).addMember("%T::class", ClassName(serialization, "SealedSerializationApi")).build())
        .initializer(CodeBlock.builder().add("object : %T by %M(%S, builderAction = {\n", descriptorType, skeleton, serialName)
            .indent().addStatement("fields.forEach { element(it.wireName, %M<%T>().descriptor, isOptional = it.optional) }",
                serializer, UNIT).unindent().add("}) {\n").indent()
            .addStatement("override fun getElementDescriptor(index: Int): %T = fields[index].codec.descriptor", descriptorType)
            .unindent().add("}").build()).build())
    val encodeStructure = MemberName("$serialization.encoding", "encodeStructure")
    result.addFunction(FunSpec.builder("serialize").addModifiers(KModifier.OVERRIDE)
        .addParameter("encoder", ClassName("$serialization.encoding", "Encoder")).addParameter("value", owner)
        .addCode(
            """
            encoder.%M(descriptor) {
                for (index in value.%N.indices) {
                    val field = fields[index]
                    val item = value.%N[index]
                    if (field.optional && item == field.initial()) continue
                    if (field.nullable) {
                        encodeNullableSerializableElement(descriptor, index, field.codec, item)
                    } else {
                        encodeSerializableElement(descriptor, index, field.codec, item)
                    }
                }
            }
            """.trimIndent(),
            encodeStructure, storage, storage,
        ).build())
    val missing = ClassName(serialization, "MissingFieldException")
    result.addFunction(FunSpec.builder("deserialize").addModifiers(KModifier.OVERRIDE)
        .addParameter("decoder", ClassName("$serialization.encoding", "Decoder")).returns(owner)
        .addCode(
            """
            val values = defaults()
            val seen = BooleanArray(values.size)
            decoder.%M(descriptor) {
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
                        if (index == %T.DECODE_DONE) break
                        read(index)
                    }
                }
            }
            val missing = values.indices.filter { !seen[it] && !fields[it].optional }.map { fields[it].wireName }
            if (missing.isNotEmpty()) throw %T(missing, descriptor.serialName)
            return %T(values)
            """.trimIndent(),
            MemberName("$serialization.encoding", "decodeStructure"), ClassName("$serialization.encoding", "CompositeDecoder"),
            missing, owner,
        ).build())
    return result.build()
}
