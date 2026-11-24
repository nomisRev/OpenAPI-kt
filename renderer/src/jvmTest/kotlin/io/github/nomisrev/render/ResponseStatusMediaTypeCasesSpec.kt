package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.renderWithDiagnostics
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * A status that is no success status, a range of them, or `default`, with several media types
 * (`issues/response-media-type-methods.md`): the media types that give one Kotlin type are one case, and media types
 * of different types are a case each, named after the first media type of the type (`JsonNotFound`,
 * `ScimJsonNotFound`), which the response is read into by its `Content-Type`. The same in an operation that has a
 * method per response media type (`/split`) and in one that has not. `ResponseStatusMediaTypeCasesRuntimeTest` reads
 * a response of each declared media type.
 *
 * - `/different`: a `404` with a component as JSON and a string as `application/scim+json` and as text: two cases.
 * - `/same`: a `404` with one component under two media types: one case, `NotFound`.
 * - `/range`: `4XX` with a component as JSON and a string as text.
 * - `/default`: `default` with a component as JSON and a string as text.
 * - `/only`: a `404` of two types is the only response: the result is still a sealed `Response`.
 * - `/inline`: a `404` with an inline object as JSON and a string as text: the case of the object is the object.
 * - `/split`: a method per response media type, a `404` of one type under two media types and a `500` of two types.
 */
val responseStatusMediaTypeCasesSpec by testSuite {
    renderSpec(responseStatusMediaTypeCasesDocument, "client/response-status-media-type-cases") { apiTree, config ->
        apiTree.render(config)
    }

    suspend fun generated(): List<String> = OpenAPI.fromJson(responseStatusMediaTypeCasesDocument).toApiTree().renderWithDiagnostics(
        RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
    ).files.map { it.toString() }

    /** The file of the operation class of [path], which is the only class of its file. */
    fun List<String>.fileOf(path: String): String = single { "public class $path internal constructor" in it }

    /** The classes and objects the file of [path] declares below its operation, in their order. */
    fun List<String>.casesOf(path: String): List<String> =
        Regex("""public data (?:class|object) (\w+)""").findAll(fileOf(path)).map { it.groupValues[1] }.toList()

    test("media types of different types of a status are a case each, read by Content-Type") {
        val file = generated().fileOf("Different")
        assertEquals(listOf("Ok", "JsonNotFound", "ScimJsonNotFound"), generated().casesOf("Different"))
        assertTrue("""ct?.match(ContentType.Application.Json) == true -> Response.JsonNotFound(response.body())""" in file, file)
        assertTrue("""ct?.match(ContentType("application", "scim+json")) == true -> Response.ScimJsonNotFound(""" in file, file)
        assertTrue("""ct?.match(ContentType.Text.Plain) == true -> Response.ScimJsonNotFound(""" in file, file)
    }

    test("media types of one type of a status are one case") {
        val file = generated().fileOf("Same")
        assertEquals(listOf("Ok", "NotFound"), generated().casesOf("Same"))
        assertTrue("404 -> Response.NotFound(response.body())" in file, file)
    }

    test("a range of statuses has a case per type") {
        assertEquals(listOf("Ok", "JsonStatus4XX", "TextPlainStatus4XX"), generated().casesOf("Range"))
    }

    test("default has a case per type") {
        assertEquals(listOf("Ok", "JsonDefault", "TextPlainDefault"), generated().casesOf("Default"))
    }

    test("a status of two types that is the only response is a sealed response") {
        val file = generated().fileOf("Only")
        assertEquals(listOf("JsonNotFound", "TextPlainNotFound"), generated().casesOf("Only"))
        assertTrue("public suspend operator fun invoke(): Response" in file, file)
    }

    test("the case of an inline object is the object") {
        val file = generated().fileOf("Inline")
        assertEquals(listOf("Ok", "JsonNotFound", "TextPlainNotFound"), generated().casesOf("Inline"))
        assertTrue("Response.JsonNotFound(response.body())" !in file, file)
        assertTrue("response.body<Response.JsonNotFound>()" in file, file)
    }

    test("an operation with a method per response media type has the same cases") {
        val file = generated().fileOf("Split")
        assertEquals(
            listOf("Ok", "Ok", "NotFound", "JsonInternalServerError", "TextPlainInternalServerError"),
            generated().casesOf("Split"),
        )
        assertFalse("ProblemJsonNotFound" in file, file)
    }
}

private fun content(vararg mediaTypes: Pair<String, String>): String =
    mediaTypes.joinToString(",", "\"content\": {", "}") { [mediaType, schema] -> "\"$mediaType\": { \"schema\": $schema }" }

private const val PET = """{ "${'$'}ref": "#/components/schemas/Pet" }"""
private const val PROBLEM = """{ "${'$'}ref": "#/components/schemas/Problem" }"""
private const val TEXT = """{ "type": "string" }"""
private const val BYTES = """{ "type": "string", "format": "binary" }"""
private const val MESSAGE = """{ "type": "object", "required": ["message"], "properties": { "message": { "type": "string" } } }"""

private val ok = """"200": { "description": "ok", ${content("application/json" to PET)} }"""

private fun path(name: String, responses: String): String = """"/$name": { "get": { "responses": { $responses } } }"""

private val responseStatusMediaTypeCasesPaths = listOf(
    path(
        "different",
        """$ok, "404": { "description": "no", ${content("application/json" to PROBLEM, "application/scim+json" to TEXT, "text/plain" to TEXT)} }""",
    ),
    path(
        "same",
        """$ok, "404": { "description": "no", ${content("application/json" to PROBLEM, "application/problem+json" to PROBLEM)} }""",
    ),
    path("range", """$ok, "4XX": { "description": "no", ${content("application/json" to PROBLEM, "text/plain" to TEXT)} }"""),
    path("default", """$ok, "default": { "description": "no", ${content("application/json" to PROBLEM, "text/plain" to TEXT)} }"""),
    path("only", """"404": { "description": "no", ${content("application/json" to PROBLEM, "text/plain" to TEXT)} }"""),
    path("inline", """$ok, "404": { "description": "no", ${content("application/json" to MESSAGE, "text/plain" to TEXT)} }"""),
    path(
        "split",
        """"200": { "description": "ok", ${content("application/json" to PET, "application/pdf" to BYTES)} },
           "404": { "description": "no", ${content("application/json" to PROBLEM, "application/problem+json" to PROBLEM)} },
           "500": { "description": "no", ${content("application/json" to PROBLEM, "text/plain" to TEXT)} }""",
    ),
)

internal val responseStatusMediaTypeCasesDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "1" },
      "paths": { ${responseStatusMediaTypeCasesPaths.joinToString(",")} },
      "components": { "schemas": {
        "Pet": { "type": "object", "required": ["name"], "properties": { "name": { "type": "string" } } },
        "Problem": { "type": "object", "required": ["detail"], "properties": { "detail": { "type": "string" } } }
      } }
    }
"""
