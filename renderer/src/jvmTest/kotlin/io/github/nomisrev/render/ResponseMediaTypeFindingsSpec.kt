package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.GenerationResult
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.renderWithDiagnostics
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Findings in the methods of an operation with several response media types
 * (`issues/response-media-type-methods.md`). `ResponseMediaTypeFindingsRuntimeTest` reads a response of each.
 *
 * - `/json-then-any`: `application/json` with a component next to the range of every media type with bytes, in that
 *   order: `any()` returns the bytes the range declares, not the model of the media type that is written first.
 * - `/not-found`: a `404` with an inline object under two media types, next to one success media type: the case
 *   `NotFound` holds the body, and is built from it; the case itself has no serializer to be read with.
 * - `/same-name`: `text/plain` and `application/text-plain`, which have one name and different types: the methods are
 *   numbered, `textPlain()` and `textPlain2()`, as the methods of request media types are, with a warning.
 * - `/members-of-any`: `application/hash-code` and `application/to-string` next to JSON: a method named `hashCode()` or
 *   `toString()` would hide a member of `Any`, so each takes the first free number, with a warning.
 */
val responseMediaTypeFindingsSpec by testSuite {
    renderSpec(responseMediaTypeFindingsDocument, "client/response-media-type-findings") { apiTree, config ->
        apiTree.render(config)
    }

    suspend fun result(): GenerationResult = OpenAPI.fromJson(responseMediaTypeFindingsDocument).toApiTree().renderWithDiagnostics(
        RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
    )

    suspend fun generated(): List<String> = result().files.map { it.toString() }

    /** The file of the operation class of [path], which is the only class of its file. */
    fun List<String>.fileOf(path: String): String = single { "public class $path internal constructor" in it }

    /** The functions of the operation class of [path], with their return type: `fun json(): Pet`. */
    fun List<String>.functionsOf(path: String): List<String> =
        Regex("""public suspend ((?:operator )?fun \w+\([^)]*\)(?:: [\w.<>?]+)?)""").findAll(fileOf(path))
            .map { match -> match.groupValues[1].lines().joinToString(" ") { it.trim() } }.toList()

    test("the range of every media type after JSON returns the bytes it declares") {
        assertEquals(listOf("fun json(): Pet", "fun any(): ByteArray"), generated().functionsOf("JsonThenAny"))
    }

    test("the case of a status with two media types is built from the body it holds") {
        val file = generated().fileOf("NotFound")
        assertTrue("public data class NotFound(" in file, file)
        assertTrue("404 -> Response.NotFound(response.body())" in file, file)
    }

    test("two response media types with one name are numbered, with a warning") {
        assertEquals(listOf("fun textPlain(): String", "fun textPlain2(): Long"), generated().functionsOf("SameName"))
        assertEquals(
            listOf(
                "GET /same-name: the response media types text/plain and application/text-plain would both be the " +
                    "method 'textPlain', so application/text-plain is 'textPlain2'.",
            ),
            result().diagnostics.map { it.message }.filter { "/same-name" in it },
        )
    }

    test("a response media type named like a member of Any is numbered, with a warning") {
        assertEquals(
            listOf("fun json(): Pet", "fun hashCode2(): ByteArray", "fun toString2(): String"),
            generated().functionsOf("MembersOfAny"),
        )
        assertEquals(
            listOf(
                "GET /members-of-any: the method of the response media type application/hash-code would hide the " +
                    "member 'hashCode' of Any, so it is 'hashCode2'.",
                "GET /members-of-any: the method of the response media type application/to-string would hide the " +
                    "member 'toString' of Any, so it is 'toString2'.",
            ),
            result().diagnostics.map { it.message }.filter { "/members-of-any" in it },
        )
    }
}

private val jsonThenAny = """
    "/json-then-any": { "get": { "responses": { "200": { "description": "ok", "content": {
      "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } },
      "*/*": { "schema": { "type": "string", "format": "binary" } } } } } } }
"""

private val notFound = """
    "/not-found": { "get": { "responses": {
      "200": { "description": "ok", "content": {
        "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } } } },
      "404": { "description": "no", "content": {
        "application/json": { "schema": { "type": "object", "properties": { "message": { "type": "string" } } } },
        "application/problem+json": { "schema": { "type": "object", "properties": {
          "message": { "type": "string" } } } } } } } } }
"""

private val sameName = """
    "/same-name": { "get": { "responses": { "200": { "description": "ok", "content": {
      "text/plain": { "schema": { "type": "string" } },
      "application/text-plain": { "schema": { "type": "integer" } } } } } } }
"""

private val membersOfAny = """
    "/members-of-any": { "get": { "responses": { "200": { "description": "ok", "content": {
      "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } },
      "application/hash-code": { "schema": { "type": "string", "format": "binary" } },
      "application/to-string": { "schema": { "type": "string" } } } } } } }
"""

private val responseMediaTypeFindingsPaths = listOf(
    jsonThenAny,
    notFound,
    sameName,
    membersOfAny,
)

internal val responseMediaTypeFindingsDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "1" },
      "paths": { ${responseMediaTypeFindingsPaths.joinToString(",")} },
      "components": { "schemas": {
        "Pet": { "type": "object", "required": ["name"], "properties": { "name": { "type": "string" } } }
      } }
    }
"""
