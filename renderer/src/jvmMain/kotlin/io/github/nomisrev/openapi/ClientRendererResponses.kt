@file:Suppress("TooManyFunctions")
package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import io.github.nomisrev.openapi.routes.Route
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode

private val HttpStatusCodeType = ClassName("io.ktor.http", "HttpStatusCode")

internal fun Route.Returns.needsSealedInterface(): Boolean {
    val totalCases = responses.size + responseRanges.size + (if (default != null) 1 else 0)
    return responseRanges.isNotEmpty() || totalCases > 1 || hasCasePerMediaType()
}

internal fun Route.buildResponseTypeSpec(
    config: RenderConfig,
    methodClassName: ClassName,
    inlineModelScope: OperationInlineModelScope,
): TypeSpec =
    when {
        returns.needsSealedInterface() -> buildSealedResponseTypeSpec(config, methodClassName, inlineModelScope)
        else -> {
            val model = returns.singlePreferredModelOrNull()
            when {
                model != null && model.isRouteInlineModel() ->
                    model.toInlineOperationTypeSpecOrNull(
                        config = config,
                        ownerClassName = methodClassName,
                        nameOverride = "Response",
                        externalTypeNames = inlineModelScope.externalTypeNames(),
                    ) ?: buildDataResponseTypeSpec(model, config, inlineModelScope)

                model == null || model is Model.Primitive.Unit ->
                    TypeSpec.objectBuilder("Response")
                        .addModifiers(KModifier.DATA)
                        .build()

                else -> buildDataResponseTypeSpec(model, config, inlineModelScope)
            }
        }
    }

internal fun Route.buildMultiContentTypeResponseSpecs(
    config: RenderConfig,
    methodClassName: ClassName,
    inlineModelScope: OperationInlineModelScope,
): List<TypeSpec> {
    val strategy = returns.contentTypeStrategy() as? ContentTypeStrategy.SeparateMethods ?: return emptyList()
    val responseInterfaces = strategy.methods.associate { it.contentType to methodClassName.nestedClass(it.responseTypeName) }
    val hasMultipleStatuses = returns.responses.size + returns.responseRanges.size +
            (if (returns.default != null) 1 else 0) > 1
    val allResponseInterfaces = responseInterfaces.values.toList()
    val specs = mutableListOf<TypeSpec>()

    for (contentType in strategy.successContentTypes) {
        val responseClassName = responseInterfaces.getValue(contentType)
        val builder = TypeSpec.interfaceBuilder(responseClassName.simpleName)
            .addModifiers(KModifier.SEALED)

        for ([statusCode, returnType] in returns.responses.entries.sortedBy { it.key.value }) {
            if (!statusCode.isSuccessStatusCode()) continue
            val model = returnType.sharedResponseBody(returnType.modelForMediaType(contentType)) ?: continue
            val rendering = buildMultiContentTypeResponseCaseTypeSpec(
                config = config,
                responseClassName = responseClassName,
                statusCode = statusCode,
                contentType = contentType,
                model = model,
                hasMultipleStatuses = hasMultipleStatuses,
                hasMultipleContentTypes = true,
                inlineModelScope = inlineModelScope,
            )
            rendering.inlineTypeSpec?.let(builder::addType)
            builder.addType(rendering.caseTypeSpec)
        }

        for ([range, returnType] in returns.responseRanges) {
            if (!range.value.startsWith('2') || returnType.types.isEmpty()) continue
            builder.addType(
                buildRangeResponseCaseTypeSpec(
                    config = config,
                    ownerClassName = responseClassName,
                    caseName = ResponseStatus.Range(range, returnType).caseName,
                    model = returnType.sharedResponseBody(returnType.modelForContentType(contentType)),
                    superinterfaces = listOf(responseClassName),
                    inlineModelScope = inlineModelScope,
                )
            )
        }

        specs += builder.build()
    }

    for ([statusCode, returnType] in returns.responses.entries.sortedBy { it.key.value }) {
        if (statusCode.isSuccessStatusCode()) {
            if (returnType.types.isEmpty()) {
                specs += buildSharedNoContentCaseTypeSpec(
                    caseName = statusCode.toCaseName(),
                    superinterfaces = allResponseInterfaces,
                )
            }
            continue
        }

        when (val errorStrategy = classifyErrorStatus(statusCode, returnType)) {
            ErrorCaseStrategy.NoContent -> {
                specs += buildSharedNoContentCaseTypeSpec(
                    caseName = statusCode.toCaseName(),
                    superinterfaces = allResponseInterfaces,
                )
            }

            is ErrorCaseStrategy.SingleContentType -> {
                specs += buildSharedResponseCaseTypeSpec(
                    config = config,
                    methodClassName = methodClassName,
                    superinterfaces = allResponseInterfaces,
                    caseName = statusCode.toCaseName(),
                    statusCode = statusCode,
                    contentType = errorStrategy.contentType,
                    model = errorStrategy.model,
                    hasMultipleStatuses = hasMultipleStatuses,
                    hasMultipleContentTypes = false,
                    inlineModelScope = inlineModelScope,
                )
            }

            is ErrorCaseStrategy.MultipleContentTypes ->
                specs += buildMediaTypeCaseTypeSpecs(
                    config, methodClassName, allResponseInterfaces, statusCode, errorStrategy.cases, hasMultipleStatuses, inlineModelScope,
                )
        }
    }

    for ([range, returnType] in returns.responseRanges) {
        val responseStatus = ResponseStatus.Range(range, returnType)
        if (responseStatus.isSuccessStatusCode) {
            if (returnType.types.isEmpty()) {
                specs += buildRangeResponseCaseTypeSpec(
                    config = config,
                    ownerClassName = methodClassName,
                    caseName = responseStatus.caseName,
                    model = null,
                    superinterfaces = allResponseInterfaces,
                    inlineModelScope = inlineModelScope,
                )
            }
            continue
        }

        specs += buildRangeMediaTypeCaseTypeSpecs(config, methodClassName, allResponseInterfaces, responseStatus, inlineModelScope)
    }

    returns.default?.let { defaultReturnType ->
        specs += buildDefaultCaseTypeSpecs(config, methodClassName, defaultReturnType, allResponseInterfaces, inlineModelScope)
    }

    return specs
}

/**
 * The cases of a status that is no success status and declares media types of different Kotlin types
 * ([ErrorCaseStrategy.MultipleContentTypes]): `JsonNotFound`, `ScimJsonNotFound`, declared in [ownerClassName], the
 * class of the operation next to the responses of its media types, or its one sealed `Response`.
 */
@Suppress("LongParameterList")
private fun buildMediaTypeCaseTypeSpecs(
    config: RenderConfig,
    ownerClassName: ClassName,
    superinterfaces: List<TypeName>,
    statusCode: HttpStatusCode,
    cases: List<MediaTypeCase>,
    hasMultipleStatuses: Boolean,
    inlineModelScope: OperationInlineModelScope,
): List<TypeSpec> = cases.map { case ->
    buildSharedResponseCaseTypeSpec(
        config = config,
        methodClassName = ownerClassName,
        superinterfaces = superinterfaces,
        caseName = case.caseName(statusCode.toCaseName()),
        statusCode = statusCode,
        contentType = case.contentType,
        model = case.model,
        hasMultipleStatuses = hasMultipleStatuses,
        hasMultipleContentTypes = true,
        inlineModelScope = inlineModelScope,
    )
}

/**
 * The cases of a range of statuses that is no success range, declared in [ownerClassName]: one case, or a case per
 * Kotlin type of its media types ([mediaTypeCases]), `JsonStatus4XX`.
 */
private fun buildRangeMediaTypeCaseTypeSpecs(
    config: RenderConfig,
    ownerClassName: ClassName,
    superinterfaces: List<TypeName>,
    status: ResponseStatus.Range,
    inlineModelScope: OperationInlineModelScope,
): List<TypeSpec> {
    val cases = status.returnType.mediaTypeCases()
    val named = if (cases.size > 1) cases.map { it.caseName(status.caseName) to it.model }
    else listOf(status.caseName to status.returnType.preferredModel())
    return named.map { [caseName, model] ->
        buildRangeResponseCaseTypeSpec(
            config = config,
            ownerClassName = ownerClassName,
            caseName = caseName,
            model = model,
            superinterfaces = superinterfaces,
            inlineModelScope = inlineModelScope,
        )
    }
}

/**
 * The cases of `default`, declared in [ownerClassName] with the inline body nested in its case: `Default`, or a case
 * per Kotlin type of its media types ([mediaTypeCases]), `JsonDefault`.
 */
private fun buildDefaultCaseTypeSpecs(
    config: RenderConfig,
    ownerClassName: ClassName,
    defaultReturnType: Route.ReturnType,
    superinterfaces: List<TypeName>,
    inlineModelScope: OperationInlineModelScope,
): List<TypeSpec> {
    val cases = defaultReturnType.mediaTypeCases()
    val named = if (cases.size > 1) cases.map { it.caseName(DefaultCaseName) to it.model }
    else listOf(DefaultCaseName to defaultReturnType.preferredModel())
    return named.map { [caseName, model] ->
        val rendering = buildMultiContentTypeDefaultTypeSpec(
            config = config,
            methodClassName = ownerClassName,
            caseName = caseName,
            model = model,
            hasMultipleContentTypes = defaultReturnType.types.size > 1,
            superinterfaces = superinterfaces,
            inlineModelScope = inlineModelScope,
        )
        rendering.inlineTypeSpec?.let { rendering.defaultTypeSpec.toBuilder().addType(it).build() } ?: rendering.defaultTypeSpec
    }
}

/** The name of the case of `default`, and the end of the names of its cases per media type (`JsonDefault`). */
internal const val DefaultCaseName = "Default"

private fun buildDataResponseTypeSpec(
    model: Model,
    config: RenderConfig,
    inlineModelScope: OperationInlineModelScope,
): TypeSpec {
    val typeName = inlineModelScope.remapResponseType(model, config)
    return TypeSpec.classBuilder("Response")
        .addModifiers(KModifier.DATA)
        .primaryConstructor(
            FunSpec.constructorBuilder()
                .addParameter(model.responseValueName(), typeName)
                .build()
        )
        .addProperty(
            PropertySpec.builder(model.responseValueName(), typeName)
                .initializer(model.responseValueName())
                .build()
        )
        .apply {
            inlineModelScope.responseTypeSpecs(config).forEach(::addType)
        }
        .build()
}

private data class SealedResponseCaseRendering(
    val caseTypeSpec: TypeSpec,
    val inlineTypeSpec: TypeSpec?,
)

private data class SealedResponseDefaultRendering(
    val defaultTypeSpec: TypeSpec,
    val inlineTypeSpec: TypeSpec?,
)

@Suppress("UnsafeCallOnNullableType")
internal fun Route.invokeReturnType(
    config: RenderConfig,
    methodClassName: ClassName,
    inlineModelScope: OperationInlineModelScope,
    contentType: ContentType? = null,
): TypeName =
    when {
        returns.isSingleUnitResponse() -> com.squareup.kotlinpoet.UNIT
        contentType != null && returns.isSeparateMethodsDirectResponse() ->
            separateMethodDirectReturnType(config, methodClassName, inlineModelScope, contentType)

        returns.isSingleDirectModelResponse() ->
            inlineModelScope.remapResponseType(requireNotNull(returns.singlePreferredModelOrNull(contentType)), config)

        contentType != null && returns.contentTypeStrategy() is ContentTypeStrategy.SeparateMethods ->
            methodClassName.nestedClass(returns.responseTypeName(contentType))

        else -> methodClassName.nestedClass("Response")
            .copy(nullable = !returns.needsSealedInterface() && returns.singlePreferredModelOrNull().isNullableInlineType())
    }

/**
 * Whether [this] is an inline model that admits `null` and is generated as a type of its own (an object, an enum or a
 * union), which the operation then returns as nullable, so that a JSON `null` body is `null`.
 */
private fun Model?.isNullableInlineType(): Boolean =
    this != null && isNullable && isRouteInlineModel() &&
        (this is Model.Object || this is Model.Enum || this is Model.Union)

internal fun Route.Returns.isSingleUnitResponse(): Boolean {
    if (needsSealedInterface()) return false
    val model = singlePreferredModelOrNull()
    return model == null || model is Model.Primitive.Unit
}

/**
 * One method per success content type, but only a single success status (no ranges, no default):
 * every method returns its own content type's payload directly, without a sealed response wrapper.
 */
internal fun Route.Returns.isSeparateMethodsDirectResponse(): Boolean =
    !needsSealedInterface() && contentTypeStrategy() is ContentTypeStrategy.SeparateMethods

/**
 * The inline type a [isSeparateMethodsDirectResponse] method returns for [contentType], named
 * `<ContentType>Response` like the per-content-type sealed wrapper it replaces, or `null` when that
 * content type's payload is not an inline model and is returned as-is.
 */
internal fun Route.separateMethodDirectInlineTypeSpecOrNull(
    config: RenderConfig,
    methodClassName: ClassName,
    inlineModelScope: OperationInlineModelScope,
    contentType: ContentType,
): TypeSpec? {
    val model = returns.singlePreferredModelOrNull(contentType) ?: return null
    if (!model.isRouteInlineModel()) return null
    return model.toInlineOperationTypeSpecOrNull(
        config = config,
        ownerClassName = methodClassName,
        nameOverride = returns.responseTypeName(contentType),
        externalTypeNames = inlineModelScope.externalTypeNames(),
    )
}

private fun Route.separateMethodDirectReturnType(
    config: RenderConfig,
    methodClassName: ClassName,
    inlineModelScope: OperationInlineModelScope,
    contentType: ContentType,
): TypeName {
    val model = requireNotNull(returns.singlePreferredModelOrNull(contentType))
    val inlineTypeSpec = separateMethodDirectInlineTypeSpecOrNull(config, methodClassName, inlineModelScope, contentType)
    return when {
        inlineTypeSpec != null -> methodClassName.nestedClass(returns.responseTypeName(contentType))
            .copy(nullable = model.isNullable)
        model is Model.Primitive.Unit -> com.squareup.kotlinpoet.UNIT
        else -> inlineModelScope.remapResponseType(model, config)
    }
}

internal fun Route.Returns.isSingleDirectModelResponse(): Boolean {
    if (needsSealedInterface()) return false
    val model = singlePreferredModelOrNull()
    return model != null && model !is Model.Primitive.Unit && !model.isRouteInlineModel()
}

private fun Route.buildSealedResponseTypeSpec(
    config: RenderConfig,
    methodClassName: ClassName,
    inlineModelScope: OperationInlineModelScope,
): TypeSpec {
    val responseClassName = methodClassName.nestedClass("Response")
    val hasMultipleStatuses = returns.responses.size + returns.responseRanges.size +
            (if (returns.default != null) 1 else 0) > 1

    val builder = TypeSpec.interfaceBuilder("Response")
        .addModifiers(KModifier.SEALED)

    inlineModelScope.responseTypeSpecs(config).forEach(builder::addType)

    for ([statusCode, returnType] in returns.responses.entries.sortedBy { it.key.value }) {
        val perMediaType = returnType.takeIf { !statusCode.isSuccessStatusCode() }
            ?.let { classifyErrorStatus(statusCode, it) as? ErrorCaseStrategy.MultipleContentTypes }
        if (perMediaType != null) {
            buildMediaTypeCaseTypeSpecs(
                config, responseClassName, listOf(responseClassName), statusCode, perMediaType.cases, hasMultipleStatuses, inlineModelScope,
            ).forEach(builder::addType)
            continue
        }
        val rendering = buildSealedResponseCaseTypeSpec(
            config = config,
            responseClassName = responseClassName,
            statusCode = statusCode,
            returnType = returnType,
            hasMultipleStatuses = hasMultipleStatuses,
            inlineModelScope = inlineModelScope,
        )
        rendering.inlineTypeSpec?.let(builder::addType)
        builder.addType(rendering.caseTypeSpec)
    }

    for ([range, returnType] in returns.responseRanges) {
        val status = ResponseStatus.Range(range, returnType)
        if (!status.isSuccessStatusCode && returnType.hasCasePerMediaType()) {
            buildRangeMediaTypeCaseTypeSpecs(config, responseClassName, listOf(responseClassName), status, inlineModelScope)
                .forEach(builder::addType)
            continue
        }
        builder.addType(
            buildRangeResponseCaseTypeSpec(
                config = config,
                ownerClassName = responseClassName,
                caseName = status.caseName,
                model = returnType.preferredModel(),
                superinterfaces = listOf(responseClassName),
                inlineModelScope = inlineModelScope,
            )
        )
    }

    returns.default?.takeIf { it.hasCasePerMediaType() }?.let { defaultReturnType ->
        buildDefaultCaseTypeSpecs(config, responseClassName, defaultReturnType, listOf(responseClassName), inlineModelScope)
            .forEach(builder::addType)
    }
    returns.default?.takeIf { !it.hasCasePerMediaType() }?.let { defaultReturnType ->
        val rendering = buildSealedResponseDefaultTypeSpec(
            config = config,
            responseClassName = responseClassName,
            defaultReturnType = defaultReturnType,
            inlineModelScope = inlineModelScope,
        )
        rendering.inlineTypeSpec?.let(builder::addType)
        builder.addType(rendering.defaultTypeSpec)
    }

    return builder.build()
}

@Suppress("LongMethod")
private fun buildSealedResponseCaseTypeSpec(
    config: RenderConfig,
    responseClassName: ClassName,
    statusCode: HttpStatusCode,
    returnType: Route.ReturnType,
    hasMultipleStatuses: Boolean,
    inlineModelScope: OperationInlineModelScope,
): SealedResponseCaseRendering {
    val caseName = statusCode.toCaseName()
    val model = returnType.preferredModel()
    return if (model == null || model is Model.Primitive.Unit) {
        val caseBuilder = TypeSpec.objectBuilder(caseName)
            .addModifiers(KModifier.DATA)
            .addSuperinterface(responseClassName)
        SealedResponseCaseRendering(
            caseTypeSpec = caseBuilder.build(),
            inlineTypeSpec = null,
        )
    } else {
        val hasMultipleContentTypes = returnType.types.size > 1
        if (model.isInlineResponseCase() && !hasMultipleContentTypes) {
            val caseTypeSpec = buildInlineResponseCaseTypeSpec(
                model = model,
                config = config,
                responseClassName = responseClassName,
                caseName = caseName,
                externalTypeNames = inlineModelScope.externalTypeNames(),
            ) ?: error("Expected inline response case type for $caseName")
            return SealedResponseCaseRendering(
                caseTypeSpec = caseTypeSpec,
                inlineTypeSpec = null,
            )
        }

        val bodyTypeName = bodyTypeName(
            statusCode = statusCode,
            contentType = null,
            hasMultipleStatuses = hasMultipleStatuses,
            hasMultipleContentTypes = false,
        )
        val inlineTypeSpec = if (model.isRouteInlineModel()) {
            buildInlineResponseBodyTypeSpec(
                model = model,
                config = config,
                ownerClassName = responseClassName,
                nameOverride = bodyTypeName,
                externalTypeNames = inlineModelScope.externalTypeNames(),
            )
        } else {
            null
        }
        val typeName = when {
            inlineTypeSpec != null -> responseClassName.nestedClass(
                bodyTypeName
            )
            else -> inlineModelScope.remapResponseType(model, config)
        }
        val caseBuilder = TypeSpec.classBuilder(caseName)
            .addModifiers(KModifier.DATA)
            .primaryConstructor(
                FunSpec.constructorBuilder()
                    .addParameter(model.responseValueName(), typeName)
                    .build()
            )
            .addProperty(
                PropertySpec.builder(model.responseValueName(), typeName)
                    .initializer(model.responseValueName())
                    .build()
            )
            .addSuperinterface(responseClassName)
        SealedResponseCaseRendering(
            caseTypeSpec = caseBuilder.build(),
            inlineTypeSpec = inlineTypeSpec,
        )
    }
}

/**
 * The inline body of the case of a range of statuses, nested in that case: `Status2XX.Body`. The case says the range,
 * and every name is a part of the name of the class file, which is limited (microsoft.com:graph).
 */
internal const val RangeBodyTypeName = "Body"

private fun buildRangeResponseCaseTypeSpec(
    config: RenderConfig,
    ownerClassName: ClassName,
    caseName: String,
    model: Model?,
    superinterfaces: List<TypeName>,
    inlineModelScope: OperationInlineModelScope,
): TypeSpec {
    val caseClassName = ownerClassName.nestedClass(caseName)
    val bodyTypeName = RangeBodyTypeName
    val inlineTypeSpec = if (model != null && model.isRouteInlineModel() && model !is Model.Primitive.Unit) {
        buildInlineResponseBodyTypeSpec(
            model = model,
            config = config,
            ownerClassName = caseClassName,
            nameOverride = bodyTypeName,
            externalTypeNames = inlineModelScope.externalTypeNames(),
        )
    } else {
        null
    }
    val valueType = when {
        inlineTypeSpec != null -> caseClassName.nestedClass(bodyTypeName)
        model != null && model !is Model.Primitive.Unit -> inlineModelScope.remapResponseType(model, config)
        else -> null
    }?.copy(nullable = true)

    val constructor = FunSpec.constructorBuilder()
    val builder = TypeSpec.classBuilder(caseName)
        .addModifiers(KModifier.DATA)

    constructor.addParameter("status", HttpStatusCodeType)
    builder.addProperty(
        PropertySpec.builder("status", HttpStatusCodeType)
            .initializer("status")
            .build()
    )
    if (valueType != null) {
        val valueName = model?.responseValueName() ?: "value"
        constructor.addParameter(valueName, valueType)
        builder.addProperty(
            PropertySpec.builder(valueName, valueType)
                .initializer(valueName)
                .build()
        )
    }

    return builder
        .primaryConstructor(constructor.build())
        .apply {
            superinterfaces.forEach(::addSuperinterface)
            inlineTypeSpec?.let(::addType)
        }
        .build()
}

/**
 * A response case that is the inline model itself. [ownerClassName] is the class the case is declared in, which the
 * types nested in it are named under. It is [responseClassName] for a case of one sealed response, and the method's
 * class for a case shared by the response of every media type, which is declared next to them.
 */
private fun buildInlineResponseCaseTypeSpec(
    model: Model,
    config: RenderConfig,
    responseClassName: ClassName,
    caseName: String,
    externalTypeNames: Map<ClassName, TypeName>,
    ownerClassName: ClassName = responseClassName,
): TypeSpec? =
    buildInlineResponseBodyTypeSpec(
        model = model,
        config = config,
        ownerClassName = ownerClassName,
        nameOverride = caseName,
        externalTypeNames = externalTypeNames,
    )?.toBuilder()
        ?.addSuperinterface(responseClassName)
        ?.build()

private fun buildInlineResponseBodyTypeSpec(
    model: Model,
    config: RenderConfig,
    ownerClassName: ClassName,
    nameOverride: String,
    externalTypeNames: Map<ClassName, TypeName>,
): TypeSpec? =
    when (model) {
        is Model.Object -> model.toInlineOperationTypeSpecOrNull(
            config = config,
            ownerClassName = ownerClassName,
            nameOverride = nameOverride,
            externalTypeNames = externalTypeNames,
        )

        is Model.Enum -> model.toTypeSpec(config, nameOverride = nameOverride)

        is Model.Union -> model.toInlineOperationTypeSpecOrNull(
            config = config,
            ownerClassName = ownerClassName,
            nameOverride = nameOverride,
            externalTypeNames = externalTypeNames,
        )

        is Model.DiscriminatedObject -> model.toTypeSpec(
            config = config,
            classNameOverride = ownerClassName.nestedClass(nameOverride),
        )

        is Model.ByteArray,
        is Model.RawResponse,
        is Model.Collection,
        is Model.Dictionary,
        is Model.Date,
        is Model.DateTime,
        is Model.FreeFormJson,
        is Model.Primitive,
        is Model.Reference,
        is Model.Uuid -> null
    }

private fun buildSealedResponseDefaultTypeSpec(
    config: RenderConfig,
    responseClassName: ClassName,
    defaultReturnType: Route.ReturnType,
    inlineModelScope: OperationInlineModelScope,
): SealedResponseDefaultRendering {
    val model = defaultReturnType.preferredModel()
    val bodyTypeName = defaultBodyTypeName(
        contentType = null,
        hasMultipleContentTypes = false,
    )
    val inlineTypeSpec = if (model != null && model.isRouteInlineModel()) {
        buildInlineResponseBodyTypeSpec(
            model = model,
            config = config,
            ownerClassName = responseClassName,
            nameOverride = bodyTypeName,
            externalTypeNames = inlineModelScope.externalTypeNames(),
        )
    } else {
        null
    }
    val valueType = when {
        inlineTypeSpec != null -> responseClassName.nestedClass(bodyTypeName)
        model != null -> inlineModelScope.remapResponseType(model, config)
        else -> null
    }

    val defaultBuilder = TypeSpec.classBuilder("Default")
        .addModifiers(KModifier.DATA)
        .addSuperinterface(responseClassName)

    val constructorBuilder = FunSpec.constructorBuilder()
        .addParameter("status", HttpStatusCodeType)

    val props = mutableListOf(
        PropertySpec.builder("status", HttpStatusCodeType)
            .initializer("status")
            .build()
    )

    if (model != null && model !is Model.Primitive.Unit) {
        val typeName = requireNotNull(valueType)
        constructorBuilder.addParameter(model.responseValueName(), typeName)
        props.add(
            PropertySpec.builder(model.responseValueName(), typeName)
                .initializer(model.responseValueName())
                .build()
        )
    }

    defaultBuilder.primaryConstructor(constructorBuilder.build())
    props.forEach { defaultBuilder.addProperty(it) }
    return SealedResponseDefaultRendering(
        defaultTypeSpec = defaultBuilder.build(),
        inlineTypeSpec = inlineTypeSpec,
    )
}

@Suppress("LongMethod")
private fun buildMultiContentTypeResponseCaseTypeSpec(
    config: RenderConfig,
    responseClassName: ClassName,
    statusCode: HttpStatusCode,
    contentType: ContentType,
    model: Model,
    hasMultipleStatuses: Boolean,
    hasMultipleContentTypes: Boolean,
    inlineModelScope: OperationInlineModelScope,
): SealedResponseCaseRendering {
    val caseName = statusCode.toCaseName()
    val directInlineCase = if (model.isInlineResponseCase()) {
        buildInlineResponseCaseTypeSpec(
            model = model,
            config = config,
            responseClassName = responseClassName,
            caseName = caseName,
            externalTypeNames = inlineModelScope.externalTypeNames(),
        )
    } else {
        null
    }
    if (directInlineCase != null) {
        return SealedResponseCaseRendering(
            caseTypeSpec = directInlineCase,
            inlineTypeSpec = null,
        )
    }

    val bodyTypeName = bodyTypeName(
        statusCode = statusCode,
        contentType = contentType,
        hasMultipleStatuses = hasMultipleStatuses,
        hasMultipleContentTypes = hasMultipleContentTypes,
    )
    val inlineTypeSpec = if (model.isRouteInlineModel()) {
        buildInlineResponseBodyTypeSpec(
            model = model,
            config = config,
            ownerClassName = responseClassName,
            nameOverride = bodyTypeName,
            externalTypeNames = inlineModelScope.externalTypeNames(),
        )
    } else {
        null
    }
    val typeName = when {
        inlineTypeSpec != null -> responseClassName.nestedClass(bodyTypeName)
        else -> inlineModelScope.remapResponseType(model, config)
    }
    val caseBuilder = TypeSpec.classBuilder(caseName)
        .addModifiers(KModifier.DATA)
        .primaryConstructor(
            FunSpec.constructorBuilder()
                .addParameter(model.responseValueName(), typeName)
                .build()
        )
        .addProperty(
            PropertySpec.builder(model.responseValueName(), typeName)
                .initializer(model.responseValueName())
                .build()
        )
        .addSuperinterface(responseClassName)
    return SealedResponseCaseRendering(
        caseTypeSpec = caseBuilder.build(),
        inlineTypeSpec = inlineTypeSpec,
    )
}

@Suppress("LongMethod")
private fun buildSharedResponseCaseTypeSpec(
    config: RenderConfig,
    methodClassName: ClassName,
    superinterfaces: List<TypeName>,
    caseName: String,
    statusCode: HttpStatusCode,
    contentType: ContentType,
    model: Model,
    hasMultipleStatuses: Boolean,
    hasMultipleContentTypes: Boolean,
    inlineModelScope: OperationInlineModelScope,
): TypeSpec {
    val firstSuperinterface = requireNotNull(superinterfaces.firstOrNull()) {
        "Shared response cases require at least one success interface"
    }
    val directInlineCase = if (model.isInlineResponseCase()) {
        buildInlineResponseCaseTypeSpec(
            model = model,
            config = config,
            responseClassName = firstSuperinterface as ClassName,
            caseName = caseName,
            externalTypeNames = inlineModelScope.externalTypeNames(),
            ownerClassName = methodClassName,
        )
    } else {
        null
    }
    if (directInlineCase != null) {
        return directInlineCase.toBuilder().apply {
            superinterfaces.drop(1).forEach(::addSuperinterface)
        }.build()
    }

    val caseClassName = methodClassName.nestedClass(caseName)
    val bodyTypeName = bodyTypeName(
        statusCode = statusCode,
        contentType = contentType,
        hasMultipleStatuses = hasMultipleStatuses,
        hasMultipleContentTypes = hasMultipleContentTypes,
    )
    val inlineTypeSpec = if (model.isRouteInlineModel()) {
        buildInlineResponseBodyTypeSpec(
            model = model,
            config = config,
            ownerClassName = caseClassName,
            nameOverride = bodyTypeName,
            externalTypeNames = inlineModelScope.externalTypeNames(),
        )
    } else {
        null
    }
    val typeName = when {
        inlineTypeSpec != null -> caseClassName.nestedClass(bodyTypeName)
        else -> inlineModelScope.remapResponseType(model, config)
    }
    return TypeSpec.classBuilder(caseName)
        .addModifiers(KModifier.DATA)
        .primaryConstructor(
            FunSpec.constructorBuilder()
                .addParameter(model.responseValueName(), typeName)
                .build()
        )
        .addProperty(
            PropertySpec.builder(model.responseValueName(), typeName)
                .initializer(model.responseValueName())
                .build()
        )
        .apply {
            superinterfaces.forEach(::addSuperinterface)
            inlineTypeSpec?.let(::addType)
        }
        .build()
}

private fun buildSharedNoContentCaseTypeSpec(
    caseName: String,
    superinterfaces: List<TypeName>,
): TypeSpec =
    TypeSpec.objectBuilder(caseName)
        .addModifiers(KModifier.DATA)
        .apply {
            superinterfaces.forEach(::addSuperinterface)
        }
        .build()

@Suppress("LongParameterList")
private fun buildMultiContentTypeDefaultTypeSpec(
    config: RenderConfig,
    methodClassName: ClassName,
    caseName: String,
    model: Model?,
    hasMultipleContentTypes: Boolean,
    superinterfaces: List<TypeName>,
    inlineModelScope: OperationInlineModelScope,
): SealedResponseDefaultRendering {
    val defaultClassName = methodClassName.nestedClass(caseName)
    val bodyTypeName = defaultBodyTypeName(
        contentType = null,
        hasMultipleContentTypes = hasMultipleContentTypes,
    )
    val inlineTypeSpec = if (model != null && model.isRouteInlineModel()) {
        buildInlineResponseBodyTypeSpec(
            model = model,
            config = config,
            ownerClassName = defaultClassName,
            nameOverride = bodyTypeName,
            externalTypeNames = inlineModelScope.externalTypeNames(),
        )
    } else {
        null
    }
    val valueType = when {
        inlineTypeSpec != null -> defaultClassName.nestedClass(bodyTypeName)
        model != null -> inlineModelScope.remapResponseType(model, config)
        else -> null
    }

    val defaultBuilder = TypeSpec.classBuilder(caseName)
        .addModifiers(KModifier.DATA)
        .apply {
            superinterfaces.forEach(::addSuperinterface)
        }

    val constructorBuilder = FunSpec.constructorBuilder()
        .addParameter("status", HttpStatusCodeType)

    val props = mutableListOf(
        PropertySpec.builder("status", HttpStatusCodeType)
            .initializer("status")
            .build()
    )

    if (model != null && model !is Model.Primitive.Unit) {
        val typeName = requireNotNull(valueType)
        constructorBuilder.addParameter(model.responseValueName(), typeName)
        props.add(
            PropertySpec.builder(model.responseValueName(), typeName)
                .initializer(model.responseValueName())
                .build()
        )
    }

    defaultBuilder.primaryConstructor(constructorBuilder.build())
    props.forEach { defaultBuilder.addProperty(it) }
    return SealedResponseDefaultRendering(
        defaultTypeSpec = defaultBuilder.build(),
        inlineTypeSpec = inlineTypeSpec,
    )
}

/**
 * The media type of the response an operation with a single success media type returns as it is ([Model.RawResponse]),
 * or `null` when it returns anything else.
 */
internal fun Route.Returns.rawResponseContentTypeOrNull(): ContentType? {
    if (contentTypeStrategy() !is ContentTypeStrategy.SingleContentType) return null
    val success = responseStatuses().filter { it.isSuccessStatusCode }.map { it.returnType } + listOfNotNull(default)
    return success.firstNotNullOfOrNull { returnType ->
        returnType.preferredContentType()?.takeIf { returnType.preferredModel() is Model.RawResponse }
    }
}

internal fun Route.Returns.singlePreferredModelOrNull(): Model? =
    (responses.values.firstOrNull() ?: responseRanges.values.firstOrNull() ?: default)?.preferredModel()

/** The media type of [singlePreferredModelOrNull]. */
internal fun Route.Returns.singlePreferredContentTypeOrNull(): ContentType? =
    (responses.values.firstOrNull() ?: responseRanges.values.firstOrNull() ?: default)?.preferredContentType()

internal fun Route.Returns.singlePreferredModelOrNull(contentType: ContentType?): Model? {
    if (contentType == null || contentTypeStrategy() !is ContentTypeStrategy.SeparateMethods) {
        return singlePreferredModelOrNull()
    }
    return responseStatuses()
        .asSequence()
        .filter { it.isSuccessStatusCode }
        .mapNotNull { status -> status.returnType.modelForContentType(contentType) }
        .firstOrNull()
        ?: singlePreferredModelOrNull()
}

/**
 * The name of the property holding the content of a response case: `value`, or `response` for the [Model.RawResponse],
 * which is the response itself and not a value decoded from it.
 */
internal fun Model.responseValueName(): String = if (this is Model.RawResponse) "response" else "value"
