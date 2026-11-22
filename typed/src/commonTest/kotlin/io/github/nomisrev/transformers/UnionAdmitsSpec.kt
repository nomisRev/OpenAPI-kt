package io.github.nomisrev.transformers

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.ApiTree
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.checkedModels
import io.github.nomisrev.openapi.isExact
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals

/**
 * Slice 1 of `issues/design-union-admits-predicates.md`: which unions select their case by checks that are exact
 * ([isExact]), and which models need a generated check of their values because a union that is not exact has them
 * among its cases ([checkedModels]).
 */
val unionAdmitsSpec by testSuite {
    fun ref(name: String): String = $$"""{ "$ref": "#/components/schemas/$$name" }"""

    fun document(schemas: Map<String, String>, roots: List<String>): String = """
        {
          "openapi": "3.1.0",
          "info": { "title": "test", "version": "1.0.0" },
          "paths": { ${roots.joinToString(",\n") { root ->
              """"/${root.lowercase()}": { "get": { "responses": { "200": { "description": "ok",
                "content": { "application/json": { "schema": ${ref(root)} } } } } } }"""
          }} },
          "components": { "schemas": { ${schemas.entries.joinToString(",\n") { [name, schema] -> "\"$name\": $schema" }} } }
        }
        """.trimIndent()

    suspend fun tree(schemas: Map<String, String>, vararg roots: String): ApiTree =
        OpenAPI.fromJson(document(schemas, roots.toList())).toApiTree()

    fun ApiTree.union(name: String): Model.Union = models.filterIsInstance<Model.Union>().single {
        (it.context.head as NamingContext.Reference).name == name && it.context.nested.isEmpty()
    }

    fun ApiTree.checkedNames(): List<String> = checkedModels().map { context ->
        (listOf((context.head as NamingContext.Reference).name) + context.nested.map { nested ->
            when (nested) {
                is NamingContext.ObjectProperty -> nested.name
                is NamingContext.UnionCase -> nested.value
                else -> nested.toString()
            }
        }).joinToString(".")
    }.sorted()

    fun obj(required: List<String>, properties: String): String =
        """{ "type": "object", "required": [${required.joinToString { "\"$it\"" }}], "properties": { $properties } }"""

    val pet = obj(listOf("name"), """"name": { "type": "string" }""")

    test("a decision by the kind of the value and by a tag is exact") {
        val tree = tree(
            mapOf(
                "Kinds" to """{ "oneOf": [{ "type": "string" }, { "type": "integer" }, ${ref("Pet")}] }""",
                "Tagged" to """{ "oneOf": [${ref("Card")}, ${ref("Bank")}], "discriminator": { "propertyName": "type" } }""",
                "Pet" to pet,
                "Card" to obj(listOf("type"), """"type": { "type": "string", "enum": ["Card"] }"""),
                "Bank" to obj(listOf("type"), """"type": { "type": "string", "enum": ["Bank"] }"""),
            ),
            "Kinds", "Tagged",
        )
        assertEquals(
            mapOf("Kinds" to true, "Tagged" to true),
            listOf("Kinds", "Tagged").associateWith { tree.union(it).decision!!.isExact },
        )
        assertEquals(emptyList(), tree.checkedNames())
    }

    test("a decision by an enum, a number's shape, a format, a key, a property, an element or a fallback is not") {
        val tree = tree(
            mapOf(
                // A member of the enum is also a string, an integer also a number, a date-time also a string.
                "Enums" to """{ "oneOf": [{ "type": "string", "enum": ["a", "b"] }, { "type": "string" }] }""",
                "Numbers" to """{ "oneOf": [{ "type": "integer", "format": "int32" }, { "type": "number" }] }""",
                "Formats" to """{ "oneOf": [{ "type": "string", "format": "date-time" }, { "type": "string" }] }""",
                "Keys" to """{ "oneOf": [${ref("Cat")}, ${ref("Dog")}] }""",
                "Properties" to """{ "oneOf": [${ref("Texts")}, ${ref("Counts")}] }""",
                "Elements" to """{ "oneOf": [
                  { "type": "array", "items": { "type": "string" } }, { "type": "array", "items": { "type": "integer" } } ] }""",
                "Fallbacks" to """{ "oneOf": [${ref("Pet")}, { "type": "object" }] }""",
                "Same" to """{ "oneOf": [${ref("Pet")}, ${ref("Animal")}] }""",
                "Cat" to obj(listOf("meow"), """"meow": { "type": "string" }"""),
                "Dog" to obj(listOf("bark"), """"bark": { "type": "string" }"""),
                "Texts" to obj(listOf("values"), """"values": { "type": "array", "items": { "type": "string" } }"""),
                "Counts" to obj(listOf("values"), """"values": { "type": "array", "items": { "type": "integer" } }"""),
                "Pet" to pet,
                "Animal" to pet,
            ),
            "Enums", "Numbers", "Formats", "Keys", "Properties", "Elements", "Fallbacks", "Same",
        )
        val names = listOf("Enums", "Numbers", "Formats", "Keys", "Properties", "Elements", "Fallbacks", "Same")
        assertEquals(names.associateWith { false }, names.associateWith { tree.union(it).decision!!.isExact })
    }

    test("the models to check are the cases of the unions that are not exact, and every model their values contain") {
        val tree = tree(
            mapOf(
                // Not exact: a key decides.
                "Shape" to """{ "oneOf": [${ref("Circle")}, ${ref("Square")}] }""",
                "Circle" to obj(
                    listOf("radius"),
                    """"radius": { "type": "number" }, "center": ${ref("Point")},
                       "colors": { "type": "array", "items": ${ref("Color")} },
                       "labels": { "type": "object", "additionalProperties": ${ref("Label")} },
                       "style": { "type": "string", "enum": ["solid", "dashed"] },
                       "owner": { "oneOf": [{ "type": "string" }, ${ref("Owner")}] }""",
                ),
                "Square" to obj(listOf("side"), """"side": { "type": "number" }"""),
                "Point" to obj(listOf("x"), """"x": { "type": "number" }"""),
                "Color" to """{ "type": "string", "enum": ["red", "green"] }""",
                "Label" to obj(listOf("text"), """"text": { "type": "string" }"""),
                "Owner" to obj(listOf("id"), """"id": { "type": "string" }"""),
                // Exact: its case needs no check.
                "Id" to """{ "oneOf": [{ "type": "string" }, ${ref("Other")}] }""",
                "Other" to obj(listOf("id"), """"id": { "type": "string" }"""),
            ),
            "Shape", "Id",
        )
        assertEquals(
            listOf("Circle", "Circle.owner", "Circle.style", "Color", "Label", "Owner", "Point", "Square"),
            tree.checkedNames(),
        )
    }

    test("a model that contains itself is checked once") {
        val tree = tree(
            mapOf(
                "Tree" to """{ "oneOf": [${ref("Leaf")}, ${ref("Branch")}] }""",
                "Leaf" to obj(listOf("value"), """"value": { "type": "string" }"""),
                "Branch" to obj(listOf("children"), """"children": { "type": "array", "items": ${ref("Tree")} }"""),
            ),
            "Tree",
        )
        assertEquals(listOf("Branch", "Leaf", "Tree"), tree.checkedNames())
    }
}
