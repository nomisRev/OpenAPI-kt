package io.github.nomisrev.render

import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeAliasSpec
import com.squareup.kotlinpoet.TypeSpec
import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertContains
import kotlin.test.assertEquals

/**
 * A case of a union with a discriminator that has no property for its tag is serialized by a `TaggedCaseSerializer`,
 * which the helpers of the model package declare. A union declared in an operation has such cases in the client
 * package, and the models' helpers were generated only when a component schema needed them: the case extended a class
 * that no file declared (`issues/tagged-union-case-in-operation-helper-not-generated.md`). The models' helpers are now
 * generated when a type of an operation needs them, and only then.
 *
 * - `/p`: the union is a property of the response.
 * - `/direct`: the union is the response.
 *
 * The models and the client are two packages here, each with its own golden directory: the helper is a file of the
 * models that a file of the client imports. `OperationTaggedCaseHelperRuntimeTest` reads and writes each case.
 */
val operationTaggedCaseHelperSpec by testSuite {
    testSuite("client") {
        renderSpec(operationTaggedCaseHelperDocument, "client/operation-tagged-case-helper/api") { apiTree, config ->
            val packages = config.inTwoPackages()
            apiTree.render(packages).filter { it.packageName == packages.apiPackage }
        }
    }
    testSuite("models") {
        renderSpec(operationTaggedCaseHelperDocument, "client/operation-tagged-case-helper/model") { apiTree, config ->
            val packages = config.inTwoPackages()
            apiTree.render(packages).filter { it.packageName == packages.modelPackage }
        }
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun files(document: String): List<FileSpec> = OpenAPI.fromJson(document).toApiTree().render(config)

    /** The files of the helpers of the union serializers, by their package. */
    suspend fun helperPackages(document: String): Set<String> =
        files(document).filter { it.name == "SerializationSupport" }.map { it.packageName }.toSet()

    test("every generated declaration that a generated file imports is declared in a generated file") {
        val files = files(operationTaggedCaseHelperDocument)
        val declared = files.flatMap { file ->
            file.members.mapNotNull { member ->
                when (member) {
                    is TypeSpec -> member.name
                    is FunSpec -> member.name
                    is PropertySpec -> member.name
                    is TypeAliasSpec -> member.name
                    else -> null
                }?.let { "${file.packageName}.$it" }
            }
        }.toSet()
        val imported = files.flatMap { file ->
            Regex("""^import (test\.(?:model|api)\.\w+)""", RegexOption.MULTILINE).findAll(file.toString())
                .map { it.groupValues[1] }
        }.toSet()
        assertContains(imported, "test.model.TaggedCaseSerializer")
        assertEquals(emptySet(), imported - declared)
    }

    test("the helpers of the models are generated for a tagged case that an operation declares") {
        assertEquals(setOf("test.model", "test.api"), helperPackages(operationTaggedCaseHelperDocument))
    }

    test("the helpers of the models are generated for a tagged case of a component, as before") {
        val component = document(
            paths = """"/p": { "get": { "responses": { "200": ${json("""{ "${'$'}ref": "#/components/schemas/U" }""")} } } }""",
            schemas = """, "U": $Union""",
        )
        assertEquals(setOf("test.model"), helperPackages(component))
        assertContains(files(component).single { it.name == "SerializationSupport" }.toString(), "class TaggedCaseSerializer")
    }

    test("a document whose operations declare no tagged case has no helpers of the models") {
        val plain = document(
            paths = """"/p": { "get": { "responses": { "200": ${json("""{ "${'$'}ref": "#/components/schemas/A" }""")} } } }""",
        )
        assertEquals(emptySet(), helperPackages(plain))
        // A union of an operation without a discriminator has the helpers of the client package only.
        val untagged = document(
            paths = """"/p": { "get": { "responses": { "200": ${json("""{ "oneOf": [ { "type": "string" }, { "type": "integer" } ] }""")} } } }""",
        )
        assertEquals(setOf("test.api"), helperPackages(untagged))
    }
}

/** The models in `<package>.model` and the client in `<package>.api`, where `<package>` is the one above the golden directory. */
private fun RenderConfig.inTwoPackages(): RenderConfig {
    val parent = apiPackage.substringBeforeLast('.')
    return copy(modelPackage = "$parent.model", apiPackage = "$parent.api")
}

private fun json(schema: String): String =
    """{ "description": "ok", "content": { "application/json": { "schema": $schema } } }"""

/** `A` has the property of the discriminator and `B` does not, so `B` is a case with a tag of its own. */
private const val Union =
    """{ "discriminator": { "propertyName": "type" }, "oneOf": [ { "${'$'}ref": "#/components/schemas/A" }, { "${'$'}ref": "#/components/schemas/B" } ] }"""

private fun document(paths: String, schemas: String = ""): String = """
    {
      "openapi": "3.0.1",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": { $paths },
      "components": { "schemas": {
        "A": { "type": "object", "properties": { "type": { "type": "string", "enum": ["x", "y"] }, "a": { "type": "string" } } },
        "B": { "type": "object", "properties": { "b": { "type": "integer" } } }
        $schemas
      } }
    }
""".trimIndent()

internal val operationTaggedCaseHelperDocument = document(
    paths = """
        "/p": { "get": { "responses": { "200": ${json("""{ "type": "object", "properties": { "data": $Union } }""")} } } },
        "/direct": { "get": { "responses": { "200": ${json(Union)} } } }
    """.trimIndent(),
)
