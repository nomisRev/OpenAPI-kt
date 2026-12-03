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
import kotlin.test.assertFails
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * A value validates against an `allOf` only when every member permits its type, so the types of the merge are the
 * types every member lists (OpenAPI 3.1 `type` arrays). Every integer is a number, so `integer` is what `number` and
 * `integer` have in common. Members without a type in common admit no value.
 */
val allOfTypeArraySpec by testSuite {
    suspend fun property(allOf: String): Model =
        Registry(
            OpenAPI.fromJson(
                """{ "openapi": "3.1.0", "info": { "title": "t", "version": "1" }, "paths": {}, "components": { "schemas": {
                    "Thing": { "type": "object", "properties": { "v": { "allOf": $allOf } } } } } }"""
            )
        ).use { registry ->
            val thing = with(registry) {
                ReferenceOr.schema("Thing")
                    .toModel(NamingContext.reference("Thing", SchemaContext.Null), SchemaContext.Write)
            }
            assertIs<Model.Object>(thing).properties.getValue("v").model
        }

    test("a list of types next to one of them is that type, with its constraints") {
        val model = property("""[{ "type": ["string", "integer"] }, { "type": "string", "maxLength": 3 }]""")
        assertEquals(3, assertIs<Model.Primitive.String>(model).constraint?.maxLength)
    }

    test("two lists of types are the type they have in common") {
        assertIs<Model.Primitive.Long>(property("""[{ "type": ["string", "integer"] }, { "type": ["integer", "boolean"] }]"""))
    }

    test("a list with number next to integer is integer") {
        assertIs<Model.Primitive.Long>(property("""[{ "type": ["number", "string"] }, { "type": "integer" }]"""))
    }

    test("integer next to a list with number is integer") {
        assertIs<Model.Primitive.Long>(property("""[{ "type": "integer" }, { "type": ["number", "string"] }]"""))
        assertIs<Model.Primitive.Long>(property("""[{ "type": ["integer", "null"] }, { "type": ["number", "null"] }]"""))
    }

    test("two lists with several types in common are the union of those") {
        val model = property("""[{ "type": ["string", "integer", "boolean"] }, { "type": ["integer", "string"] }]""")
        val cases = assertIs<Model.Union>(model).cases.map { it.model }
        assertEquals(2, cases.size, "$cases")
        assertTrue(cases.any { it is Model.Primitive.String } && cases.any { it is Model.Primitive.Long }, "$cases")
    }

    test("a nullable list of types next to one of them keeps what the other member says about null") {
        val model = property("""[{ "type": ["string", "integer", "null"] }, { "type": ["string", "null"] }]""")
        assertTrue(assertIs<Model.Primitive.String>(model).isNullable)
    }

    test("lists of types with no type in common are rejected") {
        val error = assertFails { property("""[{ "type": ["string", "integer"] }, { "type": "boolean" }]""") }
        val message = error.message.orEmpty()
        assertIs<IllegalArgumentException>(error, message)
        assertTrue("string" in message && "integer" in message && "boolean" in message, message)
    }
}
