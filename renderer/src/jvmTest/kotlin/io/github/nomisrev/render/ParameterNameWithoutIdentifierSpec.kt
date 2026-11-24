package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.GenerationDiagnosticSeverity
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateClientWithDiagnostics
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Parameter names that are no identifier (`issues/parameter-name-empty-or-not-an-identifier.md`). A name without a
 * letter or digit (`""`, `...`, `--`) is an argument named after its location and its position among such parameters
 * of the operation, counted from 0, and is sent under the name the document gives. It was the argument `_`, which did
 * not compile. `ParameterNameWithoutIdentifierRuntimeTest` sends the requests.
 *
 * - `/customers`: the optional query parameter `""` (brainbi.net) is `query0`.
 * - `/content`: the required query parameter `...` (orthanc-server.com) is `query0`.
 * - `/many`: `""`, `...` and `_` in the query are `query0`, `query1`, `query2`; the header `--` is `header0`, the
 *   cookie `__` is `cookie0`.
 * - `/taken`: next to a parameter that is named `query0`, `...` is `query1`.
 * - `/insights/{insight_id:}`: argument `insightId`, class `InsightIdPath` (rapidapi.com:idealspot-geodata).
 * - `/files/{...}` and `/pairs/{--}/{...}`: `path0`, and `path0` and `path1`.
 */
val parameterNameWithoutIdentifierSpec by testSuite {
    renderSpec(
        parameterNameWithoutIdentifierDocument,
        "client/parameter-name-without-identifier",
    ) { apiTree, config -> apiTree.render(config) }

    test("an argument or path parameter that is named after its location is reported") {
        val result = OpenAPI.fromJson(parameterNameWithoutIdentifierDocument).toApiTree().generateClientWithDiagnostics(
            RenderConfig(modelPackage = "test", apiPackage = "test", targets = setOf(KmpTarget.JVM))
        )
        val located = "the name has no letter or digit, so the argument is named after its location and its " +
            "position among such parameters of the operation."
        val path = "The path is requested as written."
        assertEquals(
            listOf(
                "GET /customers: parameter '' (in query) is generated as argument 'query0': $located",
                "GET /content: parameter '...' (in query) is generated as argument 'query0': $located",
                "GET /many: parameter '' (in query) is generated as argument 'query0': $located",
                "GET /many: parameter '...' (in query) is generated as argument 'query1': $located",
                "GET /many: parameter '_' (in query) is generated as argument 'query2': $located",
                "GET /many: parameter '--' (in header) is generated as argument 'header0': $located",
                "GET /many: parameter '__' (in cookie) is generated as argument 'cookie0': $located",
                "GET /taken: parameter '...' (in query) is generated as argument 'query1': $located",
                "Path '/files/{...}': the path parameter '...' has no letter or digit, so it is generated as 'path0'. $path",
                "Path '/pairs/{--}/{...}': the path parameter '--' has no letter or digit, so it is generated as 'path0'. $path",
                "Path '/pairs/{--}/{...}': the path parameter '...' has no letter or digit, so it is generated as 'path1'. $path",
                "Path '/insights/{insight_id:}' has the template expression '{insight_id:}', which is not a plain " +
                    "parameter name. It is generated as a path parameter named 'insight_id:'.",
                "Path '/insights/{insight_id:}/query' has the template expression '{insight_id:}', which is not a plain " +
                    "parameter name. It is generated as a path parameter named 'insight_id:'.",
            ).sorted(),
            result.diagnostics.map { it.message }.sorted(),
        )
        assertTrue(result.diagnostics.all { it.severity == GenerationDiagnosticSeverity.Warning })
    }
}

private fun parameter(name: String, location: String, required: Boolean = false): String =
    """{ "name": "$name", "in": "$location", "required": $required, "schema": { "type": "string" } }"""

private fun get(vararg parameters: String): String =
    """{ "get": { "parameters": [${parameters.joinToString()}], "responses": { "204": { "description": "ok" } } } }"""

private val parameterNameWithoutIdentifierDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/customers": ${get(parameter("", "query"))},
        "/content": ${get(parameter("...", "query", required = true))},
        "/many": ${get(
            parameter("", "query"),
            parameter("...", "query"),
            parameter("_", "query"),
            parameter("--", "header"),
            parameter("__", "cookie"),
        )},
        "/taken": ${get(parameter("query0", "query"), parameter("...", "query"))},
        "/insights/{insight_id:}": ${get(parameter("insight_id:", "path", required = true))},
        "/insights/{insight_id:}/query": ${get(parameter("insight_id:", "path", required = true))},
        "/files/{...}": ${get(parameter("...", "path", required = true))},
        "/pairs/{--}/{...}": ${get(parameter("--", "path", required = true), parameter("...", "path", required = true))}
      }
    }
    """.trimIndent()
