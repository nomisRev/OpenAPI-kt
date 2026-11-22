package io.github.nomisrev.openapi.parser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json

/**
 * `definitions` (JSON Schema draft 4 to 7) and `$defs` (2019-09 and later) hold schemas for a `$ref` to point to
 * (`#/components/schemas/User/definitions/address`). Both were dropped, so such a reference had no target.
 */
class SchemaDefinitionsTest {
    private val json =
        """
        {
          "type": "object",
          "properties": { "address": { "${'$'}ref": "#/components/schemas/User/definitions/address" } },
          "definitions": {
            "address": { "type": "object", "properties": { "city": { "type": "string" } } },
            "alias": { "${'$'}ref": "#/components/schemas/Other" },
            "anything": true
          },
          "${'$'}defs": {
            "role": { "type": "string", "enum": ["admin", "member"] },
            "nested": { "type": "object", "${'$'}defs": { "inner": { "type": "integer" } } }
          }
        }
        """.trimIndent()

    private val yaml =
        """
        type: object
        properties:
          address:
            ${'$'}ref: '#/components/schemas/User/definitions/address'
        definitions:
          address:
            type: object
            properties:
              city:
                type: string
          alias:
            ${'$'}ref: '#/components/schemas/Other'
          anything: true
        ${'$'}defs:
          role:
            type: string
            enum: [admin, member]
          nested:
            type: object
            ${'$'}defs:
              inner:
                type: integer
        """.trimIndent()

    private fun encoded(schema: Schema) = Json.encodeToJsonElement(Schema.serializer(), schema)

    @Test
    fun `definitions and defs of a JSON schema are kept and written back`() {
        assertEquals(Json.parseToJsonElement(json), encoded(Schema.fromJson(json)))
    }

    @Test
    fun `definitions and defs of a YAML schema are kept and written back`() {
        assertEquals(Json.parseToJsonElement(json), encoded(Schema.fromYaml(yaml)))
    }

    @Test
    fun `a schema read from JSON and from YAML holds the same definitions`() {
        assertEquals(Schema.fromJson(json), Schema.fromYaml(yaml))
        assertEquals(Schema.fromJson(json), Schema.fromJson(encoded(Schema.fromJson(json)).toString()))
    }
}
