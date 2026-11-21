package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import io.github.nomisrev.openapi.transformers.nestedOrNull
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

fun Model.Union.toTypeSpec(
    config: RenderConfig,
    classNameOverride: ClassName? = null,
    externalTypeNames: Map<ClassName, TypeName> = emptyMap(),
    parentInterface: ClassName? = null,
): TypeSpec {
    val originalClassName = context.toClassName(config)
    val className = classNameOverride ?: originalClassName
    return when (dispatch) {
        is UnionDispatch.NativeDiscriminator ->
            toNativeDiscriminatedTypeSpec(config, originalClassName, className, externalTypeNames, parentInterface)

        is UnionDispatch.TaggedCustom ->
            toTaggedCustomTypeSpec(config, originalClassName, className, externalTypeNames, parentInterface)

        UnionDispatch.Structural ->
            toStructuralTypeSpec(config, originalClassName, className, externalTypeNames, parentInterface)
    }
}

fun Model.Union.toFileSpec(config: RenderConfig): FileSpec {
    val className = context.toClassName(config)
    return FileSpec.builder(className.packageName, className.simpleName)
        .addType(toTypeSpec(config))
        .apply {
            if (this@toFileSpec.needsJsonObjectImport()) {
                addImport("kotlinx.serialization.json", "jsonObject")
            }
        }
        .build()
}

// ── Discriminated unions ────────────────────────────────────────────────────

private fun Model.Union.toNativeDiscriminatedTypeSpec(
    config: RenderConfig,
    originalClassName: ClassName,
    className: ClassName,
    externalTypeNames: Map<ClassName, TypeName>,
    parentInterface: ClassName? = null,
): TypeSpec {
    val disc = (dispatch as? UnionDispatch.NativeDiscriminator)?.propertyName
        ?: error("Native union renderer requires NativeDiscriminator dispatch: $dispatch")
    val renderedCases = cases.map { it.renderDiscriminatedCase(config, originalClassName, className, disc, externalTypeNames) }

    val builder = TypeSpec.interfaceBuilder(className.simpleName)
        .addModifiers(KModifier.SEALED)
        .addAnnotation(
            AnnotationSpec.builder(UnionOptInType)
                .addMember("%T::class", ExperimentalSerializationApi::class)
                .build()
        )
        .addAnnotation(
            AnnotationSpec.builder(UnionJsonClassDiscriminatorType)
                .addMember("%S", disc)
                .build()
        )
        .addAnnotation(Serializable::class)

    parentInterface?.let(builder::addSuperinterface)

    val optInClasses = buildList {
        if (renderedCases.any { it.usesUuid }) add(UnionExperimentalUuidApiType)
        if (renderedCases.any { it.usesInstant }) add(UnionExperimentalTimeType)
    }
    if (optInClasses.isNotEmpty()) {
        builder.addAnnotation(
            AnnotationSpec.builder(UnionOptInType)
                .apply { optInClasses.forEach { addMember("%T::class", it) } }
                .build()
        )
    }

    description
        ?.takeIf { it.isNotBlank() }
        ?.let { builder.addKdoc("%L\n", it.unionEscapeForKdoc()) }

    inheritedMembers(renderedCases).forEach(builder::addProperty)
    renderedCases.forEach { builder.addType(it.typeSpec) }
    nestedTypeSpecs(config, originalClassName, className, externalTypeNames, inheritedOnly = true).forEach(builder::addType)
    builder.admits(config, context) {
        nativeUnionAdmits(config, disc, originalClassName, className, cases.zip(renderedCases), externalTypeNames)
    }
    return builder.build()
}

/**
 * The members of the sealed interface: the properties every case inherits from next to the union
 * ([Model.Object.inherited]), which each case overrides. A property that some cases require and others leave optional
 * is nullable here, and not in the cases that require it.
 */
private fun Model.Union.inheritedMembers(renderedCases: List<RenderedUnionCase>): List<PropertySpec> {
    if (cases.none { it.inherited.isNotEmpty() || (it.model as? Model.Object)?.inherited?.isNotEmpty() == true }) {
        return emptyList()
    }
    val overridden = renderedCases.map { case ->
        case.typeSpec.propertySpecs.filter { KModifier.OVERRIDE in it.modifiers }
    }
    return overridden.first().map { first ->
        val types = overridden.map { properties ->
            checkNotNull(properties.firstOrNull { it.name == first.name }) {
                "Union ${context}: a case does not have the inherited property '${first.name}'."
            }.type
        }
        val type = types.distinct().singleOrNull() ?: types.map { it.copy(nullable = true) }.distinct().singleOrNull()
        checkNotNull(type) { "Union ${context}: the inherited property '${first.name}' has the types $types in its cases." }
        PropertySpec.builder(first.name, type).addKdoc(first.kdoc).build()
    }
}
// ── Custom serializer unions ────────────────────────────────────────────────

private fun Model.Union.toStructuralTypeSpec(
    config: RenderConfig,
    originalClassName: ClassName,
    className: ClassName,
    externalTypeNames: Map<ClassName, TypeName>,
    parentInterface: ClassName? = null,
): TypeSpec =
    toCustomSerializedTypeSpec(
        config = config,
        originalClassName = originalClassName,
        className = className,
        externalTypeNames = externalTypeNames,
        parentInterface = parentInterface,
        allowOpenEnum = true,
    )

private fun Model.Union.toTaggedCustomTypeSpec(
    config: RenderConfig,
    originalClassName: ClassName,
    className: ClassName,
    externalTypeNames: Map<ClassName, TypeName>,
    parentInterface: ClassName? = null,
): TypeSpec =
    toCustomSerializedTypeSpec(
        config = config,
        originalClassName = originalClassName,
        className = className,
        externalTypeNames = externalTypeNames,
        parentInterface = parentInterface,
        allowOpenEnum = false,
    )

private fun Model.Union.toCustomSerializedTypeSpec(
    config: RenderConfig,
    originalClassName: ClassName,
    className: ClassName,
    externalTypeNames: Map<ClassName, TypeName>,
    parentInterface: ClassName? = null,
    allowOpenEnum: Boolean,
): TypeSpec {
    val openEnum = detectOpenEnum().takeIf { allowOpenEnum }
    if (openEnum != null) return buildOpenEnumTypeSpec(config, className, openEnum, parentInterface)

    val collidingSingleDiscriminatorTags = cases.collidingSingleDiscriminatorTags()
    val caseNames = cases.caseSimpleNames(config, collidingSingleDiscriminatorTags)
    val renderedCases = cases.zip(caseNames).map { [case, caseName] ->
        case.renderNonDiscriminatedCase(
            config = config,
            originalClassName = originalClassName,
            parentInterface = className,
            collidingSingleDiscriminatorTags = collidingSingleDiscriminatorTags,
            externalTypeNames = externalTypeNames,
            simpleName = caseName,
            discriminatorTag = taggedCaseOrNull(case),
        )
    }

    val builder = TypeSpec.interfaceBuilder(className.simpleName)
        .addModifiers(KModifier.SEALED)
        .addAnnotation(
            AnnotationSpec.builder(Serializable::class)
                .addMember("with = %T.Serializer::class", className)
                .build()
        )

    parentInterface?.let(builder::addSuperinterface)

    val optInClasses = buildList {
        if (renderedCases.any { it.usesUuid }) add(UnionExperimentalUuidApiType)
        if (renderedCases.any { it.usesInstant }) add(UnionExperimentalTimeType)
    }
    if (optInClasses.isNotEmpty()) {
        builder.addAnnotation(
            AnnotationSpec.builder(UnionOptInType)
                .apply { optInClasses.forEach { addMember("%T::class", it) } }
                .build()
        )
    }

    description
        ?.takeIf { it.isNotBlank() }
        ?.let { builder.addKdoc("%L\n", it.unionEscapeForKdoc()) }

    inheritedMembers(renderedCases).forEach(builder::addProperty)
    renderedCases.forEach { builder.addType(it.typeSpec) }
    nestedTypeSpecs(config, originalClassName, className, externalTypeNames).forEach(builder::addType)
    builder.addType(buildSerializerObject(config, originalClassName, className, renderedCases, externalTypeNames))
    builder.admitsBody(config, context) {
        decisionAdmitsCode(config, originalClassName, className, cases.zip(renderedCases), externalTypeNames)
    }
    return builder.build()
}

/**
 * The types the union declares that are no case: the inline items of an array or map case, and the inline types of the
 * properties its cases inherit from it ([Model.Object.inheritedInline]), which every case uses.
 */
private fun Model.Union.nestedTypeSpecs(
    config: RenderConfig,
    originalClassName: ClassName,
    renderedClassName: ClassName,
    externalTypeNames: Map<ClassName, TypeName>,
    inheritedOnly: Boolean = false,
): List<TypeSpec> =
    cases.asSequence()
        .flatMap { case ->
            when (val model = case.model) {
                is Model.Collection -> listOfNotNull(model.inner.nestedOrNull().takeUnless { inheritedOnly })
                is Model.Dictionary -> listOfNotNull(model.inner.nestedOrNull().takeUnless { inheritedOnly })
                is Model.Object -> model.inheritedInline
                else -> emptyList()
            }
        }
        .filterIsInstance<Model.ContextHolder>()
        .distinctBy { it.context.toClassName(config).canonicalName }
        .mapNotNull { model ->
            val modelClassName = model.context.toClassName(config)
            val externalTargetClassName =
                externalTypeNames[modelClassName.copy(nullable = false)] as? ClassName
            if (externalTargetClassName != null && externalTargetClassName.enclosingClassName() != renderedClassName) {
                return@mapNotNull null
            }
            val classNameOverride = when {
                externalTargetClassName != null && externalTargetClassName.enclosingClassName() == renderedClassName ->
                    externalTargetClassName

                renderedClassName != originalClassName ->
                    modelClassName.remapNestedClassName(originalClassName, renderedClassName) as? ClassName

                else -> null
            }
            when (model) {
                is Model.Enum -> model.toTypeSpec(config, nameOverride = classNameOverride?.simpleName)
                is Model.Object -> model.toTypeSpec(
                    config,
                    classNameOverride = classNameOverride,
                    externalTypeNames = externalTypeNames,
                )
                is Model.Union -> model.toTypeSpec(
                    config,
                    classNameOverride = classNameOverride,
                    externalTypeNames = externalTypeNames,
                )
                is Model.DiscriminatedObject -> model.toTypeSpec(config, classNameOverride = classNameOverride)
                is Model.Reference -> null
            }
        }
        .toList()
