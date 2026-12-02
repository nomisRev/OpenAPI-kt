@file:Suppress("TooManyFunctions")

package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.Dynamic
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.LambdaTypeName
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.TypeVariableName
import com.squareup.kotlinpoet.WildcardTypeName
import com.squareup.kotlinpoet.asClassName
import com.squareup.kotlinpoet.joinToCode
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import kotlin.jvm.JvmInline

private val UuidType = ClassName("kotlin.uuid", "Uuid")
private val LocalDateType = ClassName("kotlinx.datetime", "LocalDate")
private val InstantType = ClassName("kotlin.time", "Instant")
private val ExperimentalUuidApiType = ClassName("kotlin.uuid", "ExperimentalUuidApi")
private val JsonElementType = ClassName("kotlinx.serialization.json", "JsonElement")
private val JsonArrayType = ClassName("kotlinx.serialization.json", "JsonArray")
private val JsonObjectType = ClassName("kotlinx.serialization.json", "JsonObject")
private val JsonEncoderType = ClassName("kotlinx.serialization.json", "JsonEncoder")
private val JsonDecoderType = ClassName("kotlinx.serialization.json", "JsonDecoder")
private val KSerializerType = ClassName("kotlinx.serialization", "KSerializer")
private val KeepGeneratedSerializerType = ClassName("kotlinx.serialization", "KeepGeneratedSerializer")
private val SerialDescriptorType = ClassName("kotlinx.serialization.descriptors", "SerialDescriptor")
private val DecoderType = ClassName("kotlinx.serialization.encoding", "Decoder")
private val EncoderType = ClassName("kotlinx.serialization.encoding", "Encoder")
private val OptInType = ClassName("kotlin", "OptIn")
private val EncodeDefaultType = ClassName("kotlinx.serialization", "EncodeDefault")
private val EncodeDefaultModeType = EncodeDefaultType.nestedClass("Mode")
private val MapType = ClassName("kotlin.collections", "Map")
internal val SerializerMember = MemberName("kotlinx.serialization.builtins", "serializer")
internal val NullableMember = MemberName("kotlinx.serialization.builtins", "nullable")
internal val ListSerializerMember = MemberName("kotlinx.serialization.builtins", "ListSerializer")
internal val MapSerializerMember = MemberName("kotlinx.serialization.builtins", "MapSerializer")
internal val ByteArraySerializerMember = MemberName("kotlinx.serialization.builtins", "ByteArraySerializer")

@Suppress("CyclomaticComplexMethod", "LongMethod")
fun Model.Object.toTypeSpec(
    config: RenderConfig,
    parentInterface: ClassName? = null,
    serialName: String? = null,
    nameOverride: String? = null,
    overridePropertyNames: Set<String> = emptySet(),
    classNameOverride: ClassName? = null,
    externalTypeNames: Map<ClassName, TypeName> = emptyMap(),
    discriminatorTag: DiscriminatorTag? = null,
): TypeSpec {
    val className = context.toClassName(config)
    val effectiveClassName = classNameOverride ?: if (nameOverride != null) {
        val enclosing = className.enclosingClassName()
        enclosing?.nestedClass(nameOverride) ?: ClassName(className.packageName, nameOverride)
    } else className
    val simpleName = classNameOverride?.simpleName ?: nameOverride ?: className.simpleName
    // When the class is renamed or moved, nested type references still use the old name.
    // Build a corrected ClassName so nested types resolve against the rendered owner.
    val propertyNames = propertyNames()
    val renderedProperties = properties.map { [jsonName, prop] ->
        renderProperty(
            jsonName = jsonName,
            paramName = propertyNames[jsonName],
            property = prop,
            config = config,
            originalClassName = className,
            effectiveClassName = effectiveClassName,
            isOverride = jsonName in overridePropertyNames,
            externalTypeNames = externalTypeNames,
            packageName = className.packageName,
        )
    }
    val additionalProperty = renderAdditionalProperty(config, className, effectiveClassName, externalTypeNames)
    val allProperties = renderedProperties + listOfNotNull(additionalProperty?.rendered)
    val isValueClass = isTransparentWrapper && allProperties.size == 1 && additionalProperty == null
    // A value class is its bare value on the wire, so it has no object to put a tag in.
    val caseTag = discriminatorTag?.takeUnless { isValueClass }

    val wide = usesWideModel(config)
    val builder = when {
        wide -> TypeSpec.classBuilder(simpleName)

        // A schema that had properties in the spec but all were stripped by the Read/Write context
        // split must render as a plain `class` (zero constructor parameters), not a `data object`.
        // A `data object` is a singleton which is semantically wrong for a schema with fields.
        // Note: `data class` with zero parameters is not valid Kotlin, so a plain class is used.
        allProperties.isEmpty() && hadPropertiesBeforeStripping ->
            TypeSpec.classBuilder(simpleName)
                .primaryConstructor(FunSpec.constructorBuilder().build())

        allProperties.isEmpty() -> TypeSpec.objectBuilder(simpleName).addModifiers(KModifier.DATA)

        // Only synthetic wrappers around non-object schemas (scalars, arrays, maps, free-form JSON)
        // render as a `value class`: kotlinx.serialization encodes a value class as its bare
        // underlying value, which is exactly their wire format. A real object schema with a single
        // property is `{"name": value}` on the wire and falls through to `data class` below.
        isValueClass -> {
            TypeSpec.classBuilder(simpleName)
                .addModifiers(KModifier.VALUE)
                .primaryConstructor(
                    FunSpec.constructorBuilder()
                        .addParameter(allProperties.single().parameter)
                        .build()
                )
                .apply {
                    if (KmpTarget.JVM in config.targets) {
                        addAnnotation(JvmInline::class)
                    }
                }
        }

        else -> {
            TypeSpec.classBuilder(simpleName)
                .addModifiers(KModifier.DATA)
                .primaryConstructor(
                    FunSpec.constructorBuilder()
                        .apply { allProperties.forEach { addParameter(it.parameter) } }
                        .build()
                )
        }
    }

    if (!wide && allProperties.isNotEmpty()) {
        allProperties.forEach { builder.addProperty(it.property) }
    }

    serialName?.let { value ->
        builder.addAnnotation(
            AnnotationSpec.builder(SerialName::class)
                .addMember("%S", value)
                .build()
        )
    }
    parentInterface?.let(builder::addSuperinterface)

    description
        ?.takeIf { it.isNotBlank() }
        ?.let { builder.addKdoc("%L\n", it.escapeForKdoc()) }

    // `@OptIn` is not repeatable, so every marker this class needs goes into a single annotation.
    // `@EncodeDefault` is experimental before kotlinx.serialization 1.11.
    val optInMarkers = listOfNotNull(
        ExperimentalUuidApiType.takeIf { allProperties.any { it.usesUuid } },
        ExperimentalSerializationApi::class.asClassName()
            .takeIf { wide || additionalProperty != null || caseTag != null || allProperties.any { it.usesEncodeDefault } },
    )
    if (optInMarkers.isNotEmpty()) {
        builder.addAnnotation(
            AnnotationSpec.builder(OptInType)
                .apply { optInMarkers.forEach { addMember("%T::class", it) } }
                .build()
        )
    }

    inline
        .toList()
        .sortedBy { (it as Model.ContextHolder).context.toClassName(config).canonicalName }
        .mapNotNull { model ->
            val modelClassName = (model as? Model.ContextHolder)?.context?.toClassName(config)
            val externalTargetClassName =
                modelClassName?.let { externalTypeNames[it.copy(nullable = false)] } as? ClassName
            if (externalTargetClassName != null && externalTargetClassName.enclosingClassName() != effectiveClassName) {
                return@mapNotNull null
            }
            val childClassNameOverride = when {
                externalTargetClassName != null && externalTargetClassName.enclosingClassName() == effectiveClassName ->
                    externalTargetClassName

                effectiveClassName != className ->
                    ((model as? Model.ContextHolder)?.context?.toClassName(config))
                        ?.remapNestedClassName(className, effectiveClassName) as? ClassName

                else -> null
            }
            when (model) {
                is Model.Enum -> model.toTypeSpec(config, nameOverride = childClassNameOverride?.simpleName)
                is Model.Object -> model.toTypeSpec(
                    config,
                    classNameOverride = childClassNameOverride,
                    externalTypeNames = externalTypeNames,
                )

                is Model.Union -> model.toTypeSpec(config, classNameOverride = childClassNameOverride)

                is Model.ByteArray,
                is Model.RawResponse,
                is Model.Collection,
                is Model.Dictionary,
                is Model.Date,
                is Model.DateTime,
                is Model.DiscriminatedObject,
                is Model.FreeFormJson,
                is Model.Primitive,
                is Model.Reference,
                is Model.Uuid -> null
            }
        }
        .forEach(builder::addType)

    val nestedNames = builder.typeSpecs.mapNotNullTo(mutableSetOf()) { it.name }
    val reserved = if (wide) nestedNames + simpleName + allProperties.map { it.property.name.unescapeBackticks() } else nestedNames
    val serializerName = freeNestedName("Serializer", reserved)
    val wideDelegate = if (wide) {
        val name = freeNestedName("Fields", reserved + serializerName)
        builder.addWideModel(effectiveClassName, allProperties, name, reserved + serializerName, serialName)
        CodeBlock.of("%T.%N", effectiveClassName, name)
    } else null
    if (additionalProperty != null || caseTag != null) {
        if (!wide) builder.addAnnotation(AnnotationSpec.builder(KeepGeneratedSerializerType).build())
        builder.addAnnotation(
            AnnotationSpec.builder(Serializable::class)
                .addMember("with = %T.%N::class", effectiveClassName, serializerName)
                .build()
        )
    } else if (wideDelegate != null) {
        builder.addType(TypeSpec.objectBuilder(serializerName)
            .addSuperinterface(KSerializerType.parameterizedBy(effectiveClassName), wideDelegate).build())
        builder.addAnnotation(AnnotationSpec.builder(Serializable::class)
            .addMember("with = %T.%N::class", effectiveClassName, serializerName).build())
    } else {
        builder.addAnnotation(Serializable::class)
    }

    val admitsScope = AdmitsScope(config) { model ->
        val raw = model.toTypeName(config).remapTypeNames(externalTypeNames)
        if (className != effectiveClassName) raw.remapNestedClassName(className, effectiveClassName) else raw
    }
    builder.admits(config, context) {
        objectAdmits(
            scope = admitsScope,
            wrapped = isValueClass,
            keepsAdditional = additionalProperty != null,
            additional = (additionalProperty?.kind as? AdditionalPropertyKind.Typed)?.valueType,
            tag = caseTag,
        )
    }

    val generated = wideDelegate ?: CodeBlock.of("%T.generatedSerializer()", effectiveClassName)
    when {
        additionalProperty != null && caseTag != null -> {
            val additionalName = freeNestedName("AdditionalPropertiesSerializer", reserved + serializerName)
            builder.addType(
                serializerTypeSpec(effectiveClassName, renderedProperties, additionalProperty.kind, additionalName, wideDelegate)
            )
            builder.addType(
                taggedCaseSerializerTypeSpec(config, serializerName, effectiveClassName, CodeBlock.of("%N", additionalName), caseTag)
            )
        }

        additionalProperty != null -> builder.addType(
            serializerTypeSpec(effectiveClassName, renderedProperties, additionalProperty.kind, serializerName, wideDelegate)
        )

        caseTag != null ->
            builder.addType(taggedCaseSerializerTypeSpec(config, serializerName, effectiveClassName, generated, caseTag))
    }

    return builder.build()
}

fun Model.Object.toFileSpec(config: RenderConfig): FileSpec {
    val className = context.toClassName(config)
    return FileSpec.builder(className.packageName, className.simpleName)
        .addType(toTypeSpec(config))
        .apply {
            if (needsJsonObjectImport()) {
                addImport("kotlinx.serialization.json", "jsonObject")
            }
        }
        .build()
}

/**
 * The property [jsonName] as the class of this object declares it, its name and type: what a union case that wraps
 * the class forwards for a member of the sealed interface.
 */
internal fun Model.Object.renderedPropertyOrNull(jsonName: String, config: RenderConfig): PropertySpec? {
    val property = properties[jsonName] ?: return null
    val className = context.toClassName(config)
    return renderProperty(jsonName, propertyNames()[jsonName], property, config, className, className, packageName = className.packageName)
        .property
}

internal data class RenderedProperty(
    val jsonName: String,
    val parameter: ParameterSpec,
    val property: PropertySpec,
    val usesUuid: Boolean,
    val usesEncodeDefault: Boolean = false,
)

private sealed interface AdditionalPropertyKind {
    data object Json : AdditionalPropertyKind

    /** [serializer] names the serializer of [valueType] as the rendered class refers to that type. */
    data class Typed(val valueType: Model, val serializer: CodeBlock) : AdditionalPropertyKind
}

private data class RenderedAdditionalProperty(
    val rendered: RenderedProperty,
    val kind: AdditionalPropertyKind,
)

@Suppress("CyclomaticComplexMethod")
private fun renderProperty(
    jsonName: String,
    /** The name of the property among those of its class, [PropertyNames]. */
    paramName: String,
    property: Model.Object.Property,
    config: RenderConfig,
    originalClassName: ClassName? = null,
    effectiveClassName: ClassName? = null,
    isOverride: Boolean = false,
    externalTypeNames: Map<ClassName, TypeName> = emptyMap(),
    packageName: String = (effectiveClassName ?: originalClassName)?.packageName.orEmpty(),
): RenderedProperty {
    val unescapedParamName = paramName.unescapeBackticks()
    val rawTypeName = property.model.toTypeName(config).remapTypeNames(externalTypeNames)
    val remappedTypeName =
        if (originalClassName != null && effectiveClassName != null && originalClassName != effectiveClassName)
            rawTypeName.remapNestedClassName(originalClassName, effectiveClassName)
        else rawTypeName
    // Optional and nullable: absent, `null` and a value are three states (see `OptionalRenderer.kt`).
    val isOptionalNullable = property.isOptionalNullable
    val typeName =
        if (isOptionalNullable) config.optionalOf(packageName, remappedTypeName)
        else remappedTypeName.copy(nullable = property.model.isNullable || !property.isRequired)
    val literalDefault = property.model.defaultLiteral(
        config = config,
        originalClassName = originalClassName,
        renderedClassName = effectiveClassName,
        externalTypeNames = externalTypeNames,
    )
    // An optional property that is not nullable renders as `T? = null`, but `null` is not a valid value on
    // the wire: when unset it must be omitted. `@EncodeDefault(NEVER)` makes that independent of the user's
    // `Json { encodeDefaults }`, which is `true` in Ktor's `DefaultJson`. An optional and nullable property is
    // `Optional<T>`, whose `Absent` default is omitted the same way while `Null` is still written.
    val omitWhenUnset = !property.isRequired

    val parameter = ParameterSpec.builder(paramName, typeName)
        .apply {
            if (unescapedParamName != jsonName) {
                addAnnotation(
                    AnnotationSpec.builder(SerialName::class)
                        .addMember("%S", jsonName)
                        .build()
                )
            }
            if (KmpTarget.JS in config.targets && paramName.needsJsName()) {
                addAnnotation(
                    AnnotationSpec.builder(ClassName("kotlin.js", "JsName"))
                        .addMember("%S", paramName.toJsNameValue())
                        .build()
                )
            }
            if (property.isRequired && literalDefault != null) {
                addAnnotation(Required::class)
            }
            if (omitWhenUnset) {
                addAnnotation(
                    AnnotationSpec.builder(EncodeDefaultType)
                        .addMember("%T.%L", EncodeDefaultModeType, "NEVER")
                        .build()
                )
            }

            when {
                isOptionalNullable -> defaultValue(config.optionalAbsent(packageName))
                !property.isRequired -> defaultValue(CodeBlock.of("null"))
                property.model.isNullable && literalDefault != null && property.model.unionForDefault(config) == null ->
                    defaultValue(CodeBlock.of("null"))
                literalDefault != null ->
                    defaultValue(
                        literalDefault.checkedForType(typeName) {
                            "property '$jsonName' of ${(effectiveClassName ?: originalClassName)?.simpleNames?.joinToString(".")}"
                        }
                    )
            }
        }
        .build()

    val property = PropertySpec.builder(paramName, typeName)
        .apply { if (isOverride) addModifiers(KModifier.OVERRIDE) }
        .initializer(paramName)
        .build()

    return RenderedProperty(jsonName, parameter, property, typeName.usesExperimentalUuid(), omitWhenUnset)
}

private fun Model.Object.renderAdditionalProperty(
    config: RenderConfig,
    originalClassName: ClassName,
    effectiveClassName: ClassName,
    externalTypeNames: Map<ClassName, TypeName>,
): RenderedAdditionalProperty? =
    when (val ap = additionalProperties) {
        is Model.Object.AdditionalProperties.Allowed ->
            if (ap.value) renderJsonObjectAdditionalProperty() else null

        // Additional properties of any JSON are any JSON object, as `additionalProperties: true` is: the same
        // `JsonObject`, decoded and encoded as they are.
        is Model.Object.AdditionalProperties.Schema if (ap.value as? Model.FreeFormJson)?.isAnyJson == true ->
            renderJsonObjectAdditionalProperty()

        is Model.Object.AdditionalProperties.Schema -> {
            // The inline type of the values is declared in the rendered class, as the types of the properties are
            // (`renderProperty`): when the class is rendered under another name, it is named there.
            val rawValueType = ap.value.toTypeName(config).remapTypeNames(externalTypeNames)
            val valueType =
                if (originalClassName != effectiveClassName)
                    rawValueType.remapNestedClassName(originalClassName, effectiveClassName)
                else rawValueType
            val typeName = MapType.parameterizedBy(STRING, valueType).copy(nullable = true)
            val parameter = ParameterSpec.builder("additional", typeName)
                .defaultValue(CodeBlock.of("null"))
                .build()
            val property = PropertySpec.builder("additional", typeName)
                .initializer("additional")
                .build()
            RenderedAdditionalProperty(
                RenderedProperty("additional", parameter, property, typeName.usesExperimentalUuid()),
                AdditionalPropertyKind.Typed(
                    ap.value,
                    ap.value.serializerCode(config, originalClassName, effectiveClassName, externalTypeNames),
                )
            )
        }
    }

private fun renderJsonObjectAdditionalProperty(): RenderedAdditionalProperty {
    val typeName = JsonObjectType.copy(nullable = true)
    val parameter = ParameterSpec.builder("additional", typeName)
        .defaultValue(CodeBlock.of("null"))
        .build()
    val property = PropertySpec.builder("additional", typeName)
        .initializer("additional")
        .build()
    return RenderedAdditionalProperty(
        RenderedProperty("additional", parameter, property, usesUuid = false),
        AdditionalPropertyKind.Json
    )
}

private fun serializerTypeSpec(
    className: ClassName,
    renderedProperties: List<RenderedProperty>,
    additionalPropertyKind: AdditionalPropertyKind,
    name: String,
    wideDelegate: CodeBlock?,
): TypeSpec =
    TypeSpec.objectBuilder(name)
        .addSuperinterface(KSerializerType.parameterizedBy(className))
        .addProperty(
            PropertySpec.builder("descriptor", SerialDescriptorType)
                .addModifiers(KModifier.OVERRIDE)
                .initializer("%L.descriptor", wideDelegate ?: CodeBlock.of("generatedSerializer()"))
                .build()
        )
        .addProperty(
            PropertySpec.builder("knownNames", Set::class.asClassName().parameterizedBy(STRING), KModifier.PRIVATE)
                .initializer("setOf(%L)", renderedProperties.joinToCode { CodeBlock.of("%S", it.jsonName) })
                .build()
        )
        .addFunction(
            FunSpec.builder("serialize")
                .addModifiers(KModifier.OVERRIDE)
                .addParameter("encoder", EncoderType)
                .addParameter("value", className)
                .addCode(
                    serializerSerializeCode(className, additionalPropertyKind, wideDelegate)
                )
                .build()
        )
        .addFunction(
            FunSpec.builder("deserialize")
                .addModifiers(KModifier.OVERRIDE)
                .returns(className)
                .addParameter("decoder", DecoderType)
                .addCode(
                    serializerDeserializeCode(additionalPropertyKind, wideDelegate)
                )
                .build()
        )
        .build()

/**
 * The case of a discriminated base that [tags] select in the property [discriminator]. A case of several tags has the
 * property itself (an enum of them), and its serializer only checks it.
 */
data class DiscriminatorTag(val discriminator: String, val tags: List<String>)

/** The serializer of a case: [delegate], the class's own, with the case's tag (`TaggedCaseSerializer`). */
private fun taggedCaseSerializerTypeSpec(
    config: RenderConfig,
    name: String,
    className: ClassName,
    delegate: CodeBlock,
    tag: DiscriminatorTag,
): TypeSpec =
    TypeSpec.objectBuilder(name)
        .superclass(config.taggedCaseSerializerClassName().parameterizedBy(className))
        .addSuperclassConstructorParameter("%L", delegate)
        .addSuperclassConstructorParameter("%S", tag.discriminator)
        .addSuperclassConstructorParameter(
            tag.tags.singleOrNull()?.let { CodeBlock.of("%S", it) }
                ?: CodeBlock.of("setOf(%L)", tag.tags.joinToCode { CodeBlock.of("%S", it) })
        )
        .build()

/** [preferred], or the first of `preferred2`, `preferred3`... that is not in [taken]. */
internal fun freeNestedName(preferred: String, taken: Set<String>): String =
    generateSequence(1) { it + 1 }
        .map { if (it == 1) preferred else "$preferred$it" }
        .first { it !in taken }

private fun serializerSerializeCode(
    className: ClassName,
    additionalPropertyKind: AdditionalPropertyKind,
    wideDelegate: CodeBlock?,
): CodeBlock =
    CodeBlock.builder()
        .addStatement("val json = (encoder as %T).json", JsonEncoderType)
        .addStatement(
            "val known = json.encodeToJsonElement(%L, %L) as %T",
            wideDelegate ?: CodeBlock.of("generatedSerializer()"),
            if (wideDelegate == null) CodeBlock.of("value.copy(additional = null)") else CodeBlock.of("value.copy { additional = null }"),
            JsonObjectType
        )
        .addStatement("val content = mutableMapOf<%T, %T>()", String::class, JsonElementType)
        .beginControlFlow("known.forEach")
        .beginControlFlow("if (it.key != %S)", "additional")
        .addStatement("content[it.key] = it.value")
        .endControlFlow()
        .endControlFlow()
        .beginControlFlow("value.additional?.forEach")
        .beginControlFlow("require(it.key !in knownNames)")
        .addStatement("%S + it.key + %S", "${className.simpleName}.additional contains declared JSON property '", "'")
        .endControlFlow()
        .apply {
            when (additionalPropertyKind) {
                AdditionalPropertyKind.Json -> addStatement("content[it.key] = it.value")
                is AdditionalPropertyKind.Typed -> addStatement(
                    "content[it.key] = json.encodeToJsonElement(%L, it.value)",
                    additionalPropertyKind.serializer
                )
            }
        }
        .endControlFlow()
        .addStatement("encoder.encodeSerializableValue(%T.serializer(), %T(content))", JsonObjectType, JsonObjectType)
        .build()

private fun serializerDeserializeCode(
    additionalPropertyKind: AdditionalPropertyKind,
    wideDelegate: CodeBlock?,
): CodeBlock =
    CodeBlock.builder()
        .addStatement("val json = (decoder as %T).json", JsonDecoderType)
        .addStatement("val element = decoder.decodeSerializableValue(%T.serializer())", JsonObjectType)
        .addStatement(
            "val known = json.decodeFromJsonElement(%L, %T(element.filterKeys { it in knownNames }))",
            wideDelegate ?: CodeBlock.of("generatedSerializer()"),
            JsonObjectType
        )
        .apply {
            when (additionalPropertyKind) {
                AdditionalPropertyKind.Json ->
                    addStatement("val additional = %T(element - knownNames).ifEmpty { null }", JsonObjectType)

                is AdditionalPropertyKind.Typed -> add(
                    "%L",
                    CodeBlock.builder()
                        .addStatement("val additional = (element - knownNames)")
                        .indent()
                        .addStatement(
                            ".mapValues { json.decodeFromJsonElement(%L, it.value) }",
                            additionalPropertyKind.serializer
                        )
                        .addStatement(".ifEmpty { null }")
                        .unindent()
                        .build()
                )
            }
        }
        .addStatement(if (wideDelegate == null) "return known.copy(additional = additional)" else "return known.copy { this.additional = additional }")
        .build()

internal fun Model.serializerCode(
    config: RenderConfig,
    originalClassName: ClassName? = null,
    className: ClassName? = null,
    externalTypeNames: Map<ClassName, TypeName> = emptyMap(),
): CodeBlock {
    val nonNullable = nonNullableSerializerCode(config, originalClassName, className, externalTypeNames)
    return if (isNullable) CodeBlock.of("%L.%M", nonNullable, NullableMember) else nonNullable
}

internal fun Model.nonNullableSerializerCode(
    config: RenderConfig,
    originalClassName: ClassName? = null,
    className: ClassName? = null,
    externalTypeNames: Map<ClassName, TypeName> = emptyMap(),
): CodeBlock =
    when (this) {
        is Model.Primitive.String -> CodeBlock.of("%T.%M()", String::class, SerializerMember)
        is Model.Primitive.Int -> CodeBlock.of("%T.%M()", Int::class, SerializerMember)
        is Model.Primitive.Long -> CodeBlock.of("%T.%M()", Long::class, SerializerMember)
        is Model.Primitive.Float -> CodeBlock.of("%T.%M()", Float::class, SerializerMember)
        is Model.Primitive.Double -> CodeBlock.of("%T.%M()", Double::class, SerializerMember)
        is Model.Primitive.Boolean -> CodeBlock.of("%T.%M()", Boolean::class, SerializerMember)
        is Model.Primitive.Unit -> CodeBlock.of("%T.%M()", Unit::class, SerializerMember)
        is Model.ByteArray, is Model.RawResponse -> CodeBlock.of("%M()", ByteArraySerializerMember)
        // `Uuid.serializer()` and `Instant.serializer()` are extensions in `kotlinx.serialization.builtins`.
        is Model.Uuid -> CodeBlock.of("%T.%M()", UuidType, SerializerMember)
        is Model.Date -> CodeBlock.of("%T.serializer()", LocalDateType)
        is Model.DateTime -> CodeBlock.of("%T.%M()", InstantType, SerializerMember)
        is Model.FreeFormJson -> CodeBlock.of("%T.serializer()", if (isObject) JsonObjectType else JsonElementType)
        is Model.Collection ->
            if (inner is Model.FreeFormJson) {
                CodeBlock.of("%T.serializer()", JsonArrayType)
            } else {
                CodeBlock.of(
                    "%M(%L)",
                    ListSerializerMember,
                    inner.serializerCode(config, originalClassName, className, externalTypeNames)
                )
            }

        is Model.Dictionary -> if (isAnyJsonObject) CodeBlock.of("%T.serializer()", JsonObjectType) else CodeBlock.of(
            "%M(%T.%M(), %L)",
            MapSerializerMember,
            String::class,
            SerializerMember,
            inner.serializerCode(config, originalClassName, className, externalTypeNames)
        )

        is Model.Object,
        is Model.Enum,
        is Model.Reference,
        is Model.Union,
        is Model.DiscriminatedObject -> CodeBlock.of(
            "%T.serializer()",
            serializerClassName(config, originalClassName, className, externalTypeNames)
        )
    }

private fun Model.ContextHolder.serializerClassName(
    config: RenderConfig,
    originalClassName: ClassName?,
    className: ClassName?,
    externalTypeNames: Map<ClassName, TypeName>,
): TypeName =
    // A reference into the body of a request is the class its operation declares, as its type is ([toTypeName]).
    ((this as? Model.Reference)?.let { config.requestBodyClassNames[it.context] } ?: context.toClassName(config))
        .let { typeName ->
            if (originalClassName != null && className != null) {
                typeName.remapNestedClassName(originalClassName, className)
            } else {
                typeName
            }
        }
        .remapTypeNames(externalTypeNames)

internal fun Model.defaultLiteral(
    config: RenderConfig,
    originalClassName: ClassName? = null,
    renderedClassName: ClassName? = null,
    externalTypeNames: Map<ClassName, TypeName> = emptyMap(),
): CodeBlock? =
    when (this) {
        is Model.Primitive.String -> default.toLiteral { value -> CodeBlock.of("%S", value) }
        is Model.Primitive.Int -> default.toLiteral { value -> CodeBlock.of("%L", value) }
        is Model.Primitive.Long -> default.toLiteral(Long::kotlinLiteral)
        is Model.Primitive.Float -> default.toLiteral { value -> CodeBlock.of("%Lf", value) }
        is Model.Primitive.Double -> default.toLiteral { value -> CodeBlock.of("%L", value) }
        is Model.Primitive.Boolean -> default.toLiteral { value -> CodeBlock.of("%L", value) }
        is Model.Enum -> default.toLiteral { value ->
            val typeName = context.toClassName(config).rendered(originalClassName, renderedClassName, externalTypeNames)
            CodeBlock.of("%T.%L", typeName, entryNames().nameOf(value))
        }

        is Model.Collection -> default.toLiteral { values ->
            val listLiteral = values.toListLiteral(inner, config) { enumClassName ->
                enumClassName.rendered(originalClassName, renderedClassName, externalTypeNames)
            } ?: return@toLiteral null
            if (inner is Model.FreeFormJson) {
                CodeBlock.of("%T(%L)", JsonArrayType, listLiteral)
            } else {
                listLiteral
            }
        }

        // The typed layer keeps a default that these read only: what a list default writes for an entry.
        is Model.Date -> default.toLiteral { value -> collectionEntryLiteral(value, config) { it } }
        is Model.DateTime -> default.toLiteral { value -> collectionEntryLiteral(value, config) { it } }
        is Model.Uuid -> default.toLiteral { value -> collectionEntryLiteral(value, config) { it } }

        is Model.Union, is Model.Reference -> unionForDefault(config)?.let { union ->
            val owner = (toTypeName(config).copy(nullable = false) as ClassName)
                .rendered(originalClassName, renderedClassName, externalTypeNames)
            union.default.toLiteral { value ->
                val case = union.scalarDefaultCase() ?: return@toLiteral null
                val name = union.cases.caseSimpleNames(config)[union.cases.indexOf(case)]
                val literal = case.model.collectionEntryLiteral((value as JsonPrimitive).content, config) { it }
                CodeBlock.of("%T.%N(%L)", owner, name, requireNotNull(literal))
            }.takeUnless { union.default == Model.Default.Null && !isNullable }
        }

        // No default is generated for these, which the typed layer reports (`warnDefaultNotGenerated`).
        is Model.ByteArray,
        is Model.RawResponse,
        is Model.Dictionary,
        is Model.DiscriminatedObject,
        is Model.FreeFormJson,
        is Model.Object,
        is Model.Primitive -> null
    }

private fun Model.unionForDefault(config: RenderConfig): Model.Union? =
    (if (this is Model.Reference) config.requestBodyModels[context] ?: config.resolve(this) else this) as? Model.Union

/** The class of an enum as a default names it: below [renderedClassName] where its context says [originalClassName]. */
private fun ClassName.rendered(
    originalClassName: ClassName?,
    renderedClassName: ClassName?,
    externalTypeNames: Map<ClassName, TypeName>,
): TypeName =
    (if (originalClassName != null && renderedClassName != null) {
        remapNestedClassName(originalClassName, renderedClassName)
    } else {
        this
    }).remapTypeNames(externalTypeNames)

/**
 * This default of a parameter of [typeName]: never `null` for a type that is not nullable, which does not compile
 * (`val value: Long = null`). The typed layer gives a default `null` to a nullable schema only
 * ([Model.Default.Null]), so this fails for a model that breaks that, instead of writing the default or leaving it
 * out without a word.
 */
internal fun CodeBlock.checkedForType(typeName: TypeName, parameter: () -> String): CodeBlock {
    check(typeName.isNullable || toString() != "null") {
        "The default of ${parameter()} is `null`, and its type $typeName is not nullable. This is a bug in the " +
            "generator: a default `null` belongs to a nullable type."
    }
    return this
}

private fun <A : Any> Model.Default<A>?.toLiteral(literal: (A) -> CodeBlock?): CodeBlock? =
    when (this) {
        null -> null
        Model.Default.Null -> CodeBlock.of("null")
        is Model.Default.Value -> literal(value)
    }

// When a class is renamed (nameOverride), nested type references still use the old class name path.
// This replaces the old class name with the new one in nested ClassName references.
internal fun TypeName.remapNestedClassName(oldClassName: ClassName, newClassName: ClassName): TypeName =
    when (this) {
        is ClassName -> {
            val oldPrefix = oldClassName.canonicalName + "."
            val canonical = this.canonicalName
            if (canonical == oldClassName.canonicalName) {
                newClassName.copy(nullable = isNullable)
            } else if (canonical.startsWith(oldPrefix)) {
                val suffix = canonical.removePrefix(oldPrefix)
                val parts = suffix.split(".")
                var result: ClassName = newClassName
                for (part in parts) result = result.nestedClass(part)
                result.copy(nullable = isNullable)
            } else this
        }

        is ParameterizedTypeName -> {
            (rawType.remapNestedClassName(oldClassName, newClassName) as ClassName)
                .parameterizedBy(typeArguments.map { it.remapNestedClassName(oldClassName, newClassName) })
                .copy(nullable = isNullable)
        }

        Dynamic,
        is LambdaTypeName,
        is TypeVariableName,
        is WildcardTypeName -> this
    }

internal fun TypeName.remapTypeNames(typeRemaps: Map<ClassName, TypeName>): TypeName =
    when (this) {
        is ClassName -> {
            val key = copy(nullable = false)
            val remapped = typeRemaps[key] ?: return this
            remapped.copy(nullable = remapped.isNullable || isNullable)
        }

        is ParameterizedTypeName -> {
            val remappedRaw = rawType.remapTypeNames(typeRemaps)
            val remappedArgs = typeArguments.map { it.remapTypeNames(typeRemaps) }
            when (remappedRaw) {
                is ClassName -> remappedRaw.parameterizedBy(remappedArgs).copy(nullable = isNullable)
                Dynamic,
                is LambdaTypeName,
                is ParameterizedTypeName,
                is TypeVariableName,
                is WildcardTypeName -> remappedRaw.copy(nullable = isNullable)
            }
        }

        Dynamic,
        is LambdaTypeName,
        is TypeVariableName,
        is WildcardTypeName -> this
    }

private fun String.escapeForKdoc(): String =
    replace("%", "%%")
