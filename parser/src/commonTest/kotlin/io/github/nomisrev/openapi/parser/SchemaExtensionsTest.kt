package io.github.nomisrev.openapi.parser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/** `x-` keywords of a schema object are kept as [Schema.extensions], wherever the schema appears, and written back. */
class SchemaExtensionsTest {
    private fun document(schemas: String, paths: String = "{}"): String =
        """{"openapi":"3.1.0","info":{"title":"Extensions","version":"1"},"paths":$paths,"components":{"schemas":$schemas}}"""

    private fun JsonObject.at(vararg keys: String): JsonObject =
        keys.fold(this) { json, key -> json.getValue(key).jsonObject }

    private fun Map<String, ReferenceOr<Schema>>.value(name: String): Schema =
        assertIs<ReferenceOr.Value<Schema>>(getValue(name)).value

    @Test
    fun `json schema extensions are kept`() {
        val schema = Schema.fromJson("""{"type":"object","x-ms-discriminator-value":"Group","x-ms-enum":{"name":"Kind","modelAsString":true},"unknownField":42}""")
        assertEquals(
            mapOf(
                "x-ms-discriminator-value" to JsonPrimitive("Group"),
                "x-ms-enum" to Json.parseToJsonElement("""{"name":"Kind","modelAsString":true}"""),
            ),
            schema.extensions,
        )
        assertEquals(Schema.Type.Basic.Object, schema.type)
    }

    @Test
    fun `yaml schema extensions are kept`() {
        val schema = Schema.fromYaml(
            """
            type: string
            x-stainless-const: true
            x-ms-enum:
              name: Kind
            unknownField: 42
            """.trimIndent()
        )
        assertEquals(
            mapOf<String, JsonElement>(
                "x-stainless-const" to JsonPrimitive(true),
                "x-ms-enum" to Json.parseToJsonElement("""{"name":"Kind"}"""),
            ),
            schema.extensions,
        )
        assertEquals(Schema.Type.Basic.String, schema.type)
    }

    @Test
    fun `schema extensions round trip through toJson`() {
        val source = """{"type":"object","x-ms-discriminator-value":"Group"}"""
        val api = OpenAPI.fromJson(document("""{"Group":$source}"""))
        assertEquals(mapOf("x-ms-discriminator-value" to JsonPrimitive("Group")), api.components.schemas.value("Group").extensions)
        val written = Json.parseToJsonElement(api.toJson()).jsonObject.at("components", "schemas", "Group")
        assertEquals(Json.parseToJsonElement(source), written)
        assertEquals(api, OpenAPI.fromJson(api.toJson()))
    }

    @Test
    fun `schema extensions round trip through toYaml`() {
        val api = OpenAPI.fromJson(document("""{"Group":{"type":"object","x-ms-discriminator-value":"Group"}}"""))
        assertEquals(api, OpenAPI.fromYaml(api.toYaml()))
    }

    @Test
    fun `nested property and allOf member and items schemas keep their extensions`() {
        val source = """
            {
              "allOf": [{"type": "object", "x-member": 1}],
              "type": "object",
              "properties": {
                "name": {"type": "string", "x-property": "name"},
                "tags": {"type": "array", "items": {"type": "string", "x-item": true}}
              }
            }
        """.trimIndent()
        val api = OpenAPI.fromJson(document("""{"Pet":$source}"""))
        val pet = api.components.schemas.value("Pet")
        val member = assertIs<ReferenceOr.Value<Schema>>(assertNotNull(pet.allOf).single()).value
        assertEquals(mapOf("x-member" to JsonPrimitive(1)), member.extensions)
        val properties = assertNotNull(pet.properties)
        assertEquals(mapOf("x-property" to JsonPrimitive("name")), properties.value("name").extensions)
        val items = assertIs<ReferenceOr.Value<Schema>>(properties.value("tags").items).value
        assertEquals(mapOf("x-item" to JsonPrimitive(true)), items.extensions)
        val written = Json.parseToJsonElement(api.toJson()).jsonObject.at("components", "schemas", "Pet")
        assertEquals(Json.parseToJsonElement(source), written)
    }

    @Test
    fun `parameter and request body schemas keep their extensions`() {
        val paths = """
            {
              "/pets": {
                "post": {
                  "parameters": [{"name": "limit", "in": "query", "schema": {"type": "integer", "x-param": 1}}],
                  "requestBody": {"content": {"application/json": {"schema": {"type": "object", "x-body": 2}}}},
                  "responses": {"204": {"description": "None"}}
                }
              }
            }
        """.trimIndent()
        val api = OpenAPI.fromJson(document("{}", paths))
        val post = assertNotNull(api.paths.paths.getValue("/pets").post)
        val parameter = assertIs<ReferenceOr.Value<Parameter>>(post.parameters.single()).value
        val parameterSchema = assertIs<ReferenceOr.Value<Schema>>(parameter.schema).value
        assertEquals(mapOf("x-param" to JsonPrimitive(1)), parameterSchema.extensions)
        val body = assertIs<ReferenceOr.Value<RequestBody>>(post.requestBody).value
        val bodySchema = assertIs<ReferenceOr.Value<Schema>>(body.content.getValue("application/json").schema).value
        assertEquals(mapOf("x-body" to JsonPrimitive(2)), bodySchema.extensions)
        val written = Json.parseToJsonElement(api.toJson()).jsonObject.at("paths", "/pets", "post")
        assertEquals(Json.parseToJsonElement("""{"type":"integer","x-param":1}"""), written.getValue("parameters").jsonArray[0].jsonObject["schema"])
        assertEquals(
            Json.parseToJsonElement("""{"type":"object","x-body":2}"""),
            written.at("requestBody", "content", "application/json")["schema"],
        )
    }

    @Test
    fun `extensions next to a schema reference are kept as its siblings`() {
        val source = """{"${'$'}ref":"#/components/schemas/Name","x-ms-client-flatten":true}"""
        val api = OpenAPI.fromJson(document("""{"Name":{"type":"string"},"Value":$source}"""))
        val reference = assertIs<ReferenceOr.Reference>(api.components.schemas.getValue("Value"))
        assertEquals(Schema(extensions = mapOf("x-ms-client-flatten" to JsonPrimitive(true))), reference.siblings)
        val written = Json.parseToJsonElement(api.toJson()).jsonObject.at("components", "schemas", "Value")
        assertEquals(Json.parseToJsonElement(source), written)
    }

    @Test
    fun `yaml extensions next to a schema reference are kept as its siblings`() {
        val reference = assertIs<ReferenceOr.Reference>(
            OpenAPI.Yaml.decodeFromString(
                ReferenceOr.Companion.Serializer(Schema.serializer()),
                "\$ref: '#/components/schemas/Name'\nx-ms-client-flatten: true",
            )
        )
        assertEquals(Schema(extensions = mapOf("x-ms-client-flatten" to JsonPrimitive(true))), reference.siblings)
    }

    @Test
    fun `a boolean schema has no extensions`() {
        assertEquals(Schema(booleanSchema = true), Schema.fromJson("true"))
        assertEquals("true", OpenAPI.Json.encodeToString(Schema.serializer(), Schema(booleanSchema = true)))
    }
}
