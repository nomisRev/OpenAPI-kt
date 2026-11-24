package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.GenerationDiagnosticSeverity
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.renderWithDiagnostics
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * A server variable whose `default` is not one of the values of its `enum` (`issues/server-variable-enum-names.md`)
 * has no default: the caller passes it, and a warning names the server, the variable, the default and the members. An
 * entry was named after the default (``Environment.`{environment}` ``), which the enum does not have, so the client
 * did not compile. `ServerVariableDefaultNotInEnumRuntimeTest` builds the URLs.
 *
 * - `client/factory-server-variable-default-no-member`: a server without variables first, which stays the default
 *   server of the client. `environment` has no default, `region` (a member) and `account` (no enum) keep theirs.
 * - `client/factory-server-variable-default-no-member-first`: the server with such a variable is the first one, so the
 *   client has no default server: its constructors take the server.
 */
val serverVariableDefaultNotInEnumSpec by testSuite {
    renderSpec(
        serverVariableDefaultNotInEnumDocument(fixedFirst = true),
        "client/factory-server-variable-default-no-member",
    ) { apiTree, config -> apiTree.render(config) }

    renderSpec(
        serverVariableDefaultNotInEnumDocument(fixedFirst = false),
        "client/factory-server-variable-default-no-member-first",
    ) { apiTree, config -> apiTree.render(config) }

    test("a server variable default that is no member of its enum is no default, with a warning") {
        val result = OpenAPI.fromJson(serverVariableDefaultNotInEnumDocument(fixedFirst = true)).toApiTree()
            .renderWithDiagnostics(
                RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
            )
        val code = result.files.joinToString("\n") { it.toString() }
        assertContains(code, "val environment: Environment,")
        assertContains(code, "val region: Region = Region.Eu,")
        assertContains(code, "val account: String = \"acme\",")
        assertContains(code, "server: ApiServer = ApiServer.ApiExample,")
        assertFalse("`{environment}`" in code, code)
        assertEquals(
            listOf(
                """Default value "{environment}" of server variable 'environment' in """ +
                    """'https://{account}.{environment}.{region}.example.com' is not a member of the enum """ +
                    """["stable", "beta"] and is ignored: the variable has no default.""",
            ),
            result.diagnostics.map { it.message },
        )
        assertTrue(result.diagnostics.all { it.severity == GenerationDiagnosticSeverity.Warning })
    }

    test("a first server with such a variable is not the default server") {
        val result = OpenAPI.fromJson(serverVariableDefaultNotInEnumDocument(fixedFirst = false)).toApiTree()
            .renderWithDiagnostics(
                RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
            )
        val code = result.files.joinToString("\n") { it.toString() }
        assertContains(code, "public constructor(server: ApiServer) :")
        assertFalse("server: ApiServer =" in code, code)
        assertEquals(1, result.diagnostics.size, result.diagnostics.toString())
    }
}

private fun serverVariableDefaultNotInEnumDocument(fixedFirst: Boolean): String {
    val fixed = """{ "url": "https://api.example.com" }"""
    val variable = """
        {
          "url": "https://{account}.{environment}.{region}.example.com",
          "description": "Account",
          "variables": {
            "account": { "default": "acme" },
            "environment": { "default": "{environment}", "enum": ["stable", "beta"] },
            "region": { "default": "eu", "enum": ["eu", "us"] }
          }
        }
    """.trimIndent()
    val servers = if (fixedFirst) "$fixed, $variable" else "$variable, $fixed"
    return """
        {
          "openapi": "3.0.3",
          "info": { "title": "Api", "version": "0.0.1" },
          "servers": [$servers],
          "paths": { "/ping": { "get": { "responses": { "204": { "description": "ok" } } } } }
        }
    """.trimIndent()
}
