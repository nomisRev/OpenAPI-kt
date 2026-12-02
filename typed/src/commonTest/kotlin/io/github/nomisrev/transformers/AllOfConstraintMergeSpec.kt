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
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * A value validates against an `allOf` only when it satisfies the constraints of every member. A number that is a
 * multiple of each `multipleOf` is a multiple of their least common multiple, and a string that matches each
 * `pattern` matches the pattern that looks for each of them.
 */
val allOfConstraintMergeSpec by testSuite {
    suspend fun property(allOf: String): Model =
        Registry(
            OpenAPI.fromJson(
                """{ "openapi": "3.0.3", "info": { "title": "t", "version": "1" }, "paths": {}, "components": { "schemas": {
                    "Thing": { "type": "object", "properties": { "v": { "allOf": $allOf } } } } } }"""
            )
        ).use { registry ->
            val thing = with(registry) {
                ReferenceOr.schema("Thing")
                    .toModel(NamingContext.reference("Thing", SchemaContext.Null), SchemaContext.Write)
            }
            assertIs<Model.Object>(thing).properties.getValue("v").model
        }

    suspend fun multipleOf(first: String, second: String): Double? = assertIs<Model.Primitive.Double>(
        property("""[{ "type": "number", "multipleOf": $first }, { "type": "number", "multipleOf": $second }]""")
    ).constraint?.multipleOf

    test("multipleOf of two members is their least common multiple") {
        assertEquals(6.0, multipleOf("2", "3"))
        assertEquals(6.0, multipleOf("3", "2"))
        assertEquals(12.0, multipleOf("4", "6"))
    }

    test("multipleOf of a member that is a multiple of the other's is that member's") {
        assertEquals(10.0, multipleOf("5", "10"))
        assertEquals(0.5, multipleOf("0.5", "0.25"))
    }

    test("multipleOf of decimals is their least common multiple") {
        assertEquals(1.5, multipleOf("0.5", "0.75"))
        assertEquals(0.06, multipleOf("0.02", "0.03"))
    }

    suspend fun pattern(vararg patterns: String): Regex {
        val members = patterns.joinToString { """{ "type": "string", "pattern": "$it" }""" }
        return Regex(assertNotNull(assertIs<Model.Primitive.String>(property("[$members]")).constraint?.pattern))
    }

    test("the same pattern in two members is that pattern") {
        assertEquals("^a", pattern("^a", "^a").pattern)
    }

    test("patterns of two members both have to be found") {
        val regex = pattern("^a", "b$")
        assertTrue(regex.containsMatchIn("ab"))
        assertTrue(regex.containsMatchIn("a-b"))
        assertTrue(!regex.containsMatchIn("a"))
        assertTrue(!regex.containsMatchIn("b"))
    }

    test("patterns that are not anchored are found anywhere, in any order") {
        val regex = pattern("foo", "bar", "[0-9]")
        assertTrue(regex.containsMatchIn("foo1bar"))
        assertTrue(regex.containsMatchIn("bar foo 2"))
        assertTrue(!regex.containsMatchIn("foobar"))
        assertTrue(!regex.containsMatchIn("foo1"))
    }
}
