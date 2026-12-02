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
 * A property declared as `allOf: [{$ref: X}, {description: ...}]` is X: an annotation does not make it another type.
 * So a way back to a schema being generated is a reference to it, as for a plain `$ref` (19 AWS documents, Jira, where
 * the inline copy of X expanded forever), and a non-recursive X is not generated again as a nested class. An `allOf`
 * that adds properties to X is a new type; where it leads back to itself, it is a reference to that type.
 */
val recursiveAllOfSpec by testSuite {
    fun ref(name: String): String = """{ "${'$'}ref": "#/components/schemas/$name" }"""

    suspend fun model(name: String, schemas: String): Model =
        Registry(
            OpenAPI.fromJson(
                """{ "openapi": "3.0.3", "info": { "title": "t", "version": "1" }, "paths": {}, "components": { "schemas": { $schemas } } }"""
            )
        ).use { registry ->
            with(registry) {
                ReferenceOr.schema(name).toModel(NamingContext.reference(name, SchemaContext.Null), SchemaContext.Write)
            }
        }

    fun Model.property(name: String): Model = assertIs<Model.Object>(this).properties.getValue(name).model

    /** The component this model is: a reference to it where it is being generated, else its own model. */
    fun Model.referenceName(): String {
        val context = when (this) {
            is Model.Reference -> context
            is Model.Object -> context
            else -> error("Expected a component's model, got $this")
        }
        return assertIs<NamingContext.Reference>(context.head, "$this").name.also {
            assertTrue(context.nested.isEmpty(), "Expected the component itself, not a type nested in it: $this")
        }
    }

    test("an allOf of a \$ref to the schema itself and a description is a reference to it") {
        val node = model("Node", """"Node": { "type": "object", "properties": { "child": { "allOf": [${ref("Node")}, { "description": "The child." }] } } }""")
        assertEquals("Node", node.property("child").referenceName())
    }

    test("an allOf of a single \$ref to the schema itself is a reference to it") {
        val node = model("Node", """"Node": { "type": "object", "properties": { "child": { "allOf": [${ref("Node")}] } } }""")
        assertEquals("Node", node.property("child").referenceName())
    }

    test("an allOf of a \$ref to a list of the schema is a reference to the list (AWS)") {
        val node = model(
            "Node",
            """
            "Node": { "type": "object", "properties": { "children": { "allOf": [${ref("NodeList")}, { "description": "The children." }] } } },
            "NodeList": { "type": "array", "items": ${ref("Node")} }
            """.trimIndent()
        )
        assertEquals("NodeList", node.property("children").referenceName())
    }

    test("an allOf of a \$ref to a map of the schema is a reference to the map (DynamoDB)") {
        val value = model(
            "AttributeValue",
            """
            "AttributeValue": { "type": "object", "properties": { "S": { "type": "string" }, "M": { "allOf": [${ref("MapAttributeValue")}, { "description": "A map." }] } } },
            "MapAttributeValue": { "type": "object", "additionalProperties": ${ref("AttributeValue")} }
            """.trimIndent()
        )
        assertEquals("MapAttributeValue", value.property("M").referenceName())
    }

    test("mutually recursive allOf properties are references to each other") {
        val a = model(
            "A",
            """
            "A": { "type": "object", "properties": { "b": { "allOf": [${ref("B")}, { "description": "b" }] } } },
            "B": { "type": "object", "properties": { "a": { "allOf": [${ref("A")}, { "description": "a" }] } } }
            """.trimIndent()
        )
        assertEquals("B", a.property("b").referenceName())
    }

    test("a non-recursive allOf of a \$ref and a description is the \$ref, not a nested copy") {
        val node = model(
            "Node",
            """
            "Node": { "type": "object", "properties": { "owner": { "allOf": [${ref("Owner")}, { "description": "x" }] }, "owner2": ${ref("Owner")} } },
            "Owner": { "type": "object", "properties": { "name": { "type": "string" } } }
            """.trimIndent()
        )
        assertEquals("Owner", node.property("owner").referenceName())
        assertEquals("Owner", node.property("owner2").referenceName())
    }

    // readOnly or writeOnly is not about the referenced type, so such an allOf is merged as before, not the $ref.
    test("an allOf of a \$ref and readOnly is not resolved as the \$ref") {
        val node = model(
            "Node",
            """
            "Node": { "type": "object", "properties": { "owner": { "allOf": [${ref("Owner")}, { "readOnly": true }] } } },
            "Owner": { "type": "object", "properties": { "name": { "type": "string" } } }
            """.trimIndent()
        )
        val owner = assertIs<Model.Object>(node).properties["owner"]?.model
        assertTrue(owner !is Model.Reference && (owner as? Model.Object)?.context?.nested?.isNotEmpty() != false, "$owner")
    }

    test("an allOf that adds a property to the schema itself is a new type that refers to itself") {
        val node = model("Node", """"Node": { "type": "object", "properties": { "child": { "allOf": [${ref("Node")}, { "properties": { "extra": { "type": "string" } } }] } } }""")
        val child = assertIs<Model.Object>(node.property("child"))
        assertEquals(setOf("child", "extra"), child.properties.keys)
        assertIs<Model.Reference>(child.properties.getValue("child").model, "the child's child is the child type")
    }

    test("a component whose property next to allOf refers to itself is a reference to it") {
        val tree = model(
            "Tree",
            """
            "Labeled": { "type": "object", "properties": { "label": { "type": "string" } } },
            "Tree": {
              "allOf": [${ref("Labeled")}],
              "type": "object",
              "properties": { "children": { "type": "array", "items": ${ref("Tree")} } }
            }
            """.trimIndent()
        )
        assertEquals("Tree", tree.referenceName())
        assertEquals(setOf("label", "children"), assertIs<Model.Object>(tree).properties.keys)
        assertEquals("Tree", assertIs<Model.Collection>(tree.property("children")).inner.referenceName())
    }

    test("an inline allOf with properties next to it that adds them to the schema itself refers to itself") {
        val node = model(
            "Node",
            """"Node": { "type": "object", "properties": { "child": { "allOf": [${ref("Node")}], "properties": { "extra": { "type": "string" } } } } }"""
        )
        val child = assertIs<Model.Object>(node.property("child"))
        assertEquals(setOf("child", "extra"), child.properties.keys)
        assertIs<Model.Reference>(child.properties.getValue("child").model, "the child's child is the child type")
    }

    test("an inline allOf whose property next to it refers to the schema holding it is a reference to it") {
        val node = model(
            "Node",
            """
            "Leaf": { "type": "object", "properties": { "name": { "type": "string" } } },
            "Node": { "type": "object", "properties": { "child": { "allOf": [${ref("Leaf")}], "properties": { "parent": ${ref("Node")} } } } }
            """.trimIndent()
        )
        val child = assertIs<Model.Object>(node.property("child"))
        assertEquals(setOf("name", "parent"), child.properties.keys)
        assertEquals("Node", child.property("parent").referenceName())
    }

    test("an allOf of two schemas whose additional properties are themselves fails instead of overflowing") {
        val error = assertFails {
            model(
                "Root",
                """
                "A": { "type": "object", "additionalProperties": ${ref("A")} },
                "B": { "type": "object", "additionalProperties": ${ref("B")} },
                "Root": { "allOf": [${ref("A")}, ${ref("B")}] }
                """.trimIndent()
            )
        }
        assertIs<IllegalArgumentException>(error, "${error::class.simpleName}: ${error.message}")
        assertTrue("A" in error.message.orEmpty() && "B" in error.message.orEmpty(), error.message)
    }

    // Both directions of an inheritance: the base lists its children in a `oneOf`, and each child is an `allOf` of the
    // base (`issues/review-allof-oneof-anyof-2026-11-21.md`, 3). It overflowed the stack: the child is the base, whose
    // `oneOf` is the child, ... A child satisfies that `oneOf` by being one of its branches.
    val pets = """
        "Pet": { "type": "object", "required": ["petType"],
          "properties": { "petType": { "type": "string" }, "name": { "type": "string" } },
          "discriminator": { "propertyName": "petType" },
          "oneOf": [${ref("Cat")}, ${ref("Dog")}] },
        "Cat": { "allOf": [${ref("Pet")}, { "type": "object", "required": ["meows"], "properties": { "meows": { "type": "boolean" } } }] },
        "Dog": { "allOf": [${ref("Pet")}, { "type": "object", "properties": { "barks": { "type": "boolean" } } }] }
    """.trimIndent()

    test("a child of a base that lists its children is the base's properties and its own") {
        val cat = assertIs<Model.Object>(model("Cat", pets))
        assertEquals(setOf("petType", "name", "meows"), cat.properties.keys)
        assertEquals(setOf("petType", "meows"), cat.properties.filterValues { it.isRequired }.keys)
    }

    test("a base that lists its children is the union of them, each with the base's properties") {
        val pet = assertIs<Model.Union>(model("Pet", pets))
        assertEquals(listOf(setOf("Cat"), setOf("Dog")), pet.cases.map { it.discriminatorValues })
        assertEquals(
            listOf(setOf("name", "meows"), setOf("name", "barks")),
            pet.cases.map { assertIs<Model.Object>(it.model, "${it.model}").properties.keys },
        )
    }

    // Found with the fixtures of oasdiff's allOf merge (flatten/allof/testdata): each overflowed the stack.
    val obj = { name: String -> """{ "type": "object", "properties": { "$name": { "type": "string" } } }""" }

    test("a child of a base that lists it as its only branch is the base's other keywords") {
        val schemas = """
            "A": { "type": "object", "properties": { "a": { "type": "string" } }, "oneOf": [${ref("B")}] },
            "B": { "type": "object", "allOf": [${ref("A")}] }
        """.trimIndent()
        assertEquals(setOf("a"), assertIs<Model.Object>(model("B", schemas)).properties.keys)
        assertEquals(setOf("a"), assertIs<Model.Object>(model("A", schemas)).properties.keys)
    }

    test("a child of a base that lists it through an alias is the base's other keywords and its own") {
        val schemas = """
            "First": { "type": "object", "oneOf": [${ref("Second")}, ${obj("prop1")}] },
            "Second": { "type": "object", "allOf": [${ref("Third")}] },
            "Third": { "type": "object", "allOf": [${ref("First")}, ${obj("thirdProperty")}] }
        """.trimIndent()
        assertEquals(setOf("thirdProperty"), assertIs<Model.Object>(model("Third", schemas)).properties.keys)
        assertEquals(setOf("thirdProperty"), assertIs<Model.Object>(model("Second", schemas)).properties.keys)
        assertEquals(2, assertIs<Model.Union>(model("First", schemas)).cases.size)
    }

    test("schemas that are an allOf of each other are what their other members are") {
        val schemas = """
            "Base": { "type": "object", "allOf": [${ref("Complex")}] },
            "Complex": { "type": "object", "allOf": [${ref("Base")}, ${ref("Nested")}] },
            "Nested": ${obj("nested")}
        """.trimIndent()
        assertEquals(setOf("nested"), assertIs<Model.Object>(model("Complex", schemas)).properties.keys)
        assertEquals(setOf("nested"), assertIs<Model.Object>(model("Base", schemas)).properties.keys)
    }

    test("schemas that are only an alias of each other are rejected instead of overflowing") {
        val schemas = """"A": { "oneOf": [${ref("B")}] }, "B": { "allOf": [${ref("C")}] }, "C": { "anyOf": [${ref("A")}] }"""
        val error = assertFails { model("A", schemas) }
        assertIs<IllegalArgumentException>(error, "$error")
        assertTrue("A" in error.message.orEmpty() && "B" in error.message.orEmpty(), error.message)
    }
}
