package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ANY
import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.LambdaTypeName
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.TypeVariableName
import com.squareup.kotlinpoet.asClassName
import kotlin.reflect.KClass

private val JsonType = ClassName("kotlinx.serialization.json", "Json")
private val JsonElementType = ClassName("kotlinx.serialization.json", "JsonElement")
private val JsonObjectType = ClassName("kotlinx.serialization.json", "JsonObject")
private val JsonObjectBuilderType = ClassName("kotlinx.serialization.json", "JsonObjectBuilder")
private val SerializationExceptionType = ClassName("kotlinx.serialization", "SerializationException")
private val KSerializerType = ClassName("kotlinx.serialization", "KSerializer")
private val SerialDescriptorType = ClassName("kotlinx.serialization.descriptors", "SerialDescriptor")
private val DecoderType = ClassName("kotlinx.serialization.encoding", "Decoder")
private val EncoderType = ClassName("kotlinx.serialization.encoding", "Encoder")
private val PairType = ClassName("kotlin", "Pair")

/** The file of the union serialization helpers, in the model package and in the api package when the client needs them. */
internal const val SerializationUtilsFileName = "SerializationSupport"

/**
 * [discriminated]: the models have a discriminated hierarchy, whose cases need [TaggedCaseSerializerName].
 * [recursiveUnions]: a union has a case that reaches the union itself, whose descriptor needs [DeferredDescriptorName].
 */
fun generateSerializationUtils(
    config: RenderConfig,
    discriminated: Boolean = false,
    recursiveUnions: Boolean = false,
): FileSpec {
    val packageName = config.modelPackage
        .split('.').filter(String::isNotBlank).joinToString(".") { it.sanitize() }

    return FileSpec.builder(packageName, SerializationUtilsFileName)
        .addType(buildUnionSerializationException())
        .addType(buildUnionCaseFailure())
        .addFunction(buildDecodeCase())
        .addFunction(buildPutAll())
        .addFunction(buildValueClassSerializer())
        .apply {
            if (discriminated) {
                addType(buildTaggedCaseSerializer())
                addFunction(buildDiscriminatorValue())
            }
            if (recursiveUnions) addFunction(buildDeferredDescriptor())
        }
        .build()
}

/** The serializer of a case of a discriminated base: it writes the case's tag, and requires it when decoding. */
internal const val TaggedCaseSerializerName = "TaggedCaseSerializer"

/**
 * The class every case with a tag extends, a model or a type that an operation declares in the client package: the one
 * of the helpers of the model package, which are generated whenever a case of either needs it (`additionalFiles`).
 */
internal fun RenderConfig.taggedCaseSerializerClassName(): ClassName =
    ClassName(modelPackage.toPackageName(), TaggedCaseSerializerName)
internal const val DiscriminatorValueName = "discriminatorValue"

private val JsonTransformingSerializerType = ClassName("kotlinx.serialization.json", "JsonTransformingSerializer")
private val JsonPrimitiveType = ClassName("kotlinx.serialization.json", "JsonPrimitive")
private val JsonNullType = ClassName("kotlinx.serialization.json", "JsonNull")

/**
 * `@JsonClassDiscriminator` writes and reads the tag only when a value is serialized as its base, while an operation,
 * a property or a union branch typed as a case uses the case's own serializer: the case writes no tag and rejects it
 * as an unknown key. So each case's serializer carries its tag, and the base selects the case by it
 * (`DiscriminatedObjectRenderer`).
 */
private fun buildTaggedCaseSerializer(): TypeSpec {
    val t = TypeVariableName("T", ANY)
    val serializerType = KSerializerType.parameterizedBy(t)
    val setOfString = Set::class.asClassName().parameterizedBy(String::class.asClassName())
    return TypeSpec.classBuilder(TaggedCaseSerializerName)
        .addModifiers(KModifier.OPEN)
        .addTypeVariable(t)
        .addKdoc(
            "The serializer of a case of a discriminated base: [serializer], with the property [discriminator] set " +
                "to one of [tags]. A value of another case, or without its tag, is an error.\n",
        )
        .primaryConstructor(
            FunSpec.constructorBuilder()
                .addModifiers(KModifier.PRIVATE)
                .addParameter("serializer", serializerType)
                .addParameter("discriminator", String::class)
                .addParameter("tags", setOfString)
                .addParameter("inProperty", Boolean::class)
                .build()
        )
        .addFunction(
            FunSpec.constructorBuilder()
                .addKdoc("A case of one [tag]: the tag is written and read here, the case has no property for it.\n")
                .addParameter("serializer", serializerType)
                .addParameter("discriminator", String::class)
                .addParameter("tag", String::class)
                .callThisConstructor("serializer", "discriminator", "setOf(tag)", "false")
                .build()
        )
        .addFunction(
            FunSpec.constructorBuilder()
                .addKdoc("A case of several [tags]: its [discriminator] property holds the tag, which must be one of them.\n")
                .addParameter("serializer", serializerType)
                .addParameter("discriminator", String::class)
                .addParameter("tags", setOfString)
                .callThisConstructor("serializer", "discriminator", "tags", "true")
                .build()
        )
        .superclass(JsonTransformingSerializerType.parameterizedBy(t))
        .addSuperclassConstructorParameter("serializer")
        .addProperty(PropertySpec.builder("discriminator", String::class, KModifier.PRIVATE).initializer("discriminator").build())
        .addProperty(PropertySpec.builder("tags", setOfString, KModifier.PRIVATE).initializer("tags").build())
        .addProperty(PropertySpec.builder("inProperty", Boolean::class, KModifier.PRIVATE).initializer("inProperty").build())
        .addFunction(
            FunSpec.builder("transformSerialize")
                .addModifiers(KModifier.OVERRIDE)
                .addParameter("element", JsonElementType)
                .returns(JsonElementType)
                .addStatement(
                    "return if (inProperty) element else %T(mapOf(discriminator to %T(tags.single())) + (element as %T))",
                    JsonObjectType,
                    JsonPrimitiveType,
                    JsonObjectType,
                )
                .build()
        )
        .addFunction(
            FunSpec.builder("transformDeserialize")
                .addModifiers(KModifier.OVERRIDE)
                .addParameter("element", JsonElementType)
                .returns(JsonElementType)
                .addStatement("val found = element.%L(discriminator)", DiscriminatorValueName)
                .beginControlFlow("if (found !in tags)")
                .addStatement(
                    "val expected = tags.joinToString(%S) { %P }",
                    ", ",
                    "'\$it'",
                )
                .addStatement(
                    "throw %T(%P)",
                    SerializationExceptionType,
                    "Expected '\$discriminator' to be \${if (tags.size == 1) \"\" else \"one of \"}\$expected, but it was " +
                        "\${found?.let { \"'\$it'\" } ?: \"absent\"}",
                )
                .endControlFlow()
                .addStatement("return if (inProperty) element else %T(element as %T - discriminator)", JsonObjectType, JsonObjectType)
                .build()
        )
        .build()
}

/** The tag of a discriminated value: the [discriminator] property of a JSON object, `null` when it has none. */
private fun buildDiscriminatorValue(): FunSpec =
    FunSpec.builder(DiscriminatorValueName)
        .addModifiers(KModifier.INTERNAL)
        .receiver(JsonElementType)
        .addParameter("discriminator", String::class)
        .returns(String::class.asClassName().copy(nullable = true))
        .addStatement(
            "val value = (this as? %T ?: throw %T(%P))[discriminator]",
            JsonObjectType,
            SerializationExceptionType,
            "Expected a JSON object with '\$discriminator', but was \$this",
        )
        .addStatement("return (value as? %T)?.takeUnless { it is %T }?.content", JsonPrimitiveType, JsonNullType)
        .build()

/** The descriptor of a case of a union that reaches the union itself, read once it is first used ([caseReachesItself]). */
internal const val DeferredDescriptorName = "deferredDescriptor"

private val SerialKindType = ClassName("kotlinx.serialization.descriptors", "SerialKind")
private val ExperimentalSerializationApiType = ClassName("kotlinx.serialization", "ExperimentalSerializationApi")
private val SealedSerializationApiType = ClassName("kotlinx.serialization", "SealedSerializationApi")

/**
 * A descriptor that is the one [original] returns, called when the descriptor is first read, like kotlinx's internal
 * `defer`. A union's descriptor lists the descriptor of each case; a case that reaches the union again (`List<Tree>` in
 * `Tree`) is built from the union's own descriptor, which is not set yet while the union's is being built.
 * Implementing `SerialDescriptor` needs the opt-in to `SealedSerializationApi`; this one only delegates.
 */
private fun buildDeferredDescriptor(): FunSpec {
    val annotationList = List::class.asClassName().parameterizedBy(Annotation::class.asClassName())
    val delegated = TypeSpec.anonymousClassBuilder()
        .addSuperinterface(SerialDescriptorType)
        .addProperty(
            PropertySpec.builder("descriptor", SerialDescriptorType, KModifier.PRIVATE)
                .delegate("lazy(original)")
                .build()
        )
        .apply {
            fun property(name: String, type: TypeName) = addProperty(
                PropertySpec.builder(name, type, KModifier.OVERRIDE)
                    .getter(FunSpec.getterBuilder().addStatement("return descriptor.%N", name).build())
                    .build()
            )
            fun function(name: String, parameter: Pair<String, KClass<*>>, returns: TypeName) =
                addFunction(
                    FunSpec.builder(name)
                        .addModifiers(KModifier.OVERRIDE)
                        .addParameter(parameter.first, parameter.second)
                        .returns(returns)
                        .addStatement("return descriptor.%N(%N)", name, parameter.first)
                        .build()
                )
            property("serialName", String::class.asClassName())
            property("kind", SerialKindType)
            property("isNullable", Boolean::class.asClassName())
            property("isInline", Boolean::class.asClassName())
            property("annotations", annotationList)
            property("elementsCount", Int::class.asClassName())
            function("getElementName", "index" to Int::class, String::class.asClassName())
            function("getElementIndex", "name" to String::class, Int::class.asClassName())
            function("getElementAnnotations", "index" to Int::class, annotationList)
            function("getElementDescriptor", "index" to Int::class, SerialDescriptorType)
            function("isElementOptional", "index" to Int::class, Boolean::class.asClassName())
        }
        .addFunction(
            FunSpec.builder("toString")
                .addModifiers(KModifier.OVERRIDE)
                .returns(String::class)
                .addStatement("return descriptor.toString()")
                .build()
        )
        .build()

    return FunSpec.builder(DeferredDescriptorName)
        .addModifiers(KModifier.INTERNAL)
        .addAnnotation(
            AnnotationSpec.builder(ClassName("kotlin", "OptIn"))
                .addMember("%T::class", ExperimentalSerializationApiType)
                .addMember("%T::class", SealedSerializationApiType)
                .build()
        )
        .addParameter("original", LambdaTypeName.get(returnType = SerialDescriptorType))
        .returns(SerialDescriptorType)
        .addStatement("return %L", delegated)
        .build()
}

/** The error of a union no case of which admits the value: it says what the union expected, and holds the value. */
private fun buildUnionSerializationException(): TypeSpec =
    TypeSpec.classBuilder("UnionSerializationException")
        .addKdoc("No case admits [payload]: it is not what the union [expected], such as `expected an object`.\n")
        .primaryConstructor(
            FunSpec.constructorBuilder()
                .addParameter("payload", JsonElementType)
                .addParameter("expected", String::class)
                .build()
        )
        .superclass(SerializationExceptionType)
        .addSuperclassConstructorParameter("%S + payload + %S + expected", "Failed to deserialize Json: ", ": ")
        .addProperty(PropertySpec.builder("payload", JsonElementType).initializer("payload").build())
        .build()

/** The exception [buildDecodeCase] suppresses in the error of a case: which union read the value as which case. */
internal const val UnionCaseFailureName = "UnionCaseFailure"

private fun buildUnionCaseFailure(): TypeSpec =
    TypeSpec.classBuilder(UnionCaseFailureName)
        .addKdoc(
            "Says that [union] read a value as its [case]. It is never thrown: it is suppressed in the error with which " +
                "the serializer of the case failed (`suppressedExceptions`), so that the error keeps its type and its " +
                "message, and its stack trace says which union selected the case.\n",
        )
        .primaryConstructor(
            FunSpec.constructorBuilder()
                .addParameter("union", String::class)
                .addParameter("case", String::class)
                .build()
        )
        .superclass(SerializationExceptionType)
        .addSuperclassConstructorParameter("union + %S + case", " was read as its case ")
        .addProperty(PropertySpec.builder("union", String::class).initializer("union").build())
        .addProperty(PropertySpec.builder("case", String::class).initializer("case").build())
        .build()

/**
 * `decodeCase`: decodes the case a union selected, once. An error of the case's serializer is thrown as it is, with
 * its type and its message; the union and the case are added to it as a suppressed [UnionCaseFailureName], since the
 * case is decoded from the value of the union alone and its error has no path to it.
 */
private fun buildDecodeCase(): FunSpec {
    val t = TypeVariableName("T")
    return FunSpec.builder("decodeCase")
        .addModifiers(KModifier.INTERNAL)
        .addKdoc(
            "Decodes [value] as the [case] that [union] selected for it. An error of the case is thrown as it is, with a " +
                "suppressed [%L] that says the union and the case.\n",
            UnionCaseFailureName,
        )
        .addTypeVariable(t)
        .receiver(JsonType)
        .addParameter("union", String::class)
        .addParameter("case", String::class)
        .addParameter("serializer", ClassName("kotlinx.serialization", "DeserializationStrategy").parameterizedBy(t))
        .addParameter("value", JsonElementType)
        .returns(t)
        .beginControlFlow("try")
        .addStatement("return decodeFromJsonElement(serializer, value)")
        .nextControlFlow("catch (e: %T)", SerializationExceptionType)
        .addStatement("e.addSuppressed(%L(union, case))", UnionCaseFailureName)
        .addStatement("throw e")
        .endControlFlow()
        .build()
}

private fun buildPutAll(): FunSpec =
    FunSpec.builder("putAll")
        .receiver(JsonObjectBuilderType)
        .addParameter("jsonObject", JsonObjectType.copy(nullable = true))
        .addCode("jsonObject.orEmpty().forEach { (key, value) -> put(key, value) }\n")
        .build()

private fun buildValueClassSerializer(): FunSpec {
    val wrappedType = TypeVariableName("Wrapped")
    val valueType = TypeVariableName("Value")
    val serializerType = KSerializerType.parameterizedBy(wrappedType)
    val valueSerializerType = KSerializerType.parameterizedBy(valueType)

    return FunSpec.builder("ValueClassSerializer")
        .addTypeVariable(wrappedType)
        .addTypeVariable(valueType)
        .addParameter(
            "unwrap",
            LambdaTypeName.get(parameters = listOf(ParameterSpec.unnamed(wrappedType)), returnType = valueType)
        )
        .addParameter(
            "wrap",
            LambdaTypeName.get(parameters = listOf(ParameterSpec.unnamed(valueType)), returnType = wrappedType)
        )
        .addParameter("valueSerializer", valueSerializerType)
        .returns(serializerType)
        .addCode(
            CodeBlock.builder()
                .beginControlFlow("return object : %T", serializerType)
                .addStatement("override val descriptor: %T = valueSerializer.descriptor", SerialDescriptorType)
                .addStatement(
                    "override fun deserialize(decoder: %T): %T = wrap(decoder.decodeSerializableValue(valueSerializer))",
                    DecoderType,
                    wrappedType
                )
                .addStatement(
                    "override fun serialize(encoder: %T, value: %T) = encoder.encodeSerializableValue(valueSerializer, unwrap(value))",
                    EncoderType,
                    wrappedType
                )
                .endControlFlow()
                .build()
        )
        .build()
}
