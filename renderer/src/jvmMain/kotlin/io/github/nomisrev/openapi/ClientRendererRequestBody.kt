@file:Suppress("TooManyFunctions")
package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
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

/**
 * The `contentType` argument of a function sending bytes declared under a media type range the client cannot pick a
 * concrete media type from ([Route.Body.SetBody.callerContentTypeRange], such as the range of every `image` subtype):
 * the caller passes the media type the bytes are, which must be in [range] and must not be a range itself. It has no
 * default: when the client knows a media type in the range it can send bytes as, `typed` already sends them as it.
 *
 * The range is matched without its parameters, and its parameters are not added to the supplied media type: a
 * parameter of a range is not defined for every media type in it, and the media type the caller passes, parameters
 * included, is the one its bytes are.
 */
internal data class CallerContentTypeArgument(
    val name: String,
    val range: ContentType,
    val nullable: Boolean,
) {
    val parameterSpec: ParameterSpec
        get() = ParameterSpec.builder(name, ContentTypeType.copy(nullable = nullable)).apply {
            if (nullable) defaultValue(CodeBlock.of("null"))
        }.build()

    /** `require(…) { … }` rejecting a missing media type, one outside [range], or a range, before the request is sent. */
    fun requireCode(): CodeBlock {
        val matches = CodeBlock.of("%N.match(%L)", name, range.toContentTypeCodeBlock())
        val conditions = listOfNotNull(
            CodeBlock.of("%N·!=·null", name).takeIf { nullable },
            matches,
            CodeBlock.of("%N.contentSubtype·!=·%S", name, "*"),
        ).joinToCode(separator = "·&&·")
        // A string template naming the argument, with `·` so that KotlinPoet never wraps the line inside the literal.
        val rangeText = range.toString()
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("$", "\\$")
        val message = "$name must be a media type in $rangeText, but was \$$name"
        return CodeBlock.builder()
            .beginControlFlow("require(%L)", conditions)
            .addStatement("%L", "\"${message.replace(' ', '·')}\"")
            .endControlFlow()
            .build()
    }
}

/** The range the caller supplies the media type of [selectedBody] in, and whether the argument is optional. */
private data class CallerContentTypeShape(val range: ContentType, val nullable: Boolean)

private fun Route.callerContentTypeShapeOrNull(selectedBody: Route.Body?): CallerContentTypeShape? {
    val range = when (selectedBody) {
        // The caller builds the body, so the media type is the declared one, set before the caller's block: unless
        // it is a range, in which the caller then chooses.
        is Route.Body.CallerSet -> selectedBody.contentType.takeIf { it.isWildcard() }
        is Route.Body.SetBody -> selectedBody.callerContentTypeRange
        else -> null
    } ?: return null
    return CallerContentTypeShape(range.withoutParameters(), nullable = body?.required != true)
}

/** The [CallerContentTypeArgument] of the function sending [selectedBody], named by [arguments]. */
internal fun Route.callerContentTypeArgumentOrNull(
    selectedBody: Route.Body?,
    arguments: OperationArguments,
): CallerContentTypeArgument? =
    callerContentTypeShapeOrNull(selectedBody)?.let { shape ->
        CallerContentTypeArgument(arguments.contentType, shape.range, shape.nullable)
    }

/**
 * The arguments, other than the parameters of the operation, of the function sending [selectedBody]: the arguments
 * [OperationArguments] names.
 */
internal fun Route.bodyArguments(selectedBody: Route.Body?): List<BodyArgument> {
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
        listOfNotNull(BodyArgument.MediaType.takeIf { callerContentTypeShapeOrNull(selectedBody) != null }) +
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

/**
 * The overloads taking the properties of an inline JSON object body as arguments, with the inline types they expose
 * hoisted out of `Body`, which only the implementation then constructs and so is `internal`. Only an operation with a
 * single request body is flattened: with several, each body gets a method of its own, and the JSON one takes the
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

/** Why the type of a flattened body property is not declared under its own name ([flattenedBodyTypeNames]). */
internal enum class HoistedTypeRenameReason(val explanation: String) {
    BodyPrefix("the class of the operation declares another type of that name, so the request body's prefix is added."),
    Numbered("an earlier type of the request body has the same name, so the first free number from 2 is appended."),
}

/** The inline type [model] of a property of a flattened body, as the class of the operation declares it: [name]. */
internal data class HoistedBodyType(
    /** The property of the body, `null` for its additional properties. */
    val property: String?,
    val model: Model,
    val name: String,
    val reason: HoistedTypeRenameReason?,
)

/**
 * The names of the types the class of the operation declares, whatever its flattened body has: the inline types of
 * its parameters (those the operations of the path share too, which a type of that name in this class would hide),
 * the internal `Body`, and the types of its responses.
 */
private fun Route.reservedOperationTypeNames(): Set<String> = buildSet {
    inlineParameterModels().forEach { add(it.simpleName) }
    add("Body")
    when (val strategy = returns.contentTypeStrategy()) {
        ContentTypeStrategy.SingleContentType ->
            if (!returns.isSingleUnitResponse() && !returns.isSingleDirectModelResponse()) add("Response")

        is ContentTypeStrategy.SeparateMethods -> {
            val names = mutableSetOf<String>()
            strategy.successContentTypes.forEach { names += contentTypeResponseTypeName(it, names) }
            addAll(names)
            strategy.successContentTypes.forEach { add(contentTypeResponseTypeName(it)) }
            // The cases the per media type responses share are declared next to them.
            if (returns.needsSealedInterface()) returns.responses.keys.forEach { add(it.toCaseName()) }
        }
    }
}

/**
 * The inline types of the properties of the flattened body [bodyModel], with the name each is declared under in the
 * class of the operation. A type is moved out of `Body` under its own simple name; when the class of the operation
 * declares that name already ([reservedOperationTypeNames]: `Response`, `Body`, the type of a parameter) it gets the
 * prefix a colliding argument gets (`BodyDelete`), and of two types that then still have one name the later gets the
 * first free number from 2, as arguments do ([operationArguments]). No type is left out.
 */
internal fun Route.flattenedBodyTypeNames(config: RenderConfig, bodyModel: Model.Object): List<HoistedBodyType> {
    val requiredPrimitiveUnionFieldNames = bodyModel.properties.entries
        .filter { [_, property] -> property.isRequired && property.model.isFlattenablePrimitiveUnion() }
        .mapTo(mutableSetOf()) { it.key }
    val regular = bodyModel.properties.entries.mapNotNull { [propertyName, property] ->
        if (propertyName in requiredPrimitiveUnionFieldNames) return@mapNotNull null
        val nestedModel = property.model.nestedOrNull() ?: return@mapNotNull null
        if (nestedModel is Model.Object && nestedModel.isScalarWrapper) return@mapNotNull null
        (nestedModel as? Model.ContextHolder)?.let { propertyName to nestedModel }
    }
    val additional = (bodyModel.additionalProperties as? Model.Object.AdditionalProperties.Schema)
        ?.value
        ?.nestedOrNull()
        ?.takeIf { it !is Model.Object || !it.isScalarWrapper }
        ?.takeIf { it is Model.ContextHolder }
        ?.let { null to it }
    val reserved = reservedOperationTypeNames()
    val taken = reserved.toMutableSet()
    return (regular + listOfNotNull(additional))
        // One context is one declared type, whatever refers to it.
        .distinctBy { [_, model] -> (model as Model.ContextHolder).context.toClassName(config) }
        .map { [property, model] ->
            val wanted = (model as Model.ContextHolder).context.toClassName(config).simpleName
            val prefixed = if (wanted in reserved) "Body$wanted" else wanted
            val name =
                if (prefixed !in taken) prefixed
                else generateSequence(2) { it + 1 }.map { "$prefixed$it" }.first { it !in taken }
            taken += name
            val reason = when {
                name != prefixed -> HoistedTypeRenameReason.Numbered
                name != wanted -> HoistedTypeRenameReason.BodyPrefix
                else -> null
            }
            HoistedBodyType(property, model, name, reason)
        }
}

/** The types [flattenedBodyTypeNames] of this operation's flattened body, when it has one. */
internal fun Route.flattenedBodyTypeNamesOrNull(config: RenderConfig): List<HoistedBodyType>? {
    val bodies = body ?: return null
    val model = bodies.flattenableModelOrNull() ?: return null
    return flattenedBodyTypeNames(config, model).takeUnless { bodies.exceedsFlattenedBodyOverloadLimit() }
}

private fun Route.buildFlattenedBodyPublicTypes(
    config: RenderConfig,
    methodClassName: ClassName,
    bodyModel: Model.Object,
): List<FlattenedBodyPublicType> =
    flattenedBodyTypeNames(config, bodyModel).mapNotNull { hoisted ->
        hoisted.model.toInlineOperationTypeSpecOrNull(
            config = config,
            ownerClassName = methodClassName,
            nameOverride = hoisted.name,
        )?.let { FlattenedBodyPublicType(hoisted.model, it) }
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

/**
 * The types this operation declares for its request bodies in [ownerClassName], the class of the operation: of its
 * only body ([inlineBodyTypeSpec]), or of the body of every media type when it has several ([mediaTypeBodies]).
 */
internal fun Route.Bodies.inlineBodyTypeSpecs(
    config: RenderConfig,
    ownerClassName: ClassName,
    externalTypeNames: Map<ClassName, TypeName> = emptyMap(),
    internal: Boolean = false,
): List<TypeSpec> =
    if (types.size > 1) mediaTypeBodyTypeSpecs(config, ownerClassName)
    else listOfNotNull(inlineBodyTypeSpec(config, ownerClassName, externalTypeNames, internal))

/**
 * The types an operation with several request media types declares for its bodies, by the name of the body each is of
 * ([NamingContext.RouteBody] for a type that the bodies of its media types share, [NamingContext.MediaTypeBody] for
 * one that only the body of a media type has, see `typed`):
 * - [classes]: the inline type of a body that is sent as it is given, `Body` or `JsonBody`;
 * - [members]: the inline types of the fields of a form or a multipart form, which is taken as arguments, and those of
 *   the properties of a class that are not named in it, because another body has them too (`Body.Size`). A name that
 *   is no class is a namespace of them, `object MultipartBody`; a name that is a class declares them
 *   ([withMemberTypes]).
 */
private class MediaTypeBodies(
    val classes: Map<NamingContext.Nested, Model>,
    val members: Map<NamingContext.Nested, List<Model>>,
)

private fun Route.Bodies.mediaTypeBodies(): MediaTypeBodies {
    val classes = linkedMapOf<NamingContext.Nested, Model>()
    val members = linkedMapOf<NamingContext.Nested, MutableList<Model>>()
    fun Model.bodyName(): NamingContext.Nested? =
        (this as? Model.ContextHolder)?.context?.takeIf { it.head is NamingContext.Path }
            ?.let { it.nested.firstOrNull() as? NamingContext.MediaTypeBody ?: NamingContext.RouteBody }

    fun member(model: Model) {
        val name = model.bodyName() ?: return
        members.getOrPut(name) { mutableListOf() } += model
    }
    types.values.forEach { body ->
        when (body) {
            is Route.Body.SetBody -> body.type.takeIf(Model::isRouteInlineModel)?.let { model ->
                val name = model.bodyName() ?: return@let
                @Suppress("RETURN_VALUE_NOT_USED")
                classes.putIfAbsent(name, model)
                (model as? Model.Object)?.inline?.filter { it.bodyName() != name }?.forEach(::member)
            }

            is Route.Body.FormUrlEncoded ->
                body.parameters.mapNotNull { it.type.nestedOrNull()?.takeUnless(Model::isOfAComponent) }.forEach(::member)

            is Route.Body.Multipart.Value ->
                body.parameters.mapNotNull { it.type.nestedOrNull()?.takeUnless(Model::isOfAComponent) }.forEach(::member)

            is Route.Body.Multipart.Ref,
            is Route.Body.OverloadedBody,
            is Route.Body.CallerSet -> Unit
        }
    }
    return MediaTypeBodies(classes, members)
}

private fun Route.Bodies.mediaTypeBodyTypeSpecs(config: RenderConfig, ownerClassName: ClassName): List<TypeSpec> {
    val bodies = mediaTypeBodies()
    // A type that is named in another body than the class that has a property of it is declared there.
    val elsewhere = bodies.members.values.flatten()
        .mapNotNull { (it as? Model.ContextHolder)?.context?.toClassName(config) }
        .associateWith<ClassName, TypeName> { it }
    return (bodies.classes.keys + bodies.members.keys).distinct().mapNotNull { name ->
        val className = ownerClassName.nestedClass(name.toSimpleName())
        val members = bodies.members[name].orEmpty()
        bodies.classes[name]?.toInlineOperationTypeSpecOrNull(
            config = config,
            ownerClassName = ownerClassName,
            nameOverride = name.toSimpleName(),
            // The types that are named in this class are declared in it, whichever body has a property of them.
            externalTypeNames = elsewhere.filterKeys { it.enclosingClassName() != className },
        )?.withMemberTypes(config, className, members) ?: inlineBodyNamespaceTypeSpec(
            config = config,
            ownerClassName = ownerClassName,
            internal = false,
            nestedModels = members,
            name = name.toSimpleName(),
        )
    }
}

/**
 * This class of a body, named [className], with the types of [members] that it does not declare itself: those that
 * other bodies have and it has not. The one type that several media types share is `Body`, and the types that the
 * bodies next to it share are named in the namespace `Body`: that class is the namespace, so there is one `Body`.
 */
private fun TypeSpec.withMemberTypes(config: RenderConfig, className: ClassName, members: List<Model>): TypeSpec {
    val declared = typeSpecs.mapNotNullTo(mutableSetOf()) { it.name }
    val missing = members.mapNotNull { member ->
        val simpleName = (member as? Model.ContextHolder)?.context?.toClassName(config)?.simpleName ?: return@mapNotNull null
        member.takeIf { declared.add(simpleName) }
            ?.toInlineOperationTypeSpecOrNull(config = config, ownerClassName = className, nameOverride = simpleName)
    }
    return if (missing.isEmpty()) this else toBuilder().apply { missing.forEach(::addType) }.build()
}

/**
 * The inline types of the bodies of an operation with several request media types that are sent as they are given,
 * each with the class the operation declares for it ([mediaTypeBodyTypeSpecs]).
 */
internal fun Route.Bodies.mediaTypeBodyClasses(config: RenderConfig, ownerClassName: ClassName): List<Pair<Model, ClassName>> =
    mediaTypeBodies().classes.entries
        .filter { [_, model] -> model is Model.Object || model is Model.Enum || model is Model.Union }
        .map { [name, model] -> Pair(model, ownerClassName.nestedClass(name.toSimpleName())) }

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
    name: String = "Body",
): TypeSpec? {
    if (nestedModels.isEmpty()) return null

    val namespaceClassName = ownerClassName.nestedClass(name)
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

    return TypeSpec.objectBuilder(name).apply {
        if (internal) addModifiers(KModifier.INTERNAL)
        nestedTypeSpecs.forEach(::addType)
    }.build()
}

internal data class OverloadedBodyCaseSignature(
    val typeName: TypeName,
    val jvmName: String?,
)

private val KotlinListType = ClassName("kotlin.collections", "List")

/**
 * The bodies of an operation that are an overload per case: of its only media type, or of each of several, where
 * each is an overload of the method of its media type.
 */
internal fun Route.Bodies.overloadedBodies(): List<Route.Body.OverloadedBody> =
    types.values.filterIsInstance<Route.Body.OverloadedBody>()

/**
 * The inline cases of these bodies, which the class of the operation declares under the name [inlineModelScope] gives
 * each: equal cases of the bodies of two media types are declared once.
 */
internal fun List<Route.Body.OverloadedBody>.directInlineTypeSpecs(
    config: RenderConfig,
    ownerClassName: ClassName,
    inlineModelScope: OperationInlineModelScope,
): List<TypeSpec> {
    val emitted = mutableSetOf<String>()
    return flatMap { it.cases }.mapNotNull { case ->
        val className = (case.model as? Model.ContextHolder)?.context?.toClassName(config) ?: return@mapNotNull null
        val directTypeName = ((inlineModelScope.remap(className) as? ClassName) ?: className).simpleName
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
