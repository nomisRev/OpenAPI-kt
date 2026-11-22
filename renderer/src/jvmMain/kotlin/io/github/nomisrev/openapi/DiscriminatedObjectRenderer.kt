package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.joinToCode
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

private val JsonContentPolymorphicSerializerType =
    ClassName("kotlinx.serialization.json", "JsonContentPolymorphicSerializer")
private val JsonElementType = ClassName("kotlinx.serialization.json", "JsonElement")
private val DeserializationStrategyType = ClassName("kotlinx.serialization", "DeserializationStrategy")
private val SerializationExceptionType = ClassName("kotlinx.serialization", "SerializationException")
private val OptInType = ClassName("kotlin", "OptIn")
private val ExperimentalUuidApiType = ClassName("kotlin.uuid", "ExperimentalUuidApi")

fun Model.DiscriminatedObject.toTypeSpec(
    config: RenderConfig,
    classNameOverride: ClassName? = null,
): TypeSpec {
    val className = classNameOverride ?: context.toClassName(config)
    val abstractProperties = consistentAbstractProperties(config, className.packageName)
    val abstractPropertyNames = propertyNames(this.abstractProperties.keys)
    val renderedAbstractProperties = abstractProperties.map { [jsonName, property] ->
        renderAbstractProperty(abstractPropertyNames[jsonName], property, config, className.packageName)
    }

    // A case of a base without a mapping that confirms no tag, and its `Default`, have no tags: they check nothing.
    val implicit = implicitMapping
    val cases = subtypes.map { subtype ->
        val name = subtype.caseName()
        subtype to when {
            // The default case of a base with a mapping checks no tag either.
            implicit == null && name == defaultCase -> emptyList()
            implicit == null -> caseTags[name] ?: listOf(subtype.discriminatorValue())
            name == implicit.default || name in implicit.unchecked -> emptyList()
            else -> caseTags[name] ?: listOfNotNull(name)
        }
    }
    val serializerName = freeNestedName("Serializer", cases.mapTo(mutableSetOf()) { [subtype, _] ->
        subtype.context.toClassName(config).simpleName
    })

    // The tag is written and checked by each case's serializer, so that a case serialized on its own (an operation's
    // body, a property, a union branch) carries it too; the base only selects the case by it.
    val builder = TypeSpec.interfaceBuilder(className.simpleName)
        .addModifiers(KModifier.SEALED)
        .addAnnotation(
            AnnotationSpec.builder(Serializable::class)
                .addMember("with = %T.%N::class", className, serializerName)
                .build()
        )

    if (renderedAbstractProperties.any { it.usesUuid }) {
        builder.addAnnotation(
            AnnotationSpec.builder(OptInType)
                .addMember("%T::class", ExperimentalUuidApiType)
                .build()
        )
    }

    description
        ?.takeIf { it.isNotBlank() }
        ?.let { builder.addKdoc("%L\n", it.escapeForKdoc()) }

    renderedAbstractProperties.forEach { builder.addProperty(it.propertySpec) }

    cases
        .map { [subtype, tags] ->
            subtype.toTypeSpec(
                config = config,
                parentInterface = className,
                serialName = tags.singleOrNull() ?: subtype.caseName().takeIf { implicit != null }
                    ?: subtype.discriminatorValue(),
                overridePropertyNames = abstractProperties.keys,
                discriminatorTag = DiscriminatorTag(discriminator, tags).takeIf { tags.isNotEmpty() },
            )
        }
        .forEach(builder::addType)

    builder.addType(baseSerializerTypeSpec(config, serializerName, className, cases))
    builder.admits(config, context) {
        val [branches, default] = selection(cases)
        discriminatedAdmits(
            config,
            discriminator,
            branches.map { [subtype, tags] -> subtype.context.toClassName(config) to tags },
            default?.context?.toClassName(config),
        )
    }

    return builder.build()
}

fun Model.DiscriminatedObject.toFileSpec(config: RenderConfig): FileSpec {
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
 * Selects the case of a value by its tag; the case's serializer writes and checks the tag. A base without a mapping
 * ([Model.DiscriminatedObject.implicitMapping]) selects by the confirmed tags, then by the names of the cases that
 * confirm none, and selects its `Default` for any other tag or none.
 */
private fun Model.DiscriminatedObject.baseSerializerTypeSpec(
    config: RenderConfig,
    name: String,
    className: ClassName,
    cases: List<Pair<Model.Object, List<String>>>,
): TypeSpec {
    val [branches, default] = selection(cases)
    val select = CodeBlock.builder()
        .beginControlFlow(
            "return when (%L)",
            CodeBlock.of(
                if (default == null) "val tag = element.%M(%S)" else "element.%M(%S)",
                MemberName(config.modelPackage.toPackageName(), DiscriminatorValueName),
                discriminator,
            ),
        )
        .apply {
            branches.forEach { [subtype, tags] ->
                addStatement(
                    "%L -> %T.serializer()",
                    tags.joinToCode { CodeBlock.of("%S", it) },
                    subtype.context.toClassName(config),
                )
            }
        }
        .apply {
            if (default != null) {
                addStatement("else -> %T.serializer()", default.context.toClassName(config))
            } else {
                addStatement(
                    "else -> throw %T(%S + tag)",
                    SerializationExceptionType,
                    "'$discriminator' of ${className.simpleName} selects none of ${cases.flatMap { it.second }.joinToString(", ")}: ",
                )
            }
        }
        .endControlFlow()
        .build()
    return TypeSpec.objectBuilder(name)
        .superclass(JsonContentPolymorphicSerializerType.parameterizedBy(className))
        .addSuperclassConstructorParameter("%T::class", className)
        .addFunction(
            FunSpec.builder("selectDeserializer")
                .addModifiers(KModifier.OVERRIDE)
                .addParameter("element", JsonElementType)
                .returns(DeserializationStrategyType.parameterizedBy(className))
                .addCode(select)
                .build()
        )
        .build()
}

/** The cases the base selects by their tags, in the order it asks, and the case of any other tag or none. */
private fun Model.DiscriminatedObject.selection(
    cases: List<Pair<Model.Object, List<String>>>,
): Pair<List<Pair<Model.Object, List<String>>>, Model.Object?> {
    val implicit = implicitMapping
    val default = (implicit?.default ?: defaultCase)?.let { name -> subtypes.single { it.caseName() == name } }
    val branches = if (implicit == null) cases.filter { [_, tags] -> tags.isNotEmpty() } else {
        val taken = implicit.ambiguousTags.toMutableSet()
        val confirmed = cases.map { [subtype, tags] -> subtype to tags.filter(taken::add) }
        val named = cases.filter { [subtype, _] -> subtype.caseName() in implicit.unchecked }
            .map { [subtype, _] -> subtype to listOfNotNull(subtype.caseName()?.takeIf(taken::add)) }
        (confirmed + named).filter { [_, tags] -> tags.isNotEmpty() }
    }
    return branches to default
}

private data class RenderedAbstractProperty(
    val propertySpec: PropertySpec,
    val usesUuid: Boolean,
)

/**
 * The properties of the base every case declares with the same type and the same Kotlin name, which are members of the
 * sealed interface. A case names its properties among all of its own ([propertyNames]), so a property of the base can
 * have another name in a case that declares a property of that Kotlin name itself: it is then a property of each case
 * only, as one whose type differs is.
 */
private fun Model.DiscriminatedObject.consistentAbstractProperties(
    config: RenderConfig,
    packageName: String,
): Map<String, Model.Object.Property> {
    val names = propertyNames(abstractProperties.keys)
    val subtypeNames = subtypes.map { it.propertyNames() }
    return abstractProperties.filter { [name, property] ->
        val expected = property.renderedTypeName(config, packageName)
        subtypes.all { subtype ->
            val subtypeProperty = subtype.properties[name]
            subtypeProperty != null && subtypeProperty.renderedTypeName(config, packageName) == expected
        } && subtypeNames.all { it[name] == names[name] }
    }
}

private fun renderAbstractProperty(
    propertyName: String,
    property: Model.Object.Property,
    config: RenderConfig,
    packageName: String,
): RenderedAbstractProperty {
    val typeName = property.renderedTypeName(config, packageName)
    val propertySpec = PropertySpec.builder(propertyName, typeName)
        .addModifiers(KModifier.ABSTRACT)
        .build()
    return RenderedAbstractProperty(propertySpec, typeName.usesExperimentalUuid())
}

private fun Model.Object.Property.renderedTypeName(config: RenderConfig, packageName: String): TypeName =
    if (isOptionalNullable) config.optionalOf(packageName, model.toTypeName(config))
    else model.toTypeName(config).copy(nullable = model.isNullable || !isRequired)

/** The name of this case, its [NamingContext.DiscriminatedObjectCase], by which [Model.DiscriminatedObject.caseTags] lists it. */
private fun Model.Object.caseName(): String? =
    (context.nested.lastOrNull { it is NamingContext.DiscriminatedObjectCase } as? NamingContext.DiscriminatedObjectCase)
        ?.discriminator

private fun Model.Object.discriminatorValue(): String {
    val case =
        (context.nested.lastOrNull { it is NamingContext.DiscriminatedObjectCase } as? NamingContext.DiscriminatedObjectCase)
            ?: error("Expected discriminated object subtype naming context for $context")

    return when {
        case.discriminator != "Default" -> case.discriminator
        context.head is NamingContext.Reference -> (context.head as NamingContext.Reference).name
        else -> case.discriminator
    }
}

private fun String.escapeForKdoc(): String =
    replace("%", "%%")
