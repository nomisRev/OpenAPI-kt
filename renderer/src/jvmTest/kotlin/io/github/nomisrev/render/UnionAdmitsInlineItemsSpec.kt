package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Two inline unions of the responses of one operation whose cases have one name (`Ok.One`, `UnprocessableEntity.One`),
 * the second with an array of inline objects (nexmo.com:reports): the check of that case asks the check of its items,
 * which was not generated, so the client did not compile. The cases have one context, and what the second contains
 * was not collected.
 * `UnionAdmitsInlineItemsRuntimeTest` decodes the response.
 */
val unionAdmitsInlineItemsSpec by testSuite {
    renderSpec(unionAdmitsInlineItemsDocument, "client/union-admits-inline-items") { apiTree, config -> apiTree.render(config) }

    test("every check that is called is generated") {
        val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))
        val code = OpenAPI.fromJson(unionAdmitsInlineItemsDocument).toApiTree().render(config).joinToString("\n") { it.toString() }
        assertTrue("fun admits" in code, "Expected checks in the generated code")
        val declared = Regex("""fun (admits\w+)\(""").findAll(code).map { it.groupValues[1] }.toSet()
        val called = Regex("""\b(admits\w+)\(""").findAll(code).map { it.groupValues[1] }.toSet()
        assertEquals(emptySet(), called - declared)
    }
}

private val problem = """
    { "properties": {
      "title": { "type": "string" },
      "invalid_parameters": { "type": "array", "items": { "type": "object", "properties": {
        "name": { "type": "string" }, "reason": { "type": "string" } } } } } }
    """.trimIndent()

private val unionAdmitsInlineItemsDocument = """
    {
      "openapi": "3.1.0",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": { "/records": { "get": { "responses": {
        "200": { "description": "ok", "content": { "application/json": { "schema": { "oneOf": [
          { "properties": { "id": { "type": "string" } } },
          { "properties": { "id": { "type": "string" } } },
          { "properties": { "x": { "type": "string" } } }
        ] } } } },
        "422": { "description": "no", "content": { "application/json": { "schema": { "oneOf": [
          $problem,
          $problem,
          { "properties": { "title": { "type": "string" }, "detail": { "type": "string" } } }
        ] } } } }
      } } } }
    }
    """.trimIndent()
