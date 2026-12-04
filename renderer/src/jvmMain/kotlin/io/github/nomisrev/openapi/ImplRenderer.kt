@file:Suppress("TooManyFunctions")

package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.joinToCode
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import io.github.nomisrev.openapi.parser.Parameter
import io.github.nomisrev.openapi.routes.Route
import io.github.nomisrev.openapi.routes.admitsJson
import io.github.nomisrev.openapi.routes.isJsonLike
import io.github.nomisrev.openapi.transformers.isTopLevel
import io.github.nomisrev.openapi.routes.isSuffixRange
import io.github.nomisrev.openapi.routes.isWildcard
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode

private val ContentTypeType = ClassName("io.ktor.http", "ContentType")
private val HttpHeadersType = ClassName("io.ktor.http", "HttpHeaders")
private val HttpMethodType = ClassName("io.ktor.http", "HttpMethod")
private val MultiPartFormDataContentType =
    ClassName("io.ktor.client.request.forms", "MultiPartFormDataContent")
private val ParametersType = ClassName("io.ktor.http", "Parameters")
private val JsonType = ClassName("kotlinx.serialization.json", "Json")
private val ResponseExceptionType = ClassName("io.ktor.client.plugins", "ResponseException")
private val JsonPrimitiveType = ClassName("kotlinx.serialization.json", "JsonPrimitive")
private val JsonNullType = ClassName("kotlinx.serialization.json", "JsonNull")
private val JsonConvertExceptionType = ClassName("io.ktor.serialization", "JsonConvertException")

private val BodyMember = MemberName("io.ktor.client.call", "body")
private val ExcludeMember = MemberName("io.ktor.client.plugins.contentnegotiation", "exclude")
private val HeaderMember = MemberName("io.ktor.client.request", "header")
private val SetBodyMember = MemberName("io.ktor.client.request", "setBody")
private val ContentTypeFunMember = MemberName("io.ktor.http", "contentType")
private val EmptyContentType = ClassName("io.ktor.client.utils", "EmptyContent")
private val OutgoingContentType = ClassName("io.ktor.http.content", "OutgoingContent")
private val HeadersOfMember = MemberName("io.ktor.http", "headersOf")
private val FormDataMember = MemberName("io.ktor.client.request.forms", "formData")
private val FormUrlEncodeMember = MemberName("io.ktor.http", "formUrlEncode")

/** A path parameter above a class, which stores it. [stepClassName] is the class of the parameter's own step. */
internal data class AccumulatedParam(
    val name: String,
    val type: Model,
    val stepClassName: ClassName,
    val storeAsString: Boolean = false,
)

/**
 * The methods `io.ktor.client.request` has a function for (`client.get(...)`). Any other method, such as `TRACE`, is
 * sent through the generic `client.request(...)` with the method set in the request ([requestMethodOverride]).
 */
private val MethodsWithRequestFunction: Set<HttpMethod> = setOf(
    HttpMethod.Get,
    HttpMethod.Post,
    HttpMethod.Put,
    HttpMethod.Delete,
    HttpMethod.Patch,
    HttpMethod.Head,
    HttpMethod.Options,
)

/** The function of `io.ktor.client.request` that sends a request with this method. */
internal fun HttpMethod.requestFunctionName(): String =
    if (this in MethodsWithRequestFunction) value.lowercase() else "request"

/** The method as `client.request(...)` has to set it, or null when [requestFunctionName] already implies it. */
private fun HttpMethod.requestMethodOverride(): CodeBlock? =
    when (this) {
        in MethodsWithRequestFunction -> null
        HttpMethod.Trace -> CodeBlock.of("%T.Trace", HttpMethodType)
        else -> CodeBlock.of("%T(%S)", HttpMethodType, value)
    }

internal fun PathNode.collectHttpMethods(): Set<String> {
    val methods = operations.keys.mapTo(mutableSetOf()) { it.requestFunctionName() }
    for (child in children) {
        methods.addAll(child.collectHttpMethods())
    }
    return methods
}

/** The path parameters down to this node, whose class is [className]. */
internal fun PathNode.accumulatedParams(
    parentAccumulatedParams: List<AccumulatedParam>,
    className: ClassName,
): List<AccumulatedParam> =
    when (val segment = segment) {
        is PathSegment.OverloadedParameter -> parentAccumulatedParams + AccumulatedParam(
            name = segment.name,
            type = segment.type,
            stepClassName = className,
            storeAsString = true,
        )

        is PathSegment.Parameter -> {
            parentAccumulatedParams + AccumulatedParam(
                name = segment.name,
                type = segment.model,
                stepClassName = className,
            )
        }

        // A composite is expanded into its steps when the tree is built, so a node is never one.
        is PathSegment.Composite -> error("The composite segment '${segment.name}' is a node per part")

        is PathSegment.FixedValue,
        is PathSegment.Literal -> parentAccumulatedParams
    }

internal fun TypeSpec.Builder.addClientConstructorAndState(
    config: RenderConfig,
    accumulatedParams: List<AccumulatedParam>,
) {
    val accumulatedTypeNames = accumulatedParams.map { param ->
        if (param.storeAsString) STRING else param.type.pathParameterTypeName(config, param.name, param.stepClassName)
    }
    addExperimentalUuidOptInIfNeeded(accumulatedTypeNames)

    val constructor = FunSpec.constructorBuilder()
        .addModifiers(KModifier.INTERNAL)
        .addParameter(ClientStateName, HttpClientType)
    for ([index, param] in accumulatedParams.withIndex()) {
        val typeName = accumulatedTypeNames[index]
        constructor.addParameter(param.name.toStateName(), typeName)
    }
    primaryConstructor(constructor.build())

    addProperty(
        PropertySpec.builder(ClientStateName, HttpClientType)
            .addModifiers(KModifier.PRIVATE)
            .initializer("%N", ClientStateName)
            .build()
    )
    for ([index, param] in accumulatedParams.withIndex()) {
        val paramName = param.name.toStateName()
        val typeName = accumulatedTypeNames[index]
        addProperty(
            PropertySpec.builder(paramName, typeName)
                .addModifiers(KModifier.PRIVATE)
                .initializer("%N", paramName)
                .build()
        )
    }
}

/** Adds the navigation to [childClassName] as [memberName], unique among the node's children ([uniqueNames]). */
@Suppress("LongParameterList")
internal fun PathSegment.addConcreteNavigationMember(
    builder: TypeSpec.Builder,
    memberName: String,
    childClassName: ClassName,
    currentAccumulatedParams: List<AccumulatedParam>,
    parentClassName: ClassName,
    config: RenderConfig,
) {
    when (this) {
        is PathSegment.FixedValue,
        is PathSegment.Literal ->
            builder.addConcreteNavigationProperty(memberName, childClassName, currentAccumulatedParams)

        is PathSegment.OverloadedParameter ->
            builder.addOverloadedNavigationMembers(
                segment = this,
                functionName = memberName,
                childClassName = childClassName,
                currentAccumulatedParams = currentAccumulatedParams,
                parentClassName = parentClassName,
                config = config,
            )

        is PathSegment.Parameter ->
            builder.addConcreteParameterNavigationMember(
                functionName = memberName,
                parameters = listOf(name.toPathParamName() to model.pathParameterTypeName(config, name, childClassName)),
                childClassName = childClassName,
                currentAccumulatedParams = currentAccumulatedParams,
            )

        is PathSegment.Composite -> error("The composite segment '$name' is a node per part")
    }
}

private fun TypeSpec.Builder.addConcreteNavigationProperty(
    paramName: String,
    childClassName: ClassName,
    currentAccumulatedParams: List<AccumulatedParam>,
) {
    addProperty(
        PropertySpec.builder(paramName, childClassName)
            .initializer("%T(%L)", childClassName, currentAccumulatedParams.constructorArgs())
            .build()
    )
}

/** The navigation function to [childClassName], with one argument for each of the segment's [parameters]. */
private fun TypeSpec.Builder.addConcreteParameterNavigationMember(
    functionName: String,
    parameters: List<Pair<String, TypeName>>,
    childClassName: ClassName,
    currentAccumulatedParams: List<AccumulatedParam>,
) {
    val function = FunSpec.builder(functionName).returns(childClassName)
    parameters.forEach { [paramName, typeName] ->
        function.addParameter(paramName, typeName).addExperimentalUuidOptInIfNeeded(typeName)
    }
    addFunction(
        function
            .addStatement(
                "return %T(%L)",
                childClassName,
                currentAccumulatedParams.constructorArgs(parameters.map { CodeBlock.of("%N", it.first) }),
            )
            .build()
    )
}

private fun TypeSpec.Builder.addOverloadedNavigationMembers(
    segment: PathSegment.OverloadedParameter,
    functionName: String,
    childClassName: ClassName,
    currentAccumulatedParams: List<AccumulatedParam>,
    parentClassName: ClassName,
    config: RenderConfig,
) {
    val paramName = segment.name.toPathParamName()
    val enumClassNames = segment.enumClassNames(parentClassName, config)
    enumClassNames.forEach { [case, enumClassName] ->
        val enumModel = case.model as Model.Enum
        addType(enumModel.toTypeSpec(config, nameOverride = enumClassName.simpleName))
    }

    val emittedTypes = mutableSetOf<TypeName>()
    for (case in segment.cases) {
        val caseTypeName = when (case.model) {
            is Model.Enum -> requireNotNull(enumClassNames[case])
            is Model.ByteArray,
            is Model.RawResponse,
            is Model.Collection,
            is Model.Dictionary,
            is Model.Date,
            is Model.DateTime,
            is Model.DiscriminatedObject,
            is Model.FreeFormJson,
            is Model.Object,
            is Model.Primitive,
            is Model.Reference,
            is Model.AnyOf,
            is Model.OneOf,
            is Model.Uuid -> case.model.toTypeName(config)
        }
        if (!emittedTypes.add(caseTypeName)) continue

        val functionBuilder = FunSpec.builder(functionName)
            .addParameter(paramName, caseTypeName)
            .addExperimentalUuidOptInIfNeeded(caseTypeName)
            .returns(childClassName)
        val encodedArg = when (val caseModel = case.model) {
            is Model.Enum -> {
                val enumClassName = requireNotNull(enumClassNames[case])
                functionBuilder.addStatement(
                    "val encoded = %L",
                    caseModel.toPathParamValueExpression(paramName, enumClassName),
                )
                "encoded"
            }

            else -> if (caseTypeName == STRING) paramName else "$paramName.toString()"
        }
        functionBuilder.addStatement(
            "return %T(%L)",
            childClassName,
            currentAccumulatedParams.constructorArgs(listOf(CodeBlock.of("%L", encodedArg))),
        )
        addFunction(functionBuilder.build())
    }
}

private fun PathSegment.OverloadedParameter.enumClassNames(
    parentClassName: ClassName,
    config: RenderConfig,
): Map<Model.Union.Case, ClassName> {
    val enumCases = cases.filter { it.model is Model.Enum }
    val baseName = name.toPascalCase()
    return when {
        enumCases.isEmpty() -> emptyMap()
        enumCases.size == 1 -> mapOf(enumCases.single() to parentClassName.nestedClass(baseName))
        else -> enumCases.associateWith { case ->
            val enumModel = case.model as Model.Enum
            parentClassName.nestedClass(enumModel.context.toClassName(config).simpleName)
        }
    }
}

/**
 * The request and the handling of its response. The request sends the `Accept` of the media types its method reads
 * ([acceptedContentTypes]): those of the method of the response media type [contentType], or every success media
 * type of an unsplit operation, followed by any additional error representations.
 */
internal fun Route.buildOperationBody(
    config: RenderConfig,
    method: HttpMethod,
    methodClassName: ClassName,
    arguments: OperationArguments,
    includeBody: Boolean = true,
    selectedBody: Route.Body? = body?.defaultOrNull(),
    bodyExpr: CodeBlock? = null,
    contentType: ContentType? = null,
): CodeBlock {
    val accept = returns.acceptedContentTypes(contentType)
    return if (returns.needsSealedInterface()) {
        if (contentType != null && returns.contentTypeStrategy() is ContentTypeStrategy.SeparateMethods) {
            buildMultiContentTypeSealedOperationBody(
                config = config,
                method = method,
                methodClassName = methodClassName,
                contentType = contentType,
                accept = accept,
                includeBody = includeBody,
                selectedBody = selectedBody,
                bodyExpr = bodyExpr,
                arguments = arguments,
            )
        } else {
            buildSealedOperationBody(
                config,
                method,
                methodClassName,
                includeBody,
                selectedBody,
                bodyExpr,
                accept,
                arguments,
            )
        }
    } else {
        buildDirectOperationBody(
            config,
            method,
            includeBody,
            selectedBody,
            bodyExpr,
            contentType,
            accept,
            arguments,
        )
    }
}

private data class OperationRequestInvocationContext(
    val httpMethodName: String,
    /** Set as the request's method when [httpMethodName] is the generic `request`. */
    val methodOverride: CodeBlock?,
    val pathLiteral: CodeBlock,
    val setEncodedPath: Boolean,
    val needsRequestConfig: Boolean,
    val bodyMayBeNull: Boolean,
    /** The `HttpClient` property of the operation class ([ClientStateName]). */
    val client: String,
)

private enum class OperationRequestInvocationStyle {
    ResponseBinding,
    StatementOnly,
}

private fun Route.operationRequestInvocationContext(
    config: RenderConfig,
    method: HttpMethod,
    includeBody: Boolean,
    selectedBody: Route.Body?,
    accept: List<ContentType>,
    arguments: OperationArguments,
): OperationRequestInvocationContext =
    OperationRequestInvocationContext(
        client = ClientStateName,
        httpMethodName = method.requestFunctionName(),
        methodOverride = method.requestMethodOverride(),
        pathLiteral = if (servers.isEmpty()) pathLiteral(config) else CodeBlock.of("__operationUrl(%L)", pathLiteral(config)),
        setEncodedPath = servers.isEmpty() && documentPath.removePrefix("/").substringBefore('/').contains(':'),
        needsRequestConfig = hasRequestConfig(includeBody) || accept.isNotEmpty() ||
            method.requestMethodOverride() != null,
        bodyMayBeNull = includeBody && when (selectedBody) {
            is Route.Body.OverloadedBody -> false
            is Route.Body.FormUrlEncoded,
            is Route.Body.Multipart.Ref,
            is Route.Body.Multipart.Value,
            is Route.Body.SetBody,
            is Route.Body.CallerSet,
            null -> body?.required != true
        },
    )

@Suppress("LongParameterList")
private fun CodeBlock.Builder.addRequestInvocation(
    route: Route,
    request: OperationRequestInvocationContext,
    style: OperationRequestInvocationStyle,
    config: RenderConfig,
    includeBody: Boolean,
    selectedBody: Route.Body?,
    bodyExpr: CodeBlock?,
    accept: List<ContentType>,
    arguments: OperationArguments,
) {
    if (!request.needsRequestConfig && !request.setEncodedPath) {
        when (style) {
            OperationRequestInvocationStyle.ResponseBinding ->
                addStatement("val response = %L.%L(%L)", request.client, request.httpMethodName, request.pathLiteral)

            OperationRequestInvocationStyle.StatementOnly ->
                addStatement("%L.%L(%L)", request.client, request.httpMethodName, request.pathLiteral)
        }
        return
    }

    val pathArgument = if (request.setEncodedPath) CodeBlock.of("") else CodeBlock.of("(%L)", request.pathLiteral)
    if (request.setEncodedPath) addStatement("val %N = %L", arguments.operationPathLocal, request.pathLiteral)
    when (style) {
        OperationRequestInvocationStyle.ResponseBinding ->
            beginControlFlow("val response = %L.%L%L", request.client, request.httpMethodName, pathArgument)

        OperationRequestInvocationStyle.StatementOnly ->
            beginControlFlow("%L.%L%L", request.client, request.httpMethodName, pathArgument)
    }

    if (request.setEncodedPath) addStatement("this.url.%M = %N", MemberName("io.ktor.http", "encodedPath"), arguments.operationPathLocal)
    // Through `this`: an operation parameter named `method` is a closer name than the request builder's.
    request.methodOverride?.let { addStatement("this.method = %L", it) }

    route.addRequestConfigCode(
        config = config,
        code = this,
        includeBody = includeBody,
        selectedBody = selectedBody,
        bodyMayBeNull = request.bodyMayBeNull,
        bodyExpr = bodyExpr,
        accept = accept,
        arguments = arguments,
    )

    endControlFlow()
}

private fun Route.buildSealedOperationBody(
    config: RenderConfig,
    method: HttpMethod,
    methodClassName: ClassName,
    includeBody: Boolean,
    selectedBody: Route.Body?,
    bodyExpr: CodeBlock?,
    accept: List<ContentType>,
    arguments: OperationArguments,
): CodeBlock {
    val code = CodeBlock.builder()
    val request = operationRequestInvocationContext(config, method, includeBody, selectedBody, accept, arguments)

    code.addRequestInvocation(
        route = this,
        request = request,
        style = OperationRequestInvocationStyle.ResponseBinding,
        config = config,
        includeBody = includeBody,
        selectedBody = selectedBody,
        bodyExpr = bodyExpr,
        accept = accept,
        arguments = arguments,
    )

    code.beginControlFlow("return when (response.status.value)")
    addSealedResponseStatusCases(code, methodClassName)
    addSealedResponseRangeCases(code, methodClassName)
    addSealedResponseDefaultCase(code, methodClassName)
    code.endControlFlow()
    return code.build()
}

@Suppress("LongMethod")
private fun Route.buildMultiContentTypeSealedOperationBody(
    config: RenderConfig,
    method: HttpMethod,
    methodClassName: ClassName,
    contentType: ContentType,
    accept: List<ContentType>,
    includeBody: Boolean,
    selectedBody: Route.Body?,
    bodyExpr: CodeBlock?,
    arguments: OperationArguments,
): CodeBlock {
    val code = CodeBlock.builder()
    val request = operationRequestInvocationContext(config, method, includeBody, selectedBody, accept, arguments)

    code.addRequestInvocation(
        route = this,
        request = request,
        style = OperationRequestInvocationStyle.ResponseBinding,
        config = config,
        includeBody = includeBody,
        selectedBody = selectedBody,
        bodyExpr = bodyExpr,
        accept = accept,
        arguments = arguments,
    )

    code.beginControlFlow("return when (response.status.value)")
    addMultiContentTypeSealedResponseStatusCases(code, methodClassName, contentType)
    addMultiContentTypeSealedResponseRangeCases(code, methodClassName, contentType)
    addMultiContentTypeSealedResponseDefaultCase(code, methodClassName, contentType)
    code.endControlFlow()
    return code.build()
}

/**
 * Body for an operation with at most one declared response, which returns its payload directly. Like the
 * sealed path's `else -> throw ResponseException(...)`, a status other than the single declared one throws
 * before the body is decoded, independent of the client's `expectSuccess`. A lone `default` matches every
 * status, so it needs no check.
 */
private fun Route.buildDirectOperationBody(
    config: RenderConfig,
    method: HttpMethod,
    includeBody: Boolean,
    selectedBody: Route.Body?,
    bodyExpr: CodeBlock?,
    contentType: ContentType?,
    accept: List<ContentType>,
    arguments: OperationArguments,
): CodeBlock {
    val code = CodeBlock.builder()
    val model = returns.singlePreferredModelOrNull()
    val returnsBody = model != null && model !is Model.Primitive.Unit
    val declaredStatus = returns.responses.keys.singleOrNull()
    val request = operationRequestInvocationContext(config, method, includeBody, selectedBody, accept, arguments)

    code.addRequestInvocation(
        route = this,
        request = request,
        style = if (returnsBody || declaredStatus != null) {
            OperationRequestInvocationStyle.ResponseBinding
        } else {
            OperationRequestInvocationStyle.StatementOnly
        },
        config = config,
        includeBody = includeBody,
        selectedBody = selectedBody,
        bodyExpr = bodyExpr,
        accept = accept,
        arguments = arguments,
    )

    if (declaredStatus != null) {
        code.addStatement(
            "if (response.status.value != %L) throw %T(response, %S)",
            declaredStatus.value,
            ResponseExceptionType,
            "",
        )
    }

    if (returnsBody) {
        code.addStatement(
            "return %L",
            responseBody(
                model = returns.singlePreferredModelOrNull(contentType),
                contentType = contentType ?: returns.singlePreferredContentTypeOrNull(),
                declared = (returns.responses.values.firstOrNull() ?: returns.responseRanges.values.firstOrNull() ?: returns.default)
                    ?.stringMediaTypes(contentType?.let { returns.methodSuccessContentTypes(it) }),
            ),
        )
    }

    return code.build()
}

private fun Route.addSealedResponseStatusCases(code: CodeBlock.Builder, methodClassName: ClassName) {
    val responseClassName = methodClassName.nestedClass("Response")
    for ([statusCode, returnTypeEntry] in returns.responses.entries.sortedBy { it.key.value }) {
        val perMediaType = returnTypeEntry.takeIf { !statusCode.isSuccessStatusCode() }
            ?.let { classifyErrorStatus(statusCode, it) as? ErrorCaseStrategy.MultipleContentTypes }
        if (perMediaType != null) {
            code.add(buildMultiCTErrorDispatch(responseClassName, statusCode, perMediaType.cases))
            continue
        }
        val caseName = statusCode.toCaseName()
        val caseClassName = responseClassName.nestedClass(caseName)
        val model = returnTypeEntry.preferredModel()
        code.addStatement(
            "%L -> %L",
            statusCode.value,
            buildResponseCaseExpression(
                caseClassName,
                model,
                returnTypeEntry.preferredContentType(),
                // As the case is declared ([buildSealedResponseCaseTypeSpec]): with several media types it holds the body.
                caseIsBody = model?.isInlineResponseCase() == true && returnTypeEntry.types.size == 1,
                declared = returnTypeEntry.stringMediaTypes(),
            ),
        )
    }
}

private fun Route.addSealedResponseRangeCases(code: CodeBlock.Builder, methodClassName: ClassName) {
    val responseClassName = methodClassName.nestedClass("Response")
    for ([range, returnType] in returns.responseRanges) {
        val status = ResponseStatus.Range(range, returnType)
        if (!status.isSuccessStatusCode && returnType.hasCasePerMediaType()) {
            code.add(buildMultiCTRangeErrorDispatch(responseClassName, status, returnType.mediaTypeCases()))
            continue
        }
        val caseClassName = responseClassName.nestedClass(status.caseName)
        code.addStatement(
            "in %L -> %L",
            requireNotNull(status.matchingRange),
            buildRangeResponseCaseExpression(
                caseClassName,
                status.caseName,
                status,
                returnType.preferredModel(),
                returnType.preferredContentType(),
                declared = returnType.stringMediaTypes(),
            ),
        )
    }
}

private fun Route.addSealedResponseDefaultCase(code: CodeBlock.Builder, methodClassName: ClassName) {
    val responseClassName = methodClassName.nestedClass("Response")
    if (returns.default?.hasCasePerMediaType() == true) {
        code.add(buildMultiCTDefaultDispatch(responseClassName, returns.default!!.mediaTypeCases()))
    } else if (returns.default != null) {
        val defaultClassName = responseClassName.nestedClass("Default")
        val defaultModel = returns.default!!.preferredModel()
        if (defaultModel != null && defaultModel !is Model.Primitive.Unit) {
            code.addStatement(
                "else -> %T(response.status, %L)",
                defaultClassName,
                responseBody(defaultModel, returns.default!!.preferredContentType(), returns.default!!.stringMediaTypes()),
            )
        } else {
            code.addStatement("else -> %T(response.status)", defaultClassName)
        }
    } else {
        code.addStatement(
            "else -> throw %T(response, %S)",
            ResponseExceptionType,
            "",
        )
    }
}

private fun Route.addMultiContentTypeSealedResponseStatusCases(
    code: CodeBlock.Builder,
    methodClassName: ClassName,
    contentType: ContentType,
) {
    val responseClassName = methodClassName.nestedClass(returns.responseTypeName(contentType))
    for ([statusCode, returnTypeEntry] in returns.responses.entries.sortedBy { it.key.value }) {
        if (statusCode.isSuccessStatusCode()) {
            val model = returnTypeEntry.sharedResponseBody(returnTypeEntry.modelForMediaType(contentType))
            if (model == null) {
                if (returnTypeEntry.types.isEmpty()) {
                    code.addStatement(
                        "%L -> %T",
                        statusCode.value,
                        methodClassName.nestedClass(statusCode.toCaseName()),
                    )
                } else if (returns.responseRanges.isNotEmpty()) {
                    code.addStatement(
                        "%L -> throw %T(response, %S)",
                        statusCode.value,
                        ResponseExceptionType,
                        "",
                    )
                }
                continue
            }
            val caseClassName = responseClassName.nestedClass(statusCode.toCaseName())
            if (model is Model.Primitive.Unit) {
                code.addStatement("%L -> %T", statusCode.value, caseClassName)
            } else if (model.isInlineResponseCase()) {
                code.addStatement("%L -> response.%M<%T>()", statusCode.value, BodyMember, caseClassName)
            } else {
                code.addStatement(
                    "%L -> %T(%L)",
                    statusCode.value,
                    caseClassName,
                    responseBody(model, contentType, returnTypeEntry.stringMediaTypes(returns.methodSuccessContentTypes(contentType))),
                )
            }
            continue
        }

        when (val errorStrategy = classifyErrorStatus(statusCode, returnTypeEntry)) {
            ErrorCaseStrategy.NoContent -> code.addStatement(
                "%L -> %T",
                statusCode.value,
                methodClassName.nestedClass(statusCode.toCaseName()),
            )

            is ErrorCaseStrategy.SingleContentType -> {
                val caseClassName = methodClassName.nestedClass(statusCode.toCaseName())
                code.addStatement(
                    "%L -> %L",
                    statusCode.value,
                    buildResponseCaseExpression(
                        caseClassName,
                        errorStrategy.model,
                        errorStrategy.contentType,
                        declared = returnTypeEntry.stringMediaTypes(),
                    ),
                )
            }

            is ErrorCaseStrategy.MultipleContentTypes -> {
                code.add(buildMultiCTErrorDispatch(methodClassName, statusCode, errorStrategy.cases))
            }
        }
    }
}

private fun Route.addMultiContentTypeSealedResponseRangeCases(
    code: CodeBlock.Builder,
    methodClassName: ClassName,
    contentType: ContentType,
) {
    val responseClassName = methodClassName.nestedClass(returns.responseTypeName(contentType))
    for ([range, returnType] in returns.responseRanges) {
        val status = ResponseStatus.Range(range, returnType)
        val matchingRange = requireNotNull(status.matchingRange)
        if (status.isSuccessStatusCode) {
            if (returnType.types.isEmpty()) {
                val caseClassName = methodClassName.nestedClass(status.caseName)
                code.addStatement(
                    "in %L -> %L",
                    matchingRange,
                    buildRangeResponseCaseExpression(caseClassName, status.caseName, status, null, null),
                )
            } else {
                val caseClassName = responseClassName.nestedClass(status.caseName)
                code.addStatement(
                    "in %L -> %L",
                    matchingRange,
                    buildRangeResponseCaseExpression(
                        caseClassName,
                        status.caseName,
                        status,
                        returnType.modelForContentType(contentType),
                        contentType,
                        declared = returnType.stringMediaTypes(returns.methodSuccessContentTypes(contentType)),
                    ),
                )
            }
            continue
        }

        val cases = returnType.mediaTypeCases()
        when {
            cases.size > 1 -> code.add(buildMultiCTRangeErrorDispatch(methodClassName, status, cases))

            else -> code.addStatement(
                "in %L -> %L",
                matchingRange,
                buildRangeResponseCaseExpression(
                    methodClassName.nestedClass(status.caseName),
                    status.caseName,
                    status,
                    returnType.preferredModel(),
                    returnType.preferredContentType(),
                    declared = returnType.stringMediaTypes(),
                ),
            )
        }
    }
}

/**
 * Reads a response of a range of statuses that is no success range into the case of its `Content-Type`
 * ([MediaTypeCase]), declared in [ownerClassName].
 */
private fun buildMultiCTRangeErrorDispatch(
    ownerClassName: ClassName,
    status: ResponseStatus.Range,
    cases: List<MediaTypeCase>,
): CodeBlock = buildMediaTypeCaseDispatch(CodeBlock.of("in %L", requireNotNull(status.matchingRange)), cases) { case, mediaType ->
    val caseName = case.caseName(status.caseName)
    buildRangeResponseCaseExpression(ownerClassName.nestedClass(caseName), caseName, status, case.model, mediaType)
}

/**
 * Reads a response of a status that is no success status into the case of its `Content-Type` ([MediaTypeCase]),
 * declared in [ownerClassName]: the class of the operation, or its one sealed `Response`.
 */
private fun buildMultiCTErrorDispatch(
    ownerClassName: ClassName,
    statusCode: HttpStatusCode,
    cases: List<MediaTypeCase>,
): CodeBlock = buildMediaTypeCaseDispatch(CodeBlock.of("%L", statusCode.value), cases) { case, mediaType ->
    buildResponseCaseExpression(ownerClassName.nestedClass(case.caseName(statusCode.toCaseName())), case.model, mediaType)
}

/** Reads a response of a status no other response declares into the case of `default` of its `Content-Type`. */
private fun buildMultiCTDefaultDispatch(ownerClassName: ClassName, cases: List<MediaTypeCase>): CodeBlock =
    buildMediaTypeCaseDispatch(CodeBlock.of("else"), cases) { case, mediaType ->
        val caseClassName = ownerClassName.nestedClass(case.caseName(DefaultCaseName))
        if (case.model is Model.Primitive.Unit) CodeBlock.of("%T(response.status)", caseClassName)
        else CodeBlock.of("%T(response.status, %L)", caseClassName, responseBody(case.model, mediaType))
    }

/**
 * The branch [condition] of the `when` over the status of a response whose media types are several [cases]: the case
 * of the media type the `Content-Type` of the response matches, built by [caseExpression] as that media type is read
 * (a string as a JSON string under a JSON media type, as the text otherwise), a media type before a range. A response
 * of any other `Content-Type`, or of none, is read as the case of `application/json`, or else the first.
 */
private fun buildMediaTypeCaseDispatch(
    condition: CodeBlock,
    cases: List<MediaTypeCase>,
    caseExpression: (case: MediaTypeCase, mediaType: ContentType) -> CodeBlock,
): CodeBlock {
    val code = CodeBlock.builder()
    code.add("%L -> run {\n", condition)
    code.indent()
    code.addStatement("val ct = response.%M()", ContentTypeFunMember)
    code.beginControlFlow("when")
    for ([mediaType, case] in cases.byMediaType()) {
        if (mediaType.isSuffixRange()) code.addStatement("ct != null && %L -> %L", mediaType.matchesConcreteType("ct"), caseExpression(case, mediaType))
        else code.addStatement("ct?.match(%L) == true -> %L", mediaType.toResponseMatchCodeBlock(), caseExpression(case, mediaType))
    }
    val preferred = cases.preferred()
    val preferredMediaType = preferred.mediaTypes.firstOrNull { it.match(ContentType.Application.Json) } ?: preferred.contentType
    code.addStatement("else -> %L", caseExpression(preferred, preferredMediaType))
    code.endControlFlow()
    code.unindent()
    code.add("}\n")
    return code.build()
}

private fun Route.addMultiContentTypeSealedResponseDefaultCase(
    code: CodeBlock.Builder,
    methodClassName: ClassName,
    contentType: ContentType,
) {
    if (returns.default?.hasCasePerMediaType() == true) {
        code.add(buildMultiCTDefaultDispatch(methodClassName, returns.default!!.mediaTypeCases()))
    } else if (returns.default != null) {
        val defaultClassName = methodClassName.nestedClass("Default")
        val defaultModel = returns.default!!.modelForMediaType(contentType) ?: returns.default!!.preferredModel()
        val defaultContentType =
            if (returns.default!!.modelForMediaType(contentType) != null) contentType
            else returns.default!!.preferredContentType()
        if (defaultModel != null && defaultModel !is Model.Primitive.Unit) {
            code.addStatement(
                "else -> %T(response.status, %L)",
                defaultClassName,
                responseBody(defaultModel, defaultContentType),
            )
        } else {
            code.addStatement("else -> %T(response.status)", defaultClassName)
        }
    } else {
        code.addStatement(
            "else -> throw %T(response, %S)",
            ResponseExceptionType,
            "",
        )
    }
}

/**
 * The case [caseClassName] of a response with the body [model]: read as the body when the case is the body itself
 * ([caseIsBody], see [isInlineResponseCase]), and built from the body it holds otherwise.
 */
private fun buildResponseCaseExpression(
    caseClassName: ClassName,
    model: Model?,
    contentType: ContentType?,
    caseIsBody: Boolean = model?.isInlineResponseCase() == true,
    declared: Collection<ContentType>? = null,
): CodeBlock =
    when {
        model == null || model is Model.Primitive.Unit -> CodeBlock.of("%T", caseClassName)
        caseIsBody ->
            CodeBlock.of("response.%M<%T>()", BodyMember, caseClassName)

        else -> CodeBlock.of("%T(%L)", caseClassName, responseBody(model, contentType, declared))
    }

@Suppress("LongParameterList")
private fun buildRangeResponseCaseExpression(
    caseClassName: ClassName,
    caseName: String,
    status: ResponseStatus.Range,
    model: Model?,
    contentType: ContentType?,
    declared: Collection<ContentType>? = null,
): CodeBlock {
    if (model == null || model is Model.Primitive.Unit) {
        return CodeBlock.of("%T(response.status)", caseClassName)
    }

    val body = if (model.isRouteInlineModel() && model !is Model.Collection) {
        CodeBlock.of("response.%M<%T>()", BodyMember, caseClassName.nestedClass(RangeBodyTypeName))
    } else {
        responseBody(model, contentType, declared)
    }
    val range = requireNotNull(status.matchingRange)
    val noContentChecks = listOf(204, 304).filter(range::contains)
    if (noContentChecks.isEmpty()) {
        return CodeBlock.of("%T(response.status, %L)", caseClassName, body)
    }

    val noContentCondition = noContentChecks.joinToString(" || ") { "response.status.value == $it" }
    return CodeBlock.of(
        "if (%L) %T(response.status, null) else %T(response.status, %L)",
        noContentCondition,
        caseClassName,
        caseClassName,
        body,
    )
}

private fun Route.hasRequestConfig(includeBody: Boolean): Boolean {
    val nonPathParams = parameters.filter { it.input != Parameter.Input.Path }
    return nonPathParams.isNotEmpty() || (body != null && includeBody)
}

@Suppress("CanBeNonNullable")
private fun Route.addRequestConfigCode(
    config: RenderConfig,
    code: CodeBlock.Builder,
    includeBody: Boolean = true,
    selectedBody: Route.Body? = body?.defaultOrNull(),
    bodyMayBeNull: Boolean = includeBody && body?.required != true,
    bodyExpr: CodeBlock? = null,
    accept: List<ContentType> = emptyList(),
    arguments: OperationArguments,
) {
    val nonPathParams = parameters.filter { it.input != Parameter.Input.Path }

    // ContentNegotiation would otherwise append the media types of all registered converters.
    if (accept.isNotEmpty()) code.addStatement("this.%M(%T.Any)", ExcludeMember, ContentTypeType)

    for (contentType in accept) {
        code.addStatement("%M(%T.Accept, %L)", HeaderMember, HttpHeadersType, contentType.toContentTypeCodeBlock())
    }

    val queryNames = mutableSetOf<String>()
    for (param in nonPathParams.filter { it.input == Parameter.Input.Query }) {
        val target = if (queryNames.add(param.name.lowercase())) PairTarget.Query else PairTarget.CaseDistinctQuery
        code.addParameterPairsCode(config, target, param, arguments.parameter(param))
    }

    for (param in nonPathParams.filter { it.input == Parameter.Input.Header && it.isSupported }) {
        code.addHeaderCode(
            config = config,
            headerMember = HeaderMember,
            name = param.name,
            expr = arguments.parameter(param),
            model = param.type.publicInputModelOrSelf(),
            mayBeNull = param.mayBeNull,
            explode = param.explode,
        )
    }

    for (param in nonPathParams.filter { it.input == Parameter.Input.Cookie }) {
        code.addParameterPairsCode(config, PairTarget.Cookie, param, arguments.parameter(param))
    }

    if (includeBody && selectedBody != null) {
        addBodyCode(
            config = config,
            code = code,
            body = selectedBody,
            bodyMayBeNull = bodyMayBeNull,
            bodyExpr = bodyExpr,
            callerContentType = callerContentTypeArgumentOrNull(selectedBody, arguments),
            sentContentType = body?.variants()?.firstOrNull { it.body === selectedBody }?.sentContentType,
            callerBlock = if (selectedBody is Route.Body.CallerSet) arguments.block else null,
            arguments = arguments,
        )
    }
}

/**
 * Appends the query parameter or cookie [param] by its `style` and `explode` ([addPairsCode]). A parameter with
 * `content` is a scalar sent as is, and a parameter without a supported serialization is reported by
 * `GenerationDiagnostics` instead of sent.
 */
private fun CodeBlock.Builder.addParameterPairsCode(
    config: RenderConfig,
    target: PairTarget,
    param: Route.Input,
    argument: String,
) {
    if (!param.isSupported) return
    addPairsCode(
        config = config,
        target = target,
        name = param.name,
        expr = argument,
        model = param.type.publicInputModelOrSelf(),
        mayBeNull = param.mayBeNull,
        style = param.formStyle ?: Route.Body.FormStyle.FormExploded,
    )
}

/** Whether the argument of this parameter can be `null`: it is optional, or its schema admits `null`. */
private val Route.Input.mayBeNull: Boolean
    get() = !isRequired || type.isNullable || type.publicInputModelOrSelf().isNullable

/**
 * Emits a KotlinPoet [CodeBlock] for the given [ContentType], parameters included: a declared
 * `application/json; charset=utf-8` is `ContentType.Application.Json.withParameter("charset", "utf-8")`.
 *
 * Well-known Ktor named constants are preferred so the generated code is idiomatic.
 * Unknown types fall back to the `ContentType(contentType, subtype)` constructor.
 */
internal fun ContentType.toContentTypeCodeBlock(): CodeBlock {
    val code = CodeBlock.builder().add(withoutParameters().toMediaTypeCodeBlock())
    for (parameter in parameters) {
        code.add(".withParameter(%S, %S)", parameter.name, parameter.value)
    }
    return code.build()
}

/**
 * Emits the `ct?.match(…)` pattern a response declared as this [ContentType] is recognised by: its media type without
 * parameters. Ktor's `match` requires every parameter of the pattern on the response's `Content-Type`, and a server
 * that declares `application/json; charset=utf-8` may still send a bare `application/json` (or another charset, which
 * Ktor decodes); the variants a dispatch tells apart already differ in their media type.
 */
internal fun ContentType.matchesConcreteType(name: String): CodeBlock =
    if (isSuffixRange()) CodeBlock.of(
        "%N.match(%L) && %N.contentSubtype.endsWith(%S, ignoreCase = true) && '*' !in %N.contentSubtype",
        name, ContentType(contentType, "*").toContentTypeCodeBlock(), name, contentSubtype.drop(1), name,
    ) else CodeBlock.of("%N.match(%L)", name, withoutParameters().toContentTypeCodeBlock())

private fun ContentType.toResponseMatchCodeBlock(): CodeBlock = withoutParameters().toContentTypeCodeBlock()

@Suppress("CyclomaticComplexMethod")
private fun ContentType.toMediaTypeCodeBlock(): CodeBlock {
    // Map to well-known Ktor ContentType named constants where possible.
    val namedSuffix: String? = when (this) {
        ContentType.Application.Json -> "Application.Json"
        ContentType.Application.OctetStream -> "Application.OctetStream"
        ContentType.Application.Xml -> "Application.Xml"
        ContentType.Application.FormUrlEncoded -> "Application.FormUrlEncoded"
        ContentType.Application.Pdf -> "Application.Pdf"
        ContentType.Application.Zip -> "Application.Zip"
        ContentType.Text.Plain -> "Text.Plain"
        ContentType.Text.Html -> "Text.Html"
        ContentType.Text.Xml -> "Text.Xml"
        ContentType.Text.CSS -> "Text.CSS"
        ContentType.Text.JavaScript -> "Text.JavaScript"
        ContentType.Image.PNG -> "Image.PNG"
        ContentType.Image.JPEG -> "Image.JPEG"
        ContentType.Image.GIF -> "Image.GIF"
        ContentType.Image.SVG -> "Image.SVG"
        else -> null
    }
    return if (namedSuffix != null) {
        CodeBlock.of("%T.$namedSuffix", ContentTypeType)
    } else {
        CodeBlock.of("%T(%S, %S)", ContentTypeType, contentType, contentSubtype)
    }
}

private fun addBodyCode(
    config: RenderConfig,
    code: CodeBlock.Builder,
    body: Route.Body,
    bodyMayBeNull: Boolean,
    bodyExpr: CodeBlock? = null,
    callerContentType: CallerContentTypeArgument? = null,
    sentContentType: ContentType? = null,
    callerBlock: String? = null,
    arguments: OperationArguments,
) {
    when (body) {
        is Route.Body.CallerSet -> code.addCallerSetBodyCode(
            body,
            callerContentType,
            requireNotNull(callerBlock) { "A caller-set body is built in a block." },
        )

        is Route.Body.SetBody -> {
            val contentType = callerContentType?.let { CodeBlock.of("%N", it.name) }
                ?: body.contentType.toContentTypeCodeBlock()
            val check = callerContentType?.requireCode()
            code.addSetLikeBodyCode(contentType, arguments.body, bodyExpr, bodyMayBeNull, check) { value ->
                addStatement("%M(%L)", SetBodyMember, setBodyArgument(body.type, body.contentType, value))
            }
        }

        is Route.Body.OverloadedBody -> {
            val contentType = body.contentType.toContentTypeCodeBlock()
            code.addSetLikeBodyCode(contentType, arguments.body, bodyExpr, bodyMayBeNull, contentTypeCheck = null) { value ->
                addStatement("%M(%L)", SetBodyMember, value)
            }
        }

        is Route.Body.FormUrlEncoded -> code.addFormUrlEncodedBodyCode(
            config,
            body,
            requireNotNull(sentContentType) { "A form body is sent as the media type it is declared under." },
            arguments,
        )
        is Route.Body.Multipart.Value -> code.addMultipartValueBodyCode(config, body, arguments)
        is Route.Body.Multipart.Ref -> code.addMultipartRefBodyCode(config, body, bodyMayBeNull, arguments)
    }
}

/**
 * A [Route.Body.CallerSet] body: the caller's [block] sets the body, and after it the media type is filled in, the
 * declared one or the one the caller passes in [callerContentType], only when there is a body to describe and the
 * block gave it no media type itself (neither a `Content-Type` header nor an `OutgoingContent` that has one). A
 * request without a body gets no `Content-Type`.
 */
private fun CodeBlock.Builder.addCallerSetBodyCode(
    body: Route.Body.CallerSet,
    callerContentType: CallerContentTypeArgument?,
    block: String,
) {
    val mediaType: CodeBlock = when {
        callerContentType == null -> body.contentType.toContentTypeCodeBlock()
        else -> CodeBlock.of("%N", callerContentType.name)
    }
    when {
        callerContentType == null -> Unit
        callerContentType.nullable -> {
            beginControlFlow("if (%N != null)", callerContentType.name)
            add(callerContentType.copy(nullable = false).requireCode())
            endControlFlow()
        }

        else -> add(callerContentType.requireCode())
    }
    addStatement("%N()", block)
    val present = if (callerContentType?.nullable == true) CodeBlock.of("%N != null && ", callerContentType.name) else CodeBlock.of("")
    // `this.`: an operation parameter named `body` or `contentType` is nearer than the builder's members.
    beginControlFlow(
        "if (%Lthis.body !is %T && this.%M() == null && (this.body as? %T)?.contentType == null)",
        present,
        EmptyContentType,
        ContentTypeFunMember,
        OutgoingContentType,
    )
    addStatement("this.%M(%L)", ContentTypeFunMember, mediaType)
    endControlFlow()
}

@Suppress("CanBeNonNullable")
private fun CodeBlock.Builder.addSetLikeBodyCode(
    contentType: CodeBlock,
    bodyArgument: String,
    bodyExpr: CodeBlock?,
    bodyMayBeNull: Boolean,
    contentTypeCheck: CodeBlock?,
    setBody: CodeBlock.Builder.(value: String) -> Unit,
) {
    fun setContentType() {
        contentTypeCheck?.let(::add)
        addStatement("%M(%L)", ContentTypeFunMember, contentType)
    }
    if (bodyExpr != null) {
        setContentType()
        addStatement("%M(%L)", SetBodyMember, bodyExpr)
    } else if (!bodyMayBeNull) {
        setContentType()
        setBody(bodyArgument)
    } else {
        beginControlFlow("%L?.let", bodyArgument)
        setContentType()
        setBody("it")
        endControlFlow()
    }
}

/**
 * A form body is the `String` of `formUrlEncode`, which Ktor sends as `TextContent` labelled with the request's
 * `Content-Type`, and `text/plain` when none is set; so the media type the form is declared under is set, parameters
 * included, as for any other body.
 *
 * `formUrlEncode` serializes UTF-8 `application/x-www-form-urlencoded`: a space is `+` and every byte outside
 * `A-Z a-z 0-9 - . _ ~` is percent-encoded, so values with `&`, `=`, `+` or non-ASCII characters decode back to
 * themselves. (The URL Standard leaves `*` and encodes `~`; every decoder reads both forms alike.) A form declared in
 * another charset is not generated (`unsupportedFormCharsetOrNull`).
 *
 * Every field is serialized like a query parameter of its Encoding Object `style` and `explode` ([addPairsCode]).
 * Encoding every reserved character is also right for `allowReserved: true`, which only permits leaving them as is:
 * a form decoder reads `%2F` and `/` alike, and must not see a value's own `&` or `=` unencoded.
 */
private fun CodeBlock.Builder.addFormUrlEncodedBodyCode(
    config: RenderConfig,
    body: Route.Body.FormUrlEncoded,
    contentType: ContentType,
    arguments: OperationArguments,
) {
    addStatement("%M(%L)", ContentTypeFunMember, contentType.toContentTypeCodeBlock())
    add("%M(%T.build {\n", SetBodyMember, ParametersType)
    indent()
    for (formData in body.parameters) {
        addPairsCode(
            config = config,
            target = PairTarget.FormBody,
            name = formData.name,
            expr = arguments.field(formData.name),
            model = formData.type,
            mayBeNull = formData.type.isNullable || !formData.isRequired,
            style = body.styleOf(formData),
        )
    }
    unindent()
    add("}.%M())\n", FormUrlEncodeMember)
}

private fun CodeBlock.Builder.addMultipartValueBodyCode(
    config: RenderConfig,
    body: Route.Body.Multipart.Value,
    arguments: OperationArguments,
) {
    add("%M(%T(%M {\n", SetBodyMember, MultiPartFormDataContentType, FormDataMember)
    indent()
    for (formData in body.parameters) {
        val paramName = arguments.field(formData.name)
        val headers = formData.contentType?.let { contentType ->
            CodeBlock.of("%M(%T.ContentType, %S)", HeadersOfMember, HttpHeadersType, contentType.toString())
        }
        val nullable = formData.type.isNullable || !formData.isRequired
        if (nullable) beginControlFlow("if (%L != null)", paramName)
        val fileShape = if (arguments.withFiles) formData.fileShape(config) else null
        if (fileShape != null) {
            addFilePart(field = formData.name, expr = paramName, shape = fileShape, accepted = formData.acceptedContentTypes)
        } else if (formData.contentType?.isJsonLike() == true && formData.fileShape(config) == null) {
            val json = CodeBlock.of("%T.encodeToString(%L, %L)", JsonType, formData.type.serializerCode(config), paramName)
            appendStatement(headers, formData, json)
        } else {
            addMultipartField(config, formData, headers, formData.type, paramName)
        }
        if (nullable) endControlFlow()
    }
    unindent()
    add("}))\n")
}

private fun CodeBlock.Builder.appendStatement(
    headersExpr: CodeBlock?,
    formData: Route.Body.Multipart.FormData,
    valueExpr: CodeBlock
) {
    if (headersExpr != null) {
        addStatement("append(%S, %L, %L)", formData.name, valueExpr, headersExpr)
    } else {
        addStatement("append(%S, %L)", formData.name, valueExpr)
    }
}

private fun CodeBlock.Builder.addMultipartRefBodyCode(
    config: RenderConfig,
    body: Route.Body.Multipart.Ref,
    bodyMayBeNull: Boolean,
    arguments: OperationArguments,
) {
    val bodyArgument = arguments.body
    if (bodyMayBeNull) beginControlFlow("%L?.let", bodyArgument)
    val value = if (bodyMayBeNull) "it" else bodyArgument
    check(body.value is Model.ByteArray)
    add("%M(%T(%M {\n", SetBodyMember, MultiPartFormDataContentType, FormDataMember)
    indent()
    val nullablePart = body.value.isNullable && !bodyMayBeNull
    if (nullablePart) beginControlFlow("if (%L != null)", value)
    if (arguments.withFiles) addFilePart("file", value, MultipartFileShape.Single, emptyList())
    else addStatement("%T(%L).appendTo(this, %S)", config.filePartType, value, "file")
    if (nullablePart) endControlFlow()
    unindent()
    add("}))\n")
    if (bodyMayBeNull) endControlFlow()
}

/**
 * The constructor arguments of a child class: the client, each accumulated parameter (`%N`, so a name that is not an
 * identifier is escaped), then [extraArgs].
 */
private fun List<AccumulatedParam>.constructorArgs(extraArgs: List<CodeBlock> = emptyList()): CodeBlock =
    (listOf(CodeBlock.of("%N", ClientStateName)) + map { CodeBlock.of("%N", it.name.toStateName()) } + extraArgs).joinToCode(", ")

/** Emit repeated parts for an array. A binary value reaches Ktor as bytes; objects use their JSON serializer. */
private fun CodeBlock.Builder.addMultipartField(
    config: RenderConfig,
    field: Route.Body.Multipart.FormData,
    headers: CodeBlock?,
    model: Model,
    expr: String,
    repeatArray: Boolean = true,
) {
    when (val resolved = model.formModel(config)) {
        is Model.ByteArray if field.fileShape(config) != null -> {
            val accepted = field.acceptedContentTypes.map { it.toContentTypeCodeBlock() }
            val args = (listOf(CodeBlock.of("this"), CodeBlock.of("%S", field.name)) + accepted).joinToCode(", ")
            addStatement("%T(%L).appendTo(%L)", config.filePartType, expr, args)
        }
        is Model.Collection if repeatArray -> {
            beginControlFlow("%L.forEach", expr)
            if (resolved.inner.isNullable) beginControlFlow("if (it != null)")
            addMultipartField(config, field, headers, resolved.inner, "it", repeatArray = false)
            if (resolved.inner.isNullable) endControlFlow()
            endControlFlow()
        }
        is Model.Object if resolved.isTransparentWrapper ->
            addMultipartField(config, field, headers, resolved.properties.getValue("value").model, "$expr.value", repeatArray)
        is Model.Union if resolved.dispatch == UnionDispatch.Structural -> {
            // Inline enum cases are themselves enums. Primitive and collection cases wrap the payload in value.
            val cases = resolved.cases.zip(resolved.cases.caseSimpleNames(config)).filter { [case, _] ->
                val type = case.model.formModel(config)
                (repeatArray && type is Model.Collection) || (!type.isJsonLikeMultipartModel() && type !is Model.Primitive.Unit)
            }
            if (cases.isNotEmpty()) beginControlFlow("when (%L)", expr)
            val unionType = model.toTypeName(config).copy(nullable = false)
            for ([case, name] in cases) {
                beginControlFlow("is %T.%N ->", unionType, name)
                val inlineEnum = (case.model as? Model.Enum)?.context?.isTopLevel() == false
                addMultipartField(config, field, headers, case.model, if (inlineEnum) expr else "$expr.value", repeatArray)
                endControlFlow()
            }
            if (cases.size < resolved.cases.size) {
                if (cases.isNotEmpty()) beginControlFlow("else ->")
                appendStatement(headers, field, CodeBlock.of("%T.encodeToString<%T>(%L)", JsonType, unionType, expr))
                if (cases.isNotEmpty()) endControlFlow()
            }
            if (cases.isNotEmpty()) endControlFlow()
        }
        else -> {
            val value = if (resolved.isJsonLikeMultipartModel()) CodeBlock.of("%T.encodeToString(%L)", JsonType, expr)
                else CodeBlock.of("%L", resolved.wireValueExpr(expr))
            appendStatement(headers, field, value)
        }
    }
}

/**
 * Ktor's `ContentNegotiation` never converts `String`: it is one of its default ignored types, so `body<String>()`
 * returns the raw payload and `setBody(String)` sends it verbatim. A `type: string` body under a JSON media type is
 * a JSON string literal on the wire, so it is exchanged as a [JsonPrimitiveType] instead, which the client's own
 * JSON converter encodes and decodes.
 */
private fun Model?.isJsonStringBody(contentType: ContentType?): Boolean =
    this is Model.Primitive.String && contentType?.isJsonLike() == true

/** `setBody(…)` argument for a request body of [model] sent as [contentType]. */
internal fun setBodyArgument(model: Model?, contentType: ContentType?, value: String): CodeBlock =
    if (model.isJsonStringBody(contentType)) CodeBlock.of("%T(%L)", JsonPrimitiveType, value)
    else CodeBlock.of("%L", value)

/** The `body()` call, without receiver, decoding a response of [model] received as [contentType]. */
private fun bodyCall(model: Model?, contentType: ContentType?): CodeBlock {
    if (model == null || !model.isJsonStringBody(contentType)) return CodeBlock.of("%M()", BodyMember)
    val nullCase = if (model.isNullable) CodeBlock.of("if (it is %T) null else ", JsonNullType) else CodeBlock.of("")
    return CodeBlock.of(
        "%M<%T>().let { %Lif (it.isString) it.content else throw %T(\"Illegal input: expected a JSON string but was \$it\") }",
        BodyMember,
        JsonPrimitiveType,
        nullCase,
        JsonConvertExceptionType,
    )
}

/**
 * Decodes a response of [model] declared as [contentType]. A string that may arrive as JSON and as something else is
 * a JSON string when the server sends a JSON `Content-Type` and raw text otherwise, so the generated code decides on
 * the `Content-Type` of the response, with the same JSON check as [isJsonLike]: a string declared under a media type
 * range that admits JSON (any media type, any `application` subtype), or under several media types that the method
 * reads as one ([declared], see [stringMediaTypes]), JSON among them. Other models go through `ContentNegotiation`,
 * which already decides on that `Content-Type`.
 */
private fun responseBody(model: Model?, contentType: ContentType?, declared: Collection<ContentType>? = null): CodeBlock {
    // The response itself, as the call produced it: the body is not read, so the caller chooses how to.
    if (model is Model.RawResponse) return CodeBlock.of("response")
    val mediaTypes = declared?.takeIf { it.isNotEmpty() } ?: listOfNotNull(contentType)
    val decoded = decodedResponseBody(model, contentType, mediaTypes)
    if (mediaTypes.none { it.isSuffixRange() }) return decoded
    val matches = mediaTypes.map { it.matchesConcreteType("it") }.joinToCode(" || ")
    return CodeBlock.of(
        "if (response.%M()?.let { %L } == true) %L else throw %T(response, %S)",
        ContentTypeFunMember, matches, decoded, ResponseExceptionType, "Expected response Content-Type matching ${mediaTypes.joinToString()}",
    )
}

private fun decodedResponseBody(model: Model?, contentType: ContentType?, mediaTypes: Collection<ContentType>): CodeBlock {
    val mayBeJson = mediaTypes.any { it.isJsonLike() || (it.isWildcard() && it.admitsJson()) }
    val mayBeOther = mediaTypes.any { !it.isJsonLike() }
    if (model !is Model.Primitive.String || !mayBeJson || !mayBeOther) {
        return CodeBlock.of("response.%L", bodyCall(model, contentType))
    }
    return CodeBlock.of(
        "if (response.%M()?.let { it.match(%T.Application.Json) || it.contentSubtype.endsWith(%S, ignoreCase = true) } == true) response.%L else response.%L",
        ContentTypeFunMember,
        ContentTypeType,
        "+json",
        bodyCall(model, ContentType.Application.Json),
        bodyCall(model, ContentType.Text.Plain),
    )
}

/**
 * The media types under which this response declares a string, which one method reads: all of them, or those among
 * [accepted] for the method of some response media types. A status of an operation is one case whatever its media
 * type, so a string is read by the `Content-Type` it arrives with ([responseBody]).
 */
private fun Route.ReturnType.stringMediaTypes(accepted: List<ContentType>? = null): List<ContentType> =
    types.filter { [mediaType, model] ->
        (model is Model.Primitive.String || types.keys.any { it.isSuffixRange() }) &&
            (accepted == null || accepted.any { it.withoutParameters().match(mediaType.withoutParameters()) && mediaType.withoutParameters().match(it.withoutParameters()) })
    }.keys.toList()

private fun Model.isJsonLikeMultipartModel(): Boolean = when (this) {
    is Model.ByteArray,
    is Model.RawResponse,
    is Model.Date,
    is Model.DateTime,
    is Model.Enum,
    is Model.Primitive,
    is Model.Uuid -> false

    is Model.Collection,
    is Model.Dictionary,
    is Model.DiscriminatedObject,
    is Model.FreeFormJson,
    is Model.Object,
    is Model.Reference,
    is Model.Union -> true
}

private fun Model.Enum.toPathParamValueExpression(
    paramName: String,
    enumClassName: ClassName,
): CodeBlock {
    val code = CodeBlock.builder()
    code.add("when (%L) {\n", paramName)
    code.indent()
    val entryNames = entryNames()
    for (value in values.distinctBy { it.jsonText() }) {
        val rawValue = value.wireValue()
        code.add("%T.%L -> %S\n", enumClassName, entryNames.nameOf(value), rawValue)
    }
    code.unindent()
    code.add("}")
    return code.build()
}

/**
 * Returns the expression that produces the wire string for a named parameter.
 * For enums with a `value` property, appends `.value`. Otherwise falls back to `toString()`.
 */
private fun Model.wireValueExpr(paramName: String): String =
    when {
        this is Model.Enum -> wireTextExpr(paramName)
        this is Model.Date || this is Model.DateTime || this is Model.Uuid -> "$paramName.toString()"
        else -> paramName
    }
