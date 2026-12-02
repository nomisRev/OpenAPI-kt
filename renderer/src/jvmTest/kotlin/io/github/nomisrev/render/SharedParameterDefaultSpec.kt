package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render

/**
 * The inline type of a parameter that operations of one path share
 * (`issues/shared-inline-parameter-types-of-one-name-declared-twice.md`) is compared without its `default`: the
 * default is a property of the argument, not of the type. Two operations with `default: live` and two without declared
 * two enums `Mode` in the class of the path, which did not compile. `SharedParameterDefaultRuntimeTest` sends the
 * requests.
 *
 * - `/p`: four operations, two with the default (atlassian.com:jira): all four share `P.Mode` and omit an unset query argument.
 * - `/`: the same for the class of the client.
 * - `/one`: two operations with the default and one without share `One.Mode` too.
 * - `/differ`: two groups that really differ (`enum [a, b]` twice, `enum [c, d]` twice). The first group, in the order
 *   of the methods, keeps the class of the path and the name (`Differ.Mode` of `delete` and `put`); the operations of
 *   the later group declare their own (`Differ.Get.Mode`, `Differ.Post.Mode`), as an unshared parameter does.
 */
val sharedParameterDefaultSpec by testSuite {
    renderSpec(
        sharedParameterDefaultDocument,
        "client/shared-parameter-default",
    ) { apiTree, config -> apiTree.render(config) }
}

private fun operation(schema: String): String =
    """{ "parameters": [{ "in": "query", "name": "mode", "schema": $schema }],
            "responses": { "204": { "description": "ok" } } }"""

private val WITH_DEFAULT = operation("""{ "type": "string", "enum": ["live", "draft"], "default": "live" }""")
private val WITHOUT_DEFAULT = operation("""{ "type": "string", "enum": ["live", "draft"] }""")
private val A_B = operation("""{ "type": "string", "enum": ["a", "b"] }""")
private val C_D = operation("""{ "type": "string", "enum": ["c", "d"] }""")

private val sharedParameterDefaultDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/p": { "get": $WITH_DEFAULT, "post": $WITH_DEFAULT, "delete": $WITHOUT_DEFAULT, "put": $WITHOUT_DEFAULT },
        "/": { "get": $WITH_DEFAULT, "post": $WITH_DEFAULT, "delete": $WITHOUT_DEFAULT, "put": $WITHOUT_DEFAULT },
        "/one": { "get": $WITH_DEFAULT, "post": $WITH_DEFAULT, "put": $WITHOUT_DEFAULT },
        "/differ": { "get": $A_B, "post": $A_B, "delete": $C_D, "put": $C_D }
      }
    }
    """.trimIndent()
