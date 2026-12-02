package io.github.nomisrev.openapi.gradle

import gratatouille.tasks.GInputFile
import gratatouille.tasks.GOutputDirectory
import gratatouille.tasks.GTask
import io.github.nomisrev.openapi.GenerationDiagnosticSeverity
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.OpenApiPreprocessors
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateWithDiagnostics
import io.github.nomisrev.openapi.throwOnErrors
import io.github.nomisrev.openapi.parser.OpenAPI
import kotlinx.coroutines.runBlocking
import org.gradle.api.logging.Logging
import kotlin.collections.forEach
import kotlin.collections.mapTo
import kotlin.io.extension
import kotlin.io.readText
import kotlin.text.lowercase
import kotlin.text.uppercase

@GTask(description = "Generates Kotlin source code from an OpenAPI specification", group = "openapi")
fun generateOpenApi(
    specFile: GInputFile,
    modelPackage: String,
    apiPackage: String,
    clientName: String?,
    discriminatorValueExtensions: List<String>,
    targets: Set<String>,
    maxDataClassJvmSlots: Int?,
    maxOperationJvmSlots: Int?,
    excludedPaths: Set<String>,
    outputDirectory: GOutputDirectory,
) {
    val spec = specFile.readText()
    val openApi = when (specFile.extension.lowercase()) {
        "yaml", "yml" -> OpenAPI.fromYaml(spec)
        "json" -> OpenAPI.fromJson(spec)
        else -> error("Unsupported OpenAPI spec extension '${specFile.extension}'. Use .json, .yaml, or .yml")
    }

    val renderTargets = targets.mapTo(linkedSetOf()) {
        KmpTarget.valueOf(it.uppercase())
    }
    val config = RenderConfig(
        modelPackage = modelPackage,
        apiPackage = apiPackage,
        clientName = clientName,
        discriminatorValueExtensions = discriminatorValueExtensions,
        targets = renderTargets,
        maxDataClassJvmSlots = maxDataClassJvmSlots,
        maxOperationJvmSlots = maxOperationJvmSlots,
    )
    val preprocessor = OpenApiPreprocessors.excludePaths(excludedPaths)
    val taskLogger = Logging.getLogger("openapi.generate")

    runBlocking {
        val result = openApi.generateWithDiagnostics(config, preprocessor)
        result.diagnostics.forEach { diagnostic ->
            when (diagnostic.severity) {
                GenerationDiagnosticSeverity.Warning -> taskLogger.warn(diagnostic.message)
                GenerationDiagnosticSeverity.Error -> taskLogger.error(diagnostic.message)
            }
        }
        // An operation that is not generated is a warning: the client is written with the others.
        result.throwOnErrors()
        // The output directory belongs to the task: a run leaves exactly the files it generated.
        outputDirectory.listFiles()?.forEach { stale -> check(stale.deleteRecursively()) { "Could not delete $stale" } }
        result.files.forEach { file ->
            file.writeTo(outputDirectory)
        }
    }
}
