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
import kotlin.test.assertTrue

/**
 * `default` is an annotation, so members of an `allOf` that give different defaults do not contradict each other,
 * but a generated property has one default. The first one is generated, with a warning that names both.
 */
val allOfDefaultSpec by testSuite {
    suspend fun property(schema: String): Pair<Model, List<String>> =
        Registry(
            OpenAPI.fromJson(
                """{ "openapi": "3.0.3", "info": { "title": "t", "version": "1" }, "paths": {}, "components": { "schemas": {
                    "Thing": { "type": "object", "properties": { "v": $schema } } } } }"""
            )
        ).use { registry ->
            val thing = with(registry) {
                ReferenceOr.schema("Thing")
                    .toModel(NamingContext.reference("Thing", SchemaContext.Null), SchemaContext.Write)
            }
            assertIs<Model.Object>(thing).properties.getValue("v").model to registry.warnings()
        }

    fun Model.default(): String = assertIs<Model.Primitive.String>(this).default.toString()

    test("different defaults of two members generate the first, with a warning") {
        val [model, warnings] = property(
            """{ "allOf": [{ "type": "string", "default": "first" }, { "type": "string", "default": "second" }] }"""
        )
        assertTrue("first" in model.default() && "second" !in model.default(), model.default())
        val warning = warnings.single()
        assertTrue("first" in warning && "second" in warning && "default" in warning, warning)
    }

    test("the same default in two members is no conflict") {
        val [model, warnings] = property(
            """{ "allOf": [{ "type": "string", "default": "same" }, { "type": "string", "default": "same" }] }"""
        )
        assertTrue("same" in model.default(), model.default())
        assertEquals(emptyList(), warnings)
    }

    test("a default of one member only is generated without a warning") {
        val [model, warnings] = property(
            """{ "allOf": [{ "type": "string" }, { "type": "string", "default": "only" }] }"""
        )
        assertTrue("only" in model.default(), model.default())
        assertEquals(emptyList(), warnings)
    }

    test("a default next to the allOf is the default of the schema") {
        val [model, warnings] = property("""{ "allOf": [{ "type": "string" }, { "maxLength": 9 }], "default": "own" }""")
        assertTrue("own" in model.default(), model.default())
        assertEquals(emptyList(), warnings)
    }

    test("a default next to the allOf is generated over a member's, without a warning") {
        val [model, warnings] = property(
            """{ "allOf": [{ "type": "string", "default": "member" }, { "maxLength": 9 }], "default": "own" }"""
        )
        assertTrue("own" in model.default() && "member" !in model.default(), model.default())
        assertEquals(emptyList(), warnings)
    }
}

/**
 * FastAPI writes the default of a parameter or property whose type is a component as
 * `{allOf: [{$ref: Sort}], default: "asc"}`, and OpenAPI 3.1 as `{$ref: Sort, default: "asc"}`. Both are that use of
 * the component with a default of its own: the type stays the component, and other uses keep theirs.
 */
val referenceDefaultSpec by testSuite {
    suspend fun properties(version: String, properties: String): Pair<Map<String, Model>, List<String>> =
        Registry(
            OpenAPI.fromJson(
                """{ "openapi": "$version", "info": { "title": "t", "version": "1" }, "paths": {}, "components": { "schemas": {
                    "Sort": { "type": "string", "enum": ["asc", "desc"] },
                    "Limit": { "type": "integer", "format": "int32" },
                    "Nested": { "type": "object", "properties": { "a": { "type": "string" } } },
                    "Thing": { "type": "object", "properties": { $properties } } } } }"""
            )
        ).use { registry ->
            val thing = with(registry) {
                ReferenceOr.schema("Thing")
                    .toModel(NamingContext.reference("Thing", SchemaContext.Null), SchemaContext.Write)
            }
            assertIs<Model.Object>(thing).properties.mapValues { it.value.model } to registry.warnings()
        }

    val sort = NamingContext.reference("Sort", SchemaContext.Null)

    test("a default next to an allOf of one reference is the default of that use of the component") {
        val [models, warnings] = properties(
            "3.0.3",
            """"sorted": { "allOf": [{ "${'$'}ref": "#/components/schemas/Sort" }], "default": "asc" },
               "other": { "${'$'}ref": "#/components/schemas/Sort" }"""
        )
        val sorted = assertIs<Model.Enum>(models.getValue("sorted"))
        assertEquals(sort, sorted.context)
        assertEquals("asc", (sorted.default as? Model.Default.Value)?.value.toString())
        assertIs<Model.Reference>(models.getValue("other"))
        assertEquals(emptyList(), warnings)
    }

    test("a default next to an allOf of a reference and a description is the default of that use") {
        val [models, _] = properties(
            "3.0.3",
            """"sorted": { "allOf": [{ "${'$'}ref": "#/components/schemas/Sort" }, { "description": "The order" }], "default": "desc" }"""
        )
        val sorted = assertIs<Model.Enum>(models.getValue("sorted"))
        assertEquals(sort, sorted.context)
        assertEquals("desc", (sorted.default as? Model.Default.Value)?.value.toString())
    }

    test("a default next to a reference is the default of that use of the component") {
        val [models, _] = properties(
            "3.1.0",
            """"sorted": { "${'$'}ref": "#/components/schemas/Sort", "default": "asc" },
               "other": { "${'$'}ref": "#/components/schemas/Sort" }"""
        )
        val sorted = assertIs<Model.Enum>(models.getValue("sorted"))
        assertEquals(sort, sorted.context)
        assertEquals("asc", (sorted.default as? Model.Default.Value)?.value.toString())
        assertIs<Model.Reference>(models.getValue("other"))
    }

    test("a component that is an allOf of one reference with a default has that default") {
        val descending = Registry(
            OpenAPI.fromJson(
                """{ "openapi": "3.0.3", "info": { "title": "t", "version": "1" }, "paths": {}, "components": { "schemas": {
                    "Sort": { "type": "string", "enum": ["asc", "desc"] },
                    "Descending": { "allOf": [{ "${'$'}ref": "#/components/schemas/Sort" }], "default": "desc" } } } }"""
            )
        ).use { registry ->
            with(registry) {
                ReferenceOr.schema("Descending")
                    .toModel(NamingContext.reference("Descending", SchemaContext.Null), SchemaContext.Write)
            }
        }
        assertEquals("desc", (assertIs<Model.Enum>(descending).default as? Model.Default.Value)?.value.toString())
    }

    test("a default next to a reference to an object is reported and the reference kept") {
        val [models, warnings] = properties(
            "3.1.0",
            """"nested": { "${'$'}ref": "#/components/schemas/Nested", "default": { "a": "x" } }"""
        )
        assertIs<Model.Reference>(models.getValue("nested"))
        assertTrue(warnings.any { "ignored" in it && "object" in it }, "$warnings")
    }
}
