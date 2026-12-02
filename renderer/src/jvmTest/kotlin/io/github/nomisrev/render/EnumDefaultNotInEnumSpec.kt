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
 * A `default` that is not one of the values of its `enum` is no default: the parameter or property is generated
 * without it, and a warning names the schema, the default and the members. A name was invented for the default, which
 * was no entry (`How.Predicted`) or, for `no` next to the member ` no`, the entry of another member, so the client
 * sent ` no` by default. `EnumDefaultNotInEnumRuntimeTest` sends the requests.
 *
 * - `how`, `source`, `tba`: a default that is no member and whose name is no entry.
 * - `test`: the default `no` next to the member ` no`: one Kotlin name, two values.
 * - `mode`: a component enum with a default that is no member.
 * - `kept`: a valid default on an optional query parameter is omitted.
 * - `Record`: a required property with a default that is no member has no default, and one with a default that is a
 *   member keeps it.
 */
val enumDefaultNotInEnumSpec by testSuite {
    renderSpec(enumDefaultNotInEnumDocument, "client/enum-default-no-member") { apiTree, config ->
        apiTree.render(config)
    }

    test("a default that is no member of its enum is no default, with a warning for each") {
        val result = OpenAPI.fromJson(enumDefaultNotInEnumDocument).toApiTree().renderWithDiagnostics(
            RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
        )
        val code = result.files.joinToString("\n") { it.toString() }
        assertContains(code, "how: How? = null")
        assertContains(code, "source: Source? = null")
        assertContains(code, "tba: Tba? = null")
        assertContains(code, "test: Test? = null")
        assertContains(code, "mode: Mode? = null")
        assertContains(code, "kept: Kept? = null")
        assertContains(code, "val status: Status,")
        assertContains(code, "val kind: Kind = Kind.A")
        assertFalse("Test.No" in code, code)
        assertEquals(
            setOf(
                """Default value "predicted" at DELETE /documents.RouteParam(name=how) is not a member of the enum ["FULL", "SOURCE_FILES"] and is ignored.""",
                """Default value "" at DELETE /documents.RouteParam(name=source) is not a member of the enum ["a", " b"] and is ignored.""",
                """Default value "no if date parameter sent, yes otherwise" at DELETE /documents.RouteParam(name=tba) is not a member of the enum ["yes", " no"] and is ignored.""",
                """Default value "no" at DELETE /documents.RouteParam(name=test) is not a member of the enum ["yes", " no"] and is ignored.""",
                """Default value "medium" at Mode is not a member of the enum ["fast", "slow"] and is ignored.""",
                """Default value "none" at Record.status is not a member of the enum ["delivered", "expired"] and is ignored.""",
            ),
            result.diagnostics.map { it.message }.toSet(),
        )
        assertTrue(result.diagnostics.all { it.severity == GenerationDiagnosticSeverity.Warning })
    }
}

private val enumDefaultNotInEnumDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/documents": {
          "delete": {
            "parameters": [
              { "in": "query", "name": "how", "schema": { "type": "string", "default": "predicted", "enum": ["FULL", "SOURCE_FILES"] } },
              { "in": "query", "name": "source", "schema": { "type": "string", "default": "", "enum": ["a", " b"] } },
              { "in": "query", "name": "tba", "schema": { "type": "string", "default": "no if date parameter sent, yes otherwise", "enum": ["yes", " no"] } },
              { "in": "query", "name": "test", "schema": { "type": "string", "default": "no", "enum": ["yes", " no"] } },
              { "in": "query", "name": "mode", "schema": { "${'$'}ref": "#/components/schemas/Mode" } },
              { "in": "query", "name": "kept", "schema": { "type": "string", "default": "b", "enum": ["a", "b"] } }
            ],
            "responses": { "204": { "description": "ok" } }
          },
          "post": {
            "requestBody": { "required": true, "content": { "application/json": { "schema": {
              "${'$'}ref": "#/components/schemas/Record"
            } } } },
            "responses": { "204": { "description": "ok" } }
          }
        }
      },
      "components": {
        "schemas": {
          "Mode": { "type": "string", "default": "medium", "enum": ["fast", "slow"] },
          "Record": {
            "type": "object",
            "required": ["status", "kind"],
            "properties": {
              "status": { "type": "string", "default": "none", "enum": ["delivered", "expired"] },
              "kind": { "type": "string", "default": "a", "enum": ["a", "b"] }
            }
          }
        }
      }
    }
    """.trimIndent()
