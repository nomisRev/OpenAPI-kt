package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.FileSpec
import io.github.nomisrev.openapi.parser.OpenAPI

suspend fun OpenAPI.generate(
    config: RenderConfig = RenderConfig(),
    preprocessor: OpenApiPreprocessor = OpenApiPreprocessor.None,
): List<FileSpec> =
    generateWithDiagnostics(config, preprocessor)
        .also(GenerationResult::throwOnErrors)
        .files

suspend fun OpenAPI.generateWithDiagnostics(
    config: RenderConfig = RenderConfig(),
    preprocessor: OpenApiPreprocessor = OpenApiPreprocessor.None,
): GenerationResult =
    toApiTree(preprocessor = preprocessor, discriminatorValueExtensions = config.discriminatorValueExtensions)
        .renderWithDiagnostics(config)

fun ApiTree.render(config: RenderConfig): List<FileSpec> =
    renderWithDiagnostics(config)
        .also(GenerationResult::throwOnErrors)
        .files

/**
 * The files and every diagnostic of the document; it never throws for a diagnosed problem, the caller decides
 * ([throwOnErrors]). An operation that cannot be sent as declared (a parameter, a form field or its only request body
 * has no supported serialization) is not in the files: that is a warning ([OperationNotGeneratedCategory]) and a line
 * in the documentation of the client class, and the other operations are generated. An operation with an `Error` is
 * not in the files either ([renderableTree]).
 */
fun ApiTree.renderWithDiagnostics(config: RenderConfig): GenerationResult =
    withComputedUnionDecisions().renderDecidedWithDiagnostics(config)

private fun ApiTree.renderDecidedWithDiagnostics(config: RenderConfig): GenerationResult {
    val enrichedConfig = config.copy(contextSpecificNames = models.contextSpecificNames())
    val diagnostics = generationDiagnostics(enrichedConfig)
    val [rendered, sharing] = renderableTree().sharingRequestBodyTypes(enrichedConfig)
    val files = rendered.generateModelsWithContextNames(sharing) + rendered.generateClientFiles(sharing.withResolvedNames(rendered), operationsNotGenerated())
    val declaresNothing = operations.isEmpty() && children.isEmpty()
    return GenerationResult(
        files = files,
        diagnostics = diagnostics + listOfNotNull(NoFilesDiagnostic.takeIf { files.isEmpty() && declaresNothing }),
    )
}

/**
 * An empty output directory is almost never what was asked for, and is otherwise a green build. A document none of
 * whose operations is generated has their warnings or errors instead.
 */
private val NoFilesDiagnostic = GenerationDiagnostic(
    GenerationDiagnosticSeverity.Warning,
    "The document has no operations, and no webhooks or schemas they refer to: no files are generated.",
)

fun ApiTree.generateModels(config: RenderConfig): List<FileSpec> =
    generateModelsWithContextNames(config.copy(contextSpecificNames = config.contextSpecificNames + models.contextSpecificNames()))

private fun ApiTree.generateModelsWithContextNames(config: RenderConfig): List<FileSpec> {
    val [tree, sharing] = withComputedUnionDecisions().sharingRequestBodyTypes(config)
    return with(tree) {
        val modelsConfig = sharing.withResolvedNames(this)
        modelFiles(modelsConfig).map { it.file.withAdmitsFunctions() } + additionalFiles(modelsConfig)
    }
}

/** A file of a model, with the shape of the model, which tells whether another model with the same file name is equal. */
internal data class ModelFile(val file: FileSpec, val shape: String) {
    /** Compared ignoring case: `Users.kt` and `USERS.kt` are one file on a case-insensitive file system. */
    val key: String get() = "${file.packageName}.${file.name}".lowercase()
    val displayName: String get() = "${file.packageName}.${file.name}"
}

/**
 * The files of the models, one per class name and shape: the `Read` and `Write` variants of a schema that are equal are
 * rendered under one name, and are one file. Models of different shape under one name are not both emitted, the first
 * one is ([modelFileCollisionDiagnostics] reports the others).
 */
internal fun ApiTree.modelFiles(config: RenderConfig): List<ModelFile> =
    allModelFiles(config).distinctBy(ModelFile::key)

private fun ApiTree.allModelFiles(config: RenderConfig): List<ModelFile> =
    models.mapNotNull { model ->
        model.toFileSpecOrNull(config)?.let { file -> ModelFile(file, model.contextComparisonKey(config.contextSpecificNames)) }
    }

/** An error for each class name that two models of a different shape would be rendered under. */
internal fun ApiTree.modelFileCollisionDiagnostics(config: RenderConfig): List<GenerationDiagnostic> =
    allModelFiles(config.withResolvedNames(this))
        .groupBy(ModelFile::key)
        .filterValues { files -> files.map(ModelFile::shape).distinct().size > 1 }
        .values.map { files -> files.first().displayName }.sorted()
        .map { name ->
            GenerationDiagnostic(
                GenerationDiagnosticSeverity.Error,
                "Two different models would be generated as '$name'. Only the first is emitted; report this schema."
            )
        }

private fun ApiTree.additionalFiles(config: RenderConfig): List<FileSpec> {
    // The cases of a union that have no property for their tag. An operation declares such a case in the client
    // package, and its serializer is the one of the model package too ([taggedCaseSerializerClassName]): the file is
    // generated for it when no model needs the helpers.
    val taggedCases = unions().any { union -> union.cases.any { union.taggedCaseOrNull(it) != null } }
    val needsSerializationUtils = models.any(Model::requiresSerializationUtils) || taggedCases
    // The cases of a discriminated hierarchy, and those of a union that have no property for their tag.
    val discriminated = models.any(Model::isDiscriminatedObjectFile) || taggedCases
    val recursiveUnions = models.any { it.hasUnionReachingItself(config) }
    val utils =
        if (needsSerializationUtils) listOf(generateSerializationUtils(config, discriminated, recursiveUnions)) else emptyList()
    val modelPackage = config.modelPackage.toPackageName()
    val optionalPackages = buildSet { models.forEach { it.collectOptionalPackages(config, this) } }
    val optional = if (optionalPackages.isNotEmpty()) listOf(generateOptionalSupport(config, modelPackage)) else emptyList()
    // The helpers of the checks live in the model package only, like the tri-state type.
    val admits = if (modelsNeedAdmitsSupport(config)) listOf(generateAdmitsSupport(config, admitsFormats())) else emptyList()
    return utils + optional + admits
}

/**
 * Whether a file of the model package uses the helpers of the checks: a class of it has a check, or a union of it asks
 * its cases (a union of primitives has no class to check). Its files then include `Admits.kt`.
 */
internal fun ApiTree.modelsNeedAdmitsSupport(config: RenderConfig): Boolean {
    if (config.checkedModels.any { it.head is NamingContext.Reference }) return true
    val seen = mutableSetOf<Model>()
    fun Model.asks(): Boolean = when (this) {
        is Model.Union -> seen.add(this) && (decision?.isExact == false || cases.any { it.model.asks() })
        is Model.Object -> seen.add(this) && (properties.values.any { it.model.asks() } ||
            (additionalProperties as? Model.Object.AdditionalProperties.Schema)?.value?.asks() == true ||
            definitions.any { it.asks() })
        is Model.Collection -> inner.asks()
        is Model.Dictionary -> inner.asks()
        is Model.DiscriminatedObject -> seen.add(this) && subtypes.any { it.asks() }
        else -> false
    }
    return models.any { it.asks() }
}

/** Whether any union of the tree asks its cases, or any model has a check. */
internal fun ApiTree.needsAdmitsSupport(config: RenderConfig): Boolean =
    config.checkedModels.isNotEmpty() || unions().any { it.decision?.isExact == false }

private fun Model.toFileSpecOrNull(config: RenderConfig): FileSpec? = when (this) {
    is Model.Collection -> inner.toFileSpecOrNull(config)
    is Model.Dictionary -> inner.toFileSpecOrNull(config)
    is Model.DiscriminatedObject -> toFileSpec(config)
    is Model.Enum -> toFileSpec(config)
    is Model.Object -> toFileSpec(config)
    is Model.Union -> toFileSpec(config)
    is Model.Reference,
    is Model.ByteArray,
    is Model.RawResponse,
    is Model.Date,
    is Model.DateTime,
    is Model.FreeFormJson,
    is Model.Uuid,
    is Model.Primitive -> null
}

/** Whether this model is rendered as a file of a discriminated hierarchy, as [toFileSpecOrNull] does. */
private fun Model.isDiscriminatedObjectFile(): Boolean = when (this) {
    is Model.Collection -> inner.isDiscriminatedObjectFile()
    is Model.Dictionary -> inner.isDiscriminatedObjectFile()
    else -> this is Model.DiscriminatedObject
}

private fun Model.requiresSerializationUtils(): Boolean = when (this) {
    is Model.Collection -> inner.requiresSerializationUtils()
    is Model.Dictionary -> inner.requiresSerializationUtils()
    // Each case is serialized by a `TaggedCaseSerializer`, and the base selects it with `discriminatorValue`.
    is Model.DiscriminatedObject -> true
    is Model.Enum,
    is Model.Reference,
    is Model.ByteArray,
    is Model.RawResponse,
    is Model.Date,
    is Model.DateTime,
    is Model.FreeFormJson,
    is Model.Uuid,
    is Model.Primitive -> false
    is Model.Object ->
        additionalProperties != Model.Object.AdditionalProperties.Allowed(false) ||
                properties.values.any { it.model.requiresSerializationUtils() } ||
                ((additionalProperties as? Model.Object.AdditionalProperties.Schema)?.value?.requiresSerializationUtils() == true) ||
                definitions.any { it.requiresSerializationUtils() }
    is Model.Union ->
        dispatch !is UnionDispatch.NativeDiscriminator || cases.any { it.model.requiresSerializationUtils() }
}
