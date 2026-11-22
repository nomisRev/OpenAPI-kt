@file:Suppress("TooManyFunctions")

package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.joinToCode
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.LambdaTypeName
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.UNIT
import io.github.nomisrev.openapi.parser.Parameter
import io.github.nomisrev.openapi.routes.Route
import io.github.nomisrev.openapi.transformers.nestedOrNull
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import kotlin.jvm.JvmName

private fun deprecatedAnnotation(): AnnotationSpec =
    AnnotationSpec.builder(Deprecated::class)
        .addMember("%S", "Deprecated by the API provider")
        .build()

context(route: Route)
private fun FunSpec.Builder.addDeprecatedIfNeeded() = apply {
    if (route.deprecated) addAnnotation(deprecatedAnnotation())
}

context(route: Route)
private fun TypeSpec.Builder.addDeprecatedIfNeeded() = apply {
    if (route.deprecated) addAnnotation(deprecatedAnnotation())
}

context(route: Route)
private fun PropertySpec.Builder.addDeprecatedIfNeeded() = apply {
    if (route.deprecated) addAnnotation(deprecatedAnnotation())
}

internal fun methodTypeName(method: HttpMethod): String =
    method.value.lowercase().replaceFirstChar { it.uppercase() }

internal fun Route.toOperationPropertySpec(
    method: HttpMethod,
    pathClassName: ClassName,
    accumulatedParams: List<AccumulatedParam>,
): PropertySpec {
    val methodName = method.value.lowercase()
    val methodClassName = pathClassName.nestedClass(methodTypeName(method))
    return PropertySpec.builder(methodName, methodClassName)
        .addDeprecatedIfNeeded()
        .initializer("%T(%L)", methodClassName, operationConstructorArgs(accumulatedParams))
        .build()
}

internal fun Route.toOperationTypeSpec(
    method: HttpMethod,
    config: RenderConfig,
    pathClassName: ClassName,
    sharedInlineParameterKeys: Set<String>,
    accumulatedParams: List<AccumulatedParam>,
): TypeSpec {
    val methodClassName = pathClassName.nestedClass(methodTypeName(method))
    val overloadedBody = body?.defaultOrNull() as? Route.Body.OverloadedBody
    val flattenedBody = flattenedBodyRendering(config, methodClassName)
    val inlineBodyTypeSpec = body?.inlineBodyTypeSpec(
        config = config,
        ownerClassName = methodClassName,
        externalTypeNames = flattenedBody?.externalTypeNames.orEmpty(),
        internal = flattenedBody != null,
    )
    val routeInlineParameterModels = routeSpecificInlineParameterModels(sharedInlineParameterKeys)
    val inlineModelScope = inlineModelScope(config, methodClassName, flattenedBody, inlineBodyTypeSpec)

    return TypeSpec.classBuilder(methodTypeName(method))
        .addDeprecatedIfNeeded()
        .apply {
            addOperationTypeContent(
                OperationTypeSpecContext(
                    route = this@toOperationTypeSpec,
                    config = config,
                    pathClassName = pathClassName,
                    sharedInlineParameterKeys = sharedInlineParameterKeys,
                    accumulatedParams = accumulatedParams,
                    methodClassName = methodClassName,
                    overloadedBody = overloadedBody,
                    inlineModelScope = inlineModelScope,
                    flattenedBody = flattenedBody,
                    inlineBodyTypeSpec = inlineBodyTypeSpec,
                    routeInlineParameterModels = routeInlineParameterModels,
                )
            )
        }
        .build()
}

private fun Route.inlineModelScope(
    config: RenderConfig,
    methodClassName: ClassName,
    flattenedBody: FlattenedBodyRendering?,
    inlineBodyTypeSpec: TypeSpec?,
): OperationInlineModelScope =
    operationInlineModelScope(
        config = config,
        methodClassName = methodClassName,
        // A type of a parameter the operations of the path share is declared around this class, and is named in it.
        methodTypeNames = inlineParameterModels().mapTo(mutableSetOf()) { it.simpleName } +
            flattenedBody?.publicTypeSpecs.orEmpty().mapNotNull { it.name } +
            listOfNotNull(inlineBodyTypeSpec?.name),
    )

/** The inline types of this operation, as its class [methodClassName] declares them ([toOperationTypeSpec]). */
internal fun Route.inlineModelScope(config: RenderConfig, methodClassName: ClassName): OperationInlineModelScope {
    val flattenedBody = flattenedBodyRendering(config, methodClassName)
    val inlineBodyTypeSpec = body?.inlineBodyTypeSpec(
        config = config,
        ownerClassName = methodClassName,
        externalTypeNames = flattenedBody?.externalTypeNames.orEmpty(),
        internal = flattenedBody != null,
    )
    return inlineModelScope(config, methodClassName, flattenedBody, inlineBodyTypeSpec)
}

private fun operationConstructorArgs(accumulatedParams: List<AccumulatedParam>): CodeBlock =
    (listOf(CodeBlock.of("%N", ClientStateName)) + accumulatedParams.map { CodeBlock.of("%N", it.name.toStateName()) })
        .joinToCode(", ")

private fun operationFunBuilder(functionName: String, operator: Boolean): FunSpec.Builder =
    FunSpec.builder(functionName)
        .addModifiers(KModifier.SUSPEND)
        .apply {
            if (operator) addModifiers(KModifier.OPERATOR)
        }

private data class OperationTypeSpecContext(
    val route: Route,
    val config: RenderConfig,
    val pathClassName: ClassName,
    val sharedInlineParameterKeys: Set<String>,
    val accumulatedParams: List<AccumulatedParam>,
    val methodClassName: ClassName,
    val overloadedBody: Route.Body.OverloadedBody?,
    val inlineModelScope: OperationInlineModelScope,
    val flattenedBody: FlattenedBodyRendering?,
    val inlineBodyTypeSpec: TypeSpec?,
    val routeInlineParameterModels: List<InlineParameterModel>,
)

private fun TypeSpec.Builder.addOperationTypeContent(context: OperationTypeSpecContext) {
    addClientConstructorAndState(context.config, context.accumulatedParams)
    addOperationInlineTypes(context)
    addOperationResponseType(context)
    addOperationInvokeFunctions(context)
}

private fun TypeSpec.Builder.addOperationInlineTypes(context: OperationTypeSpecContext) {
    context.routeInlineParameterModels.forEach { inline ->
        inline.model
            .toInlineParameterTypeSpec(context.config, context.methodClassName, inline.simpleName)
            ?.let(::addType)
    }
    context.overloadedBody
        ?.directInlineTypeSpecs(context.config, context.methodClassName, context.inlineModelScope)
        ?.forEach(::addType)
    context.flattenedBody?.publicTypeSpecs?.forEach(::addType)
    context.inlineModelScope.methodTypeSpecs(context.config).forEach(::addType)
    context.inlineBodyTypeSpec?.let(::addType)
}

private fun TypeSpec.Builder.addOperationResponseType(context: OperationTypeSpecContext) {
    when (val strategy = context.route.returns.contentTypeStrategy()) {
        ContentTypeStrategy.SingleContentType -> {
            if (!context.route.returns.isSingleUnitResponse() && !context.route.returns.isSingleDirectModelResponse()) {
                addType(context.route.buildResponseTypeSpec(context.config, context.methodClassName, context.inlineModelScope))
            }
        }

        is ContentTypeStrategy.SeparateMethods -> {
            if (context.route.returns.isSeparateMethodsDirectResponse()) {
                strategy.successContentTypes.forEach { contentType ->
                    context.route.separateMethodDirectInlineTypeSpecOrNull(
                        config = context.config,
                        methodClassName = context.methodClassName,
                        inlineModelScope = context.inlineModelScope,
                        contentType = contentType,
                    )?.let(::addType)
                }
            } else {
                context.route.buildMultiContentTypeResponseSpecs(
                    config = context.config,
                    methodClassName = context.methodClassName,
                    inlineModelScope = context.inlineModelScope,
                ).forEach(::addType)
            }
        }
    }
}

@Suppress("LongMethod")
private fun TypeSpec.Builder.addOperationInvokeFunctions(context: OperationTypeSpecContext) {
    val bodyVariants = context.route.body?.variants().orEmpty()
    val overloadedBody = context.overloadedBody
    val requestBodyStrategy = if (bodyVariants.size > 1) {
        context.route.body!!.detectSignatureClashes(context.config)
    } else {
        null
    }
    if (requestBodyStrategy is RequestBodyStrategy.ClashingWithEnum) {
        addType(buildRequestTypeEnum(requestBodyStrategy.clashing))
    }
    when (val strategy = context.route.returns.contentTypeStrategy()) {
        ContentTypeStrategy.SingleContentType ->
            addOperationInvokeFunctionsForContentType(
                context = context,
                bodyVariants = bodyVariants,
                overloadedBody = overloadedBody,
                requestBodyStrategy = requestBodyStrategy,
                contentType = null,
                functionName = "invoke",
                operator = true,
            )

        is ContentTypeStrategy.SeparateMethods ->
            strategy.successContentTypes.forEach { contentType ->
                addOperationInvokeFunctionsForContentType(
                    context = context,
                    bodyVariants = bodyVariants,
                    overloadedBody = overloadedBody,
                    requestBodyStrategy = requestBodyStrategy,
                    contentType = contentType,
                    functionName = contentTypeToMethodName(contentType),
                    operator = false,
                )
            }
    }
}

@Suppress("LongMethod")
private fun TypeSpec.Builder.addOperationInvokeFunctionsForContentType(
    context: OperationTypeSpecContext,
    bodyVariants: List<Route.Bodies.Variant>,
    overloadedBody: Route.Body.OverloadedBody?,
    requestBodyStrategy: RequestBodyStrategy?,
    contentType: ContentType?,
    functionName: String,
    operator: Boolean,
) {
    if (context.needsNoBodyOverload(bodyVariants)) {
        addFunction(
            context.route.toInvokeFunSpecWithoutBody(
                config = context.config,
                pathClassName = context.pathClassName,
                methodClassName = context.methodClassName,
                sharedInlineParameterKeys = context.sharedInlineParameterKeys,
                inlineModelScope = context.inlineModelScope,
                functionName = functionName,
                operator = operator,
                contentType = contentType,
            )
        )
    }
    when {
        requestBodyStrategy is RequestBodyStrategy.ClashingWithEnum -> {
            addFunction(
                context.route.toInvokeFunSpecWithRequestType(
                    config = context.config,
                    pathClassName = context.pathClassName,
                    methodClassName = context.methodClassName,
                    sharedInlineParameterKeys = context.sharedInlineParameterKeys,
                    usesNestedBodyType = false,
                    inlineModelScope = context.inlineModelScope,
                    clashingVariants = requestBodyStrategy.clashing,
                    functionName = functionName,
                    operator = operator,
                    contentType = contentType,
                )
            )
            val named = requestBodyStrategy.namedAfterMediaType
            val separate = bodyVariants.filter { it in requestBodyStrategy.unique || it in named }
            addBodyVariantFunctions(context, separate, named, contentType, functionName, operator)
        }

        bodyVariants.size > 1 -> when (val strategy = requestBodyStrategy) {
            is RequestBodyStrategy.SeparateOverloads ->
                addBodyVariantFunctions(
                    context, strategy.variants, strategy.namedAfterMediaType, contentType, functionName, operator,
                )

            is RequestBodyStrategy.Single -> addFunction(
                context.route.toInvokeFunSpec(
                    config = context.config,
                    pathClassName = context.pathClassName,
                    methodClassName = context.methodClassName,
                    sharedInlineParameterKeys = context.sharedInlineParameterKeys,
                    usesNestedBodyType = false,
                    inlineModelScope = context.inlineModelScope,
                    selectedBody = strategy.variant.body,
                    functionName = functionName,
                    operator = operator,
                    contentType = contentType,
                )
            )

            is RequestBodyStrategy.ClashingWithEnum -> error("Unreachable")

            null -> error("Unreachable")
        }

        context.flattenedBody != null -> context.flattenedBody.overloads.forEach { overload ->
            addFunction(
                context.route.toInvokeFunSpecForFlattenedBody(
                    config = context.config,
                    pathClassName = context.pathClassName,
                    methodClassName = context.methodClassName,
                    sharedInlineParameterKeys = context.sharedInlineParameterKeys,
                    overload = overload,
                    inlineModelScope = context.inlineModelScope,
                    functionName = functionName,
                    operator = operator,
                    contentType = contentType,
                )
            )
        }

        overloadedBody != null -> {
            overloadedBody
                .distinctCaseSignatures(context.config, context.inlineModelScope)
                .forEach { caseSignature ->
                    addFunction(
                        context.route.toInvokeFunSpecForOverloadedBodyCase(
                            config = context.config,
                            pathClassName = context.pathClassName,
                            methodClassName = context.methodClassName,
                            sharedInlineParameterKeys = context.sharedInlineParameterKeys,
                            bodyTypeName = caseSignature.typeName,
                            bodyJvmName = caseSignature.jvmName,
                            inlineModelScope = context.inlineModelScope,
                            functionName = functionName,
                            operator = operator,
                            contentType = contentType,
                        )
                    )
                }
        }

        else -> addFunction(
            context.route.toInvokeFunSpec(
                config = context.config,
                pathClassName = context.pathClassName,
                methodClassName = context.methodClassName,
                sharedInlineParameterKeys = context.sharedInlineParameterKeys,
                usesNestedBodyType = context.inlineBodyTypeSpec != null,
                inlineModelScope = context.inlineModelScope,
                functionName = functionName,
                operator = operator,
                contentType = contentType,
            )
        )
    }
}

/**
 * One function for each of [variants], the request bodies of an operation that are told apart by their arguments:
 * an overload of [functionName], unless its parameters have the JVM signature of another's
 * ([jvmParameterSignature]), which does not compile. Those are a method named after the media type of their body
 * each ([requestBodyMethodName]), and so are [namedAfterMediaType], the bodies with the Kotlin signature of a body
 * that is sent differently ([detectSignatureClashes]).
 */
@Suppress("LongParameterList")
private fun TypeSpec.Builder.addBodyVariantFunctions(
    context: OperationTypeSpecContext,
    variants: List<Route.Bodies.Variant>,
    namedAfterMediaType: List<Route.Bodies.Variant>,
    contentType: ContentType?,
    functionName: String,
    operator: Boolean,
) {
    fun function(variant: Route.Bodies.Variant, name: String, isOperator: Boolean): FunSpec =
        context.route.toInvokeFunSpec(
            config = context.config,
            pathClassName = context.pathClassName,
            methodClassName = context.methodClassName,
            sharedInlineParameterKeys = context.sharedInlineParameterKeys,
            usesNestedBodyType = false,
            inlineModelScope = context.inlineModelScope,
            selectedBody = variant.body,
            functionName = name,
            operator = isOperator,
            contentType = contentType,
        )

    val overloads = variants.map { variant -> function(variant, functionName, operator) }
    val signatures = overloads.map { overload -> overload.parameters.map { it.type }.jvmParameterSignature() }
    val signatureCounts = signatures.groupingBy { it }.eachCount()
    val methodNames = mutableSetOf<String>()
    variants.forEachIndexed { index, variant ->
        if (signatureCounts.getValue(signatures[index]) == 1 && variant !in namedAfterMediaType) {
            addFunction(overloads[index])
        } else {
            val name = requestBodyMethodName(functionName, operator, variant.contentType, methodNames)
            methodNames += name
            addFunction(function(variant, name, isOperator = false))
        }
    }
}

/**
 * Whether an optional request body (`requestBody.required` is `false` by default) needs an overload of its own that
 * sends no body: an overload that takes the body's fields (a flattened inline JSON object, a form, a multipart form)
 * or one of an overloaded body's cases always sends it, and keeps the schema's `required` fields required for when it
 * is sent. A `body: T? = null` argument already leaves the body out when `null`. A body without fields takes no
 * arguments, so its overload is the one without a body (a flattened object) or would clash with it (a form).
 */
private fun OperationTypeSpecContext.needsNoBodyOverload(bodyVariants: List<Route.Bodies.Variant>): Boolean {
    val body = route.body ?: return false
    if (body.required) return false
    return when {
        bodyVariants.size > 1 ->
            bodyVariants.any { (it.body.fieldCountOrNull() ?: 0) > 0 } &&
                bodyVariants.none { it.body.fieldCountOrNull() == 0 }

        flattenedBody != null -> flattenedBody.overloads.none(FlattenedBodyOverload::omitsBody)
        overloadedBody != null -> true
        else -> (body.defaultOrNull()?.fieldCountOrNull() ?: 0) > 0
    }
}

/** The number of fields of a form or multipart body, which its overload takes as arguments; `null` for other bodies. */
private fun Route.Body.fieldCountOrNull(): Int? = when (this) {
    is Route.Body.FormUrlEncoded -> parameters.size
    is Route.Body.Multipart.Value -> parameters.size
    is Route.Body.Multipart.Ref,
    is Route.Body.OverloadedBody,
    is Route.Body.CallerSet,
    is Route.Body.SetBody -> null
}

/** Build the operation invoke(...) signature with parameters and response wrapper. */
@Suppress("LongParameterList")
private fun Route.toInvokeFunSpec(
    config: RenderConfig,
    pathClassName: ClassName,
    methodClassName: ClassName,
    sharedInlineParameterKeys: Set<String>,
    usesNestedBodyType: Boolean,
    inlineModelScope: OperationInlineModelScope,
    functionName: String = "invoke",
    operator: Boolean = true,
    contentType: ContentType? = null,
    selectedBody: Route.Body? = body?.defaultOrNull(),
): FunSpec {
    val builder = operationFunBuilder(functionName, operator)
        .addDeprecatedIfNeeded()
    val signatureTypes = mutableListOf<TypeName>()

    val nonPathParams = parameters.filter { it.input != Parameter.Input.Path }
    val requiredParams = nonPathParams.filter { it.isRequired }.sortedBy { it.input.sortOrder() }
    val optionalParams = nonPathParams.filter { !it.isRequired }.sortedBy { it.input.sortOrder() }

    val arguments = operationArguments(bodyArguments(config, selectedBody))
    val callerContentType = callerContentTypeArgumentOrNull(config, selectedBody, arguments)
    val bodyParams = selectedBody?.toInvokeParameterSpecs(
        arguments = arguments,
        config = config,
        methodClassName = methodClassName,
        usesNestedBodyType = usesNestedBodyType,
        inlineModelScope = inlineModelScope,
        required = body?.required == true,
    )?.plus(listOfNotNull(callerContentType?.parameterSpec))
    val bodyRequired = body?.required == true

    for (input in requiredParams) {
        val parameter = input.toParameterSpec(
            argumentName = arguments.parameter(input),
            config = config,
            pathClassName = pathClassName,
            methodClassName = methodClassName,
            sharedInlineParameterKeys = sharedInlineParameterKeys,
        )
        builder.addParameter(parameter)
        signatureTypes += parameter.type
    }
    if (bodyRequired && bodyParams != null) {
        bodyParams.forEach { parameter ->
            builder.addParameter(parameter)
            signatureTypes += parameter.type
        }
    }
    for (input in optionalParams) {
        val parameter = input.toParameterSpec(
            argumentName = arguments.parameter(input),
            config = config,
            pathClassName = pathClassName,
            methodClassName = methodClassName,
            sharedInlineParameterKeys = sharedInlineParameterKeys,
        )
        builder.addParameter(parameter)
        signatureTypes += parameter.type
    }
    if (!bodyRequired && bodyParams != null) {
        bodyParams.forEach { parameter ->
            builder.addParameter(parameter)
            signatureTypes += parameter.type
        }
    }

    if (selectedBody is Route.Body.CallerSet) {
        // Last, so that it is the trailing lambda. Optional and alone it defaults to no body at all; next to another
        // body, that one leaves the body out (`body = null`, or its own overload), and a default here would make a
        // call without arguments ambiguous.
        val onlyBlock = body?.required != true && body?.types?.values.orEmpty().all { it is Route.Body.CallerSet }
        val block = ParameterSpec.builder(arguments.block, RequestBuilderBlockType).apply {
            if (onlyBlock) defaultValue(CodeBlock.of("{}"))
        }.build()
        builder.addParameter(block)
        signatureTypes += block.type
    }

    val returnType = invokeReturnType(config, methodClassName, inlineModelScope, contentType)
    @Suppress("SpreadOperator")
    return builder.returns(returnType)
        .addExperimentalUuidOptInIfNeeded(signatureTypes + returnType)
        .addCode(
            buildOperationBody(
                config, method, methodClassName,
                selectedBody = selectedBody,
                contentType = contentType,
                arguments = arguments,
            )
        )
        .build()
}

/** `HttpRequestBuilder.() -> Unit`: the block in which the caller sets the body of a [Route.Body.CallerSet] body. */
private val RequestBuilderBlockType = LambdaTypeName.get(
    receiver = ClassName("io.ktor.client.request", "HttpRequestBuilder"),
    returnType = UNIT,
)

@Suppress("LongParameterList")
private fun Route.toInvokeFunSpecWithRequestType(
    config: RenderConfig,
    pathClassName: ClassName,
    methodClassName: ClassName,
    sharedInlineParameterKeys: Set<String>,
    usesNestedBodyType: Boolean,
    inlineModelScope: OperationInlineModelScope,
    clashingVariants: List<Route.Bodies.Variant>,
    functionName: String = "invoke",
    operator: Boolean = true,
    contentType: ContentType? = null,
): FunSpec {
    val builder = operationFunBuilder(functionName, operator)
        .addDeprecatedIfNeeded()
    val signatureTypes = mutableListOf<TypeName>()

    val nonPathParams = parameters.filter { it.input != Parameter.Input.Path }
    val requiredParams = nonPathParams.filter { it.isRequired }.sortedBy { it.input.sortOrder() }
    val optionalParams = nonPathParams.filter { !it.isRequired }.sortedBy { it.input.sortOrder() }

    val selectedBody = clashingVariants.first().body
    val arguments = operationArguments(bodyArguments(config, selectedBody, requestType = true))
    val bodyParams = selectedBody.toInvokeParameterSpecs(
        arguments = arguments,
        config = config,
        methodClassName = methodClassName,
        usesNestedBodyType = usesNestedBodyType,
        inlineModelScope = inlineModelScope,
        required = body?.required == true,
    )

    for (input in requiredParams) {
        val parameter = input.toParameterSpec(
            argumentName = arguments.parameter(input),
            config = config,
            pathClassName = pathClassName,
            methodClassName = methodClassName,
            sharedInlineParameterKeys = sharedInlineParameterKeys,
        )
        builder.addParameter(parameter)
        signatureTypes += parameter.type
    }
    bodyParams?.forEach { parameter ->
        builder.addParameter(parameter)
        signatureTypes += parameter.type
    }

    val requestTypeParameter = ParameterSpec.builder(arguments.requestType, methodClassName.nestedClass("RequestType")).build()
    builder.addParameter(requestTypeParameter)
    signatureTypes += requestTypeParameter.type

    for (input in optionalParams) {
        val parameter = input.toParameterSpec(
            argumentName = arguments.parameter(input),
            config = config,
            pathClassName = pathClassName,
            methodClassName = methodClassName,
            sharedInlineParameterKeys = sharedInlineParameterKeys,
        )
        builder.addParameter(parameter)
        signatureTypes += parameter.type
    }

    val returnType = invokeReturnType(config, methodClassName, inlineModelScope, contentType)
    @Suppress("SpreadOperator")
    return builder.returns(returnType)
        .addExperimentalUuidOptInIfNeeded(signatureTypes + returnType)
        .addCode(
            buildOperationBody(
                config,
                method,
                methodClassName,
                selectedBody = selectedBody,
                contentType = contentType,
                requestType = RequestTypeArgument(
                    arguments.requestType,
                    methodClassName.nestedClass("RequestType"),
                    clashingVariants,
                ),
                arguments = arguments,
            )
        )
        .build()
}

@Suppress("LongParameterList")
private fun Route.toInvokeFunSpecForFlattenedBody(
    config: RenderConfig,
    pathClassName: ClassName,
    methodClassName: ClassName,
    sharedInlineParameterKeys: Set<String>,
    overload: FlattenedBodyOverload,
    inlineModelScope: OperationInlineModelScope,
    functionName: String = "invoke",
    operator: Boolean = true,
    contentType: ContentType? = null,
): FunSpec {
    val builder = operationFunBuilder(functionName, operator)
        .addDeprecatedIfNeeded()
    val signatureTypes = mutableListOf<TypeName>()
    val arguments = overload.arguments

    val nonPathParams = parameters.filter { it.input != Parameter.Input.Path }
    val requiredParams = nonPathParams.filter { it.isRequired }.sortedBy { it.input.sortOrder() }
    val optionalParams = nonPathParams.filter { !it.isRequired }.sortedBy { it.input.sortOrder() }

    for (input in requiredParams) {
        val parameter = input.toParameterSpec(
            argumentName = arguments.parameter(input),
            config = config,
            pathClassName = pathClassName,
            methodClassName = methodClassName,
            sharedInlineParameterKeys = sharedInlineParameterKeys,
        )
        builder.addParameter(parameter)
        signatureTypes += parameter.type
    }

    if (overload.bodyParamsBeforeOptionalParams) {
        overload.parameters.forEach { parameter ->
            builder.addParameter(parameter)
            signatureTypes += parameter.type
        }
    }

    for (input in optionalParams) {
        val parameter = input.toParameterSpec(
            argumentName = arguments.parameter(input),
            config = config,
            pathClassName = pathClassName,
            methodClassName = methodClassName,
            sharedInlineParameterKeys = sharedInlineParameterKeys,
        )
        builder.addParameter(parameter)
        signatureTypes += parameter.type
    }

    if (!overload.bodyParamsBeforeOptionalParams) {
        overload.parameters.forEach { parameter ->
            builder.addParameter(parameter)
            signatureTypes += parameter.type
        }
    }

    val returnType = invokeReturnType(config, methodClassName, inlineModelScope, contentType)
    builder.returns(returnType)
    builder.addExperimentalUuidOptInIfNeeded(signatureTypes + returnType)
    builder.addCode(
        buildFlattenedBodyOperationBody(
            config = config,
            method = method,
            methodClassName = methodClassName,
            overload = overload,
            contentType = contentType,
        )
    )
    return builder.build()
}

@Suppress("LongParameterList")
private fun Route.toInvokeFunSpecForOverloadedBodyCase(
    config: RenderConfig,
    pathClassName: ClassName,
    methodClassName: ClassName,
    sharedInlineParameterKeys: Set<String>,
    bodyTypeName: TypeName,
    bodyJvmName: String?,
    inlineModelScope: OperationInlineModelScope,
    functionName: String = "invoke",
    operator: Boolean = true,
    contentType: ContentType? = null,
): FunSpec {
    val builder = operationFunBuilder(functionName, operator)
        .addDeprecatedIfNeeded()
    val signatureTypes = mutableListOf<TypeName>()
    bodyJvmName?.let { jvmName ->
        builder.addAnnotation(
            AnnotationSpec.builder(JvmName::class)
                .addMember("%S", jvmName)
                .build()
        )
    }

    val nonPathParams = parameters.filter { it.input != Parameter.Input.Path }
    val requiredParams = nonPathParams.filter { it.isRequired }.sortedBy { it.input.sortOrder() }
    val optionalParams = nonPathParams.filter { !it.isRequired }.sortedBy { it.input.sortOrder() }
    val arguments = operationArguments(listOf(BodyArgument.Payload))
    val bodyParameter = ParameterSpec.builder(arguments.body, bodyTypeName).build()

    for (input in requiredParams) {
        val parameter = input.toParameterSpec(
            argumentName = arguments.parameter(input),
            config = config,
            pathClassName = pathClassName,
            methodClassName = methodClassName,
            sharedInlineParameterKeys = sharedInlineParameterKeys,
        )
        builder.addParameter(parameter)
        signatureTypes += parameter.type
    }
    builder.addParameter(bodyParameter)
    signatureTypes += bodyParameter.type
    for (input in optionalParams) {
        val parameter = input.toParameterSpec(
            argumentName = arguments.parameter(input),
            config = config,
            pathClassName = pathClassName,
            methodClassName = methodClassName,
            sharedInlineParameterKeys = sharedInlineParameterKeys,
        )
        builder.addParameter(parameter)
        signatureTypes += parameter.type
    }

    val returnType = invokeReturnType(config, methodClassName, inlineModelScope, contentType)
    builder.returns(returnType)
    builder.addExperimentalUuidOptInIfNeeded(signatureTypes + returnType)
    val overloadedBody = body?.defaultOrNull() as? Route.Body.OverloadedBody
    val caseModel = overloadedBody?.cases
        ?.firstOrNull { inlineModelScope.remapRequestType(it.model, config) == bodyTypeName }
        ?.model
    val bodyExpr = setBodyArgument(caseModel, overloadedBody?.contentType, arguments.body)
    builder.addCode(
        buildOperationBody(
            config, method, methodClassName,
            bodyExpr = bodyExpr,
            contentType = contentType,
            arguments = arguments,
        )
    )
    return builder.build()
}

/** The overload of an operation with an optional request body that sends none, see [needsNoBodyOverload]. */
private fun Route.toInvokeFunSpecWithoutBody(
    config: RenderConfig,
    pathClassName: ClassName,
    methodClassName: ClassName,
    sharedInlineParameterKeys: Set<String>,
    inlineModelScope: OperationInlineModelScope,
    functionName: String = "invoke",
    operator: Boolean = true,
    contentType: ContentType? = null,
): FunSpec {
    val builder = operationFunBuilder(functionName, operator)
        .addDeprecatedIfNeeded()
    val signatureTypes = mutableListOf<TypeName>()

    val arguments = operationArguments()
    val nonPathParams = parameters.filter { it.input != Parameter.Input.Path }
    val requiredParams = nonPathParams.filter { it.isRequired }.sortedBy { it.input.sortOrder() }
    val optionalParams = nonPathParams.filter { !it.isRequired }.sortedBy { it.input.sortOrder() }

    for (input in requiredParams) {
        val parameter = input.toParameterSpec(
            argumentName = arguments.parameter(input),
            config = config,
            pathClassName = pathClassName,
            methodClassName = methodClassName,
            sharedInlineParameterKeys = sharedInlineParameterKeys,
        )
        builder.addParameter(parameter)
        signatureTypes += parameter.type
    }
    for (input in optionalParams) {
        val parameter = input.toParameterSpec(
            argumentName = arguments.parameter(input),
            config = config,
            pathClassName = pathClassName,
            methodClassName = methodClassName,
            sharedInlineParameterKeys = sharedInlineParameterKeys,
        )
        builder.addParameter(parameter)
        signatureTypes += parameter.type
    }

    val returnType = invokeReturnType(config, methodClassName, inlineModelScope, contentType)
    builder.returns(returnType)
    builder.addExperimentalUuidOptInIfNeeded(signatureTypes + returnType)
    builder.addCode(
        buildOperationBody(
            config, method, methodClassName,
            includeBody = false,
            contentType = contentType,
            arguments = arguments,
        )
    )
    return builder.build()
}

@Suppress("MagicNumber")
private fun Parameter.Input.sortOrder(): Int = when (this) {
    Parameter.Input.Query -> 0
    Parameter.Input.Header -> 1
    Parameter.Input.Cookie -> 2
    Parameter.Input.Path -> 3
}

@Suppress("CyclomaticComplexMethod")
private fun Route.Input.toParameterSpec(
    argumentName: String,
    config: RenderConfig,
    pathClassName: ClassName,
    methodClassName: ClassName,
    sharedInlineParameterKeys: Set<String>,
): ParameterSpec {
    val model = type
    val publicModel = model.publicInputModelOrSelf()
    val resolvedInlineParameterClassName = inlineParameterClassName(
        pathClassName = pathClassName,
        methodClassName = methodClassName,
        sharedInlineParameterKeys = sharedInlineParameterKeys,
    )

    val baseTypeName = inlineParameterTypeName(
        config = config,
        pathClassName = pathClassName,
        methodClassName = methodClassName,
        sharedInlineParameterKeys = sharedInlineParameterKeys,
    ) ?: publicModel.toTypeName(config)

    val typeName = if (!isRequired) baseTypeName.copy(nullable = true) else baseTypeName

    val literalDefault = if (publicModel is Model.Enum && publicModel.nestedOrNull() != null) {
        val enumClassName = resolvedInlineParameterClassName ?: publicModel.context.toClassName(config)
        when (val d = publicModel.default) {
            null -> null
            Model.Default.Null -> CodeBlock.of("null")
            is Model.Default.Value -> CodeBlock.of("%T.%L", enumClassName, publicModel.entryNames().nameOf(d.value))
        }
    } else {
        publicModel.defaultLiteral(config)
    }

    return ParameterSpec.builder(argumentName, typeName).apply {
        when {
            isRequired && literalDefault != null -> defaultValue(literalDefault)
            !isRequired && literalDefault != null -> defaultValue(literalDefault)
            !isRequired -> defaultValue(CodeBlock.of("null"))
        }
    }.build()
}

private fun Route.Body.toInvokeParameterSpecs(
    arguments: OperationArguments,
    config: RenderConfig,
    methodClassName: ClassName,
    usesNestedBodyType: Boolean,
    inlineModelScope: OperationInlineModelScope,
    required: Boolean,
): List<ParameterSpec>? = when (this) {
    // The caller builds this body in the request builder block, which [toInvokeFunSpec] adds last.
    is Route.Body.CallerSet -> emptyList()

    is Route.Body.SetBody -> {
        val bodyType = if (usesNestedBodyType) {
            methodClassName.nestedClass("Body")
        } else {
            inlineModelScope.remapRequestType(type, config)
        }
        val typeName = if (!required) bodyType.copy(nullable = true) else bodyType
        listOf(
            ParameterSpec.builder(arguments.body, typeName).apply {
                if (!required) defaultValue(CodeBlock.of("null"))
            }.build()
        )
    }

    is Route.Body.OverloadedBody -> {
        val bodyType = if (usesNestedBodyType) {
            methodClassName.nestedClass("Body")
        } else {
            type.toTypeName(config)
        }
        val typeName = if (!required) bodyType.copy(nullable = true) else bodyType
        listOf(
            ParameterSpec.builder(arguments.body, typeName).apply {
                if (!required) defaultValue(CodeBlock.of("null"))
            }.build()
        )
    }

    is Route.Body.FormUrlEncoded -> {
        parameters.map { formData ->
            val typeName =
                formData.type.toTypeName(config).copy(nullable = formData.type.isNullable || !formData.isRequired)
            ParameterSpec.builder(arguments.field(formData.name), typeName).apply {
                if (!formData.isRequired) {
                    defaultValue(CodeBlock.of("null"))
                }
            }.build()
        }
    }

    is Route.Body.Multipart.Value -> {
        parameters.map { formData ->
            val typeName =
                formData.type.toTypeName(config).copy(nullable = formData.type.isNullable || !formData.isRequired)
            ParameterSpec.builder(arguments.field(formData.name), typeName).apply {
                if (!formData.isRequired) {
                    defaultValue(CodeBlock.of("null"))
                }
            }.build()
        }
    }

    is Route.Body.Multipart.Ref -> {
        val typeName = value.toTypeName(config).let {
            if (!required) it.copy(nullable = true) else it
        }
        listOf(
            ParameterSpec.builder(arguments.body, typeName).apply {
                if (!required) defaultValue(CodeBlock.of("null"))
            }.build()
        )
    }
}
