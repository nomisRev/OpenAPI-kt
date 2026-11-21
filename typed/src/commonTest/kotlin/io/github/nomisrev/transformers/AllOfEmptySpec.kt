package io.github.nomisrev.transformers

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.toModel
import io.github.nomisrev.openapi.routes.SchemaContext
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** `allOf: []` has no member a value must validate against: the schema is what its other keywords say. */
val allOfEmptySpec by testSuite {
    suspend fun model(schema: String): Model {
        val document = """
            {
              "openapi": "3.1.0",
              "info": { "title": "test", "version": "1.0.0" },
              "paths": {},
              "components": { "schemas": { "Thing": $schema } }
            }
        """.trimIndent()
        return Registry(OpenAPI.fromJson(document)).use { registry ->
            with(registry) {
                ReferenceOr.schema("Thing").toModel(NamingContext.reference("Thing", SchemaContext.Null), SchemaContext.Read)
            }
        }
    }

    test("an empty allOf next to properties is the object") {
        val model = model("""{ "allOf": [], "type": "object", "properties": { "a": { "type": "string" } } }""")
        assertEquals(setOf("a"), assertIs<Model.Object>(model, "$model").properties.keys)
    }

    test("an empty allOf alone is any JSON value") {
        val model = model("""{ "allOf": [] }""")
        assertIs<Model.FreeFormJson>((model as? Model.Object)?.properties?.values?.singleOrNull()?.model ?: model, "$model")
    }
}
