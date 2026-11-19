package io.github.nomisrev.transformers

import io.github.nomisrev.openapi.parser.DocumentFormat
import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.api
import io.github.nomisrev.openapi.ApiTree
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.isJsonPrimitiveEnum
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.parser.Schema
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.registry
import io.github.nomisrev.openapi.registry.toModel
import io.github.nomisrev.openapi.routes.SchemaContext
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

context(registry: Registry)
private fun warningsOf(): List<String> = registry.warnings()

/**
 * An enum without a `type` whose members are JSON primitives of more than one JSON type (`["a", 1]`, `[1, true]`) is a
 * closed enum whose members are the JSON values themselves: a [Model.Enum] whose inner model is a free-form JSON
 * primitive and whose values are each of the JSON type of the member (`"1"` is a string member, `1` an integer member).
 * A `null` member is no member: it makes the enum nullable. Inline and as a component, without a warning.
 */
val jsonPrimitiveEnumSpec by testSuite {
    val name = NamingContext.path("test")
    val jsonPrimitive = Model.FreeFormJson(null, null, false, null, isPrimitive = true)

    suspend fun modelWithWarnings(schema: Schema): Pair<Model, List<String>> =
        registry(api, format = DocumentFormat.Json) {
            val model = ReferenceOr.value(schema).toModel(name, SchemaContext.Write)
            model to warningsOf()
        }

    fun members(vararg values: Any?): List<JsonElement> = values.map {
        when (it) {
            null -> JsonNull
            is String -> JsonPrimitive(it)
            is Number -> JsonPrimitive(it)
            is Boolean -> JsonPrimitive(it)
            else -> error("Not a primitive: $it")
        }
    }

    test("a string and an integer member are an enum of the JSON values, without a warning") {
        val [model, warnings] = modelWithWarnings(Schema(enum = members("a", 1)))
        val enum = assertIs<Model.Enum>(model)
        assertTrue(enum.isJsonPrimitiveEnum, enum.toString())
        assertEquals(jsonPrimitive, enum.inner)
        assertEquals(listOf(Model.EnumValue.String("a"), Model.EnumValue.Long(1, "1")), enum.values)
        assertFalse(enum.isNullable)
        assertEquals(emptyList(), warnings)
    }

    test("the string 1, the integer 1, a number and the booleans are members of their own JSON type") {
        val enum = assertIs<Model.Enum>(modelWithWarnings(Schema(enum = members("1", 1, 1.5, true, false))).first)
        assertEquals(
            listOf(
                Model.EnumValue.String("1"),
                Model.EnumValue.Long(1, "1"),
                Model.EnumValue.Double(1.5, "1.5"),
                Model.EnumValue.Boolean(true, "true"),
                Model.EnumValue.Boolean(false, "false"),
            ),
            enum.values,
        )
    }

    test("an integer and a boolean member are an enum of the JSON values") {
        val enum = assertIs<Model.Enum>(modelWithWarnings(Schema(enum = members(1, true))).first)
        assertEquals(listOf(Model.EnumValue.Long(1, "1"), Model.EnumValue.Boolean(true, "true")), enum.values)
        assertTrue(enum.isJsonPrimitiveEnum)
    }

    test("a null member is no member: it makes the enum nullable") {
        val [model, warnings] = modelWithWarnings(Schema(enum = members("on", "off", 0, 1, null)))
        val enum = assertIs<Model.Enum>(model)
        assertEquals(
            listOf(
                Model.EnumValue.String("on"),
                Model.EnumValue.String("off"),
                Model.EnumValue.Long(0, "0"),
                Model.EnumValue.Long(1, "1"),
            ),
            enum.values,
        )
        assertTrue(enum.isNullable, enum.toString())
        assertEquals(emptyList(), warnings)
    }

    test("one number spelled twice is one member") {
        val enum = assertIs<Model.Enum>(
            modelWithWarnings(Schema(enum = listOf(JsonPrimitive("a"), JsonPrimitive(1), JsonPrimitive(1.0)))).first
        )
        assertEquals(listOf(Model.EnumValue.String("a"), Model.EnumValue.Long(1, "1")), enum.values)
    }

    test("a default is the member of the same JSON type and value") {
        val one = assertIs<Model.Enum>(modelWithWarnings(Schema(enum = members("a", 1), default = JsonPrimitive(1))).first)
        assertEquals(Model.Default.Value(Model.EnumValue.Long(1, "1")), one.default)
        val a = assertIs<Model.Enum>(modelWithWarnings(Schema(enum = members("a", 1), default = JsonPrimitive("a"))).first)
        assertEquals(Model.Default.Value(Model.EnumValue.String("a")), a.default)
        // `1.0` is the number 1.
        val spelled = assertIs<Model.Enum>(
            modelWithWarnings(Schema(enum = members("a", 1), default = JsonPrimitive(1.0))).first
        )
        assertEquals(Model.Default.Value(Model.EnumValue.Long(1, "1")), spelled.default)
        // The string `"1"` is the string member, not the number.
        val string = assertIs<Model.Enum>(
            modelWithWarnings(Schema(enum = members("1", 1), default = JsonPrimitive("1"))).first
        )
        assertEquals(Model.Default.Value(Model.EnumValue.String("1")), string.default)
        val nullable = assertIs<Model.Enum>(modelWithWarnings(Schema(enum = members("a", 1, null), default = JsonNull)).first)
        assertEquals(Model.Default.Null, nullable.default)
    }

    test("a default that is no member is ignored, with a warning") {
        val [model, warnings] = modelWithWarnings(Schema(enum = members("a", 1), default = JsonPrimitive("1")))
        assertEquals(null, assertIs<Model.Enum>(model).default)
        assertEquals(
            listOf("Default value \"1\" at GET /test is not a member of the enum [\"a\", 1] and is ignored."),
            warnings,
        )
    }

    test("an untyped enum with an array member is still free-form JSON, with the warning") {
        val [model, warnings] = modelWithWarnings(Schema(enum = listOf(JsonPrimitive("a"), JsonArray(listOf(JsonPrimitive("x"))))))
        assertIs<Model.FreeFormJson>(model)
        assertEquals(1, warnings.size, warnings.toString())
        assertTrue("not generated as a Kotlin enum" in warnings.single(), warnings.single())
    }

    test("a typed enum, and an untyped enum of one JSON type, are unchanged") {
        val strings = assertIs<Model.Enum>(modelWithWarnings(Schema(enum = members("a", "b"))).first)
        assertFalse(strings.isJsonPrimitiveEnum)
        val numbers = assertIs<Model.Enum>(modelWithWarnings(Schema(enum = members(1, 1.5))).first)
        assertFalse(numbers.isJsonPrimitiveEnum)
        assertEquals(Model.Primitive.Double(null, null, null, false, null), numbers.inner)
        val typed = assertIs<Model.Enum>(modelWithWarnings(Schema(type = Schema.Type.Basic.String, enum = members("a", "1"))).first)
        assertFalse(typed.isJsonPrimitiveEnum)
    }

    fun ref(name: String): String = $$"""{ "$ref": "#/components/schemas/$$name" }"""

    val document = $$"""
        {
          "openapi": "3.1.0",
          "info": { "title": "test", "version": "1.0.0" },
          "paths": { "/h": { "post": {
            "parameters": [{ "name": "q", "in": "query", "schema": $${ref("Loose")} }],
            "requestBody": { "required": true, "content": { "application/json": { "schema": $${ref("Loose")} } } },
            "responses": { "200": { "description": "ok",
              "content": { "application/json": { "schema": $${ref("Holder")} } } } } } } },
          "components": { "schemas": {
            "Loose": { "enum": ["a", 1] },
            "Switch": { "enum": ["on", "off", 0, 1, null] },
            "Holder": { "type": "object", "properties": {
              "loose": $${ref("Loose")},
              "switch": $${ref("Switch")},
              "inline": { "enum": [1, true], "default": true }
            } }
          } }
        }
        """.trimIndent()

    suspend fun tree(): ApiTree = OpenAPI.fromJson(document).toApiTree(format = DocumentFormat.Json)

    fun ApiTree.component(name: String): Model =
        models.single { (it as? Model.ContextHolder)?.context?.let { c -> c.nested.isEmpty() && (c.head as? NamingContext.Reference)?.name == name } == true }

    test("a component is declared as the enum, and every reference refers to it, without a warning") {
        val tree = tree()
        val loose = assertIs<Model.Enum>(tree.component("Loose"))
        assertEquals(listOf(Model.EnumValue.String("a"), Model.EnumValue.Long(1, "1")), loose.values)
        assertEquals(jsonPrimitive, loose.inner)
        val switch = assertIs<Model.Enum>(tree.component("Switch"))
        assertTrue(switch.isNullable && switch.isJsonPrimitiveEnum, switch.toString())
        val holder = assertIs<Model.Object>(tree.component("Holder"))
        val property = assertIs<Model.Reference>(holder.properties.getValue("loose").model)
        assertEquals("Loose", (property.context.head as NamingContext.Reference).name)
        val inline = assertIs<Model.Enum>(holder.properties.getValue("inline").model)
        assertEquals(listOf(Model.EnumValue.Long(1, "1"), Model.EnumValue.Boolean(true, "true")), inline.values)
        assertEquals(Model.Default.Value(Model.EnumValue.Boolean(true, "true")), inline.default)
        assertEquals(emptyList(), tree.warnings.filter { "Kotlin enum" in it })
    }

    // The YAML reading drops quoting (`'1'` is the number 1), so only a document read from JSON has the enum of the
    // JSON values; read from YAML, or of an unknown format, the enum is kept as JSON, as before, with a warning.
    val yamlDocument = """
        openapi: 3.1.0
        info: { title: test, version: 1.0.0 }
        paths:
          /h:
            get:
              responses:
                "200":
                  description: ok
                  content:
                    application/json:
                      schema: { ${'$'}ref: "#/components/schemas/Holder" }
        components:
          schemas:
            Loose: { enum: [a, 1] }
            Holder:
              type: object
              properties:
                loose: { ${'$'}ref: "#/components/schemas/Loose" }
                inline: { enum: ['1', '2', none] }
                uniform: { enum: ['1', '2'] }
        """.trimIndent()

    suspend fun yamlTree(format: DocumentFormat): ApiTree = OpenAPI.fromYaml(yamlDocument).toApiTree(format = format)

    for (format in listOf(DocumentFormat.Yaml, DocumentFormat.Unknown)) {
        test("read as $format, an untyped enum of mixed JSON types is kept as JSON, with a warning that says why") {
            val tree = yamlTree(format)
            val loose = assertIs<Model.Object>(tree.component("Loose"))
            assertTrue(loose.isTransparentWrapper && loose.isScalarWrapper, loose.toString())
            assertIs<Model.FreeFormJson>(loose.properties.getValue("value").model)
            val holder = assertIs<Model.Object>(tree.component("Holder"))
            assertIs<Model.FreeFormJson>(holder.properties.getValue("inline").model)
            val why = if (format == DocumentFormat.Yaml) "In a YAML document" else
                "The document is not known to be read from JSON, and in a YAML document"
            assertEquals(
                listOf(
                    "Enum of Loose has no `type` and members of different JSON types (string, integer): it is not " +
                        "generated as a Kotlin enum; its values are kept as JSON. Members: \"a\", 1. $why a quoted " +
                        "member such as '1' cannot be told from the number 1, so the members are not generated as an " +
                        "enum; declare a `type`, or use a JSON document.",
                ),
                tree.warnings.filter { "Loose" in it },
            )
            assertEquals(1, tree.warnings.count { "kept as JSON" in it && "inline" in it }, tree.warnings.toString())
        }
    }

    test("read as JSON, the same document has the enums of the JSON values, without a warning") {
        val tree = yamlTree(DocumentFormat.Json)
        assertTrue(assertIs<Model.Enum>(tree.component("Loose")).isJsonPrimitiveEnum)
        val inline = assertIs<Model.Enum>(assertIs<Model.Object>(tree.component("Holder")).properties.getValue("inline").model)
        assertEquals(listOf(Model.EnumValue.Long(1, "1"), Model.EnumValue.Long(2, "2"), Model.EnumValue.String("none")), inline.values)
        assertEquals(emptyList(), tree.warnings.filter { "Kotlin enum" in it })
    }

    test("a uniform enum is the same enum whatever the format") {
        val enums = listOf(DocumentFormat.Json, DocumentFormat.Yaml, DocumentFormat.Unknown).map { format ->
            assertIs<Model.Object>(yamlTree(format).component("Holder")).properties.getValue("uniform").model
        }
        assertIs<Model.Enum>(enums.first())
        assertEquals(1, enums.distinct().size, enums.toString())
    }

    test("an inline schema read through the registry of an unknown format is kept as JSON") {
        val model = registry(api) { ReferenceOr.value(Schema(enum = members("a", 1))).toModel(name, SchemaContext.Write) }
        assertIs<Model.FreeFormJson>(model)
    }
}
