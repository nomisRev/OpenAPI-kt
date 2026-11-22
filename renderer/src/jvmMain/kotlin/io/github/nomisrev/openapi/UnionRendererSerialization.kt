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
