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
 * `type`, `format` and constraints next to `allOf` apply to the same value as its members do: they are one more
 * member. A `type` no value of the members has is ignored with a warning, as `type` next to a `$ref` is, so that such
 * a document is generated as its members say.
 */
val allOfNextToTypeSpec by testSuite {
    suspend fun property(schema: String): Pair<Model, List<String>> =
        Registry(
            OpenAPI.fromJson(
                """{ "openapi": "3.0.3", "info": { "title": "t", "version": "1" }, "paths": {}, "components": { "schemas": {
                    "Obj": { "type": "object", "properties": { "a": { "type": "string" } } },
                    "Thing": { "type": "object", "properties": { "v": $schema } } } } }"""
            )
        ).use { registry ->
            val thing = with(registry) {
                ReferenceOr.schema("Thing")
                    .toModel(NamingContext.reference("Thing", SchemaContext.Null), SchemaContext.Write)
            }
            assertIs<Model.Object>(thing).properties.getValue("v").model to registry.warnings()
        }

    test("type integer next to number members is an integer") {
        val [model, warnings] = property("""{ "type": "integer", "allOf": [{ "type": "number", "minimum": 1 }] }""")
        assertEquals(1.0, assertIs<Model.Primitive.Long>(model).constraint?.minimum?.value)
        assertEquals(emptyList(), warnings)
    }

    test("a type no member has is ignored with a warning") {
        val [model, warnings] = property("""{ "type": "string", "allOf": [{ "type": "integer" }] }""")
        assertIs<Model.Primitive.Long>(model)
        val warning = warnings.single()
        assertTrue("`type`" in warning && "allOf" in warning && "ignored" in warning, warning)
    }

    test("a type next to object members that is no object is ignored with a warning") {
        val [model, warnings] = property(
            """{ "type": "string", "allOf": [{ "type": "object", "properties": { "a": { "type": "string" } } }] }"""
        )
        assertEquals(setOf("a"), assertIs<Model.Object>(model).properties.keys)
        assertTrue(warnings.single().let { "`type`" in it && "ignored" in it }, "$warnings")
    }

    test("a format next to the allOf is the format of the value") {
        val [model, warnings] = property(
            """{ "format": "date-time", "allOf": [{ "type": "string" }, { "description": "When" }] }"""
        )
        assertIs<Model.DateTime>(model)
        assertEquals(emptyList(), warnings)
    }

    test("constraints next to the allOf are merged with those of the members") {
        val [model, _] = property(
            """{ "maxLength": 3, "allOf": [{ "type": "string", "maxLength": 40 }, { "minLength": 1 }] }"""
        )
        val constraint = assertIs<Model.Primitive.String>(model).constraint
        assertEquals(3, constraint?.maxLength)
        assertEquals(1, constraint?.minLength)
    }

    test("members that only constrain apply to the type next to the allOf") {
        val [text, _] = property("""{ "type": "string", "allOf": [{ "maxLength": 5 }] }""")
        assertEquals(5, assertIs<Model.Primitive.String>(text).constraint?.maxLength)
        val [number, _] = property("""{ "type": "integer", "allOf": [{ "minimum": 1 }, { "maximum": 5 }] }""")
        val constraint = assertIs<Model.Primitive.Long>(number).constraint
        assertEquals(1.0 to 5.0, constraint?.minimum?.value to constraint?.maximum?.value)
    }

    test("members that only require apply to the properties next to the allOf") {
        val [model, _] = property(
            """{ "type": "object", "properties": { "a": { "type": "string" }, "b": { "type": "string" } },
                 "allOf": [{ "required": ["a"] }] }"""
        )
        val properties = assertIs<Model.Object>(model).properties
        assertEquals(true to false, properties.getValue("a").isRequired to properties.getValue("b").isRequired)
    }

    test("a type that repeats a referenced member keeps the reference") {
        val [model, warnings] = property("""{ "type": "object", "allOf": [{ "${'$'}ref": "#/components/schemas/Obj" }] }""")
        assertEquals(NamingContext.reference("Obj", SchemaContext.Null), assertIs<Model.Object>(model).context)
        assertEquals(emptyList(), warnings)
    }
}
