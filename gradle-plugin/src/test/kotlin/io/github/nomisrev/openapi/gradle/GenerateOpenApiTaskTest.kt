package io.github.nomisrev.openapi.gradle

import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Runs `generateOpenApi` of a project that applies the plugin, with the plugin's own classes and dependencies. */
class GenerateOpenApiTaskTest {
    private val pluginClasspath = System.getProperty("pluginClasspath").split(File.pathSeparator).map(::File)

    private fun project(spec: String): File {
        val dir = Files.createTempDirectory("openapi-plugin-test").toFile()
        dir.resolve("settings.gradle.kts").writeText("rootProject.name = \"plugin-test\"\n")
        dir.resolve("api.json").writeText(spec)
        dir.resolve("build.gradle.kts").writeText(
            """
            plugins { id("io.github.nomisrev.openapi") }

            openApi {
                specFile.set(layout.projectDirectory.file("api.json"))
                modelPackage.set("test.model")
                apiPackage.set("test.api")
                targets.set(setOf("JVM"))
            }
            """.trimIndent()
        )
        return dir
    }

    /**
     * `GET /tags` takes an exploded `form` array of objects, which has no serialization: it is not generated, and the
     * task says so in a warning. The task succeeds and writes the client with `POST /tags` and `GET /pets`.
     */
    @Test
    fun anOperationThatCannotBeSentIsAWarningAndTheClientIsWritten() {
        val dir = project(
            """
            {
              "openapi": "3.0.3",
              "info": { "title": "Api", "version": "1" },
              "paths": {
                "/tags": {
                  "get": {
                    "parameters": [
                      { "name": "Tags", "in": "query", "required": true,
                        "schema": { "type": "array", "items": { "${'$'}ref": "#/components/schemas/Tag" } } }
                    ],
                    "responses": { "204": { "description": "ok" } }
                  },
                  "post": {
                    "requestBody": { "required": true, "content": {
                      "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Tag" } } } },
                    "responses": { "204": { "description": "ok" } }
                  }
                },
                "/pets": { "get": { "responses": { "204": { "description": "ok" } } } }
              },
              "components": { "schemas": { "Tag": { "type": "object", "required": ["Key"],
                "properties": { "Key": { "type": "string" }, "Value": { "type": "string" } } } } }
            }
            """.trimIndent()
        )
        try {
            val result = GradleRunner.create()
                .withProjectDir(dir)
                .withPluginClasspath(pluginClasspath)
                .withArguments("generateOpenApi", "--stacktrace")
                .build()

            assertEquals(TaskOutcome.SUCCESS, result.task(":generateOpenApi")?.outcome)
            assertContains(
                result.output,
                "GET /tags is not generated: parameter Tags (in query, style form, explode true) has no supported " +
                    "serialization for its type, location, `style` and `explode`.",
            )
            val api = dir.resolve("build/generated/openapi/test/api")
            assertTrue(api.resolve("Api.kt").isFile, "files: ${dir.resolve("build").walkTopDown().filter(File::isFile).toList()}")
            assertContains(api.resolve("Api.kt").readText(), " * - GET /tags: parameter Tags")
            assertTrue(api.resolve("Pets.kt").isFile)
            val tags = api.resolve("Tags.kt").readText()
            assertContains(tags, "class Post")
            assertFalse("class Get" in tags, tags)
        } finally {
            dir.deleteRecursively()
        }
    }
}
