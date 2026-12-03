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
}
