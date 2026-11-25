package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.renderWithDiagnostics
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertContains
import kotlin.test.assertEquals

/**
 * A `$ref` that is a JSON Pointer with a `$ref` on its way (`issues/ref-json-pointer-not-resolved.md`): a Reference
 * Object stands for its target, so the walk continues there, and the type is the one the document defines at the end
 * of the walk. Generation stopped with `... is a reference to #/components/schemas/Branding without 'properties'`.
 * `JsonPointerThroughReferenceRuntimeTest` reads the responses.
 *
 * - `Branding.logo.square` points to `logo.full` through the body of `GET /brandings`, which is a `$ref` to
 *   `Branding` (codat.io): it is `Branding.Logo.Full`, the class of `logo.full`.
 * - `GET /logos` returns a pointer through the property `Wrapper.branding`, which is a `$ref` to `Branding`:
 *   `Branding.Logo`.
 * - `GET /far` returns a pointer whose target is reached by a pointer with a `$ref` on its own way: `Branding.Logo`.
 * - `Monster` is an `allOf`, and `special.damage` points to the items of `actions.damage` through the body of
 *   `GET /monsters`, which is a `$ref` to `Monster` (dnd5eapi.co): a member of an `allOf` is merged into its parent,
 *   so the target has the class the merged `Monster` declares for it.
 */
val jsonPointerThroughReferenceSpec by testSuite {
    renderSpec(jsonPointerThroughReferenceDocument, "client/json-pointer-through-reference") { apiTree, config ->
        apiTree.render(config)
    }

    suspend fun generated(): Map<String, String> =
        OpenAPI.fromJson(jsonPointerThroughReferenceDocument).toApiTree().renderWithDiagnostics(
            RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
        ).files.associate { it.name to it.toString() }

    test("a pointer through the reference of a response body is the class its component declares") {
        val branding = generated().getValue("Branding")
        assertContains(branding, "public val full: Full? = null")
        assertContains(branding, "public val square: Full? = null")
        // One class for the target and the reference.
        assertEquals(1, branding.split("data class Full(").size - 1, branding)
    }

    test("an operation that returns a pointer through a property that is a reference returns the class of the target") {
        val code = generated()
        assertContains(code.getValue("Logos"), "public suspend operator fun invoke(): Branding.Logo")
        assertContains(code.getValue("Far"), "public suspend operator fun invoke(): Branding.Logo")
    }
}

private fun ref(pointer: String): String = """{ "${'$'}ref": "$pointer" }"""

private fun get(path: String, schema: String): String =
    """"$path": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": $schema } } } } } }"""

private fun obj(vararg properties: Pair<String, String>): String =
    """{ "type": "object", "properties": { ${properties.joinToString { [name, schema] -> "\"$name\": $schema" }} } }"""

private fun list(items: String): String = """{ "type": "array", "items": $items }"""

private const val Text = """{ "type": "string" }"""

private const val BrandingsBody = "#/paths/~1brandings/get/responses/200/content/application~1json/schema"

private const val MonstersBody = "#/paths/~1monsters/get/responses/200/content/application~1json/schema"

internal val jsonPointerThroughReferenceDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        ${get("/brandings", ref("#/components/schemas/Branding"))},
        ${get("/logos", ref("#/components/schemas/Wrapper/properties/branding/properties/logo"))},
        ${get("/far", ref("#/components/schemas/Alias/properties/logo"))},
        ${get("/monsters", ref("#/components/schemas/Monster"))}
      },
      "components": { "schemas": {
        "Branding": ${obj(
            "logo" to obj(
                "full" to obj("image" to obj("src" to Text)),
                "square" to ref("$BrandingsBody/properties/logo/properties/full"),
            ),
        )},
        "Wrapper": ${obj("branding" to ref("#/components/schemas/Branding"))},
        "Alias": ${obj("logo" to ref("#/components/schemas/Wrapper/properties/branding/properties/logo"))},
        "Monster": { "allOf": [
          ${obj("name" to Text)},
          ${obj(
              "actions" to list(obj("damage" to list(obj("dice" to Text)))),
              "special" to list(obj("damage" to list(ref("$MonstersBody/allOf/1/properties/actions/items/properties/damage/items")))),
          )}
        ] }
      } }
    }
""".trimIndent()
