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
 * The keywords of a schema object all apply, `allOf` being one of them: the keywords next to `allOf` that say what a
 * value looks like (`properties`, `required`, `additionalProperties`, `items`, `enum`) are one more `allOf` member,
 * merged after the declared ones. AutoRest writes inheritance as `User: {allOf: [{$ref: DirectoryObject}], properties:
 * {...}}` (windows.net:graphrbac), shipengine.com requires properties of its base next to `allOf: [warehouse]`. So a
 * single `$ref` member with such keywords is no alias of the `$ref` and no restated `$ref`, unless the keywords only
 * restate it (a `required` its target already requires); annotations next to `allOf` change nothing in how it
 * resolves. A named component's own `description` and `title` win over its members'. Where a property declared next
 * to `allOf` contradicts a member's declaration of it, the schema's own declaration is generated, with a warning.
 */
val allOfSiblingsSpec by testSuite {
    fun ref(name: String): String = $$"""{ "$ref": "#/components/schemas/$$name" }"""

    val base = """
        {
          "type": "object",
          "description": "The base.",
          "properties": { "id": { "type": "string" }, "name": { "type": "string" } },
          "required": ["id"]
        }
    """.trimIndent()

    fun document(schemas: String): String = """
        {
          "openapi": "3.0.3",
          "info": { "title": "test", "version": "1.0.0" },
          "paths": {},
          "components": { "schemas": { "Base": $base, $schemas } }
        }
    """.trimIndent()

    suspend fun modelAndWarnings(
        name: String,
        schemas: String,
        context: SchemaContext = SchemaContext.Write,
    ): Pair<Model, List<String>> =
        Registry(OpenAPI.fromJson(document(schemas))).use { registry ->
            val model = with(registry) {
                ReferenceOr.schema(name).toModel(NamingContext.reference(name, SchemaContext.Null), context)
            }
            model to registry.warnings()
        }

    suspend fun model(name: String, schemas: String, context: SchemaContext = SchemaContext.Write): Model =
        modelAndWarnings(name, schemas, context).first

    fun Model.property(name: String): Model.Object.Property =
        assertIs<Model.Object>(this, "$this").properties.getValue(name)

    fun Model.Object.required(): Set<String> = properties.filterValues { it.isRequired }.keys

    /** The component this model is named after, the model itself and not a type nested in it. */
    fun Model.componentName(): String {
        val context = when (this) {
            is Model.Reference -> context
            is Model.Object -> context
            is Model.Enum -> context
            else -> error("Expected a component's model, got $this")
        }
        assertTrue(context.nested.isEmpty(), "Expected the component itself, not a type nested in it: $this")
        return assertIs<NamingContext.Reference>(context.head, "$this").name
    }

    // (a) graphrbac's User.
    test("a component with a single \$ref and properties of its own has the properties of both, and its own description") {
        val user = assertIs<Model.Object>(
            model(
                "User",
                """
                "User": {
                  "allOf": [${ref("Base")}],
                  "type": "object",
                  "description": "The user.",
                  "properties": { "accountEnabled": { "type": "boolean" }, "mail": { "type": "string" } }
                }
                """.trimIndent()
            )
        )
        assertEquals("User", user.componentName())
        assertEquals(listOf("id", "name", "accountEnabled", "mail"), user.properties.keys.toList())
        assertEquals(setOf("id"), user.required())
        assertEquals("The user.", user.description)
    }

    // (b) shipengine.com's create_warehouse_request_body.
    test("a component with a single \$ref and required of a property the \$ref leaves optional requires it") {
        val request = assertIs<Model.Object>(model("Request", """"Request": { "allOf": [${ref("Base")}], "required": ["name"] }"""))
        assertEquals("Request", request.componentName())
        assertEquals(setOf("id", "name"), request.properties.keys)
        assertEquals(setOf("id", "name"), request.required())
    }

    // (c)
    test("a component with several members, properties and required has the properties of all, in member order") {
        val merged = assertIs<Model.Object>(
            model(
                "Merged",
                """
                "Merged": {
                  "allOf": [${ref("Base")}, { "type": "object", "properties": { "extra": { "type": "integer" } } }],
                  "properties": { "own": { "type": "string" } },
                  "required": ["extra", "own"]
                }
                """.trimIndent()
            )
        )
        assertEquals(listOf("id", "name", "extra", "own"), merged.properties.keys.toList())
        assertEquals(setOf("id", "extra", "own"), merged.required())
    }

    // (d)
    test("an inline allOf of a single \$ref and properties is a new inline type, not the \$ref") {
        val holder = model(
            "Holder",
            """
            "Holder": {
              "type": "object",
              "properties": { "p": { "allOf": [${ref("Base")}], "properties": { "own": { "type": "string" } } } }
            }
            """.trimIndent()
        )
        val p = assertIs<Model.Object>(holder.property("p").model, "Holder.p is an inline type")
        assertTrue(p.context.nested.isNotEmpty(), "Holder.p is nested in Holder: ${p.context}")
        assertEquals(listOf("id", "name", "own"), p.properties.keys.toList())
    }

    // (e)
    test("additionalProperties next to allOf types the additional properties") {
        val open = assertIs<Model.Object>(
            model("Open", """"Open": { "allOf": [${ref("Base")}], "additionalProperties": { "type": "integer" } }""")
        )
        assertEquals("Open", open.componentName())
        val additional = assertIs<Model.Object.AdditionalProperties.Schema>(open.additionalProperties)
        assertIs<Model.Primitive.Long>(additional.value)
    }

    // (f)
    test("items next to allOf types the items") {
        val tags = model(
            "Tags",
            """
            "Strings": { "type": "array", "items": { "type": "string" } },
            "Tags": { "allOf": [${ref("Strings")}], "items": { "type": "string", "enum": ["a", "b"] } }
            """.trimIndent()
        )
        // A named collection is a value class of it.
        val wrapper = assertIs<Model.Object>(tags, "Tags wraps a collection")
        assertEquals("Tags", wrapper.componentName())
        val collection = assertIs<Model.Collection>(wrapper.properties.values.single().model, "Tags is a collection")
        assertEquals(listOf("a", "b"), assertIs<Model.Enum>(collection.inner, "of the enum").values.map { it.toString() })
    }

    test("enum next to allOf is an enum of its values") {
        val color = model(
            "Color",
            """
            "Text": { "type": "string" },
            "Color": { "allOf": [${ref("Text")}], "enum": ["red", "green"] }
            """.trimIndent()
        )
        val enum = assertIs<Model.Enum>(color, "Color is an enum")
        assertEquals("Color", enum.componentName())
        assertEquals(listOf("red", "green"), enum.values.map { it.toString() })
    }

    // (g) Annotations and keywords that restate the `$ref` leave it what it is today.
    val annotations = """
        "description": "Mine.", "title": "Mine", "deprecated": true, "example": { "id": "1" },
        "externalDocs": { "url": "https://example.com" }, "xml": { "name": "x" }, "x-mine": true
    """.trimIndent()

    test("a component with a single \$ref and only annotations is the alias of the \$ref") {
        val alias = assertIs<Model.Object>(model("Alias", """"Alias": { "allOf": [${ref("Base")}], $annotations }"""))
        val plain = assertIs<Model.Object>(model("Alias", """"Alias": { "allOf": [${ref("Base")}] }"""))
        assertEquals("Alias", alias.componentName())
        assertEquals(plain.properties, alias.properties)
        assertEquals(plain.additionalProperties, alias.additionalProperties)
    }

    test("a component with a single \$ref and required of what the \$ref requires is the alias of the \$ref") {
        val alias = assertIs<Model.Object>(model("Alias", """"Alias": { "allOf": [${ref("Base")}], "required": ["id"] }"""))
        val plain = assertIs<Model.Object>(model("Alias", """"Alias": { "allOf": [${ref("Base")}] }"""))
        assertEquals(plain, alias)
    }

    test("an alias of a single \$ref carries its own description and title, and the \$ref's without them") {
        val alias = model("Alias", """"Alias": { "allOf": [${ref("Base")}], "description": "Mine.", "title": "Mine" }""")
        assertEquals("Mine.", alias.description)
        assertEquals("Mine", alias.title)
        assertEquals("The base.", model("Alias", """"Alias": { "allOf": [${ref("Base")}] }""").description)
    }

    listOf(
        "annotations" to annotations,
        "required of what the \$ref requires" to """"required": ["id"], "description": "Mine."""",
        "nullable" to """"nullable": true""",
        "default" to """"default": { "id": "1" }""",
    ).forEach { [label, keywords] ->
        test("an inline allOf of a single \$ref and $label is the \$ref") {
            val holder = model(
                "Holder",
                """"Holder": { "type": "object", "properties": { "p": { "allOf": [${ref("Base")}], $keywords } } }"""
            )
            assertEquals("Base", holder.property("p").model.componentName())
        }
    }

    listOf("readOnly" to SchemaContext.Read, "writeOnly" to SchemaContext.Write).forEach { [keyword, context] ->
        test("an inline allOf of a single \$ref and $keyword is the \$ref where the property is") {
            val holder = model(
                "Holder",
                """"Holder": { "type": "object", "properties": { "p": { "allOf": [${ref("Base")}], "$keyword": true } } }""",
                context,
            )
            assertEquals("Base", holder.property("p").model.componentName())
        }
    }

    // (h) personio.de CostCenters.value, sendgrid.com last_event_time.
    test("a property declared next to allOf that contradicts a member's declaration is the schema's own, with a warning") {
        val [model, warnings] = modelAndWarnings(
            "Costs",
            """
            "CostBase": {
              "type": "object",
              "properties": {
                "value": { "type": "object", "properties": { "amount": { "type": "number" } } },
                "time": { "type": "integer" },
                "kept": { "type": "string" }
              }
            },
            "Costs": {
              "allOf": [${ref("CostBase")}],
              "properties": {
                "value": { "type": "array", "items": { "type": "string" } },
                "time": { "type": "string" }
              }
            }
            """.trimIndent()
        )
        val costs = assertIs<Model.Object>(model)
        assertEquals(listOf("value", "time", "kept"), costs.properties.keys.toList())
        assertIs<Model.Collection>(costs.property("value").model, "value is the own array")
        assertIs<Model.Primitive.String>(costs.property("time").model, "time is the own string")
        listOf("value", "time").forEach { property ->
            assertTrue(
                warnings.any { "'Costs'" in it && "'$property'" in it && "next to allOf" in it },
                "Expected a warning naming Costs and $property, got $warnings"
            )
        }
    }

    test("a property declared next to allOf that narrows a member's declaration merges without a warning") {
        val [model, warnings] = modelAndWarnings(
            "Narrowed",
            """
            "StatusBase": { "type": "object", "properties": { "status": { "type": "string" } } },
            "Narrowed": {
              "allOf": [${ref("StatusBase")}],
              "properties": { "status": { "type": "string", "enum": ["a", "b"] } }
            }
            """.trimIndent()
        )
        val status = assertIs<Model.Enum>(model.property("status").model)
        assertEquals(listOf("a", "b"), status.values.map { it.toString() })
        assertEquals(emptyList(), warnings)
    }

    // (i)
    test("nullable next to an inline allOf that merges keywords next to it is nullable") {
        val holder = model(
            "Holder",
            """
            "Holder": {
              "type": "object",
              "properties": {
                "p": { "allOf": [${ref("Base")}], "properties": { "own": { "type": "string" } }, "nullable": true }
              }
            }
            """.trimIndent()
        )
        val p = assertIs<Model.Object>(holder.property("p").model)
        assertEquals(listOf("id", "name", "own"), p.properties.keys.toList())
        assertTrue(p.isNullable, "Holder.p is nullable: $p")
    }

    // (j) apple.com:sirikit-cloud-media, just-eat.co.uk: already merged by the discriminated hierarchy.
    test("a mapped discriminated subtype with properties next to allOf is the case with them") {
        val schemas = """
            "Pet": {
              "type": "object",
              "required": ["kind"],
              "properties": { "kind": { "type": "string" }, "name": { "type": "string" } },
              "discriminator": { "propertyName": "kind", "mapping": { "dog": "#/components/schemas/Dog" } }
            },
            "Dog": { "allOf": [${ref("Pet")}], "properties": { "bark": { "type": "boolean" } }, "required": ["bark"] }
        """.trimIndent()
        val pet = assertIs<Model.DiscriminatedObject>(model("Pet", schemas))
        val dog = pet.subtypes.single()
        assertEquals(NamingContext.DiscriminatedObjectCase("dog"), dog.context.nested.single())
        assertEquals(listOf("name", "bark"), dog.properties.keys.toList())
        assertEquals(setOf("bark"), dog.required())
        val reference = assertIs<Model.Reference>(model("Dog", schemas), "Dog is its case of Pet")
        assertEquals("Pet", (reference.context.head as NamingContext.Reference).name)
        assertEquals(NamingContext.DiscriminatedObjectCase("dog"), reference.context.nested.single())
    }
}
