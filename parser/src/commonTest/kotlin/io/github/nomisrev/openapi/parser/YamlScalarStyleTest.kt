package io.github.nomisrev.openapi.parser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * A YAML scalar written quoted (`'1'`, `"1"`) or as a block (`|`, `>`) is a string; only a plain scalar is resolved by
 * the YAML 1.2 core schema (`1` number, `true` boolean, `null`/`~`/empty null). An explicit standard tag decides
 * instead of the style. This holds for every JSON value read from YAML: `enum`, `default`, `example`, `examples`,
 * `const`, extensions and link values. Map keys are always strings.
 */
class YamlScalarStyleTest {
    private fun json(text: String): JsonElement = Json.parseToJsonElement(text)

    // Built from Kotlin values, not parsed from JSON text: on JS the number 1.0 is written `1`, not `1.0`.
    private fun values(vararg values: Any?): JsonArray = JsonArray(
        values.map {
            when (it) {
                null -> JsonNull
                is String -> JsonPrimitive(it)
                is Number -> JsonPrimitive(it)
                is Boolean -> JsonPrimitive(it)
                else -> error("Not a primitive: $it")
            }
        },
    )

    private fun fromYaml(schema: String): Schema = Schema.fromYaml(schema.trimIndent())

    private fun value(yaml: String): JsonElement =
        OpenAPI.Yaml.decodeFromString(JsonElementWithYamlSerializer, yaml.trimIndent())

    @Test
    fun `quoted scalars are strings and plain scalars resolve by the core schema in a flow sequence`() {
        val schema = fromYaml(
            """enum: ['1', "1", 1, 'true', "true", true, 'null', null, ~, '~', '1.0', 1.0, '', '0x1F', 0x1F, 'a', a]""",
        )
        assertEquals(
            values("1", "1", 1, "true", "true", true, "null", null, null, "~", "1.0", 1.0, "", "0x1F", 31, "a", "a"),
            JsonArray(schema.enum.orEmpty()),
        )
    }

    @Test
    fun `quoted scalars are strings and plain scalars resolve by the core schema in a block sequence`() {
        val schema = fromYaml(
            """
            enum:
              - '1'
              - "1"
              - 1
              - 'true'
              - true
              - 'null'
              - null
              - ~
              - '~'
              - '1.0'
              - 1.0
              - ''
              -
            """,
        )
        assertEquals(
            values("1", "1", 1, "true", true, "null", null, null, "~", "1.0", 1.0, "", null),
            JsonArray(schema.enum.orEmpty()),
        )
    }

    @Test
    fun `block scalars are strings`() {
        val schema = fromYaml(
            """
            enum:
              - |
                1
              - |-
                true
              - >-
                null
              - >
                1.5
            default: |-
              5
            """,
        )
        assertEquals(json("""["1\n", "true", "null", "1.5\n"]"""), JsonArray(schema.enum.orEmpty()))
        assertEquals(JsonPrimitive("5"), schema.default)
    }

    @Test
    fun `default example and const keep the quoting`() {
        val quoted = fromYaml("type: integer\ndefault: '5'\nexample: 'true'\nconst: \"1\"")
        assertEquals(JsonPrimitive("5"), quoted.default)
        assertEquals(JsonPrimitive("true"), quoted.example)
        assertEquals(JsonPrimitive("1"), quoted.const)
        val plain = fromYaml("type: integer\ndefault: 5\nexample: true\nconst: 1")
        assertEquals(JsonPrimitive(5), plain.default)
        assertEquals(JsonPrimitive(true), plain.example)
        assertEquals(JsonPrimitive(1), plain.const)
        assertEquals(JsonPrimitive("5"), fromYaml("type: string\ndefault: '5'").default)
        assertEquals(JsonPrimitive(5), fromYaml("type: string\ndefault: 5").default)
    }

    @Test
    fun `flow and block mappings keep the quoting of values and keys are strings`() {
        val expected = json("""{"a": "1", "b": 1, "1": true, "true": "null", "n": null, "list": ["2", 2]}""")
        assertEquals(
            expected,
            fromYaml("""example: {a: '1', b: 1, '1': true, "true": 'null', n: ~, list: ['2', 2]}""").example,
        )
        assertEquals(
            expected,
            fromYaml(
                """
                example:
                  a: '1'
                  b: 1
                  '1': true
                  "true": 'null'
                  n:
                  list:
                    - "2"
                    - 2
                """,
            ).example,
        )
    }

    @Test
    fun `extensions keep the quoting wherever they are declared`() {
        val api = OpenAPI.fromYaml(
            """
            openapi: 3.0.3
            info: {title: t, version: '1', x-info: '1'}
            paths:
              x-paths: 'true'
              /p:
                get:
                  x-op: {a: '2', b: 2}
                  responses:
                    x-responses: '3'
                    '200':
                      description: ok
                      content:
                        application/json:
                          x-media: '4'
                          schema: {type: string, x-schema: '5'}
                          examples:
                            one: {value: '6'}
                            two: {value: 6}
            """.trimIndent(),
        )
        assertEquals(JsonPrimitive("1"), api.info.extensions.getValue("x-info"))
        assertEquals(JsonPrimitive("true"), api.paths.extensions.getValue("x-paths"))
        val get = api.paths.paths.getValue("/p").get!!
        assertEquals(json("""{"a": "2", "b": 2}"""), get.extensions.getValue("x-op"))
        assertEquals(JsonPrimitive("3"), get.responses.extensions.getValue("x-responses"))
        val media = (get.responses.responses.values.single() as ReferenceOr.Value).value.content
            .getValue("application/json")
        assertEquals(JsonPrimitive("4"), media.extensions.getValue("x-media"))
        assertEquals(JsonPrimitive("5"), (media.schema as ReferenceOr.Value).value.extensions.getValue("x-schema"))
        assertEquals(JsonPrimitive("6"), (media.examples.getValue("one") as ReferenceOr.Value).value.value)
        assertEquals(JsonPrimitive(6), (media.examples.getValue("two") as ReferenceOr.Value).value.value)
    }

    @Test
    fun `link parameters and request body keep their JSON value`() {
        val link = OpenAPI.Yaml.decodeFromString(
            Link.serializer(),
            "parameters: {a: '1', b: 1, c: ${'$'}request.path.id}\nrequestBody: {n: 1, s: 'x'}",
        )
        assertEquals(ExpressionOrValue.Value(JsonPrimitive("1")), link.parameters.getValue("a"))
        assertEquals(ExpressionOrValue.Value(JsonPrimitive(1)), link.parameters.getValue("b"))
        assertEquals(ExpressionOrValue.Expression("${'$'}request.path.id"), link.parameters.getValue("c"))
        assertEquals(ExpressionOrValue.Value(json("""{"n": 1, "s": "x"}""")), link.requestBody)
    }

    @Test
    fun `explicit tags decide over the style`() {
        val schema = fromYaml(
            "enum: [!!str 1, !!str true, !!str null, !!str ~, !!int '1', !!float '1.5', !!bool 'true', !!null 'null', !custom '1', !custom 1]",
        )
        assertEquals(
            json("""["1", "true", "null", "~", 1, 1.5, true, null, "1", 1]"""),
            JsonArray(schema.enum.orEmpty()),
        )
    }

    @Test
    fun `an alias has the style of its anchor`() {
        val obj = fromYaml("default: &q '1'\nexample: {a: *q, b: &p 1, c: *p}")
        assertEquals(JsonPrimitive("1"), obj.default)
        assertEquals(json("""{"a": "1", "b": 1, "c": 1}"""), obj.example)
    }

    @Test
    fun `a scalar document keeps its quoting wherever it starts`() {
        assertEquals(JsonPrimitive("1"), value("'1'"))
        assertEquals(JsonPrimitive(1), value("1"))
        assertEquals(JsonPrimitive("1"), value("# a comment\n\n  \"1\""))
        assertEquals(JsonPrimitive("1"), value("--- '1'"))
        assertEquals(JsonPrimitive(1), value("--- 1"))
    }

    @Test
    fun `the OpenAPI model still decodes quoted and plain scalars by their declared type`() {
        val api = OpenAPI.fromYaml(
            """
            openapi: '3.0.3'
            info: {title: "t", version: '1'}
            paths:
              /p/{id}:
                get:
                  parameters:
                    - {name: id, in: path, required: 'true', schema: {type: integer, minimum: '1', maximum: 10}}
                  responses:
                    '200': {description: ok}
                    404: {description: missing}
            """.trimIndent(),
        )
        assertEquals("1", api.info.version)
        val get = api.paths.paths.getValue("/p/{id}").get!!
        val parameter = (get.parameters.single() as ReferenceOr.Value).value
        assertEquals(true, parameter.required)
        val schema = (parameter.schema as ReferenceOr.Value).value
        assertEquals(1.0, schema.minimum)
        assertEquals(10.0, schema.maximum)
        assertEquals(
            setOf(StatusCodeOrRange.Code(200), StatusCodeOrRange.Code(404)),
            get.responses.responses.keys,
        )
    }

    @Test
    fun `a quoted key is the string it spells`() {
        assertEquals(JsonObject(mapOf("null" to JsonPrimitive(1), "~" to JsonPrimitive("2"))), value("{'null': 1, '~': '2'}"))
    }
}
