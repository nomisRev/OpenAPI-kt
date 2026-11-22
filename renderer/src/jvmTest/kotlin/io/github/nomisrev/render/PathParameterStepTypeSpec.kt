package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertContains
import kotlin.test.assertEquals

/**
 * The inline type of a path parameter (a list of an inline enum) is declared in the class of the parameter's own step,
 * and every class below that stores the parameter refers to it there. It was referred to under the class of the last
 * segment of the operation's path, which is the class that declares it only when the parameter is the last segment
 * (`issues/path-parameter-inline-type-declared-in-own-step-referenced-in-last.md`).
 *
 * - `/b/{pkg}/{file}`: a parameter follows the parameter.
 * - `/lit/{pkg}/f`: a literal follows it.
 * - `/last/{pkg}`: the parameter is the last segment, which was right already.
 * - `/two/{first}/{second}/x`: two such parameters, each declared in its own step.
 * - `/renamed/{pkg}` and `/renamed/{pkg}/{file}`: a string in one operation and a list of an enum in the other, which
 *   are two steps, the second with a renamed class.
 *
 * `PathParameterStepTypeRuntimeTest` checks the requests.
 */
val pathParameterStepTypeSpec by testSuite {
    renderSpec(pathParameterStepTypeDocument, "client/path-parameter-step-type") { apiTree, config ->
        apiTree.render(config)
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun code(): String =
        OpenAPI.fromJson(pathParameterStepTypeDocument).toApiTree().render(config).joinToString("\n") { it.toString() }

    /** The types that the navigation functions and the stored path parameters of the generated code have, by name. */
    suspend fun parameterTypes(name: String): Set<String> =
        Regex("""\b_?$name: (List<[\w.]+>)""").findAll(code()).map { it.groupValues[1] }.toSet()

    test("a path parameter's type is referred to in the class of its step when a parameter follows") {
        // `B.pkg(pkg: List<PkgPath.Pkg>)` outside the step, `_pkg: List<Pkg>` in the step and below it.
        assertContains(code(), "public fun pkg(pkg: List<PkgPath.Pkg>): PkgPath")
        // `/renamed`: the step of the list is `PkgPath2`, next to the step of the string.
        assertContains(code(), "public fun pkg2(pkg: List<PkgPath2.Pkg>): PkgPath2")
        assertEquals(setOf("List<PkgPath.Pkg>", "List<PkgPath2.Pkg>", "List<Pkg>"), parameterTypes("pkg"))
    }

    test("each of two path parameters is referred to in the class of its own step") {
        assertEquals(setOf("List<FirstPath.First>", "List<First>"), parameterTypes("first"))
        assertEquals(setOf("List<SecondPath.Second>", "List<Second>"), parameterTypes("second"))
    }
}

private fun enumList(name: String, vararg values: String): String =
    """{ "in": "path", "name": "$name", "required": true, "schema": { "type": "array", "items": {
        "type": "string", "enum": [${values.joinToString { "\"$it\"" }}] } } }"""

private fun string(name: String): String =
    """{ "in": "path", "name": "$name", "required": true, "schema": { "type": "string" } }"""

private fun operation(method: String, vararg parameters: String): String =
    """"$method": { "parameters": [ ${parameters.joinToString()} ], "responses": { "204": { "description": "ok" } } }"""

internal val pathParameterStepTypeDocument = """
    {
      "openapi": "3.0.0",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/b/{pkg}/{file}": { ${operation("put", enumList("pkg", "x", "y"), string("file"))} },
        "/lit/{pkg}/f": { ${operation("get", enumList("pkg", "x", "y"))} },
        "/last/{pkg}": { ${operation("get", enumList("pkg", "x", "y"))} },
        "/two/{first}/{second}/x": { ${operation("get", enumList("first", "a", "b"), enumList("second", "c", "d"))} },
        "/renamed/{pkg}": { ${operation("get", string("pkg"))} },
        "/renamed/{pkg}/{file}": { ${operation("put", enumList("pkg", "x", "y"), string("file"))} }
      }
    }
""".trimIndent()
