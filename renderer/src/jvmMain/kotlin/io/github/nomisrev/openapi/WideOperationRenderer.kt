package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ANY
import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.DOUBLE
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.LONG
import com.squareup.kotlinpoet.LambdaTypeName
import com.squareup.kotlinpoet.MUTABLE_MAP
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.UNIT

/** Apply the budget to the final signatures, after body and response overloads and defaults are known. */
internal fun TypeSpec.Builder.adaptWideOperations(
    config: RenderConfig,
    owner: ClassName,
    reservedNames: () -> Set<String>,
) {
    val limit = config.maxOperationJvmSlots ?: if (KmpTarget.JVM in config.targets) 255 else return
    val overloads = funSpecs.filter { KModifier.SUSPEND in it.modifiers }.groupBy { it.name }
    val taken = typeSpecs.mapNotNullTo(mutableSetOf()) { it.name }
    taken += owner.simpleName
    for (index in funSpecs.indices) {
        val function = funSpecs[index]
        if (KModifier.SUSPEND !in function.modifiers || !function.exceedsSlotBudget(config, limit)) continue
        val stem = if (function.name == "invoke") "Request" else function.name.toPascalCase() + "Request"
        val request = owner.nestedClass(freeNestedName(stem, taken + reservedNames()))
        taken += request.simpleName
        addType(operationRequest(request, function.parameters, config))
        val siblings = overloads.getValue(function.name)
        val allowsEmptyCall = function.parameters.all { it.defaultValue != null } &&
            siblings.none { it !== function && it.parameters.all { p -> p.defaultValue != null } }
        funSpecs[index] = function.withRequest(request, overloaded = siblings.size > 1, allowsEmptyCall)
    }
}

private fun FunSpec.exceedsSlotBudget(config: RenderConfig, limit: Int): Boolean {
    val count = parameters.size
    // Instance receiver and suspend continuation. The static helper takes the receiver explicitly,
    // a mask per 32 value parameters and one marker.
    val fixed = 2 + if (parameters.any { it.defaultValue != null }) (count + 31) / 32 + 1 else 0
    if (count + fixed > limit) return true
    if (count * 2 + fixed <= limit) return false
    val aliases = config.namedModels.values.filterIsInstance<Model.Object>()
        .filter { it.isTransparentWrapper && it.hasWideUnderlyingValue(config) }
        .mapTo(mutableSetOf()) { it.context.toClassName(config) }
    return count + fixed + parameters.count { it.type == LONG || it.type == DOUBLE || it.type in aliases } > limit
}

private fun operationRequest(request: ClassName, parameters: List<ParameterSpec>, config: RenderConfig): TypeSpec {
    val result = TypeSpec.classBuilder(request)
        .addExperimentalUuidOptInIfNeeded(parameters.map { it.type })
    val names = parameters.map { it.name.unescapeBackticks() }
    val assigned = freeNestedName("assignedValues", names.toSet())
    if (parameters.any { it.defaultValue == null }) {
        result.addProperty(PropertySpec.builder(assigned, MUTABLE_MAP.parameterizedBy(STRING, ANY.copy(nullable = true)), KModifier.PRIVATE)
            .initializer("mutableMapOf<%T, %T>().withDefault { error(%S + it) }",
                STRING, ANY.copy(nullable = true), "Missing required request argument: ").build())
    }
    // isActive and active have distinct getters but ordinarily share setActive on the JVM.
    val accessors = names.map { name ->
        val base = name.removePrefix("is").takeIf { it != name && it.firstOrNull()?.isUpperCase() == true } ?: name
        base.replaceFirstChar(Char::uppercaseChar)
    }
    val counts = accessors.groupingBy { it }.eachCount()
    parameters.forEachIndexed { index, parameter ->
        val property = PropertySpec.builder(parameter.name, parameter.type).mutable()
        if (parameter.defaultValue == null) property.delegate("%N", assigned)
        else property.initializer(requireNotNull(parameter.defaultValue))
        if (KmpTarget.JVM in config.targets && (counts.getValue(accessors[index]) > 1 || accessors[index] == "Class")) {
            for ([site, prefix] in listOf(AnnotationSpec.UseSiteTarget.GET to "get", AnnotationSpec.UseSiteTarget.SET to "set")) {
                property.addAnnotation(AnnotationSpec.builder(JvmName::class).useSiteTarget(site)
                    .addMember("%S", prefix + "$" + index).build())
            }
        }
        if (KmpTarget.JS in config.targets && parameter.name.needsJsName()) {
            property.addAnnotation(AnnotationSpec.builder(ClassName("kotlin.js", "JsName"))
                .addMember("%S", parameter.name.toJsNameValue()).build())
        }
        result.addProperty(property.build())
    }
    return result.build()
}

private fun FunSpec.withRequest(request: ClassName, overloaded: Boolean, allowsEmptyCall: Boolean): FunSpec {
    val taken = parameters.mapTo(mutableSetOf()) { it.name.unescapeBackticks() }
    val input = freeNestedName("requestOptions", taken)
    val builder = toBuilder().clearBody()
    builder.parameters.clear()
    if (overloaded) {
        // Receiver lambdas of different request types have the same erasure and ambiguous Kotlin calls.
        val parameter = ParameterSpec.builder(input, request)
        if (allowsEmptyCall) parameter.defaultValue(CodeBlock.of("%T()", request))
        builder.addParameter(parameter.build())
    } else {
        val configure = freeNestedName("configure", taken + input)
        val block = ParameterSpec.builder(configure, LambdaTypeName.get(receiver = request, returnType = UNIT))
        if (allowsEmptyCall) block.defaultValue("{}")
        builder.addParameter(block.build())
        builder.addStatement("val %N = %T().apply(%N)", input, request, configure)
    }
    // Snapshot once before entering Ktor's request lambda. The original code can still smart-cast
    // nullable arguments and uses the same encoders for paths, queries, headers, cookies and bodies.
    for (parameter in parameters) builder.addStatement("val %N = %N.%N", parameter.name, input, parameter.name)
    return builder.addCode(body).build()
}
