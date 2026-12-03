package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.FileSpec
import io.github.nomisrev.openapi.routes.Route
import com.squareup.kotlinpoet.TypeSpec

fun ApiTree.generateClient(config: RenderConfig): List<FileSpec> =
    generateClientWithDiagnostics(config)
        .also(GenerationResult::throwOnErrors)
        .files

/**
 * The client files and every diagnostic. An operation that cannot be sent as declared is not in the files, which is a
 * warning ([OperationNotGeneratedCategory]), and neither is an operation with an `Error` ([renderableTree]).
 */
fun ApiTree.generateClientWithDiagnostics(config: RenderConfig): GenerationResult = with(withComputedUnionDecisions()) {
    val enriched = config.copy(contextSpecificNames = config.contextSpecificNames + models.contextSpecificNames())
    val [rendered, sharing] = renderableTree().sharingRequestBodyTypes(enriched)
    GenerationResult(
        files = rendered.generateClientFiles(sharing.withResolvedNames(rendered), operationsNotGenerated()),
        diagnostics = generationDiagnostics(enriched),
    )
}

private fun PathNode.needsPathSegmentCheck(config: RenderConfig): Boolean =
    operations.values.any { route -> route.segments.any { it.checkScalarSegment(config) } } ||
        children.any { it.needsPathSegmentCheck(config) }

/** Whether the client package has a copy of the union helpers ([SerializationUtilsFileName]), for its inline unions. */
internal fun ApiTree.clientNeedsSerializationUtils(): Boolean =
    hasInlineNonDiscriminatedParameterUnion() ||
            hasInlineNonDiscriminatedBodyUnion() ||
            hasInlineNonDiscriminatedResponseUnion()

/**
 * The files of the client of this tree, which is the [renderableTree] of a document. [notGenerated] are the operations
 * of the document that are not in it, which the class of the client lists.
 */
internal fun ApiTree.generateClientFiles(
    config: RenderConfig,
    notGenerated: List<OperationNotGenerated> = emptyList(),
): List<FileSpec> {
    if (children.isEmpty() && operations.isEmpty()) return emptyList()
    val needsSerializationUtils = clientNeedsSerializationUtils()

    val rootName = rootClassName(config).simpleName
    val rootClassName = ClassName(config.apiPackage, rootName)

    val childFiles = mutableListOf<FileSpec>()
    val typeHolders = PathTypeHolderSpecs()
    val childNames = children.uniqueNames(operations.keys, topLevel = true)
    for ([child, name] in children.zip(childNames)) {
        val childSimpleName = name.simpleName
        val childClassName = ClassName(config.apiPackage, childSimpleName)
        val childTypeSpec = child.toTypeSpec(config, childClassName, emptyList(), typeHolders)

        val fileBuilder = FileSpec.builder(config.apiPackage, childSimpleName)
            .addType(childTypeSpec)
        if (child.needsPathSegmentCheck(config)) {
            fileBuilder.addFunction(FunSpec.builder("checkedPathSegment")
                .addModifiers(KModifier.PRIVATE)
                .addParameter("segment", STRING)
                .returns(STRING)
                .addStatement("require(segment.isNotEmpty() && segment != %S && segment != %S) { %S }",
                    ".", "..", "Path parameter expands to an empty or dot segment")
                .addStatement("return segment")
                .build())
        }
        for (method in child.collectHttpMethods()) {
            fileBuilder.addImport("io.ktor.client.request", method)
        }
        childFiles.add(fileBuilder.build())
    }
    // The holder of an enum path parameter that is the first segment of its path is a class of the client package.
    typeHolders.holdersOf(emptyList(), childNames.mapTo(mutableSetOf()) { it.simpleName } + rootName).forEach { holder ->
        childFiles.add(FileSpec.builder(config.apiPackage, requireNotNull(holder.name)).addType(holder).build())
    }

    val rootFileBuilder = FileSpec.builder(config.apiPackage, rootName)
        .addType(toRootTypeSpec(config, rootClassName, notGenerated))

    generateServerType(config)?.let { rootFileBuilder.addType(it) }

    for (method in operations.keys.mapTo(mutableSetOf()) { it.requestFunctionName() }) {
        rootFileBuilder.addImport("io.ktor.client.request", method)
    }

    val files = (listOf(rootFileBuilder.build()) + childFiles).map { it.withAdmitsFunctions() }
    // Only a class of the client package has a check: the models' files do not include the helpers.
    val admits = if (needsAdmitsSupport(config) && !modelsNeedAdmitsSupport(config)) {
        listOf(generateAdmitsSupport(config, admitsFormats()))
    } else emptyList()
    val serializationUtils = if (needsSerializationUtils) {
        listOf(generateSerializationUtils(config.copy(modelPackage = config.apiPackage)))
    } else emptyList()

    // The tri-state type lives in the model package only. The models' files include it when a model needs it; when
    // only an inline model or a flattened body of an operation does, it is added here.
    val operationsNeedIt = buildSet { collectOptionalPackages(config, this) }.isNotEmpty()
    val modelsGenerateIt = buildSet { models.forEach { it.collectOptionalPackages(config, this) } }.isNotEmpty()
    val optional = if (operationsNeedIt && !modelsGenerateIt) {
        listOf(generateOptionalSupport(config, config.modelPackage.toPackageName()))
    } else emptyList()

    val ianaCodes = buildSet { collectIanaStatusCodes(this) }
    val statusCodes = if (ianaCodes.isNotEmpty()) listOf(generateStatusCodeSupport(config, ianaCodes)) else emptyList()

    var needsFiles = false
    forEachOperation(config) { _, route, _ ->
        if (route.body?.types?.values.orEmpty().any { it is Route.Body.Multipart && it.hasFileParts(config) }) needsFiles = true
    }
    val multipart = if (needsFiles) listOf(config.filePartFile()) else emptyList()
    return files + multipart + serializationUtils + optional + statusCodes + admits
}

/**
 * The documentation of the class of the client when operations of the document are not generated: a line for each,
 * with its reasons, so that a reader of the code sees what is missing without the log of the build.
 */
private fun List<OperationNotGenerated>.notGeneratedKdoc(): String =
    (listOf("Operations of the document that are not generated, with the reason:") +
        map { "- ${it.method.value} ${it.path}: ${it.reason}" })
        // `[fields]` would be a link to a declaration.
        .joinToString("\n") { it.replace("[", "\\[").replace("]", "\\]") }

private fun ApiTree.toRootTypeSpec(
    config: RenderConfig,
    className: ClassName,
    notGenerated: List<OperationNotGenerated>,
): TypeSpec {
    val builder = TypeSpec.classBuilder(className.simpleName)
        .addSuperinterface(ClassName("kotlin", "AutoCloseable"))
    if (notGenerated.isNotEmpty()) builder.addKdoc("%L\n", notGenerated.notGeneratedKdoc())
    builder.addClientConstructorAndState(config, emptyList())
    for (ctor in generateSecondaryConstructors(config)) {
        builder.addFunction(ctor)
    }
    builder.addFunction(
        com.squareup.kotlinpoet.FunSpec.builder("close")
            .addModifiers(com.squareup.kotlinpoet.KModifier.OVERRIDE)
            .addStatement("%N.close()", ClientStateName)
            .build()
    )
    val orderedOperations = operations.entries.sortedBy { it.key.value }
    val sharedInlineParameterModels = orderedOperations
        .map { it.value }
        .sharedInlineParameterModels()
    val sharedInlineParameterKeys = sharedInlineParameterModels
        .map(InlineParameterModel::sharingKey)
        .toSet()

    sharedInlineParameterModels.forEach { inline ->
        inline.model
            .toInlineParameterTypeSpec(config, className, inline.simpleName)
            ?.let(builder::addType)
    }

    for ([method, route] in orderedOperations) {
        builder.addProperty(route.toOperationPropertySpec(method, className, emptyList()))
        builder.addType(
            route.toOperationTypeSpec(
                method = method,
                config = config,
                pathClassName = className,
                sharedInlineParameterKeys = sharedInlineParameterKeys,
                accumulatedParams = emptyList(),
            )
        )
    }

    for ([child, name] in children.zip(children.uniqueNames(operations.keys, topLevel = true))) {
        val childClassName = ClassName(config.apiPackage, name.simpleName)
        child.segment.addConcreteNavigationMember(
            builder = builder,
            memberName = name.memberName,
            childClassName = childClassName,
            currentAccumulatedParams = emptyList(),
            parentClassName = className,
            config = config,
        )
    }

    return builder.buildChecked(className)
}

private fun PathNode.toTypeSpec(
    config: RenderConfig,
    className: ClassName,
    parentAccumulatedParams: List<AccumulatedParam>,
    typeHolders: PathTypeHolderSpecs,
): TypeSpec {
    val currentAccumulatedParams = accumulatedParams(parentAccumulatedParams, className)
    val builder = TypeSpec.classBuilder(className.simpleName)
    builder.addClientConstructorAndState(config, currentAccumulatedParams)
    // An inline enum or object parameter of a composite is a type nested in the class of its own step
    // (`ArticlesPath.MediaTypeExtensionPath.MediaTypeExtension`): the navigation function takes it.
    (segment as? PathSegment.Parameter)?.let { param ->
        param.model.inlinePathParameterTypeOrNull()
            ?.toInlineParameterTypeSpec(config, className, className.inlinePathParameterClassName(param.name).simpleName)
            ?.let(builder::addType)
    }
    val orderedOperations = operations.entries.sortedBy { it.key.value }
    // The operations of a value of an enum path parameter declare their types in the holder of that parameter.
    val sharedInlineParameterModels = operations.sharedInlineParameterModelsByOwner(config, className)
    sharedInlineParameterModels.forEach { [owner, shared] ->
        shared.forEach { inline ->
            inline.model.toInlineParameterTypeSpec(config, owner, inline.simpleName)?.let { type ->
                if (owner == className) builder.addType(type) else typeHolders.add(owner, type)
            }
        }
    }

    val namedChildren = children.zip(children.uniqueNames(operations.keys, topLevel = false))
    // A step with the name of an operation of this node (`/standards/get` next to `GET /standards`) and the operation
    // are one member: `get()` is the operation and `get.post()` is the step, as the paths read.
    val operationSteps = mutableMapOf<PathNode, TypeSpec>()
    for ([method, route] in orderedOperations) {
        val typeOwner = route.typeOwnerClassName(method, config, className)
        val step = namedChildren.firstOrNull { [child, name] ->
            (child.segment is PathSegment.Literal || child.segment is PathSegment.FixedValue) &&
                name.simpleName == methodTypeName(method) && name.memberName.unescapeBackticks() == method.value.lowercase()
        }
        val stepType by lazy {
            step?.let { [child, name] ->
                child.toTypeSpec(config, className.nestedClass(name.simpleName), currentAccumulatedParams, typeHolders)
            }
        }
        val declaredOperationTypeSpec = route.toOperationTypeSpec(
            method = method,
            config = config,
            pathClassName = typeOwner,
            sharedInlineParameterKeys = sharedInlineParameterModels.getValue(typeOwner).mapTo(mutableSetOf(), InlineParameterModel::sharingKey),
            accumulatedParams = currentAccumulatedParams,
            reservedRequestNames = { stepType?.typeSpecs.orEmpty().mapNotNull { it.name }.toSet() },
        )
        val operationTypeSpec =
            if (typeOwner == className) declaredOperationTypeSpec
            else typeHolders.hold(typeOwner.nestedClass(methodTypeName(method)), declaredOperationTypeSpec)
        builder.addProperty(route.toOperationPropertySpec(method, className, currentAccumulatedParams))
        val merged = stepType?.withOperation(operationTypeSpec)
        if (step != null && merged != null) operationSteps[step.first] = merged
        builder.addType(merged ?: operationTypeSpec)
    }

    for ([child, name] in namedChildren) {
        if (child in operationSteps) continue
        val childClassName = className.nestedClass(name.simpleName)

        child.segment.addConcreteNavigationMember(
            builder = builder,
            memberName = name.memberName,
            childClassName = childClassName,
            currentAccumulatedParams = currentAccumulatedParams,
            parentClassName = className,
            config = config,
        )
        builder.addType(child.toTypeSpec(config, childClassName, currentAccumulatedParams, typeHolders))
    }
    // Every operation below this class has given its types by now: the holders of the parameters below it.
    typeHolders.holdersOf(className.simpleNames, builder.typeSpecs.mapNotNullTo(mutableSetOf()) { it.name })
        .forEach(builder::addType)

    return builder.buildChecked(className)
}

/**
 * This class of a path step with the functions and types of [operation], the class of an operation of the step's
 * parent that has its name. Both are constructed from the client and the path parameters down to the parent. `null`
 * when a type nested in one has the name of a type nested in the other.
 */
private fun TypeSpec.withOperation(operation: TypeSpec): TypeSpec? {
    val nestedNames = typeSpecs.mapTo(mutableSetOf()) { it.name }
    if (operation.typeSpecs.any { it.name in nestedNames }) return null
    val propertyNames = propertySpecs.mapTo(mutableSetOf()) { it.name }
    val optIn = ClassName("kotlin", "OptIn")
    // `@OptIn` is not repeatable, and a deprecated operation does not deprecate the step: its functions say so.
    val optIns = (annotations + operation.annotations).filter { it.typeName == optIn }
        .flatMap { it.members }.distinctBy { it.toString() }
    return toBuilder().apply {
        annotations.removeAll { it.typeName == optIn }
        if (optIns.isNotEmpty()) {
            addAnnotation(AnnotationSpec.builder(optIn).apply { optIns.forEach { addMember(it) } }.build())
        }
        operation.funSpecs.forEach(::addFunction)
        operation.propertySpecs.filter { it.name !in propertyNames }.forEach(::addProperty)
        operation.typeSpecs.forEach(::addType)
    }.build()
}

/**
 * Builds a path or root class, failing when two of its properties (the private state in the primary constructor and the
 * navigation and operation members) have one name: KotlinPoet would write both and the class would not compile, or
 * the spec's member would be lost.
 */
private fun TypeSpec.Builder.buildChecked(className: ClassName): TypeSpec {
    val duplicates = propertySpecs.groupingBy { it.name }.eachCount().filterValues { it > 1 }.keys
    check(duplicates.isEmpty()) { "The class ${className.canonicalName} declares the properties $duplicates twice" }
    return build()
}
