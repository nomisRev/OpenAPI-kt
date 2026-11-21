package io.github.nomisrev.transformers

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.toModel
import io.github.nomisrev.openapi.routes.SchemaContext
import kotlin.test.assertEquals

/**
 * What a composite schema says that the generated type does not: reported, not left out silently
 * (`issues/review-allof-oneof-anyof-2026-11-21.md`, 11 and 13).
 */
val compositionWarningsSpec by testSuite {
    fun ref(name: String): String = """{ "${'$'}ref": "#/components/schemas/$name" }"""

    suspend fun warnings(name: String, schemas: String): List<String> {
        val document = """
            {
              "openapi": "3.1.0",
              "info": { "title": "test", "version": "1.0.0" },
              "paths": {},
              "components": { "schemas": { $schemas } }
            }
        """.trimIndent()
        return Registry(OpenAPI.fromJson(document)).use { registry ->
            with(registry) {
                val _ = ReferenceOr.schema(name).toModel(NamingContext.reference(name, SchemaContext.Null), SchemaContext.Read)
            }
            registry.warnings()
        }
    }

    test("`not` is reported: the type admits what it excludes") {
        assertEquals(
            listOf("Schema NotAString: `not` is not generated, so the type also admits the values it excludes."),
            warnings("NotAString", """"NotAString": { "not": { "type": "string" } }"""),
        )
    }

    test("`not` as a member of an allOf is reported too") {
        val warnings = warnings(
            "Thing",
            """
            "Base": { "type": "object", "properties": { "a": { "type": "string" } } },
            "Thing": { "allOf": [${ref("Base")}, { "not": { "required": ["z"] } }] }
            """,
        )
        assertEquals(
            listOf("Schema Thing: `not` is not generated, so the type also admits the values it excludes."),
            warnings,
        )
    }

    test("a discriminator mapping entry for a schema that is no branch of the union is reported") {
        val warnings = warnings(
            "Pet",
            """
            "Cat": { "type": "object", "required": ["kind"], "properties": { "kind": { "type": "string" } } },
            "Dog": { "type": "object", "required": ["kind"], "properties": { "kind": { "type": "string" } } },
            "Bird": { "type": "object", "required": ["kind"], "properties": { "kind": { "type": "string" } } },
            "Pet": { "oneOf": [${ref("Cat")}, ${ref("Dog")}], "discriminator": { "propertyName": "kind", "mapping": {
              "cat": "#/components/schemas/Cat", "dog": "#/components/schemas/Dog", "bird": "#/components/schemas/Bird" } } }
            """,
        )
        assertEquals(
            listOf(
                "Union Pet: its discriminator maps 'bird' to '#/components/schemas/Bird', which is no branch of the " +
                    "union. No case is generated for it, and a value with that tag is refused."
            ),
            warnings,
        )
    }
}
