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
 * The `default` of a list of an enum with an entry that is no member of the enum is no default
 * (`issues/enum-default-not-in-enum.md`): the whole default is ignored, not the entry alone, since a default with
 * fewer entries is a value the document does not state. A warning names the schema, the default, the entry and the
 * members. A name was invented for the entry (`States.All`), which the enum does not have.
 * `EnumListDefaultNotInEnumRuntimeTest` sends the requests.
 *
 * - `states` (a parameter and a required property): the default `["open", "all"]` next to the members `open` and
 *   `closed`. The parameter is `null` by default and the property has no default.
 * - `Filter.kinds`: a default whose entries are all members stays.
 */
val enumListDefaultNotInEnumSpec by testSuite {
    renderSpec(enumListDefaultNotInEnumDocument, "client/enum-list-default-no-member") { apiTree, config ->
        apiTree.render(config)
    }

    test("a list default with an entry that is no member of its enum is no default, with a warning for each") {
        val result = OpenAPI.fromJson(enumListDefaultNotInEnumDocument).toApiTree().renderWithDiagnostics(
            RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
        )
        val code = result.files.joinToString("\n") { it.toString() }
        assertContains(code, "states: List<States>? = null")
        assertContains(code, "val states: List<States>,")
        assertContains(code, "val kinds: List<Kinds> = listOf(Kinds.Task, Kinds.Bug)")
        assertFalse("States.All" in code, code)
        assertFalse("States.Open" in code, code)
        assertEquals(
            setOf(
                """Default value ["open","all"] at GET /issues.RouteParam(name=states) is ignored: its entry "all" is not a member of the enum ["open", "closed"].""",
                """Default value ["open","all"] at Filter.states is ignored: its entry "all" is not a member of the enum ["open", "closed"].""",
            ),
            result.diagnostics.map { it.message }.toSet(),
        )
        assertTrue(result.diagnostics.all { it.severity == GenerationDiagnosticSeverity.Warning })
    }
}

private val enumListDefaultNotInEnumDocument = $$"""
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/issues": {
          "get": {
            "parameters": [
              { "in": "query", "name": "states", "schema": { "type": "array", "default": ["open", "all"],
                "items": { "type": "string", "enum": ["open", "closed"] } } }
            ],
            "responses": { "204": { "description": "ok" } }
          },
          "post": {
            "requestBody": { "required": true, "content": { "application/json": { "schema": {
              "$ref": "#/components/schemas/Filter"
            } } } },
            "responses": { "204": { "description": "ok" } }
          }
        }
      },
      "components": {
        "schemas": {
          "Filter": {
            "type": "object",
            "required": ["states", "kinds"],
            "properties": {
              "states": { "type": "array", "default": ["open", "all"],
                "items": { "type": "string", "enum": ["open", "closed"] } },
              "kinds": { "type": "array", "default": ["task", "bug"],
                "items": { "type": "string", "enum": ["bug", "task"] } }
            }
          }
        }
      }
    }
    """.trimIndent()
