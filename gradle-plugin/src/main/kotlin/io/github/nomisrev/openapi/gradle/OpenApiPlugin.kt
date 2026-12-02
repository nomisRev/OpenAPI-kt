package io.github.nomisrev.openapi.gradle

import gratatouille.GPlugin
import io.github.nomisrev.openapi.registry.DefaultDiscriminatorValueExtensions
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

@GPlugin(id = "io.github.nomisrev.openapi")
fun openApiPlugin(project: Project) {
    val extension = project.extensions.create("openApi", OpenApiExtension::class.java)

    extension.modelPackage.convention("io.github.nomisrev.openapi.generated.model")
    extension.apiPackage.convention("io.github.nomisrev.openapi.generated.api")
    extension.discriminatorValueExtensions.convention(DefaultDiscriminatorValueExtensions)
    extension.targets.convention(setOf("JVM", "JS"))
    extension.excludedPaths.convention(emptySet())
    extension.outputDirectory.convention(project.layout.buildDirectory.dir("generated/openapi"))

    val generateTask = project.registerGenerateOpenApiTask(
        taskName = "generateOpenApi",
        specFile = extension.specFile,
        modelPackage = extension.modelPackage,
        apiPackage = extension.apiPackage,
        clientName = extension.clientName,
        discriminatorValueExtensions = extension.discriminatorValueExtensions,
        targets = extension.targets,
        maxDataClassJvmSlots = extension.maxDataClassJvmSlots,
        maxOperationJvmSlots = extension.maxOperationJvmSlots,
        excludedPaths = extension.excludedPaths,
    )

    generateTask.configure { task ->
        task.outputDirectory.set(extension.outputDirectory)
    }
    val generatedSources = generateTask.flatMap { it.outputDirectory }

    project.plugins.withId("org.jetbrains.kotlin.jvm") {
        project.extensions.configure(KotlinJvmProjectExtension::class.java) { kotlin ->
            kotlin.sourceSets.named("main").configure { sourceSet ->
                sourceSet.kotlin.srcDir(generatedSources)
            }
        }
    }

    project.plugins.withId("org.jetbrains.kotlin.multiplatform") {
        project.extensions.configure(KotlinMultiplatformExtension::class.java) { kotlin ->
            kotlin.sourceSets.named("commonMain").configure { sourceSet ->
                sourceSet.kotlin.srcDir(generatedSources)
            }
        }
    }

    project.tasks.matching { task -> task.name == "compileKotlin" }.configureEach { task ->
        task.dependsOn(generateTask)
    }
    project.tasks.matching { task -> task.name == "compileCommonMainKotlinMetadata" }.configureEach { task ->
        task.dependsOn(generateTask)
    }
}
