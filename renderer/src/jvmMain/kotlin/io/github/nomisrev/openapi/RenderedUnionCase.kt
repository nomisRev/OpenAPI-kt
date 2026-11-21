package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import io.github.nomisrev.openapi.transformers.isTopLevel

internal data class RenderedUnionCase(
    val typeSpec: TypeSpec,
    val usesUuid: Boolean,
    val usesInstant: Boolean = false,
    val isInlined: Boolean = false,
    val caseSimpleName: String = typeSpec.name.orEmpty(),
    val isNestedUnion: Boolean = false,
)

internal fun Model.Union.Case.renderDiscriminatedCase(
    config: RenderConfig,
    originalClassName: ClassName,
    parentInterface: ClassName,
    discriminatorField: String,
    externalTypeNames: Map<ClassName, TypeName>,
): RenderedUnionCase {
    val serialName = serialNameOrNull(discriminatorField)
    val caseName = serialName?.toPascalCase() ?: caseSimpleName(config)
    return when (val caseModel = model) {
        is Model.Object ->
            if (!caseModel.context.isTopLevel()) {
                RenderedUnionCase(
                    caseModel.toTypeSpec(
                        config,
                        parentInterface,
                        serialName,
                        nameOverride = caseName,
                        overridePropertyNames = caseModel.inherited,
                        classNameOverride = parentInterface.nestedClass(caseName),
                        externalTypeNames = externalTypeNames,
                    ),
                    usesUuid = false,
                )
            } else {
                renderWrappedTypeSpec(config, originalClassName, parentInterface, caseName, serialName, externalTypeNames)
            }

        is Model.Enum ->
            if (!caseModel.context.isTopLevel()) {
                RenderedUnionCase(caseModel.toTypeSpec(config, parentInterface, serialName, nameOverride = caseName), usesUuid = false)
            } else {
                renderWrappedTypeSpec(config, originalClassName, parentInterface, caseName, serialName, externalTypeNames)
            }

        is Model.Primitive.Unit -> {
            val typeSpec = TypeSpec.objectBuilder(caseName)
                .addModifiers(KModifier.DATA)
                .addSuperinterface(parentInterface)
                .addAnnotation(Serializable::class)
                .apply { serialName?.let(::addSerialNameAnnotation) }
                .build()
            RenderedUnionCase(typeSpec, usesUuid = false)
        }

        else -> renderWrappedTypeSpec(config, originalClassName, parentInterface, caseName, serialName, externalTypeNames)
    }
}

internal fun Model.Union.Case.renderNonDiscriminatedCase(
    config: RenderConfig,
    originalClassName: ClassName,
    parentInterface: ClassName,
    collidingSingleDiscriminatorTags: Set<String> = emptySet(),
    externalTypeNames: Map<ClassName, TypeName>,
    simpleName: String = caseSimpleName(config, collidingSingleDiscriminatorTags),
    /** The tag the case's serializer writes and checks, for a case that has no property for it ([taggedCaseOrNull]). */
    discriminatorTag: DiscriminatorTag? = null,
): RenderedUnionCase {
    return when (val caseModel = model) {
        is Model.Object ->
            if (!caseModel.context.isTopLevel()) {
                RenderedUnionCase(
                    caseModel.toTypeSpec(
                        config,
                        parentInterface,
                        discriminatorTag = discriminatorTag,
                        // The members of the sealed interface it inherits from next to the union.
                        overridePropertyNames = caseModel.inherited,
                        classNameOverride = parentInterface.nestedClass(simpleName),
                        externalTypeNames = externalTypeNames,
                    ),
                    usesUuid = false,
                    isInlined = true,
                    caseSimpleName = simpleName,
                )
            } else {
                renderWrappedTypeSpec(config, originalClassName, parentInterface, simpleName, null, externalTypeNames)
            }

        is Model.Enum ->
            if (!caseModel.context.isTopLevel()) {
                RenderedUnionCase(
                    // Under the name the union gives the case: two cases of one name are numbered (`CaseLong2`).
                    caseModel.toTypeSpec(config, parentInterface, nameOverride = simpleName),
                    usesUuid = false,
                    isInlined = true,
                    caseSimpleName = simpleName,
                )
            } else {
                renderWrappedTypeSpec(config, originalClassName, parentInterface, simpleName, null, externalTypeNames)
            }

        is Model.Primitive.Unit -> {
            val typeSpec = TypeSpec.objectBuilder(simpleName)
                .addModifiers(KModifier.DATA)
                .addSuperinterface(parentInterface)
                .addAnnotation(Serializable::class)
                .build()
            RenderedUnionCase(typeSpec, usesUuid = false, isInlined = true, caseSimpleName = simpleName)
        }

        is Model.Union ->
            if (!caseModel.context.isTopLevel()) {
                RenderedUnionCase(
                    caseModel.toTypeSpec(
                        config,
                        classNameOverride = parentInterface.nestedClass(simpleName),
                        externalTypeNames = externalTypeNames,
                        parentInterface = parentInterface,
                    ),
                    usesUuid = false,
                    isInlined = false,
                    caseSimpleName = simpleName,
                    isNestedUnion = true,
                )
            } else {
                renderWrappedTypeSpec(config, originalClassName, parentInterface, simpleName, null, externalTypeNames)
            }

        is Model.DiscriminatedObject,
        is Model.ByteArray,
        is Model.RawResponse,
        is Model.Collection,
        is Model.Dictionary,
        is Model.Date,
        is Model.DateTime,
        is Model.FreeFormJson,
        is Model.Primitive,
        is Model.Reference,
        is Model.Uuid -> renderWrappedTypeSpec(config, originalClassName, parentInterface, simpleName, null, externalTypeNames)
    }
}

@Suppress("LongParameterList")
private fun Model.Union.Case.renderWrappedTypeSpec(
    config: RenderConfig,
    originalClassName: ClassName,
    parentInterface: ClassName,
    simpleName: String,
    serialName: String?,
    externalTypeNames: Map<ClassName, TypeName>,
): RenderedUnionCase {
    val valueType = model.toTypeName(config)
        .remapNestedClassName(originalClassName, parentInterface)
        .remapTypeNames(externalTypeNames)
    val typeSpec = TypeSpec.classBuilder(simpleName)
        .addModifiers(KModifier.VALUE)
        .primaryConstructor(
            FunSpec.constructorBuilder()
                .addParameter(ParameterSpec.builder("value", valueType).build())
                .build()
        )
        .addProperty(
            PropertySpec.builder("value", valueType)
                .initializer("value")
                .build()
        )
        .addSuperinterface(parentInterface)
        .addAnnotation(Serializable::class)
        .apply {
            if (KmpTarget.JVM in config.targets) {
                addAnnotation(JvmInline::class)
            }
            serialName?.let(::addSerialNameAnnotation)
            forwardedMembers(config).forEach(::addProperty)
        }
        .build()
    return RenderedUnionCase(typeSpec, valueType.usesExperimentalUuid(), usesInstant = valueType.usesInstant(), caseSimpleName = simpleName)
}

/**
 * The members of the sealed interface a case that wraps a referenced class inherits ([Model.Union.Case.inherited]):
 * each is read from the class it wraps.
 */
private fun Model.Union.Case.forwardedMembers(config: RenderConfig): List<PropertySpec> {
    if (inherited.isEmpty()) return emptyList()
    val wrapped = (model as? Model.Reference)?.let(config::resolve) as? Model.Object
    return inherited.map { name ->
        val declared = checkNotNull(wrapped?.renderedPropertyOrNull(name, config)) {
            "Union case ${model}: the class it wraps does not have the inherited property '$name'."
        }
        PropertySpec.builder(declared.name, declared.type, KModifier.OVERRIDE)
            .addKdoc(declared.kdoc)
            .getter(FunSpec.getterBuilder().addStatement("return value.%N", declared.name).build())
            .build()
    }
}

/**
 * The tag of a case of a union with a discriminator that has one tag and no property for it: a case next to a default
 * case (OpenAPI 3.2 `defaultMapping`), which is modelled without the property as a case of a union of unique tags is.
 * Its serializer writes the tag and checks it (`TaggedCaseSerializer`), so that a value is written with it. `null` for
 * any other case.
 */
internal fun Model.Union.taggedCaseOrNull(case: Model.Union.Case): DiscriminatorTag? {
    val property = (dispatch as? UnionDispatch.TaggedCustom)?.propertyName ?: return null
    val model = case.model as? Model.Object ?: return null
    if (model.context.isTopLevel() || property in model.properties || case.discriminatorValues.size != 1) return null
    return DiscriminatorTag(property, case.discriminatorValues.toList())
}
