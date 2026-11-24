package io.github.nomisrev

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.namingPathParametersWithoutIdentifier
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.parser.Parameter
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals

/**
 * A path parameter whose name has no letter or digit (`{...}`, `{--}`, `{}`) names nothing a generator can use: it is
 * named `path0`, `path1`, … by its position among such parameters of the path, with a warning
 * (`issues/parameter-name-empty-or-not-an-identifier.md`). The name of a path parameter is never sent.
 */
val PathParameterWithoutIdentifierSpec by testSuite {
    test("template expressions without a letter or digit are numbered in the order of the path") {
        assertEquals("/a/{id}" to emptyMap(), namingPathParametersWithoutIdentifier("/a/{id}"))
        assertEquals("/a/{insight_id:}" to emptyMap(), namingPathParametersWithoutIdentifier("/a/{insight_id:}"))
        assertEquals(
            "/files/{path0}" to mapOf("..." to "path0"),
            namingPathParametersWithoutIdentifier("/files/{...}"),
        )
        assertEquals(
            "/pairs/{path0}/{path1}.{path2}" to mapOf("--" to "path0", "..." to "path1", "" to "path2"),
            namingPathParametersWithoutIdentifier("/pairs/{--}/{...}.{}"),
        )
    }

    test("a number that a parameter of the path has is not taken again") {
        assertEquals(
            "/a/{path0}/{path1}" to mapOf("..." to "path1"),
            namingPathParametersWithoutIdentifier("/a/{path0}/{...}"),
        )
    }

    test("the route has the named parameter, declared on the operation or on the path, and a warning") {
        val tree = OpenAPI.fromJson(
            """
            { "openapi": "3.0.3", "info": { "title": "Repro", "version": "1" },
              "paths": { "/pairs/{--}/{...}": {
                "parameters": [{ "name": "--", "in": "path", "required": true, "schema": { "type": "integer" } }],
                "get": {
                  "parameters": [{ "name": "...", "in": "path", "required": true, "schema": { "type": "string" } }],
                  "responses": { "204": { "description": "ok" } } } } } }
            """.trimIndent()
        ).toApiTree()
        val route = tree.children.single().children.single().children.single().operations.values.single()
        assertEquals("/pairs/{path0}/{path1}", route.path)
        assertEquals(
            listOf("path0" to Parameter.Input.Path, "path1" to Parameter.Input.Path),
            route.parameters.map { it.name to it.input },
        )
        val written = "The path is requested as written."
        assertEquals(
            listOf(
                "Path '/pairs/{--}/{...}': the path parameter '--' has no letter or digit, so it is generated as 'path0'. $written",
                "Path '/pairs/{--}/{...}': the path parameter '...' has no letter or digit, so it is generated as 'path1'. $written",
            ),
            tree.warnings,
        )
    }
}
