package io.github.nomisrev.transformers

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.api
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.isJsonPrimitiveEnum
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.parser.Schema
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.registry
import io.github.nomisrev.openapi.registry.toModel
import io.github.nomisrev.openapi.routes.SchemaContext
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

context(registry: Registry)
private fun warningsOfCurrentRegistry(): List<String> = registry.warnings()

/**
 * `enum` members and `default` are decided from their JSON type: `1` is not `"1"`, the JSON `null` is not the string
 * `"null"`, an array or an object is not an enum constant, and a default of another JSON type than the declared one
 * is rejected with the schema and the value.
 */
val enumJsonTypesSpec by testSuite {
    val name = NamingContext.path("test")

    suspend fun modelWithWarnings(schema: Schema): Pair<Model, List<String>> =
        registry(api) {
            val model = ReferenceOr.value(schema).toModel(name, SchemaContext.Write)
            model to warningsOfCurrentRegistry()
        }

    suspend fun modelOf(schema: Schema): Model = modelWithWarnings(schema).first

    fun ints(vararg values: Int): List<JsonElement> = values.map(::JsonPrimitive)

    test("an integer enum is made of the JSON numbers, with an integer default") {
        val model = modelOf(
            Schema(type = Schema.Type.Basic.Integer, enum = ints(300, 600, 1200), default = JsonPrimitive(300))
        )
        val enum = assertIs<Model.Enum>(model)
        assertEquals(Model.Primitive.Long(null, null, null, false, null), enum.inner)
        assertEquals(
            listOf(
                Model.EnumValue.Long(300, "300"),
                Model.EnumValue.Long(600, "600"),
                Model.EnumValue.Long(1200, "1200"),
            ),
            enum.values,
        )
        assertEquals(Model.Default.Value(Model.EnumValue.Long(300, "300")), enum.default)
    }

    test("an int32 enum has Int members, a number enum Double members and a boolean enum Boolean members") {
        val int = assertIs<Model.Enum>(
            modelOf(Schema(type = Schema.Type.Basic.Integer, format = "int32", enum = ints(1, 2)))
        )
        assertEquals(listOf(Model.EnumValue.Int(1, "1"), Model.EnumValue.Int(2, "2")), int.values)
        val number = assertIs<Model.Enum>(
            modelOf(Schema(type = Schema.Type.Basic.Number, enum = listOf(JsonPrimitive(0.5), JsonPrimitive(1.5))))
        )
        assertEquals(listOf(Model.EnumValue.Double(0.5, "0.5"), Model.EnumValue.Double(1.5, "1.5")), number.values)
        val boolean = assertIs<Model.Enum>(
            modelOf(Schema(type = Schema.Type.Basic.Boolean, enum = listOf(JsonPrimitive(true))))
        )
        assertEquals(listOf(Model.EnumValue.Boolean(true, "true")), boolean.values)
    }

    test("the integer 1 and the string 1 are different enum members") {
        val integers = assertIs<Model.Enum>(modelOf(Schema(type = Schema.Type.Basic.Integer, enum = ints(1))))
        val strings = assertIs<Model.Enum>(
            modelOf(Schema(type = Schema.Type.Basic.String, enum = listOf(JsonPrimitive("1"))))
        )
        assertEquals(listOf(Model.EnumValue.Long(1, "1")), integers.values)
        assertEquals(listOf(Model.EnumValue.String("1")), strings.values)
    }

    test("an integer enum with a numeric string member reads it as the number, with a warning") {
        val [model, warnings] = modelWithWarnings(
            Schema(type = Schema.Type.Basic.Integer, enum = listOf(JsonPrimitive(1), JsonPrimitive("2")))
        )
        assertEquals(
            listOf(Model.EnumValue.Long(1, "1"), Model.EnumValue.Long(2, "2")),
            assertIs<Model.Enum>(model).values,
        )
        assertEquals(
            listOf("Enum value \"2\" at GET /test is a string; read as the integer 2 because the schema declares type integer."),
            warnings,
        )
    }

    test("an integer enum with a member that is no integer is invalid and names the schema and the value") {
        val e = assertFailsWith<IllegalArgumentException> {
            modelOf(Schema(type = Schema.Type.Basic.Integer, enum = listOf(JsonPrimitive(1), JsonPrimitive("BASIC"))))
        }
        assertEquals("Enum value \"BASIC\" at GET /test is not a Integer.", e.message)
    }

    test("an enum without a type and with members of one JSON type takes that type") {
        val enum = assertIs<Model.Enum>(modelOf(Schema(enum = ints(1, 2))))
        assertEquals(listOf(Model.EnumValue.Long(1, "1"), Model.EnumValue.Long(2, "2")), enum.values)
    }

    test("an enum without a type that mixes the integer 1 and the string 1 is an enum of both JSON values, without a warning") {
        val [model, warnings] = modelWithWarnings(
            Schema(enum = listOf(JsonPrimitive(1), JsonPrimitive("1"), JsonPrimitive(true)))
        )
        assertEquals(
            listOf(Model.EnumValue.Long(1, "1"), Model.EnumValue.String("1"), Model.EnumValue.Boolean(true, "true")),
            assertIs<Model.Enum>(model).values,
        )
        assertEquals(emptyList(), warnings)
    }

    test("the JSON null is no member, it makes the enum nullable, and the string null is a string member") {
        val enum = assertIs<Model.Enum>(
            modelOf(
                Schema(
                    type = Schema.Type.Basic.String,
                    nullable = true,
                    enum = listOf(JsonPrimitive("a"), JsonNull, JsonPrimitive("null")),
                ),
            )
        )
        assertEquals(
            listOf(Model.EnumValue.String("a"), Model.EnumValue.String("null")),
            enum.values,
        )
        assertTrue(enum.isNullable, enum.toString())
    }

    test("a string default null stays the string, the JSON null default is null") {
        assertEquals(
            Model.Primitive.String(Model.Default.Value("null"), null, null, false, null),
            modelOf(Schema(type = Schema.Type.Basic.String, default = JsonPrimitive("null"))),
        )
        assertEquals(
            Model.Primitive.String(Model.Default.Null, null, null, true, null),
            modelOf(Schema(type = Schema.Type.Basic.String, nullable = true, default = JsonNull)),
        )
    }

    test("an enum with an object member is generated as the declared type, with a warning naming the schema") {
        val [model, warnings] = modelWithWarnings(
            Schema(
                type = Schema.Type.Basic.Object,
                enum = listOf(JsonObject(emptyMap())),
                default = JsonObject(emptyMap()),
            )
        )
        assertTrue(model !is Model.Enum, model.toString())
        // The default of the declared type, a value of any type, is not generated: the second warning.
        assertEquals(2, warnings.size, warnings.toString())
        assertTrue(
            "GET /test" in warnings.first() && "type object" in warnings.first() &&
                "the declared type is used" in warnings.first(),
            warnings.first(),
        )
        assertEquals(
            "Default value {} at GET /test is ignored: no default is generated for a value of any type.",
            warnings.last(),
        )
    }

    test("an enum with an array member next to string members is generated as String, with a warning") {
        val [model, warnings] = modelWithWarnings(
            Schema(
                type = Schema.Type.Basic.String,
                enum = listOf(
                    JsonPrimitive("all"),
                    JsonPrimitive("none"),
                    JsonArray(listOf(JsonPrimitive("project1"))),
                ),
            )
        )
        assertEquals(Model.Primitive.String(null, null, null, false, null), model)
        assertEquals(1, warnings.size, warnings.toString())
        assertTrue("[\"project1\"]" in warnings.single(), warnings.single())
    }

    test("an integer enum of arrays is generated as the integer, with a warning") {
        val [model, warnings] = modelWithWarnings(
            Schema(
                type = Schema.Type.Basic.Integer,
                enum = listOf(JsonArray(listOf(JsonPrimitive(1))), JsonArray(listOf(JsonPrimitive(2)))),
            )
        )
        assertEquals(Model.Primitive.Long(null, null, null, false, null), model)
        assertEquals(1, warnings.size, warnings.toString())
    }

    test("a string default that parses as the declared type is read as it, with a warning") {
        val [integer, integerWarnings] = modelWithWarnings(
            Schema(type = Schema.Type.Basic.Integer, default = JsonPrimitive("7"))
        )
        assertEquals(Model.Primitive.Long(Model.Default.Value(7L), null, null, false, null), integer)
        assertEquals(
            listOf("Default value \"7\" at GET /test is a string; read as the integer 7 because the schema declares type integer."),
            integerWarnings,
        )
        val [boolean, booleanWarnings] = modelWithWarnings(
            Schema(type = Schema.Type.Basic.Boolean, default = JsonPrimitive("true"))
        )
        assertEquals(Model.Primitive.Boolean(Model.Default.Value(true), null, false, null), boolean)
        assertEquals(
            listOf("Default value \"true\" at GET /test is a string; read as the boolean true because the schema declares type boolean."),
            booleanWarnings,
        )
        val [number, numberWarnings] = modelWithWarnings(
            Schema(type = Schema.Type.Basic.Number, default = JsonPrimitive("1.5"))
        )
        assertEquals(Model.Primitive.Double(Model.Default.Value(1.5), null, null, false, null), number)
        assertEquals(
            listOf("Default value \"1.5\" at GET /test is a string; read as the number 1.5 because the schema declares type number."),
            numberWarnings,
        )
    }

    test("an integer default is a number and needs no warning") {
        val [model, warnings] = modelWithWarnings(Schema(type = Schema.Type.Basic.Integer, default = JsonPrimitive(7)))
        assertEquals(Model.Primitive.Long(Model.Default.Value(7L), null, null, false, null), model)
        assertEquals(emptyList(), warnings)
    }

    test("a default that does not parse as the declared type is rejected with the value") {
        val string = assertFailsWith<IllegalArgumentException> {
            modelOf(Schema(type = Schema.Type.Basic.Integer, default = JsonPrimitive("current")))
        }
        assertEquals("Default value \"current\" at GET /test is not a Integer.", string.message)
        val boolean = assertFailsWith<IllegalArgumentException> {
            modelOf(Schema(type = Schema.Type.Basic.Boolean, default = JsonPrimitive(1)))
        }
        assertEquals("Default value 1 at GET /test is not a Boolean.", boolean.message)
        val integer = assertFailsWith<IllegalArgumentException> {
            modelOf(Schema(type = Schema.Type.Basic.Integer, default = JsonPrimitive(true)))
        }
        assertEquals("Default value true at GET /test is not a Integer.", integer.message)
    }

    test("an enum default that is no member type is rejected") {
        val e = assertFailsWith<IllegalArgumentException> {
            modelOf(Schema(type = Schema.Type.Basic.Integer, enum = ints(1, 2), default = JsonPrimitive("two")))
        }
        assertEquals("Enum value \"two\" at GET /test is not a Integer.", e.message)
    }

    test("an enum default that is no member is ignored, with a warning naming the schema, the default and the members") {
        fun strings(vararg values: String): List<JsonElement> = values.map(::JsonPrimitive)
        suspend fun ignored(members: List<JsonElement>, default: String, warning: String) {
            val [model, warnings] = modelWithWarnings(
                Schema(type = Schema.Type.Basic.String, enum = members, default = JsonPrimitive(default))
            )
            assertEquals(null, assertIs<Model.Enum>(model).default)
            assertEquals(listOf(warning), warnings)
        }
        ignored(
            strings("FULL", "SOURCE_FILES"),
            "predicted",
            "Default value \"predicted\" at GET /test is not a member of the enum [\"FULL\", \"SOURCE_FILES\"] and is ignored.",
        )
        // Membership is by value: `no` is not ` no`, whatever Kotlin name the two would have.
        ignored(
            strings("yes", " no"),
            "no",
            "Default value \"no\" at GET /test is not a member of the enum [\"yes\", \" no\"] and is ignored.",
        )
        ignored(
            strings("a", " b"),
            "",
            "Default value \"\" at GET /test is not a member of the enum [\"a\", \" b\"] and is ignored.",
        )
        val [integer, integerWarnings] = modelWithWarnings(
            Schema(type = Schema.Type.Basic.Integer, enum = ints(1, 2), default = JsonPrimitive(3))
        )
        assertEquals(null, assertIs<Model.Enum>(integer).default)
        assertEquals(
            listOf("Default value 3 at GET /test is not a member of the enum [1, 2] and is ignored."),
            integerWarnings,
        )
    }

    test("an enum default that is a member is that member, without a warning") {
        val [string, stringWarnings] = modelWithWarnings(
            Schema(
                type = Schema.Type.Basic.String,
                enum = listOf(JsonPrimitive("yes"), JsonPrimitive(" no")),
                default = JsonPrimitive(" no"),
            )
        )
        assertEquals(Model.Default.Value(Model.EnumValue.String(" no")), assertIs<Model.Enum>(string).default)
        assertEquals(emptyList(), stringWarnings)
        // A number is a member by its value, whatever its spelling: the default `1.0` is the member `1`.
        val [number, numberWarnings] = modelWithWarnings(
            Schema(
                type = Schema.Type.Basic.Number,
                enum = listOf(JsonPrimitive(1), JsonPrimitive(1.5)),
                default = JsonPrimitive(1.0),
            )
        )
        assertEquals(Model.Default.Value(Model.EnumValue.Double(1.0, "1")), assertIs<Model.Enum>(number).default)
        assertEquals(emptyList(), numberWarnings)
    }

    // A YAML scalar keeps its quoting: `'1'` is the string 1 and `1` the number, as in JSON.
    test("YAML integer enum reads a quoted number as the number, with a warning for each quoted member") {
        val [model, warnings] = modelWithWarnings(Schema.fromYaml("type: integer\nenum: ['1', 2, \"3\"]"))
        assertEquals(
            listOf(Model.EnumValue.Long(1, "1"), Model.EnumValue.Long(2, "2"), Model.EnumValue.Long(3, "3")),
            assertIs<Model.Enum>(model).values,
        )
        assertEquals(
            listOf(
                "Enum value \"1\" at GET /test is a string; read as the integer 1 because the schema declares type integer.",
                "Enum value \"3\" at GET /test is a string; read as the integer 3 because the schema declares type integer.",
            ),
            warnings,
        )
        assertEquals(emptyList(), modelWithWarnings(Schema.fromYaml("type: integer\nenum: [1, 2]")).second)
    }

    test("YAML string enum of quoted numbers keeps them as strings, without a warning") {
        val [model, warnings] = modelWithWarnings(Schema.fromYaml("type: string\nenum: ['1', '2']"))
        assertEquals(
            listOf(Model.EnumValue.String("1"), Model.EnumValue.String("2")),
            assertIs<Model.Enum>(model).values,
        )
        assertEquals(emptyList(), warnings)
    }

    test("YAML untyped enum of quoted numbers is a string enum, without a warning") {
        val [model, warnings] = modelWithWarnings(Schema.fromYaml("enum: ['1', '2']"))
        val enum = assertIs<Model.Enum>(model)
        assertEquals(false, enum.isJsonPrimitiveEnum, enum.toString())
        assertEquals(listOf(Model.EnumValue.String("1"), Model.EnumValue.String("2")), enum.values)
        assertEquals(emptyList(), warnings)
    }

    test("YAML untyped enum of plain numbers is an integer enum, without a warning") {
        val [model, warnings] = modelWithWarnings(Schema.fromYaml("enum: [1, 2]"))
        assertEquals(
            listOf(Model.EnumValue.Long(1, "1"), Model.EnumValue.Long(2, "2")),
            assertIs<Model.Enum>(model).values,
        )
        assertEquals(emptyList(), warnings)
    }

    test("YAML untyped enum of quoted numbers and a plain word is a string enum, without a warning") {
        val [model, warnings] = modelWithWarnings(Schema.fromYaml("enum: ['1', '2', none]"))
        val enum = assertIs<Model.Enum>(model)
        assertEquals(false, enum.isJsonPrimitiveEnum, enum.toString())
        assertEquals(
            listOf(Model.EnumValue.String("1"), Model.EnumValue.String("2"), Model.EnumValue.String("none")),
            enum.values,
        )
        assertEquals(emptyList(), warnings)
    }

    test("YAML quoted default is read as the declared integer with a warning, and is the text of a string") {
        val [integer, integerWarnings] = modelWithWarnings(Schema.fromYaml("type: integer\ndefault: '5'"))
        assertEquals(Model.Default.Value(5L), assertIs<Model.Primitive.Long>(integer).default)
        assertEquals(
            listOf("Default value \"5\" at GET /test is a string; read as the integer 5 because the schema declares type integer."),
            integerWarnings,
        )
        val [plain, plainWarnings] = modelWithWarnings(Schema.fromYaml("type: integer\ndefault: 5"))
        assertEquals(Model.Default.Value(5L), assertIs<Model.Primitive.Long>(plain).default)
        assertEquals(emptyList(), plainWarnings)
        val [string, stringWarnings] = modelWithWarnings(Schema.fromYaml("type: string\ndefault: '5'"))
        assertEquals(Model.Default.Value("5"), assertIs<Model.Primitive.String>(string).default)
        assertEquals(emptyList(), stringWarnings)
    }

    test("a list default with an entry that is no member of the item enum is ignored whole, with a warning") {
        val [model, warnings] = modelWithWarnings(
            Schema.fromYaml("type: array\nitems: { type: string, enum: [open, closed] }\ndefault: [open, all]")
        )
        assertEquals(null, assertIs<Model.Collection>(model).default)
        assertEquals(
            listOf(
                "Default value [\"open\",\"all\"] at GET /test is ignored: its entry \"all\" is not a member of the " +
                    "enum [\"open\", \"closed\"].",
            ),
            warnings,
        )
        // Membership is by value: `no` is not ` no`, whatever Kotlin name the two would have.
        val [spaced, spacedWarnings] = modelWithWarnings(
            Schema.fromYaml("type: array\nitems: { type: string, enum: [yes, ' no'] }\ndefault: ['no']")
        )
        assertEquals(null, assertIs<Model.Collection>(spaced).default)
        assertEquals(
            listOf(
                "Default value [\"no\"] at GET /test is ignored: its entry \"no\" is not a member of the enum " +
                    "[\"yes\", \" no\"].",
            ),
            spacedWarnings,
        )
        val [integer, integerWarnings] = modelWithWarnings(
            Schema.fromYaml("type: array\nitems: { type: integer, enum: [1, 2] }\ndefault: [1, 3]")
        )
        assertEquals(null, assertIs<Model.Collection>(integer).default)
        assertEquals(
            listOf("Default value [1,3] at GET /test is ignored: its entry 3 is not a member of the enum [1, 2]."),
            integerWarnings,
        )
    }

    test("a list default whose entries are all members of the item enum stays, without a warning") {
        val [model, warnings] = modelWithWarnings(
            Schema.fromYaml("type: array\nitems: { type: string, enum: [open, closed] }\ndefault: [closed, open]")
        )
        assertEquals(Model.Default.Value(listOf("closed", "open")), assertIs<Model.Collection>(model).default)
        val [empty, emptyWarnings] = modelWithWarnings(
            Schema.fromYaml("type: array\nitems: { type: string, enum: [open, closed] }\ndefault: []")
        )
        assertEquals(Model.Default.Value(emptyList()), assertIs<Model.Collection>(empty).default)
        // A number is the member of its value, whatever its spelling: the default names the member as it is declared.
        val [integer, integerWarnings] = modelWithWarnings(
            Schema.fromYaml("type: array\nitems: { type: integer, enum: [1, 2] }\ndefault: [2.0]")
        )
        assertEquals(Model.Default.Value(listOf("2")), assertIs<Model.Collection>(integer).default)
        assertEquals(emptyList(), warnings + emptyWarnings + integerWarnings)
    }
}
