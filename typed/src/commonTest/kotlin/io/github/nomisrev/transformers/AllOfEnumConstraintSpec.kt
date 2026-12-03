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
 * A value validates against an `allOf` only when every member accepts it, so an `enum` of one member keeps the
 * values the type and the constraints of the other members accept. When they accept none of the values the document
 * is still generated, with every value and a warning: a schema that is its own only member (`enum: ["abc"]` next to
 * `maxLength: 1`) is generated too.
 */
val allOfEnumConstraintSpec by testSuite {
    suspend fun enum(allOf: String): Pair<List<String>, List<String>> =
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
            val model = assertIs<Model.Enum>(assertIs<Model.Object>(thing).properties.getValue("v").model)
            model.values.map { it.toString() } to registry.warnings()
        }

    test("an enum keeps the values of the type of the other member") {
        val [values, warnings] = enum("""[{ "enum": ["a", 1, "b", true] }, { "type": "string" }]""")
        assertEquals(listOf("a", "b"), values)
        assertEquals(emptyList(), warnings)
    }

    test("an enum keeps the values within the length of the other member") {
        val [values, _] = enum("""[{ "type": "string", "enum": ["a", "bb", "ccc"] }, { "minLength": 2, "maxLength": 3 }]""")
        assertEquals(listOf("bb", "ccc"), values)
    }

    test("an enum keeps the values that match the pattern of the other member") {
        val [values, _] = enum("""[{ "type": "string", "enum": ["cat", "dog", "cow"] }, { "pattern": "^c" }]""")
        assertEquals(listOf("cat", "cow"), values)
    }

    test("an enum keeps the values within the bounds and multiples of the other member") {
        val [values, _] = enum(
            """[{ "type": "integer", "enum": [1, 2, 3, 4, 6, 8] },
                { "minimum": 2, "maximum": 8, "exclusiveMaximum": true, "multipleOf": 2 }]"""
        )
        assertEquals(listOf("2", "4", "6"), values)
    }

    test("an enum the other member accepts no value of is generated with every value and a warning") {
        val [values, warnings] = enum("""[{ "type": "string", "enum": ["abc", "abcd"] }, { "maxLength": 1 }]""")
        assertEquals(listOf("abc", "abcd"), values)
        val warning = warnings.single()
        assertTrue("abc" in warning && "maxLength" in warning, warning)
    }

    test("an enum of numbers written for a string type keeps its values") {
        val [values, warnings] = enum("""[{ "enum": [1, 2] }, { "type": "string" }]""")
        assertEquals(listOf("1", "2"), values)
        assertEquals(emptyList(), warnings)
    }
}
