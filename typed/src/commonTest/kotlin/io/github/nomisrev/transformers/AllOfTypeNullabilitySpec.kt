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

/**
 * A `type` next to `allOf` applies to the same value as the members do, and a `type` that does not name `null` rejects
 * it: `{type: object, allOf: [{$ref: NullableObject}]}` does not accept `null`, whatever its members say. Without a
 * `type` the members decide; `nullable: true` or a `type` list with `"null"` next to `allOf` makes it nullable.
 */
val allOfTypeNullabilitySpec by testSuite {
    val ref = "\"\$ref\": \"#/components/schemas/NObj\""
    val nullableMember = """{ "type": "object", "nullable": true, "properties": { "b": { "type": "string" } } }"""

    suspend fun nullable(schema: String, version: String = "3.0.3", component: Boolean = false): Boolean =
        Registry(
            OpenAPI.fromJson(
                """{ "openapi": "$version", "info": { "title": "t", "version": "1" }, "paths": {}, "components": { "schemas": {
                    "NObj": { "type": "object", "nullable": true, "properties": { "a": { "type": "string" } } },
                    "NObj31": { "type": ["object", "null"], "properties": { "a": { "type": "string" } } },
                    "Holder": $schema,
                    "Thing": { "type": "object", "properties": {
                        "v": $schema, "h": { "${'$'}ref": "#/components/schemas/Holder" } } } } } }"""
            )
        ).use { registry ->
            val thing = with(registry) {
                ReferenceOr.schema("Thing")
                    .toModel(NamingContext.reference("Thing", SchemaContext.Null), SchemaContext.Write)
            }
            assertIs<Model.Object>(thing).properties.getValue(if (component) "h" else "v").model.isNullable
        }

    test("a type next to an allOf of a nullable reference is not nullable") {
        assertEquals(false, nullable("""{ "type": "object", "allOf": [{ $ref }] }"""))
    }

    test("a type next to an allOf of nullable members is not nullable") {
        assertEquals(false, nullable("""{ "type": "object", "allOf": [{ $ref }, $nullableMember] }"""))
    }

    test("a component with a type next to an allOf of a nullable reference is not nullable where it is used") {
        assertEquals(false, nullable("""{ "type": "object", "allOf": [{ $ref }] }""", component = true))
    }

    test("nullable true next to the type and the allOf is nullable") {
        assertEquals(true, nullable("""{ "type": "object", "nullable": true, "allOf": [{ $ref }] }"""))
    }

    test("a type list with null next to the allOf is nullable") {
        assertEquals(
            true,
            nullable("""{ "type": ["object", "null"], "allOf": [{ "${'$'}ref": "#/components/schemas/NObj31" }] }""", "3.1.0"),
        )
    }

    test("without a type the members decide") {
        assertEquals(true, nullable("""{ "allOf": [{ $ref }] }"""))
        assertEquals(true, nullable("""{ "allOf": [{ $ref }, $nullableMember] }"""))
        assertEquals(true, nullable("""{ "allOf": [{ $ref }] }""", component = true))
    }
}
