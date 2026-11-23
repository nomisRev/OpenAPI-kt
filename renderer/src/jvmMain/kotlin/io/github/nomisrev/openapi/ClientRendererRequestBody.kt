@file:Suppress("TooManyFunctions")
package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.joinToCode
import io.github.nomisrev.openapi.routes.Route
import io.github.nomisrev.openapi.routes.isWildcard
import io.github.nomisrev.openapi.transformers.nestedOrNull
import io.ktor.http.ContentType

private val MapType = ClassName("kotlin.collections", "Map")
private val ContentTypeType = ClassName("io.ktor.http", "ContentType")
internal const val FlattenedBodyMaxOverloads: Long = 32

internal data class FlattenedBodyRendering(
    val publicTypeSpecs: List<TypeSpec>,
    val overloads: List<FlattenedBodyOverload>,
    val externalTypeNames: Map<ClassName, TypeName>,
)

private data class FlattenedBodyPublicType(
    val model: Model,
    val typeSpec: TypeSpec,
)

internal data class FlattenedBodyOverload(
    val parameters: List<ParameterSpec>,
    /** The names of the arguments of every overload of the flattened body: the same, whatever union case they take. */
    val arguments: OperationArguments,
    val bodyConstructorArgs: CodeBlock,
    val bodyHasConstructorArgs: Boolean,
    val bodyParamsBeforeOptionalParams: Boolean,
    /**
     * An optional body without properties, whose overload takes no arguments for it and so is the one that sends no
     * body; any other optional body has an overload of its own that sends none (see `needsNoBodyOverload`).
     */
    val omitsBody: Boolean,
)

private data class FlattenedBodyOverloadContext(
    val config: RenderConfig,
    val methodClassName: ClassName,
    val bodyModel: Model.Object,
    val typeNameRemaps: Map<ClassName, TypeName>,
    val additionalProperty: Model.Object.AdditionalProperties.Schema?,
    val selectedModels: Map<String, Model>,
    val bodyParamsBeforeOptionalParams: Boolean,
    val omitsBody: Boolean,
    val arguments: OperationArguments,
)

/** The `requestType` argument choosing among request bodies whose Kotlin signatures clash. */
internal data class RequestTypeArgument(
    val name: String,
    val enumClassName: ClassName,
    val variants: List<Route.Bodies.Variant>,
) {
    val contentTypeCode: CodeBlock get() = CodeBlock.of("%L.contentType", name)
    val constantNames: List<String> get() = requestTypeConstantNames(variants)
}

/**
 * The `contentType` argument of an overload sending bytes declared under a media type range the client cannot pick a
 * concrete media type from ([Route.Body.SetBody.callerContentTypeRange], such as the range of every `image` subtype):
 * the caller passes the media type the bytes are, which must be in one of [ranges] and must not be a range itself. It
 * has no default: when the client knows a media type in the range it can send bytes as, `typed` already sends them as
 * it.
 *
 * The ranges are matched without their parameters, and their parameters are not added to the supplied media type: a
 * parameter of a range is not defined for every media type in it, and the media type the caller passes, parameters
 * included, is the one its bytes are.
 */
internal data class CallerContentTypeArgument(
    val name: String,
    val ranges: List<ContentType>,
    val nullable: Boolean,
) {
    val parameterSpec: ParameterSpec
        get() = ParameterSpec.builder(name, ContentTypeType.copy(nullable = nullable)).apply {
            if (nullable) defaultValue(CodeBlock.of("null"))
        }.build()

    /** `require(…) { … }` rejecting a missing media type, one outside [ranges], or a range, before the request is sent. */
    fun requireCode(): CodeBlock {
        val matches = ranges
            .map { range -> CodeBlock.of("%N.match(%L)", name, range.toContentTypeCodeBlock()) }
            .joinToCode(separator = "·||·")
            .let { if (ranges.size > 1) CodeBlock.of("(%L)", it) else it }
        val conditions = listOfNotNull(
            CodeBlock.of("%N·!=·null", name).takeIf { nullable },
            matches,
            CodeBlock.of("%N.contentSubtype·!=·%S", name, "*"),
        ).joinToCode(separator = "·&&·")
        // A string template naming the argument, with `·` so that KotlinPoet never wraps the line inside the literal.
        val rangesText = ranges.joinToString(" or ")
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("$", "\\$")
        val message = "$name must be a media type in $rangesText, but was \$$name"
        return CodeBlock.builder()
            .beginControlFlow("require(%L)", conditions)
            .addStatement("%L", "\"${message.replace(' ', '·')}\"")
            .endControlFlow()
            .build()
    }
}

/** The ranges the caller supplies the media type of [selectedBody] in, and whether the argument is optional. */
private data class CallerContentTypeShape(val ranges: List<ContentType>, val nullable: Boolean)

private fun Route.callerContentTypeShapeOrNull(config: RenderConfig, selectedBody: Route.Body?): CallerContentTypeShape? {
    if (selectedBody is Route.Body.CallerSet) {
        // The caller builds the body, so the media type is the declared one, set before the caller's block: unless
        // the body is declared under several media types, or one that is a range, which the caller then chooses.
        val declared = body?.types?.values.orEmpty().filterIsInstance<Route.Body.CallerSet>()
            .map { it.contentType.withoutParameters() }.distinct()
        if (declared.size == 1 && !declared.single().isWildcard()) return null
        return CallerContentTypeShape(declared, nullable = body?.required != true)
    }
    if ((selectedBody as? Route.Body.SetBody)?.callerContentTypeRange == null) return null
    val signature = selectedBody.toKotlinSignature(config)
    val ranges = body?.types?.values.orEmpty()
        .filter { other -> other.toKotlinSignature(config) == signature }
        .mapNotNull { other -> (other as? Route.Body.SetBody)?.callerContentTypeRange?.withoutParameters() }
        .distinct()
    return CallerContentTypeShape(ranges, nullable = body?.required != true)
}

/**
 * The [CallerContentTypeArgument] of the overload sending [selectedBody], which the body variants of this route with
 * the same Kotlin signature share (see [detectSignatureClashes]), named by [arguments].
 */
internal fun Route.callerContentTypeArgumentOrNull(
    config: RenderConfig,
    selectedBody: Route.Body?,
    arguments: OperationArguments,
): CallerContentTypeArgument? =
    callerContentTypeShapeOrNull(config, selectedBody)?.let { shape ->
        CallerContentTypeArgument(arguments.contentType, shape.ranges, shape.nullable)
    }

/**
 * The arguments, other than the parameters of the operation, of the overload sending [selectedBody]: the arguments
 * [OperationArguments] names. [requestType] is whether the overload chooses its body with `requestType`.
 */
internal fun Route.bodyArguments(
    config: RenderConfig,
    selectedBody: Route.Body?,
    requestType: Boolean = false,
): List<BodyArgument> {
    val fields = when (selectedBody) {
        is Route.Body.FormUrlEncoded -> selectedBody.parameters.map { BodyArgument.Field(it.name) }
        is Route.Body.Multipart.Value -> selectedBody.parameters.map { BodyArgument.Field(it.name) }
        is Route.Body.SetBody,
        is Route.Body.OverloadedBody,
        is Route.Body.Multipart.Ref -> listOf(BodyArgument.Payload)
        is Route.Body.CallerSet,
        null -> emptyList()
    }
    return fields +
        listOfNotNull(BodyArgument.RequestType.takeIf { requestType }) +
        listOfNotNull(BodyArgument.MediaType.takeIf { callerContentTypeShapeOrNull(config, selectedBody) != null }) +
        listOfNotNull(BodyArgument.RequestBlock.takeIf { selectedBody is Route.Body.CallerSet })
}

/**
 * The media type this variant's body is sent as: the declared one, or for a body declared under a media type range,
 * the concrete media type in that range `typed` chose for its model. A multipart `boundary` is not the spec's: Ktor
 * generates the boundary it writes.
 */
internal val Route.Bodies.Variant.sentContentType: ContentType
    get() = when (val body = body) {
        is Route.Body.SetBody -> body.contentType
        is Route.Body.OverloadedBody -> body.contentType
        is Route.Body.CallerSet -> body.contentType
        is Route.Body.FormUrlEncoded -> contentType
        is Route.Body.Multipart -> ContentType(
            contentType.contentType,
            contentType.contentSubtype,
            contentType.parameters.filterNot { it.name.equals("boundary", ignoreCase = true) },
        )
    }

private fun requestTypeConstantNames(clashingVariants: List<Route.Bodies.Variant>): List<String> {
    val emittedNames = mutableSetOf<String>()
    return clashingVariants.map { variant ->
        contentTypeToIdentifier(variant.contentType, emittedNames).also(emittedNames::add)
    }
}

internal fun buildRequestTypeEnum(clashingVariants: List<Route.Bodies.Variant>): TypeSpec {
    val builder = TypeSpec.enumBuilder("RequestType")
        .primaryConstructor(
            FunSpec.constructorBuilder()
                .addParameter("contentType", ContentTypeType)
                .build()
        )
        .addProperty(
            PropertySpec.builder("contentType", ContentTypeType)
                .initializer("contentType")
                .build()
        )

    for ([variant, enumName] in clashingVariants.zip(requestTypeConstantNames(clashingVariants))) {
        builder.addEnumConstant(
            enumName,
            TypeSpec.anonymousClassBuilder()
                .addSuperclassConstructorParameter("%L", variant.sentContentType.toContentTypeCodeBlock())
                .build()
        )
    }

    return builder.build()
}

/**
 * The overloads taking the properties of an inline JSON object body as arguments, with the inline types they expose
 * hoisted out of `Body`, which only the implementation then constructs and so is `internal`. Only an operation with a
 * single request body is flattened: with several, each body gets an overload of its own, and the JSON one takes the
 * public `Body` (see [exceedsFlattenedBodyOverloadLimit]).
 */
internal fun Route.flattenedBodyRendering(
    config: RenderConfig,
    methodClassName: ClassName,
): FlattenedBodyRendering? {
    val bodies = body ?: return null
    val model = bodies.flattenableModelOrNull() ?: return null
    val publicTypes = buildFlattenedBodyPublicTypes(
        config = config,
        methodClassName = methodClassName,
        bodyModel = model,
        requiredPrimitiveUnionFieldNames = model.properties.entries
            .filter { [_, property] -> property.isRequired && property.model.isFlattenablePrimitiveUnion() }
            .mapTo(mutableSetOf()) { it.key },
    )

    val publicTypeSpecs = publicTypes.map(FlattenedBodyPublicType::typeSpec)
    val publicTypeRemaps = publicTypes.associate { publicType ->
        val contextHolder = publicType.model as? Model.ContextHolder
            ?: error("Public body type must be context-aware: ${publicType.model}")
        val nestedClassName = contextHolder.context.toClassName(config)
        nestedClassName to methodClassName.nestedClass(
            requireNotNull(publicType.typeSpec.name)
        )
    }

    val overloads = buildFlattenedBodyOverloads(
        config = config,
        methodClassName = methodClassName,
        bodyModel = model,
        bodyRequired = bodies.required,
        typeNameRemaps = publicTypeRemaps,
        arguments = operationArguments(flattenedBodyArguments(model)),
    )

    return overloads?.let {
        FlattenedBodyRendering(
            publicTypeSpecs = publicTypeSpecs,
            overloads = it,
            externalTypeNames = publicTypeRemaps,
        )
    }
}

/** The inline object an operation with a single request body takes the properties of as arguments. */
private fun Route.Bodies.flattenableModelOrNull(): Model.Object? {
    if (types.size != 1) return null
    val body = defaultOrNull() as? Route.Body.SetBody ?: return null
    // The body itself, not the item of a body that is an array or a map of objects: that one is sent as the array.
    val model = (body.type as? Model.Object)?.nestedOrNull() as? Model.Object ?: return null
    val isInlineAdditionalProps = !model.isRouteInlineModel() ||
            model.additionalProperties is Model.Object.AdditionalProperties.Schema
    return model.takeUnless { isInlineAdditionalProps }
}

/**
 * The arguments of the overloads of a flattened inline body, [flattenedBodyArguments], when this operation's single
 * request body is flattened (and does not exceed [FlattenedBodyMaxOverloads]), else `null`.
 */
internal fun Route.flattenedBodyArgumentsOrNull(): List<BodyArgument>? {
    val bodies = body ?: return null
    val model = bodies.flattenableModelOrNull() ?: return null
    return flattenedBodyArguments(model).takeUnless { bodies.exceedsFlattenedBodyOverloadLimit() }
}

private fun flattenedBodyArguments(model: Model.Object): List<BodyArgument> =
    // An argument is named as the property of `Body` it sets, so two properties of one Kotlin name are told apart alike.
    model.propertyNames().let { names -> model.properties.keys.map { BodyArgument.Field(it, names[it].unescapeBackticks()) } } +
        listOfNotNull(BodyArgument.Additional.takeIf { model.additionalProperties is Model.Object.AdditionalProperties.Schema })

internal fun countFlattenedBodyOverloadsOrNull(
    optionCounts: Iterable<Int>,
    maxOverloads: Long = FlattenedBodyMaxOverloads,
): Long? {
    require(maxOverloads >= 0) { "maxOverloads must be non-negative: $maxOverloads" }

    var overloadCount = 1L
    for (optionCount in optionCounts) {
        require(optionCount >= 0) { "optionCount must be non-negative: $optionCount" }
        if (optionCount == 0) return 0L
        val optionCountLong = optionCount.toLong()
        if (overloadCount > maxOverloads / optionCountLong) return null
        overloadCount *= optionCountLong
    }

    return overloadCount
}

internal fun Route.Bodies.exceedsFlattenedBodyOverloadLimit(
    maxOverloads: Long = FlattenedBodyMaxOverloads,
): Boolean {
    if (types.size != 1) return false

    val body = defaultOrNull() as? Route.Body.SetBody ?: return false
    val model = (body.type as? Model.Object)?.nestedOrNull() as? Model.Object ?: return false
    val supportsFlattening = model.isRouteInlineModel() &&
        model.additionalProperties !is Model.Object.AdditionalProperties.Schema
    if (!supportsFlattening) return false

    val optionCounts = model.properties.values.map { property ->
        if (property.isRequired && property.model.isFlattenablePrimitiveUnion()) {
            val union = property.model as Model.Union
            union.cases.size
        } else {
            1
        }
    }

    return countFlattenedBodyOverloadsOrNull(optionCounts, maxOverloads) == null
}

private fun buildFlattenedBodyOverloads(
    config: RenderConfig,
    methodClassName: ClassName,
    bodyModel: Model.Object,
    bodyRequired: Boolean,
    typeNameRemaps: Map<ClassName, TypeName>,
    arguments: OperationArguments,
    maxOverloads: Long = FlattenedBodyMaxOverloads
): List<FlattenedBodyOverload>? {
    val propertyOptions = bodyModel.properties.entries.map { [name, property] ->
        val modelOptions = if (property.isRequired && property.model.isFlattenablePrimitiveUnion()) {
            val union = property.model as Model.Union
            union.cases.map { case -> case.model }
        } else {
            listOf(property.model)
        }
        name to modelOptions
    }
    val additionalProperty = bodyModel.additionalProperties as? Model.Object.AdditionalProperties.Schema

    if (countFlattenedBodyOverloadsOrNull(propertyOptions.map { [_, options] -> options.size }, maxOverloads) == null) {
        return null
    }

    val bodyParamsBeforeOptionalParams = bodyModel.properties.values.any { it.isRequired }
    val omitsBody = !bodyRequired && bodyModel.properties.isEmpty() && additionalProperty == null
    val parameterGroups = propertyOptions.fold(listOf(emptyMap<String, Model>())) { acc, [name, options] ->
        acc.flatMap { current ->
            options.map { option -> current + (name to option) }
        }
    }

    return parameterGroups.map { selectedModels ->
        buildFlattenedBodyOverload(
            FlattenedBodyOverloadContext(
                config = config,
                methodClassName = methodClassName,
                bodyModel = bodyModel,
                typeNameRemaps = typeNameRemaps,
                additionalProperty = additionalProperty,
                selectedModels = selectedModels,
                bodyParamsBeforeOptionalParams = bodyParamsBeforeOptionalParams,
                omitsBody = omitsBody,
                arguments = arguments,
            )
        )
    }
}

private fun buildFlattenedBodyOverload(
    context: FlattenedBodyOverloadContext,
): FlattenedBodyOverload {
    val parameters = mutableListOf<ParameterSpec>()
    val constructorArgPieces = mutableListOf<CodeBlock>()
    // The `Body` class is rendered in the package of its own naming context, which has the `Optional` its properties use.
    val bodyPackage = context.bodyModel.context.toClassName(context.config).packageName

    val propertyNames = context.bodyModel.propertyNames()
    context.bodyModel.properties.entries.forEach { [propertyName, property] ->
        val paramName = context.arguments.field(propertyName)
        val selectedCase = if (property.isRequired && property.model.isFlattenablePrimitiveUnion()) {
            context.selectedModels.getValue(propertyName)
        } else {
            null
        }
        val typeName = flattenedBodyParameterTypeName(
            config = context.config,
            propertyModel = property.model,
            typeNameRemaps = context.typeNameRemaps,
            selectedCase = selectedCase,
        ).let { valueType ->
            // Optional and nullable: `invoke(description: Optional<String> = Optional.Absent)`.
            if (property.isOptionalNullable) context.config.optionalOf(bodyPackage, valueType)
            else valueType.copy(nullable = property.model.isNullable || !property.isRequired)
        }
        val parameter = ParameterSpec.builder(paramName, typeName).apply {
            when {
                property.isOptionalNullable -> defaultValue(context.config.optionalAbsent(bodyPackage))
                !property.isRequired -> defaultValue(CodeBlock.of("null"))
            }
        }.build()
        parameters += parameter
        // The property of `Body`, which is named as the class names it, takes the argument.
        constructorArgPieces += CodeBlock.of(
            "%L = %L",
            propertyNames[propertyName],
            flattenedBodyValueExpression(
                unionSimpleName = context.bodyModel.context.nest(NamingContext.ObjectProperty(propertyName))
                    .let { it.simpleNameAt(it.nested.lastIndex, context.config) },
                selectedCase = selectedCase,
                paramName = paramName,
                methodClassName = context.methodClassName,
            ),
        )
    }

    if (context.additionalProperty != null) {
        val additionalTypeName = MapType.parameterizedBy(
            ClassName("kotlin", "String"),
            context.additionalProperty.value.publicInputTypeName(context.config).remapTypeNames(context.typeNameRemaps),
        ).copy(nullable = true)
        parameters += ParameterSpec.builder(context.arguments.additional, additionalTypeName)
            .defaultValue(CodeBlock.of("null"))
            .build()
        constructorArgPieces += CodeBlock.of("additional = %L", context.arguments.additional)
    }

    return FlattenedBodyOverload(
        parameters = parameters,
        arguments = context.arguments,
        bodyConstructorArgs = constructorArgPieces.joinToCode(separator = ", "),
        bodyHasConstructorArgs = constructorArgPieces.isNotEmpty(),
        bodyParamsBeforeOptionalParams = context.bodyParamsBeforeOptionalParams,
        omitsBody = context.omitsBody,
    )
}

private fun buildFlattenedBodyPublicTypes(
    config: RenderConfig,
    methodClassName: ClassName,
    bodyModel: Model.Object,
    requiredPrimitiveUnionFieldNames: Set<String>,
): List<FlattenedBodyPublicType> {
    val regularTypes = bodyModel.properties.entries.mapNotNull { [propertyName, property] ->
        if (propertyName in requiredPrimitiveUnionFieldNames) return@mapNotNull null
        val nestedModel = property.model.nestedOrNull() ?: return@mapNotNull null
        if (nestedModel is Model.Object && nestedModel.isScalarWrapper) return@mapNotNull null
        val nestedContext = nestedModel as? Model.ContextHolder ?: return@mapNotNull null
        val nestedClassName = nestedContext.context.toClassName(config)
        val typeSpec = nestedModel.toInlineOperationTypeSpecOrNull(
            config = config,
            ownerClassName = methodClassName,
            nameOverride = nestedClassName.simpleName,
        ) ?: return@mapNotNull null
        FlattenedBodyPublicType(nestedModel, typeSpec)
    }
    val additionalTypes = (bodyModel.additionalProperties as? Model.Object.AdditionalProperties.Schema)
        ?.value
        ?.nestedOrNull()
        ?.takeIf { it !is Model.Object || !it.isScalarWrapper }
        ?.let { nestedModel ->
            val nestedContext = nestedModel as? Model.ContextHolder ?: return@let null
            val nestedClassName = nestedContext.context.toClassName(config)
            val typeSpec = nestedModel.toInlineOperationTypeSpecOrNull(
                config = config,
                ownerClassName = methodClassName,
                nameOverride = nestedClassName.simpleName,
            ) ?: return@let null
            listOf(FlattenedBodyPublicType(nestedModel, typeSpec))
        }.orEmpty()
    return (regularTypes + additionalTypes).distinctBy { it.typeSpec.name }
}

@Suppress("LongParameterList")
private fun flattenedBodyParameterTypeName(
    config: RenderConfig,
    propertyModel: Model,
    typeNameRemaps: Map<ClassName, TypeName>,
    selectedCase: Model?,
): TypeName {
    val typeName = when {
        selectedCase != null -> selectedCase.publicInputTypeName(config)
        else -> propertyModel.publicInputTypeName(config)
    }
    return typeName.remapTypeNames(typeNameRemaps)
}

internal fun Route.buildFlattenedBodyOperationBody(
    config: RenderConfig,
    method: io.ktor.http.HttpMethod,
    methodClassName: ClassName,
    overload: FlattenedBodyOverload,
    contentType: ContentType? = null,
): CodeBlock {
    val bodyClassName = methodClassName.nestedClass("Body")
    val bodyExpr = if (!overload.bodyHasConstructorArgs) {
        CodeBlock.of("%T", bodyClassName)
    } else {
        CodeBlock.of("%T(%L)", bodyClassName, overload.bodyConstructorArgs)
    }
    // Sent whenever this overload is called, even with every optional property absent (`{}`): an optional body is
    // left out by the overload without its properties.
    return buildOperationBody(
        config = config,
        method = method,
        methodClassName = methodClassName,
        includeBody = !overload.omitsBody,
        bodyExpr = bodyExpr,
        contentType = contentType,
        arguments = overload.arguments,
    )
}

private fun flattenedBodyValueExpression(
    unionSimpleName: String,
    selectedCase: Model?,
    paramName: String,
    methodClassName: ClassName,
): CodeBlock {
    if (selectedCase == null) return CodeBlock.of(paramName)
    val caseClassName = methodClassName.nestedClass("Body")
        .nestedClass(unionSimpleName)
        .nestedClass(selectedCase.flattenedPrimitiveUnionCaseName())
    return CodeBlock.of("%T(%L)", caseClassName, paramName)
}

private fun Model.isFlattenablePrimitiveUnion(): Boolean =
    this is Model.Union && cases.all { case ->
        case.model is Model.Primitive ||
                case.model is Model.Uuid ||
                case.model is Model.Date ||
                case.model is Model.DateTime ||
                case.model is Model.ByteArray
    }

private fun Model.flattenedPrimitiveUnionCaseName(): String = when (this) {
    is Model.Primitive.String -> "CaseString"
    is Model.Primitive.Int -> "CaseInt"
    is Model.Primitive.Long -> "CaseLong"
    is Model.Primitive.Float -> "CaseFloat"
    is Model.Primitive.Double -> "CaseDouble"
    is Model.Primitive.Boolean -> "CaseBoolean"
    is Model.Primitive.Unit -> "Empty"
    is Model.ByteArray, is Model.RawResponse -> "CaseBinary"
    is Model.Date -> "CaseDate"
    is Model.DateTime -> "CaseDateTime"
    is Model.Uuid -> "CaseUuid"

    is Model.Collection,
    is Model.Dictionary,
    is Model.DiscriminatedObject,
    is Model.Enum,
    is Model.FreeFormJson,
    is Model.Object,
    is Model.Reference,
    is Model.AnyOf,
    is Model.OneOf -> "Case"
}

internal fun Route.Bodies.inlineBodyTypeSpec(
    config: RenderConfig,
    ownerClassName: ClassName,
    externalTypeNames: Map<ClassName, TypeName> = emptyMap(),
    internal: Boolean = false,
): TypeSpec? =
    when (val body = defaultOrNull()) {
        is Route.Body.OverloadedBody -> null
        is Route.Body.FormUrlEncoded -> body.inlineBodyNamespaceTypeSpec(config, ownerClassName, internal)
        is Route.Body.Multipart.Value -> body.inlineBodyNamespaceTypeSpec(config, ownerClassName, internal)
        else -> body
            .bodyModelOrNull()
            ?.takeIf(Model::isRouteInlineModel)
            ?.toInlineOperationTypeSpecOrNull(
                config = config,
                ownerClassName = ownerClassName,
                nameOverride = "Body",
                externalTypeNames = externalTypeNames,
            )
            ?.let { typeSpec ->
                if (internal) typeSpec.toBuilder().addModifiers(KModifier.INTERNAL).build() else typeSpec
            }
    }

private fun Route.Body.FormUrlEncoded.inlineBodyNamespaceTypeSpec(
    config: RenderConfig,
    ownerClassName: ClassName,
    internal: Boolean,
): TypeSpec? =
    inlineBodyNamespaceTypeSpec(
        config = config,
        ownerClassName = ownerClassName,
        internal = internal,
        nestedModels = parameters.mapNotNull { it.type.nestedOrNull()?.takeUnless(Model::isOfAComponent) },
    )

private fun Route.Body.Multipart.Value.inlineBodyNamespaceTypeSpec(
    config: RenderConfig,
    ownerClassName: ClassName,
    internal: Boolean,
): TypeSpec? =
    inlineBodyNamespaceTypeSpec(
        config = config,
        ownerClassName = ownerClassName,
        internal = internal,
        nestedModels = parameters.mapNotNull { it.type.nestedOrNull()?.takeUnless(Model::isOfAComponent) },
    )

/**
 * Whether the model is an inline type of a component (`Upload.Label`). The fields of a body that is a `$ref` to an
 * object are the properties of that component, which declares their inline types in the model package: the operation
 * does not declare them again.
 */
private fun Model.isOfAComponent(): Boolean =
    (this as? Model.ContextHolder)?.context?.head is NamingContext.Reference

private fun inlineBodyNamespaceTypeSpec(
    config: RenderConfig,
    ownerClassName: ClassName,
    internal: Boolean,
    nestedModels: List<Model>,
): TypeSpec? {
    if (nestedModels.isEmpty()) return null

    val namespaceClassName = ownerClassName.nestedClass("Body")
    val emittedNames = mutableSetOf<String>()
    val nestedTypeSpecs = nestedModels.mapNotNull { nestedModel ->
        val contextHolder = nestedModel as? Model.ContextHolder ?: return@mapNotNull null
        nestedModel.toInlineOperationTypeSpecOrNull(
            config = config,
            ownerClassName = namespaceClassName,
            nameOverride = contextHolder.context.toClassName(config).simpleName,
        )
    }.filter { typeSpec ->
        emittedNames.add(typeSpec.name ?: return@filter false)
    }
    if (nestedTypeSpecs.isEmpty()) return null

    return TypeSpec.objectBuilder("Body").apply {
        if (internal) addModifiers(KModifier.INTERNAL)
        nestedTypeSpecs.forEach(::addType)
    }.build()
}

internal data class OverloadedBodyCaseSignature(
    val typeName: TypeName,
    val jvmName: String?,
)

private val KotlinListType = ClassName("kotlin.collections", "List")

internal fun Route.Body.OverloadedBody.directInlineTypeSpecs(
    config: RenderConfig,
    ownerClassName: ClassName,
    inlineModelScope: OperationInlineModelScope,
): List<TypeSpec> {
    val emitted = mutableSetOf<String>()
    return cases.mapNotNull { case ->
        val directTypeName = (case.model as? Model.ContextHolder)?.context?.toClassName(config)?.simpleName
            ?: return@mapNotNull null
        case.model.toInlineOperationTypeSpecOrNull(
            config = config,
            ownerClassName = ownerClassName,
            nameOverride = directTypeName,
            externalTypeNames = inlineModelScope.externalTypeNames(),
        )
    }.filter { spec ->
        emitted.add(spec.name ?: return@filter false)
    }
}

internal fun Route.Body.OverloadedBody.distinctCaseSignatures(
    config: RenderConfig,
    inlineModelScope: OperationInlineModelScope,
): List<OverloadedBodyCaseSignature> {
    val emittedTypes = mutableSetOf<TypeName>()
    val typeNames = cases.mapNotNull { case ->
        inlineModelScope
            .remapRequestType(case.model, config)
            .takeIf { emittedTypes.add(it) }
    }
    val conflictingListTypes = typeNames
        .filterIsInstance<ParameterizedTypeName>()
        .filter { it.rawType == KotlinListType }
        .takeIf { it.size > 1 }
        .orEmpty()
        .toSet()
    val emittedJvmNames = mutableSetOf<String>()
    return typeNames.map { typeName ->
        val jvmName = (typeName as? ParameterizedTypeName)
            ?.takeIf { it in conflictingListTypes }
            ?.listJvmName()
            ?.uniqueJvmName(emittedJvmNames)
        OverloadedBodyCaseSignature(typeName, jvmName)
    }
}

private fun ParameterizedTypeName.listJvmName(): String =
    "${typeArguments.single().jvmSimpleName()}List"

private fun TypeName.jvmSimpleName(): String =
    when (val type = copy(nullable = false)) {
        is ClassName -> type.simpleName
        is ParameterizedTypeName ->
            when {
                type.rawType == KotlinListType && type.typeArguments.size == 1 -> type.listJvmName()
                else -> type.rawType.simpleName
            }

        else -> type.toString()
            .substringAfterLast('.')
            .substringBefore('<')
            .replace("?", "")
            .toPascalCase()
    }

private fun String.uniqueJvmName(emitted: MutableSet<String>): String {
    if (emitted.add(this)) return this
    var index = 2
    while (true) {
        val candidate = "$this$index"
        if (emitted.add(candidate)) return candidate
        index++
    }
}

private fun Route.Body?.bodyModelOrNull(): Model? = when (this) {
    is Route.Body.SetBody -> type
    is Route.Body.OverloadedBody -> type
    is Route.Body.FormUrlEncoded,
    is Route.Body.Multipart,
    is Route.Body.CallerSet,
    null -> null
}
