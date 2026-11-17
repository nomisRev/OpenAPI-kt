package io.github.nomisrev.transformers

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.parser.Schema
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.toModel
import io.github.nomisrev.openapi.routes.SchemaContext
import io.github.nomisrev.openapi.transformers.merge
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.serialization.json.JsonPrimitive

/**
 * The `x-` keywords of a schema ([Schema.extensions]) change no model: schemas that differ only in them are the same
 * schema. The `x-` keywords of an `allOf` merge are those of both members; on a clash the later member's value wins.
 */
val SchemaExtensionsSpec by testSuite {
    val api = OpenAPI.fromJson("""{"openapi":"3.1.0","info":{"title":"merge","version":"1"},"paths":{}}""")

    suspend fun merge(first: Schema, second: Schema): Schema =
        Registry(api).use { registry -> with(registry.scope()) { first.merge(second) } }

    test("merging two schemas keeps the extensions of both, the later one winning a clash") {
        val first = Schema.string.copy(extensions = mapOf("x-a" to JsonPrimitive(1), "x-clash" to JsonPrimitive("first")))
        val second = Schema.string.copy(
            minLength = 1,
            extensions = mapOf("x-b" to JsonPrimitive(2), "x-clash" to JsonPrimitive("second")),
        )
        assertEquals(
            Schema.string.copy(
                minLength = 1,
                extensions = mapOf("x-a" to JsonPrimitive(1), "x-clash" to JsonPrimitive("second"), "x-b" to JsonPrimitive(2)),
            ),
            merge(first, second),
        )
    }

    test("merging two schemas that differ only in their extensions keeps the extensions of both") {
        val first = Schema.string.copy(extensions = mapOf("x-a" to JsonPrimitive(1)))
        val second = Schema.string.copy(extensions = mapOf("x-b" to JsonPrimitive(2)))
        assertEquals(
            Schema.string.copy(extensions = mapOf("x-a" to JsonPrimitive(1), "x-b" to JsonPrimitive(2))),
            merge(first, second),
        )
    }

    test("oneOf members that differ only in their extensions are one case") {
        val document = """
            {
              "openapi": "3.1.0",
              "info": { "title": "test", "version": "1.0.0" },
              "paths": {},
              "components": {
                "schemas": {
                  "Value": {
                    "oneOf": [
                      { "type": "string", "x-first": 1 },
                      { "type": "string", "x-second": 2 },
                      { "type": "integer" }
                    ]
                  }
                }
              }
            }
        """.trimIndent()
        val model = Registry(OpenAPI.fromJson(document)).use { registry ->
            with(registry) {
                ReferenceOr.schema("Value").toModel(NamingContext.reference("Value", SchemaContext.Null), SchemaContext.Write)
            }
        }
        assertEquals(2, assertIs<Model.Union>(model).cases.size, "$model")
    }
}
