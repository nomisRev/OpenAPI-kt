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
 * A value validates against `anyOf` when it validates against one branch or more, so object branches that can both
 * hold for one value are one type with the properties of each (`issues/anyof-of-objects-read-as-oneof.md`). Branches
 * that exclude each other stay the cases of a union, as do the branches of a `oneOf`.
 */
val anyOfCombinedSpec by testSuite {
    fun ref(name: String): String = $$"""{ "$ref": "#/components/schemas/$$name" }"""

    fun document(schemas: String): String = """
        {
          "openapi": "3.1.0",
          "info": { "title": "test", "version": "1.0.0" },
          "paths": {},
          "components": { "schemas": { $schemas } }
        }
    """.trimIndent()

    suspend fun modelAndWarnings(name: String, schemas: String): Pair<Model, List<String>> =
        Registry(OpenAPI.fromJson(document(schemas))).use { registry ->
            val model = with(registry) {
                ReferenceOr.schema(name).toModel(NamingContext.reference(name, SchemaContext.Null), SchemaContext.Read)
            }
            model to registry.warnings()
        }

    /** The properties of an object, `!` for a required one. */
    fun Model.properties(): List<String> =
        assertIs<Model.Object>(this, "$this").properties.map { [name, property] -> if (property.isRequired) "$name!" else name }

    fun List<String>.combined(): List<String> = filter { "can hold for one value together" in it }

    val card = """{ "type": "object", "required": ["number"], "properties": { "number": { "type": "string" } } }"""
    val bank = """{ "type": "object", "required": ["iban"], "properties": { "iban": { "type": "string" } } }"""

    test("object branches that can both hold are one object with the properties of each, optional") {
        val [model, warnings] = modelAndWarnings("Source", """"Source": { "anyOf": [$card, $bank] }""")
        assertEquals(listOf("number", "iban"), model.properties())
        assertEquals(
            listOf(
                "Schema Source: its `anyOf` branches 1, 2 can hold for one value together, so they are generated as " +
                    "one type with the properties of each; a property is required when every one of them requires " +
                    "it. Declare `oneOf` if a value is only ever one of them."
            ),
            warnings.combined(),
        )
    }

    test("the same branches of a oneOf stay the cases of a union") {
        val [model, warnings] = modelAndWarnings("Source", """"Source": { "oneOf": [$card, $bank] }""")
        assertEquals(2, assertIs<Model.OneOf>(model).cases.size)
        assertEquals(emptyList(), warnings.combined())
    }

    test("referenced branches are one object named after the anyOf") {
        val [model, warnings] = modelAndWarnings(
            "Source",
            """"Card": $card, "Bank": $bank, "Source": { "anyOf": [${ref("Card")}, ${ref("Bank")}] }""",
        )
        assertEquals(listOf("number", "iban"), model.properties())
        assertEquals(NamingContext.reference("Source", SchemaContext.Null), assertIs<Model.Object>(model).context)
        assertTrue("branches 'Card', 'Bank'" in warnings.combined().single(), warnings.toString())
    }

    test("a property every branch requires is required") {
        val [model, _] = modelAndWarnings(
            "Source",
            """
            "Source": { "anyOf": [
              { "type": "object", "required": ["id", "number"], "properties": { "id": { "type": "string" }, "number": { "type": "string" } } },
              { "type": "object", "required": ["id", "iban"], "properties": { "id": { "type": "string" }, "iban": { "type": "string" } } }
            ] }
            """,
        )
        assertEquals(listOf("id!", "number", "iban"), model.properties())
    }

    test("a property the branches declare differently is what either declares") {
        val [model, _] = modelAndWarnings(
            "Source",
            """
            "Source": { "anyOf": [
              { "type": "object", "properties": { "value": { "type": "string" }, "a": { "type": "string" } } },
              { "type": "object", "properties": { "value": { "type": "array", "items": { "type": "string" } }, "b": { "type": "string" } } }
            ] }
            """,
        )
        assertEquals(listOf("value", "a", "b"), model.properties())
        assertIs<Model.Union>(assertIs<Model.Object>(model).properties.getValue("value").model)
    }

    test("branches with a tag of their own exclude each other: a union") {
        val [model, warnings] = modelAndWarnings(
            "Pet",
            """
            "Pet": { "anyOf": [
              { "type": "object", "required": ["kind"], "properties": { "kind": { "type": "string", "enum": ["cat"] }, "meows": { "type": "boolean" } } },
              { "type": "object", "required": ["kind"], "properties": { "kind": { "type": "string", "enum": ["dog"] }, "barks": { "type": "boolean" } } }
            ] }
            """,
        )
        assertEquals(2, assertIs<Model.Union>(model).cases.size)
        assertEquals(emptyList(), warnings.combined())
    }

    test("a required property of another type excludes: a union") {
        val [model, warnings] = modelAndWarnings(
            "Value",
            """
            "Value": { "anyOf": [
              { "type": "object", "required": ["v"], "properties": { "v": { "type": "string" } } },
              { "type": "object", "required": ["v"], "properties": { "v": { "type": "array", "items": { "type": "string" } } } }
            ] }
            """,
        )
        assertEquals(2, assertIs<Model.Union>(model).cases.size)
        assertEquals(emptyList(), warnings.combined())
    }

    test("closed branches stay the cases of a union: a value of two of them has no property one does not declare") {
        val [model, warnings] = modelAndWarnings(
            "Source",
            """
            "Source": { "anyOf": [
              { "type": "object", "additionalProperties": false, "required": ["number"], "properties": { "number": { "type": "string" } } },
              { "type": "object", "additionalProperties": false, "required": ["iban"], "properties": { "iban": { "type": "string" } } }
            ] }
            """,
        )
        assertEquals(2, assertIs<Model.Union>(model).cases.size)
        assertEquals(emptyList(), warnings.combined())
    }

    test("a discriminator says that one branch holds: a union") {
        val [model, warnings] = modelAndWarnings(
            "Source",
            """
            "Card": { "type": "object", "required": ["type"], "properties": { "type": { "type": "string" }, "number": { "type": "string" } } },
            "Bank": { "type": "object", "required": ["type"], "properties": { "type": { "type": "string" }, "iban": { "type": "string" } } },
            "Source": { "anyOf": [${ref("Card")}, ${ref("Bank")}], "discriminator": { "propertyName": "type" } }
            """,
        )
        assertEquals(2, assertIs<Model.Union>(model).cases.size)
        assertEquals(emptyList(), warnings.combined())
    }

    test("a branch that is no object stays a case next to the one object") {
        val [model, _] = modelAndWarnings("Source", """"Source": { "anyOf": [{ "type": "string" }, $card, $bank] }""")
        val cases = assertIs<Model.Union>(model).cases.map { it.model }
        assertEquals(2, cases.size)
        assertIs<Model.Primitive.String>(cases[0])
        assertEquals(listOf("number", "iban"), cases[1].properties())
    }

    test("open branches are combined next to a closed one, which stays a case") {
        val [model, _] = modelAndWarnings(
            "Source",
            """
            "Source": { "anyOf": [
              $card,
              { "type": "object", "additionalProperties": false, "required": ["token"], "properties": { "token": { "type": "string" } } },
              $bank
            ] }
            """,
        )
        val cases = assertIs<Model.Union>(model).cases.map { it.model.properties() }
        assertEquals(listOf(listOf("number", "iban"), listOf("token!")), cases)
    }

    test("an object next to a free-form object is left as it is") {
        val [_, warnings] = modelAndWarnings("Source", """"Source": { "anyOf": [$card, { "type": "object" }] }""")
        assertEquals(emptyList(), warnings.combined())
    }

    test("a null branch is the nullability of the one object") {
        val [model, _] = modelAndWarnings("Source", """"Source": { "anyOf": [$card, $bank, { "type": "null" }] }""")
        assertEquals(listOf("number", "iban"), model.properties())
        assertTrue(model.isNullable)
    }
}
