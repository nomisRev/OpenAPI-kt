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

/** The smaller findings of `issues/review-allof-oneof-anyof-2026-11-21.md`: 12, 14, 16, 17 and 18. */
val compositionReviewSpec by testSuite {
    fun ref(name: String): String = """{ "${'$'}ref": "#/components/schemas/$name" }"""

    suspend fun modelAndWarnings(name: String, schemas: String): Pair<Model, List<String>> {
        val document = """
            {
              "openapi": "3.1.0",
              "info": { "title": "test", "version": "1.0.0" },
              "paths": {},
              "components": { "schemas": { $schemas } }
            }
        """.trimIndent()
        return Registry(OpenAPI.fromJson(document)).use { registry ->
            val model = with(registry) {
                ReferenceOr.schema(name).toModel(NamingContext.reference(name, SchemaContext.Null), SchemaContext.Read)
            }
            model to registry.warnings()
        }
    }

    fun Model.caseNames(): List<String> = assertIs<Model.Union>(this, "$this").cases.map { case ->
        ((case.model as Model.ContextHolder).context.nested.last() as NamingContext.UnionCase).value
    }

    test("`if` / `then` / `else` are reported: the type does not enforce the condition") {
        val [_, warnings] = modelAndWarnings(
            "Payment",
            """
            "Payment": { "type": "object", "properties": { "method": { "type": "string" }, "iban": { "type": "string" } },
              "if": { "properties": { "method": { "const": "bank" } } }, "then": { "required": ["iban"] } }
            """,
        )
        assertEquals(
            listOf(
                "Schema Payment: `if` / `then` / `else` are not generated, so the type does not enforce what they " +
                    "require under their condition."
            ),
            warnings,
        )
    }

    test("an empty oneOf or anyOf is reported: it is read as any JSON value") {
        val [_, one] = modelAndWarnings("Thing", """"Thing": { "oneOf": [] }""")
        val [_, any] = modelAndWarnings("Thing", """"Thing": { "anyOf": [] }""")
        assertEquals(
            listOf("Schema Thing: its `oneOf` is empty, which no value validates against. It is read as any JSON value."),
            one,
        )
        assertEquals(
            listOf("Schema Thing: its `anyOf` is empty, which no value validates against. It is read as any JSON value."),
            any,
        )
    }

    test("a case that is an inline allOf is named with And, as what it is") {
        val [model, _] = modelAndWarnings(
            "Thing",
            """
            "A": { "type": "object", "required": ["a"], "properties": { "a": { "type": "string" } } },
            "Thing": { "oneOf": [
              { "allOf": [${ref("A")}, { "type": "object", "required": ["x"], "properties": { "x": { "type": "string" } } }] },
              { "allOf": [${ref("A")}, { "type": "object", "required": ["y"], "properties": { "y": { "type": "string" } } }] }
            ] }
            """,
        )
        assertEquals(listOf("AAndX", "AAndY"), model.caseNames())
    }

    test("the array of a type list has the items declared next to it") {
        val [model, _] = modelAndWarnings(
            "Thing",
            """
            "Thing": { "type": ["object", "array"], "properties": { "a": { "type": "string" } }, "items": { "type": "string" } }
            """,
        )
        val cases = assertIs<Model.Union>(model).cases.map { it.model }
        val array = assertIs<Model.Collection>(cases.single { it is Model.Collection })
        assertIs<Model.Primitive.String>(array.inner, "${array.inner}")
    }

    test("a component that is only a reference to a subtype of a discriminated base is no case of its own") {
        val [model, _] = modelAndWarnings(
            "Pet",
            """
            "Pet": { "type": "object", "required": ["petType"], "properties": { "petType": { "type": "string" } },
              "discriminator": { "propertyName": "petType" } },
            "Cat": { "allOf": [${ref("Pet")}, { "type": "object", "properties": { "meows": { "type": "boolean" } } }] },
            "HouseCat": ${ref("Cat")}
            """,
        )
        val cases = assertIs<Model.DiscriminatedObject>(model).subtypes.map {
            (it.context.nested.last() as NamingContext.DiscriminatedObjectCase).discriminator
        }
        assertEquals(listOf("Default", "Cat"), cases)
    }

    // A `oneOf` / `anyOf` of single values admits what an `enum` of them does: the same type.
    test("a union of constants of one type is the enum of them") {
        val [model, _] = modelAndWarnings("Level", """"Level": { "oneOf": [{ "const": "low" }, { "const": "high" }] }""")
        val enum = assertIs<Model.Enum>(model, "$model")
        assertEquals(listOf("low", "high"), enum.values.map { it.rawValue })
        assertEquals(NamingContext.reference("Level", SchemaContext.Null), enum.context)
    }

    test("a union of constants of several types is the enum of JSON values that `enum` is") {
        val [union, _] = modelAndWarnings(
            "Label",
            """"Label": { "anyOf": [{ "const": "a" }, { "type": "string", "enum": ["b"] }, { "const": 1 }] }""",
        )
        val [enum, _] = modelAndWarnings("Label", """"Label": { "enum": ["a", "b", 1] }""")
        assertEquals(enum, union)
    }

    test("a branch that is more than one value keeps the union") {
        val [model, _] = modelAndWarnings(
            "Level",
            """"Level": { "oneOf": [{ "const": "low" }, { "type": "string" }] }""",
        )
        assertIs<Model.Union>(model, "$model")
    }

    test("an enum of integers next to an integer is named after its values") {
        val [model, _] = modelAndWarnings(
            "Level",
            """"Level": { "oneOf": [{ "type": "integer", "minimum": 0 }, { "type": "integer", "enum": [98, 99] }] }""",
        )
        val enum = assertIs<Model.Enum>(assertIs<Model.Union>(model).cases.last().model)
        assertEquals("Value98Or99", (enum.context.nested.last() as NamingContext.UnionCase).value)
    }
}
