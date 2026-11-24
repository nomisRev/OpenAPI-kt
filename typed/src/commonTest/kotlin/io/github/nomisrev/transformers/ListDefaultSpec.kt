package io.github.nomisrev.transformers

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.api
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.parser.Schema
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.registry
import io.github.nomisrev.openapi.registry.toModel
import io.github.nomisrev.openapi.routes.SchemaContext
import kotlin.test.assertEquals
import kotlin.test.assertIs

context(registry: Registry)
private fun warningsOfCurrentRegistry(): List<String> = registry.warnings()

/**
 * The `default` of an array schema: what is read from a default the document should not have written, and what is
 * said about it (`issues/inline-enum-list-default-qualifier.md`, "Second finding"; `issues/enum-default-not-in-enum.md`).
 */
val listDefaultSpec by testSuite {
    val name = NamingContext.path("test")

    suspend fun modelWithWarnings(schema: Schema): Pair<Model, List<String>> =
        registry(api) {
            val model = ReferenceOr.value(schema).toModel(name, SchemaContext.Write)
            model to warningsOfCurrentRegistry()
        }

    test("a scalar default on an array is the list of that one entry, with a warning") {
        val [enum, enumWarnings] = modelWithWarnings(
            Schema.fromYaml("type: array\nitems: { type: string, enum: [created_at, id] }\ndefault: created_at")
        )
        assertEquals(Model.Default.Value(listOf("created_at")), assertIs<Model.Collection>(enum).default)
        assertEquals(
            listOf(
                "Default value \"created_at\" at GET /test is not an array, which the schema declares: it is read as " +
                    "the list of that one entry, [\"created_at\"].",
            ),
            enumWarnings,
        )
        val [integer, integerWarnings] = modelWithWarnings(Schema.fromYaml("type: array\nitems: { type: integer }\ndefault: 5"))
        assertEquals(Model.Default.Value(listOf("5")), assertIs<Model.Collection>(integer).default)
        assertEquals(
            listOf(
                "Default value 5 at GET /test is not an array, which the schema declares: it is read as the list of " +
                    "that one entry, [5].",
            ),
            integerWarnings,
        )
    }

    test("a list default with an entry that cannot be read as the type of the items is ignored whole, with a warning") {
        suspend fun ignored(yaml: String, warning: String) {
            val [model, warnings] = modelWithWarnings(Schema.fromYaml(yaml))
            assertEquals(null, assertIs<Model.Collection>(model).default, yaml)
            assertEquals(listOf(warning), warnings, yaml)
        }
        ignored(
            "type: array\nitems: { type: integer }\ndefault: [1, x]",
            "Default value [1,\"x\"] at GET /test is ignored: its entry \"x\" cannot be read as the type of its items, integer.",
        )
        ignored(
            "type: array\nitems: { type: number }\ndefault: [1.5, x]",
            "Default value [1.5,\"x\"] at GET /test is ignored: its entry \"x\" cannot be read as the type of its items, number.",
        )
        ignored(
            "type: array\nitems: { type: boolean }\ndefault: [true, maybe]",
            "Default value [true,\"maybe\"] at GET /test is ignored: its entry \"maybe\" cannot be read as the type of its items, boolean.",
        )
        ignored(
            "type: array\nitems: { type: string }\ndefault: [[a]]",
            "Default value [[\"a\"]] at GET /test is ignored: its entry [\"a\"] cannot be read as the type of its items, string.",
        )
        // `null` is no string: it was the text "null".
        ignored(
            "type: array\nitems: { type: string }\ndefault: [null, a]",
            "Default value [null,\"a\"] at GET /test is ignored: its entry null cannot be read as the type of its items, string.",
        )
    }

    test("a null entry of a list default is an entry where the items are nullable") {
        suspend fun read(yaml: String, expected: List<String?>) {
            val [model, warnings] = modelWithWarnings(Schema.fromYaml(yaml))
            assertEquals(Model.Default.Value(expected), assertIs<Model.Collection>(model).default, yaml)
            assertEquals(emptyList(), warnings, yaml)
        }
        // OpenAPI 3.0: `nullable: true`.
        read("type: array\nitems: { type: string, enum: [start, stop], nullable: true }\ndefault: [null, start]", listOf(null, "start"))
        // OpenAPI 3.1: the type `null`, with and without the member `null`.
        read("type: array\nitems: { type: [string, 'null'], enum: [start, stop, null] }\ndefault: [null, start]", listOf(null, "start"))
        read("type: array\nitems: { type: [string, 'null'], enum: [start, stop] }\ndefault: [start, null]", listOf("start", null))
        read("type: array\nitems: { enum: [start, stop, null] }\ndefault: [null]", listOf(null))
        // Items that are no enum.
        read("type: array\nitems: { type: string, nullable: true }\ndefault: [null, a]", listOf(null, "a"))
        read("type: array\nitems: { type: integer, nullable: true }\ndefault: [1, null]", listOf("1", null))
    }

    test("a null entry of a list default is no member of an enum that is not nullable") {
        val [model, warnings] = modelWithWarnings(
            Schema.fromYaml("type: array\nitems: { type: string, enum: [start, stop] }\ndefault: [null, start]")
        )
        assertEquals(null, assertIs<Model.Collection>(model).default)
        assertEquals(
            listOf(
                "Default value [null,\"start\"] at GET /test is ignored: its entry null is not a member of the enum " +
                    "[\"start\", \"stop\"].",
            ),
            warnings,
        )
    }

    test("a list default of dates, date-times and UUIDs is read, and ignored with a warning when an entry is none") {
        suspend fun read(yaml: String, expected: List<String?>) {
            val [model, warnings] = modelWithWarnings(Schema.fromYaml(yaml))
            assertEquals(Model.Default.Value(expected), assertIs<Model.Collection>(model).default, yaml)
            assertEquals(emptyList(), warnings, yaml)
        }
        suspend fun ignored(yaml: String, warning: String) {
            val [model, warnings] = modelWithWarnings(Schema.fromYaml(yaml))
            assertEquals(null, assertIs<Model.Collection>(model).default, yaml)
            assertEquals(listOf(warning), warnings, yaml)
        }
        read("type: array\nitems: { type: string, format: date }\ndefault: ['2020-01-31']", listOf("2020-01-31"))
        read("type: array\nitems: { type: string, format: date-time }\ndefault: ['2020-01-31T10:00:00Z']", listOf("2020-01-31T10:00:00Z"))
        read(
            "type: array\nitems: { type: string, format: uuid }\ndefault: ['123e4567-e89b-12d3-a456-426614174000']",
            listOf("123e4567-e89b-12d3-a456-426614174000"),
        )
        read("type: array\nitems: { type: string, format: date, nullable: true }\ndefault: [null, '2020-01-31']", listOf(null, "2020-01-31"))
        ignored(
            "type: array\nitems: { type: string, format: date }\ndefault: ['2020-02-31']",
            "Default value [\"2020-02-31\"] at GET /test is ignored: its entry \"2020-02-31\" cannot be read as the type of its items, date.",
        )
        ignored(
            "type: array\nitems: { type: string, format: date-time }\ndefault: ['yesterday']",
            "Default value [\"yesterday\"] at GET /test is ignored: its entry \"yesterday\" cannot be read as the type of its items, date-time.",
        )
        ignored(
            "type: array\nitems: { type: string, format: uuid }\ndefault: ['123']",
            "Default value [\"123\"] at GET /test is ignored: its entry \"123\" cannot be read as the type of its items, uuid.",
        )
    }

    test("a list default of items no default is written for is ignored with a warning, and an empty one is kept") {
        suspend fun ignored(yaml: String, warning: String) {
            val [model, warnings] = modelWithWarnings(Schema.fromYaml(yaml))
            assertEquals(null, assertIs<Model.Collection>(model).default, yaml)
            assertEquals(listOf(warning), warnings, yaml)
        }
        ignored(
            "type: array\nitems: { type: object, properties: { a: { type: integer } } }\ndefault: [{ a: 1 }]",
            "Default value [{\"a\":1}] at GET /test is ignored: no default is generated for a list of objects.",
        )
        ignored(
            "type: array\nitems: { type: array, items: { type: integer } }\ndefault: [[1]]",
            "Default value [[1]] at GET /test is ignored: no default is generated for a list of lists.",
        )
        ignored(
            "type: array\nitems: { type: object, additionalProperties: { type: integer } }\ndefault: [{ a: 1 }]",
            "Default value [{\"a\":1}] at GET /test is ignored: no default is generated for a list of maps.",
        )
        ignored(
            "type: array\ndefault: [1]",
            "Default value [1] at GET /test is ignored: no default is generated for a list of values of any type.",
        )
        val [empty, warnings] = modelWithWarnings(
            Schema.fromYaml("type: array\nitems: { type: object, properties: { a: { type: integer } } }\ndefault: []")
        )
        assertEquals(Model.Default.Value(emptyList()), assertIs<Model.Collection>(empty).default)
        assertEquals(emptyList(), warnings)
    }

    test("an object default on an array is ignored with a warning") {
        suspend fun ignored(yaml: String, warning: String) {
            val [model, warnings] = modelWithWarnings(Schema.fromYaml(yaml))
            assertEquals(null, assertIs<Model.Collection>(model).default, yaml)
            assertEquals(listOf(warning), warnings, yaml)
        }
        ignored(
            "type: array\nitems: { type: object, properties: { a: { type: integer } } }\ndefault: { a: 1 }",
            "Default value {\"a\":1} at GET /test is not an array, which the schema declares, and is ignored: no default " +
                "is generated for a list of objects.",
        )
        // A scalar where the items are objects: one warning says both.
        ignored(
            "type: array\nitems: { type: object, properties: { a: { type: integer } } }\ndefault: eval",
            "Default value \"eval\" at GET /test is not an array, which the schema declares, and is ignored: no default " +
                "is generated for a list of objects.",
        )
        ignored(
            "type: array\nitems: { type: string }\ndefault: { a: 1 }",
            "Default value {\"a\":1} at GET /test is not an array, which the schema declares, and is ignored: it cannot be " +
                "read as one entry of the type of its items, string.",
        )
        ignored(
            "type: array\nitems: { type: string, enum: [start, stop] }\ndefault: { a: 1 }",
            "Default value {\"a\":1} at GET /test is not an array, which the schema declares, and is ignored: it is not a " +
                "member of the enum [\"start\", \"stop\"].",
        )
    }

    test("a list default is read without a warning") {
        val [model, warnings] = modelWithWarnings(Schema.fromYaml("type: array\nitems: { type: string }\ndefault: [a, b]"))
        assertEquals(Model.Default.Value(listOf("a", "b")), assertIs<Model.Collection>(model).default)
        assertEquals(emptyList(), warnings)
        val [integer, integerWarnings] = modelWithWarnings(Schema.fromYaml("type: array\nitems: { type: integer }\ndefault: [1, 2]"))
        assertEquals(Model.Default.Value(listOf("1", "2")), assertIs<Model.Collection>(integer).default)
        assertEquals(emptyList(), integerWarnings)
    }
}
