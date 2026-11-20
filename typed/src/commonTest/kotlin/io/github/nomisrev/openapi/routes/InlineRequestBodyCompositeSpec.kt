package io.github.nomisrev.openapi.routes

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.registry.Registry
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * An inline request body that writes `type: object` next to `allOf`, `oneOf` or `anyOf` is the schema any other place
 * makes of those keywords (`issues/inline-request-body-composite-members-dropped.md`):
 *
 * - `allOf` is merged with the keywords next to it (linode.com, digitalocean.com), so the properties of its members
 *   are part of the body;
 * - branches that only list `required` properties constrain the object (GitHub's `PATCH /gists/{gist_id}`), which is
 *   generated with the warning that the constraint is not enforced;
 * - real branches without properties next to them are the union (portfoliooptimizer.io, zoom.us);
 * - real branches with properties next to them (GitHub's `check-runs`) are the union too, each case with those
 *   properties (`issues/union-sibling-properties-dropped.md`).
 */
val InlineRequestBodyCompositeSpec by testSuite {
    class Result(val body: Route.Body?, val warnings: List<String>)

    suspend fun body(schema: String): Result {
        val api = OpenAPI.fromJson(
            $$"""
            {
              "openapi": "3.0.3",
              "info": { "title": "Api", "version": "0.0.1" },
              "paths": {
                "/firewalls": {
                  "post": {
                    "requestBody": { "required": true, "content": { "application/json": { "schema": $$schema } } },
                    "responses": { "204": { "description": "ok" } }
                  }
                }
              },
              "components": {
                "schemas": {
                  "Firewall": {
                    "type": "object",
                    "description": "A firewall.",
                    "properties": { "label": { "type": "string" }, "tags": { "type": "array", "items": { "type": "string" } } }
                  }
                }
              }
            }
            """.trimIndent()
        )
        return Registry(api).use { registry ->
            with(registry) { Result(api.toRoutes().single().body?.defaultOrNull(), registry.warnings()) }
        }
    }

    val firewall = $$"""{ "$ref": "#/components/schemas/Firewall" }"""

    test("allOf of a \$ref with required and properties next to it has the member's properties") {
        val result = body(
            """
            {
              "type": "object",
              "allOf": [$firewall],
              "required": ["label"],
              "properties": { "devices": { "type": "object", "properties": { "linodes": { "type": "integer" } } } }
            }
            """.trimIndent()
        )
        val model = assertIs<Model.Object>(assertIs<Route.Body.SetBody>(result.body).type)
        assertEquals(setOf("label", "tags", "devices"), model.properties.keys)
        assertEquals(setOf("label"), model.properties.filterValues { it.isRequired }.keys)
        assertIs<NamingContext.Path>(model.context.head, "the body is the operation's own inline type")
        assertEquals(emptyList(), result.warnings)
    }

    test("allOf of inline members has the properties of every member") {
        val result = body(
            """
            {
              "type": "object",
              "allOf": [
                { "type": "object", "properties": { "name": { "type": "string" } } },
                { "properties": { "url": { "type": "string" }, "region": { "type": "string" } } }
              ],
              "required": ["name", "url"]
            }
            """.trimIndent()
        )
        val model = assertIs<Model.Object>(assertIs<Route.Body.SetBody>(result.body).type)
        assertEquals(setOf("name", "url", "region"), model.properties.keys)
        assertEquals(setOf("name", "url"), model.properties.filterValues { it.isRequired }.keys)
        assertEquals(emptyList(), result.warnings)
    }

    test("allOf of a single \$ref with nothing but type: object next to it is the referenced schema") {
        val result = body("""{ "type": "object", "allOf": [$firewall] }""")
        val model = assertIs<Route.Body.SetBody>(result.body).type
        assertEquals(
            "Firewall",
            (assertIs<Model.ContextHolder>(model).context.head as? NamingContext.Reference)?.name,
            model.toString(),
        )
        assertEquals(emptyList(), result.warnings)
    }

    test("anyOf of required-only branches is the object, with the warning that the constraint is not enforced") {
        val result = body(
            """
            {
              "type": "object",
              "properties": { "description": { "type": "string" }, "files": { "type": "object" } },
              "anyOf": [{ "required": ["description"] }, { "required": ["files"] }]
            }
            """.trimIndent()
        )
        val model = assertIs<Model.Object>(assertIs<Route.Body.SetBody>(result.body).type)
        assertEquals(setOf("description", "files"), model.properties.keys)
        val warning = result.warnings.single()
        assertTrue("only lists required properties" in warning, warning)
    }

    test("oneOf of real branches without properties next to it is the union of the branches") {
        val result = body(
            """
            {
              "type": "object",
              "oneOf": [
                {
                  "type": "object",
                  "properties": { "subject_digests": { "type": "array", "items": { "type": "string" } } },
                  "required": ["subject_digests"]
                },
                {
                  "type": "object",
                  "properties": { "attestation_ids": { "type": "array", "items": { "type": "integer" } } },
                  "required": ["attestation_ids"]
                }
              ]
            }
            """.trimIndent()
        )
        val union = assertIs<Model.Union>(assertIs<Route.Body.OverloadedBody>(result.body).type)
        assertEquals(2, union.cases.size)
        assertEquals(
            listOf(setOf("subject_digests"), setOf("attestation_ids")),
            union.cases.map { assertIs<Model.Object>(it.model).properties.keys },
        )
        assertEquals(emptyList(), result.warnings)
    }

    for (keyword in listOf("oneOf", "anyOf")) {
        test("$keyword of real branches with properties next to it is the union, each case with those properties") {
            val result = body(
                """
                {
                  "type": "object",
                  "required": ["name"],
                  "properties": {
                    "name": { "type": "string" },
                    "status": { "type": "string", "enum": ["queued", "in_progress", "completed"] },
                    "conclusion": { "type": "string" }
                  },
                  "$keyword": [
                    {
                      "properties": { "status": { "enum": ["completed"] } },
                      "required": ["status", "conclusion"],
                      "additionalProperties": true
                    },
                    { "properties": { "status": { "enum": ["queued", "in_progress"] } }, "additionalProperties": true }
                  ]
                }
                """.trimIndent()
            )
            val union = assertIs<Model.Union>(assertIs<Route.Body.OverloadedBody>(result.body).type)
            val cases = union.cases.map { assertIs<Model.Object>(it.model) }
            assertEquals(
                listOf(listOf("name", "status", "conclusion"), listOf("name", "status", "conclusion")),
                cases.map { it.properties.keys.toList() },
            )
            assertEquals(
                listOf(setOf("name", "status", "conclusion"), setOf("name")),
                cases.map { case -> case.properties.filterValues { it.isRequired }.keys },
            )
            assertEquals(
                listOf("Completed", "QueuedOrInProgress"),
                cases.map { (it.context.nested.last() as NamingContext.UnionCase).value },
            )
            assertEquals(emptyList(), result.warnings)
        }
    }
}
