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
 * The `default` of a schema that is one date, date-time or UUID is kept when it can be read and ignored with a
 * warning when it cannot, and the `default` of a schema no default is generated for (an object, a map, a binary
 * value, a value of any type, a union) is a warning: no default disappears without one
 * (`issues/enum-default-not-in-enum.md`, "the scalar side").
 */
val scalarDefaultSpec by testSuite {
    val name = NamingContext.path("test")

    suspend fun modelWithWarnings(yaml: String): Pair<Model, List<String>> =
        registry(api) {
            val model = ReferenceOr.value(Schema.fromYaml(yaml)).toModel(name, SchemaContext.Write)
            model to warningsOfCurrentRegistry()
        }

    test("a default of a date, a date-time or a UUID that can be read is kept") {
        val [date, dateWarnings] = modelWithWarnings("type: string\nformat: date\ndefault: '2020-01-31'")
        assertEquals(Model.Default.Value("2020-01-31"), assertIs<Model.Date>(date).default)
        val [moment, momentWarnings] = modelWithWarnings("type: string\nformat: date-time\ndefault: '2020-01-31T10:00:00Z'")
        assertEquals(Model.Default.Value("2020-01-31T10:00:00Z"), assertIs<Model.DateTime>(moment).default)
        val [uuid, uuidWarnings] =
            modelWithWarnings("type: string\nformat: uuid\ndefault: 123e4567-e89b-12d3-a456-426614174000")
        assertEquals(Model.Default.Value("123e4567-e89b-12d3-a456-426614174000"), assertIs<Model.Uuid>(uuid).default)
        assertEquals(emptyList(), dateWarnings + momentWarnings + uuidWarnings)
    }

    test("a default null of a nullable date is the default null, and of a date that is not nullable a warning") {
        val [nullable, nullableWarnings] = modelWithWarnings("type: string\nformat: date\nnullable: true\ndefault: null")
        assertEquals(Model.Default.Null, assertIs<Model.Date>(nullable).default)
        assertEquals(emptyList(), nullableWarnings)
        val [strict, strictWarnings] = modelWithWarnings("type: string\nformat: date\ndefault: null")
        assertEquals(null, assertIs<Model.Date>(strict).default)
        assertEquals(
            listOf("Default `null` at GET /test is ignored: the schema is not nullable, so it has no default."),
            strictWarnings,
        )
    }

    test("a default that cannot be read as the date, date-time or UUID is ignored with a warning") {
        suspend fun ignored(yaml: String, warning: String) {
            val [model, warnings] = modelWithWarnings(yaml)
            val default = when (model) {
                is Model.Date -> model.default
                is Model.DateTime -> model.default
                is Model.Uuid -> model.default
                else -> error("Not a date, date-time or UUID: $model")
            }
            assertEquals(null, default, yaml)
            assertEquals(listOf(warning), warnings, yaml)
        }
        ignored(
            "type: string\nformat: date\ndefault: '2021-02-29'",
            "Default value \"2021-02-29\" at GET /test is ignored: it cannot be read as the type of its schema, date.",
        )
        ignored(
            "type: string\nformat: date-time\ndefault: now",
            "Default value \"now\" at GET /test is ignored: it cannot be read as the type of its schema, date-time.",
        )
        ignored(
            "type: string\nformat: uuid\ndefault: 0",
            "Default value 0 at GET /test is ignored: it cannot be read as the type of its schema, uuid.",
        )
        ignored(
            "type: string\nformat: date\ndefault: { year: 2020 }",
            "Default value {\"year\":2020} at GET /test is ignored: it cannot be read as the type of its schema, date.",
        )
    }

    test("a default of a schema no default is generated for is ignored with a warning") {
        suspend fun ignored(yaml: String, kind: String, declared: String) {
            val [_, warnings] = modelWithWarnings(yaml)
            assertEquals(
                listOf("Default value $declared at GET /test is ignored: no default is generated for $kind."),
                warnings,
                yaml,
            )
        }
        ignored("type: object\nproperties: { a: { type: integer } }\ndefault: { a: 1 }", "an object", "{\"a\":1}")
        ignored("type: object\nadditionalProperties: { type: integer }\ndefault: { a: 1 }", "a map", "{\"a\":1}")
        ignored("type: object\ndefault: {}", "a value of any type", "{}")
        ignored("default: x", "a value of any type", "\"x\"")
        ignored("type: string\nformat: binary\ndefault: abc", "a binary value", "\"abc\"")
        ignored("oneOf: [{ type: array, items: { type: integer } }, { type: string }]\ndefault: [1, 2]", "a union", "[1,2]")
        ignored("oneOf: [{ type: string }, { type: integer }]\ndefault: true", "a union", "true")
    }

    test("a default that is generated, and an object without one, have no warning") {
        assertEquals(emptyList(), modelWithWarnings("type: string\ndefault: x").second)
        assertEquals(emptyList(), modelWithWarnings("type: integer\ndefault: 1").second)
        assertEquals(emptyList(), modelWithWarnings("type: string\nenum: [a, b]\ndefault: a").second)
        assertEquals(emptyList(), modelWithWarnings("type: array\nitems: { type: string }\ndefault: [a]").second)
        assertEquals(emptyList(), modelWithWarnings("type: object\nproperties: { a: { type: integer, default: 1 } }").second)
    }
}
