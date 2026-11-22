@file:Suppress("TooManyFunctions")
package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.Dynamic
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.LambdaTypeName
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterizedTypeName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.TypeVariableName
import com.squareup.kotlinpoet.WildcardTypeName
import kotlinx.serialization.ExperimentalSerializationApi

internal val UnionKSerializerType = ClassName("kotlinx.serialization", "KSerializer")
internal val UnionSerialDescriptorType = ClassName("kotlinx.serialization.descriptors", "SerialDescriptor")
internal val UnionDecoderType = ClassName("kotlinx.serialization.encoding", "Decoder")
internal val UnionEncoderType = ClassName("kotlinx.serialization.encoding", "Encoder")
private val UnionJsonElementType = ClassName("kotlinx.serialization.json", "JsonElement")
private val UnionJsonDecoderType = ClassName("kotlinx.serialization.json", "JsonDecoder")
private val UnionJsonObjectType = ClassName("kotlinx.serialization.json", "JsonObject")
private val UnionJsonPrimitiveType = ClassName("kotlinx.serialization.json", "JsonPrimitive")
private val UnionPolymorphicKindType = ClassName("kotlinx.serialization.descriptors", "PolymorphicKind")
private val UnionBuildSerialDescriptorMember = MemberName("kotlinx.serialization.descriptors", "buildSerialDescriptor")
private val UnionSerializationExceptionType = ClassName("kotlinx.serialization", "SerializationException")

private const val OBJECT_WITH_ADDITIONAL_PROPERTIES_ALLOWED_PRIORITY = 200
private const val OBJECT_WITHOUT_ADDITIONAL_PROPERTIES_BASE_PRIORITY = 100
private const val OBJECT_WITHOUT_ADDITIONAL_PROPERTIES_MAX_PROPERTY_COUNT = 99
private const val OBJECT_WITH_TYPED_ADDITIONAL_PROPERTIES_PRIORITY = 150
private const val DISCRIMINATED_OBJECT_PRIORITY = 300
private const val UNION_PRIORITY = 400
private const val ENUM_PRIORITY = 500
private const val COLLECTION_PRIORITY = 600
private const val REFERENCE_PRIORITY = 700
private const val PRIMITIVE_INT_PRIORITY = 800
private const val PRIMITIVE_LONG_PRIORITY = 801
private const val PRIMITIVE_FLOAT_PRIORITY = 802
private const val PRIMITIVE_DOUBLE_PRIORITY = 803
private const val PRIMITIVE_BOOLEAN_PRIORITY = 804
private const val PRIMITIVE_UNIT_PRIORITY = 805
private const val UUID_PRIORITY = 900
private const val DATE_PRIORITY = 901
private const val DATE_TIME_PRIORITY = 902
private const val BYTE_ARRAY_PRIORITY = 903
private const val STRING_PRIORITY = 1000
private const val FREE_FORM_JSON_PRIORITY = 1100

internal fun Model.Union.buildSerializerObject(
    config: RenderConfig,
    originalClassName: ClassName,
    className: ClassName,
    renderedCases: List<RenderedUnionCase>,
    externalTypeNames: Map<ClassName, TypeName>,
): TypeSpec {
    val declarationCases = cases.zip(renderedCases)

    return TypeSpec.objectBuilder("Serializer")
        .addSuperinterface(UnionKSerializerType.parameterizedBy(className))
        .addProperty(buildDescriptorProperty(config, originalClassName, className, declarationCases, externalTypeNames, this))
        .addFunction(
            buildDeserializeFunction(
                union = this,
                config = config,
                originalClassName = originalClassName,
                className = className,
                declarationCases = declarationCases,
                externalTypeNames = externalTypeNames,
            )
        )
        .addFunction(buildSerializeFunction(config, originalClassName, className, declarationCases, externalTypeNames))
        .build()
}

private fun buildDescriptorProperty(
    config: RenderConfig,
    originalClassName: ClassName,
    className: ClassName,
    cases: List<Pair<Model.Union.Case, RenderedUnionCase>>,
    externalTypeNames: Map<ClassName, TypeName>,
    union: Model.Union,
): PropertySpec {
    val descriptorCode = CodeBlock.builder()
        .beginControlFlow(
            "%M(%S, %T.SEALED)",
            UnionBuildSerialDescriptorMember,
            className.canonicalName,
            UnionPolymorphicKindType,
        )
        .apply {
            cases.forEach { [case, rendered] ->
                val serializerCode = caseSerializerCode(case, rendered, config, originalClassName, className, externalTypeNames)
                // The descriptor of a case that reaches this union is built from this union's, which is not built yet.
                if (union.caseReachesItself(case, config)) {
                    addStatement("element(%S, %L { %L.descriptor })", rendered.caseSimpleName, DeferredDescriptorName, serializerCode)
                } else {
                    addStatement("element(%S, %L.descriptor)", rendered.caseSimpleName, serializerCode)
                }
            }
        }
        .endControlFlow()
        .build()

    return PropertySpec.builder("descriptor", UnionSerialDescriptorType)
        .addModifiers(KModifier.OVERRIDE)
        .addAnnotation(
            AnnotationSpec.builder(UnionOptInType)
                .addMember("%T::class", ClassName("kotlinx.serialization", "InternalSerializationApi"))
                .addMember("%T::class", ExperimentalSerializationApi::class)
                .build()
        )
        .initializer(descriptorCode)
        .build()
}

@Suppress("LongParameterList")
private fun buildDeserializeFunction(
    union: Model.Union,
    config: RenderConfig,
    originalClassName: ClassName,
    className: ClassName,
    declarationCases: List<Pair<Model.Union.Case, RenderedUnionCase>>,
    externalTypeNames: Map<ClassName, TypeName>,
): FunSpec {
    val code = when (val dispatch = union.dispatch) {
        is UnionDispatch.TaggedCustom, UnionDispatch.Structural ->
            union.decisionDeserializeCode(config, originalClassName, className, declarationCases, externalTypeNames)

        is UnionDispatch.NativeDiscriminator ->
            error("Custom serializer renderer does not support native discriminator dispatch: $dispatch")
    }

    return FunSpec.builder("deserialize")
        .addModifiers(KModifier.OVERRIDE)
        .returns(className)
        .addParameter("decoder", UnionDecoderType)
        .addCode(code)
        .build()
}

internal fun buildAttemptDeserializeCall(
    config: RenderConfig,
    originalClassName: ClassName,
    className: ClassName,
    orderedCases: List<Pair<Model.Union.Case, RenderedUnionCase>>,
    externalTypeNames: Map<ClassName, TypeName>,
): CodeBlock = CodeBlock.builder()
    .add("json.attemptDeserialize(\n")
    .indent()
    .addStatement("value,")
    .apply {
        orderedCases.forEach { [case, rendered] ->
            val caseClassName = className.nestedClass(rendered.caseSimpleName)
            val serializerCode = caseSerializerCode(case, rendered, config, originalClassName, className, externalTypeNames)
            if (rendered.isInlined || rendered.isNestedUnion) {
                addStatement(
                    "%T::class to { decodeFromJsonElement(%L, it) },",
                    caseClassName,
                    serializerCode,
                )
            } else {
                addStatement(
                    "%T::class to { %T(decodeFromJsonElement(%L, it)) },",
                    caseClassName,
                    caseClassName,
                    serializerCode,
                )
            }
        }
    }
    .unindent()
    .addStatement(")")
    .build()

@Suppress("LongParameterList")
internal fun decodeCaseExpression(
    case: Model.Union.Case,
    rendered: RenderedUnionCase,
    config: RenderConfig,
    originalClassName: ClassName,
    className: ClassName,
    externalTypeNames: Map<ClassName, TypeName>,
): CodeBlock {
    val serializerCode = caseSerializerCode(case, rendered, config, originalClassName, className, externalTypeNames)
    // `decodeCase` adds the union and the case to an error of the case's serializer.
    val union = className.simpleNames.joinToString(".")
    return if (rendered.isInlined || rendered.isNestedUnion) {
        CodeBlock.of("json.decodeCase(%S, %S, %L, value)", union, rendered.caseSimpleName, serializerCode)
    } else {
        CodeBlock.of(
            "%T(json.decodeCase(%S, %S, %L, value))",
            className.nestedClass(rendered.caseSimpleName),
            union,
            rendered.caseSimpleName,
            serializerCode,
        )
    }
}

private fun buildSerializeFunction(
    config: RenderConfig,
    originalClassName: ClassName,
    className: ClassName,
    allCases: List<Pair<Model.Union.Case, RenderedUnionCase>>,
    externalTypeNames: Map<ClassName, TypeName>,
): FunSpec {
    val code = CodeBlock.builder()
        .beginControlFlow("when(value)")
        .apply {
            allCases.forEach { [case, rendered] ->
                val caseClassName = className.nestedClass(rendered.caseSimpleName)
                val serializerCode = caseSerializerCode(case, rendered, config, originalClassName, className, externalTypeNames)
                if (rendered.isInlined || rendered.isNestedUnion) {
                    addStatement(
                        "is %T -> encoder.encodeSerializableValue(%L, value)",
                        caseClassName,
                        serializerCode,
                    )
                } else {
                    addStatement(
                        "is %T -> encoder.encodeSerializableValue(%L, value.value)",
                        caseClassName,
                        serializerCode,
                    )
                }
            }
        }
        .endControlFlow()
        .build()

    return FunSpec.builder("serialize")
        .addModifiers(KModifier.OVERRIDE)
        .addParameter("encoder", UnionEncoderType)
        .addParameter("value", className)
        .addCode(code)
        .build()
}

internal fun List<Pair<Model.Union.Case, RenderedUnionCase>>.sortedByDeserializationOrder(config: RenderConfig):
    List<Pair<Model.Union.Case, RenderedUnionCase>> = sortedBy { [case, _] ->
    case.model.deserializationPriority(config)
}

/**
 * The order in which [buildAttemptDeserializeBody] tries the cases that accept the same JSON kind: most specific
 * first, so an integer comes before a number, and an enum, `uuid`, `date` or `date-time` before a plain string.
 */
internal fun Model.deserializationPriority(config: RenderConfig): Int = when (this) {
    // A wrapper around a non-object schema is its bare value on the wire, so it is as specific as that value.
    is Model.Object -> transparentWrappedValueOrNull()?.deserializationPriority(config) ?: when (val ap = additionalProperties) {
        is Model.Object.AdditionalProperties.Allowed ->
            if (ap.value) OBJECT_WITH_ADDITIONAL_PROPERTIES_ALLOWED_PRIORITY
            else {
                val propertyCountPriority = properties.size.coerceAtMost(
                    OBJECT_WITHOUT_ADDITIONAL_PROPERTIES_MAX_PROPERTY_COUNT,
                )
                OBJECT_WITHOUT_ADDITIONAL_PROPERTIES_BASE_PRIORITY - propertyCountPriority
            }
        is Model.Object.AdditionalProperties.Schema -> OBJECT_WITH_TYPED_ADDITIONAL_PROPERTIES_PRIORITY
    }
    is Model.DiscriminatedObject -> DISCRIMINATED_OBJECT_PRIORITY
    is Model.Union -> UNION_PRIORITY
    is Model.Enum -> ENUM_PRIORITY
    is Model.Collection -> COLLECTION_PRIORITY
    // A map accepts any JSON object whose values match, like an object with only typed additional properties.
    is Model.Dictionary -> OBJECT_WITH_TYPED_ADDITIONAL_PROPERTIES_PRIORITY
    // A reference to a schema that is not an object or array is as specific as that schema; object and array
    // references keep their place after inline objects and collections.
    is Model.Reference -> config.resolve(this)
        ?.takeIf { target -> target.jsonTokenKinds(config).none { it == JsonTokenKind.Array || it == JsonTokenKind.Object } }
        ?.deserializationPriority(config)
        ?: REFERENCE_PRIORITY
    is Model.Primitive.Int -> PRIMITIVE_INT_PRIORITY
    is Model.Primitive.Long -> PRIMITIVE_LONG_PRIORITY
    is Model.Primitive.Float -> PRIMITIVE_FLOAT_PRIORITY
    is Model.Primitive.Double -> PRIMITIVE_DOUBLE_PRIORITY
    is Model.Primitive.Boolean -> PRIMITIVE_BOOLEAN_PRIORITY
    is Model.Primitive.Unit -> PRIMITIVE_UNIT_PRIORITY
    is Model.Uuid -> UUID_PRIORITY
    is Model.Date -> DATE_PRIORITY
    is Model.DateTime -> DATE_TIME_PRIORITY
    is Model.ByteArray, is Model.RawResponse -> BYTE_ARRAY_PRIORITY
    is Model.Primitive.String -> STRING_PRIORITY
    is Model.FreeFormJson -> FREE_FORM_JSON_PRIORITY
}

internal fun caseSerializerCode(
    case: Model.Union.Case,
    rendered: RenderedUnionCase,
    config: RenderConfig,
    originalClassName: ClassName,
    className: ClassName,
    externalTypeNames: Map<ClassName, TypeName>,
): CodeBlock =
    if (rendered.isInlined) CodeBlock.of("%T.serializer()", className.nestedClass(rendered.caseSimpleName))
    else case.model.serializerCode(config, originalClassName, className, externalTypeNames)

internal fun TypeName.usesInstant(): Boolean =
    when (this) {
        is ClassName -> copy(nullable = false) == UnionInstantType
        is ParameterizedTypeName -> rawType == UnionInstantType || typeArguments.any(TypeName::usesInstant)
        is TypeVariableName -> bounds.any(TypeName::usesInstant)
        is WildcardTypeName -> inTypes.any(TypeName::usesInstant) || outTypes.any(TypeName::usesInstant)
        Dynamic,
        is LambdaTypeName -> false
    }
