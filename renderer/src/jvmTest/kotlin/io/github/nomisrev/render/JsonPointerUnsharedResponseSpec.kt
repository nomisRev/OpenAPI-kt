package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.GenerationResult
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.OperationNotGeneratedCategory
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.renderWithDiagnostics
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * A `$ref` that is a JSON Pointer into the body of a response of an operation that declares no class for it:
 * generation threw (`declares no type of its own`, digitalocean.com). The reference is read as if the schema was
 * written where the `$ref` stands, and declares its own class under the name of that place.
 * `JsonPointerUnsharedResponseRuntimeTest` calls the operations.
 *
 * The targets, each used as a property of `Desk`:
 * - `volume`, `region`: the body of `GET /volumes`, and the enum inside it. That operation is not generated: a query
 *   parameter of it is a list of objects, which the client cannot send.
 * - `detail`: the XML body of the `404` of `GET /problems`, next to a JSON body of another type. The `404` is a case
 *   per media type, read by the `Content-Type` of the response, so the operation declares a class for this body and
 *   the reference is that class, `Problems.Get.Response.XmlNotFound.NotFoundXmlBody` (until the cases per media type
 *   the operation read the JSON body only, and this body had no class).
 * - `snapshot`: the body of `GET /snapshots`, the control: the operation declares one class for it, and the reference
 *   is that class, `Snapshots.Get.Response`.
 *
 * Each is also the response of `GET /copies/<name>`, the body of `POST /copies/<name>`, and a case of the union
 * `GET /pick/<name>` returns: the target, an object that holds it in `held`, or `{ "other": ... }`.
 */
val jsonPointerUnsharedResponseSpec by testSuite {
    renderSpec(jsonPointerUnsharedResponseDocument, "client/json-pointer-unshared-response") { apiTree, config ->
        apiTree.render(config)
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun result(document: String = jsonPointerUnsharedResponseDocument): GenerationResult =
        OpenAPI.fromJson(document).toApiTree().renderWithDiagnostics(config)

    suspend fun generated(document: String = jsonPointerUnsharedResponseDocument): Map<String, String> =
        result(document).files.associate { it.name to it.toString() }

    test("a reference into an operation that is not generated does not stop the generation") {
        val result = result()
        val notGenerated = result.diagnostics.filter { it.category == OperationNotGeneratedCategory }.map { it.message }
        assertEquals(1, notGenerated.size, notGenerated.toString())
        assertContains(notGenerated.single(), "GET /volumes is not generated")
        val files = result.files.map { it.name }
        assertFalse("Volumes" in files, files.toString())
        assertTrue(files.containsAll(listOf("Desk", "Copies", "Pick", "Problems", "Snapshots")), files.toString())
    }

    test("a property that points into a body its operation declares no class for declares its class, as a schema written there") {
        val desk = generated().getValue("Desk")
        val inPlace = generated(document(uses { _, schema -> schema }, desk { _, schema -> schema })).getValue("Desk")
        mapOf("volume" to "Volume", "region" to "Region").forEach { [property, type] ->
            assertContains(desk, "val $property: $type?")
            // The class of the property, as the same document with the schema written there declares it.
            val from = Regex("""  public (data|enum) class $type\(""").find(desk)?.value ?: error("No class $type in $desk")
            fun String.declaration() = substring(indexOf(from)).let { it.substring(0, it.indexOf("\n  }\n") + 1) }
            assertEquals(inPlace.declaration(), desk.declaration(), type)
        }
        // The enum inside the copy of the body is declared again too.
        assertEquals(2, desk.split("public enum class Region").size - 1, desk)
    }

    test("a property that points to a body its operation declares one class for is that class") {
        val code = generated()
        assertContains(code.getValue("Desk"), "val snapshot: Snapshots.Get.Response?")
        assertEquals(1, code.values.joinToString("\n").split("public val name: String,").size - 1)
        // The body of a media type of a status with a case per media type.
        val detail = "Problems.Get.Response.XmlNotFound.NotFoundXmlBody"
        assertContains(code.getValue("Desk"), "val detail: $detail?")
        assertEquals(1, code.values.joinToString("\n").split("public val detail: String,").size - 1)
        assertContains(code.getValue("Copies"), "public suspend operator fun invoke(): $detail")
        assertContains(code.getValue("Copies"), "public suspend operator fun invoke(body: $detail)")
        assertContains(code.getValue("Copies"), "public suspend operator fun invoke(): Snapshots.Get.Response")
        assertContains(code.getValue("Copies"), "public suspend operator fun invoke(body: Snapshots.Get.Response)")
    }

    test("a response and a request body that point into such a body are generated as for the schema written there") {
        val copies = generated().getValue("Copies")
        val inPlace = generated(document(uses { _, schema -> schema }, desk { _, schema -> schema })).getValue("Copies")
        listOf("Volume", "Region").forEach { name ->
            val from = "  public class $name internal constructor("
            assertTrue(from in copies, name)
            fun String.step() = substring(indexOf(from)).let { it.substring(0, it.indexOf("\n  }\n") + 1) }
            assertEquals(inPlace.step(), copies.step(), name)
        }
    }

    test("a status whose media types differ declares a case for each, and a class for the body that is pointed into") {
        val problems = generated().getValue("Problems")
        assertContains(problems, "public data class JsonNotFound(\n        public val message: String,")
        assertContains(problems, "public data class XmlNotFound(\n        public val `value`: NotFoundXmlBody,")
        assertContains(problems, "ct?.match(ContentType.Application.Xml) == true -> Response.XmlNotFound(response.body())")
    }

    test("a body that points to itself is one class, and what refers to it is that class") {
        val schema = "#/paths/~1nodes/get/responses/200/content/application~1json/schema"
        val node = """{ "type": "object", "required": ["name"], "properties": { "name": { "type": "string" }, "children": { "type": "array", "items": ${ref(schema)} } } }"""
        val code = generated(
            """{ "openapi": "3.0.3", "info": { "title": "Api", "version": "0.0.1" }, "paths": {
              "/nodes": { "get": { "responses": { "200": ${json(node)} } } },
              "/roots": { "get": { "responses": { "200": ${json(ref(schema))} } } }
            } }"""
        )
        val nodes = code.getValue("Nodes")
        assertContains(nodes, "public val children: List<Response>? = null")
        assertEquals(1, code.values.joinToString("\n").split("data class Response(").size - 1)
        assertContains(code.getValue("Roots"), "public suspend operator fun invoke(): Nodes.Get.Response")
    }

    test("every check that a union calls for such a case is generated, and no such case is the fallback of its union") {
        val code = generated().values.joinToString("\n")
        assertContains(code, "(value, json, true) ->", message = "Expected a union that asks its cases")
        val declared = Regex("""fun (admits\w+)\(""").findAll(code).map { it.groupValues[1] }.toSet()
        val called = Regex("""\b(admits\w+)\(""").findAll(code).map { it.groupValues[1] }.toSet()
        assertEquals(emptySet(), called - declared)
        // A fallback is read without a check, after every other: `else -> Case...(json.decodeCase(`.
        assertEquals(emptySet(), Regex("""else -> (\w+)\(json\.decodeCase""").findAll(code).map { it.groupValues[1] }.toSet())
        listOf("id", "detail", "name", "held", "other").forEach { key -> assertContains(code, "\"$key\" in value") }
        assertContains(code, "value is JsonPrimitive && value.isString -> json.decodeCase(\"Pick.Region.Get.Response\"")
        assertContains(code, "Snapshots.Get.Response.serializer()")
    }
}

private fun ref(pointer: String): String = """{ "${'$'}ref": "$pointer" }"""

private fun json(schema: String, description: String = "ok"): String =
    """{ "description": "$description", "content": { "application/json": { "schema": $schema } } }"""

private fun named(property: String): String =
    """{ "type": "object", "required": ["$property"], "properties": { "$property": { "type": "string" } } }"""

private const val NoContent = """"responses": { "204": { "description": "ok" } }"""

private const val Region = """{ "type": "string", "enum": ["ams", "nyc"] }"""

private const val Volume = """{ "type": "object", "required": ["id", "region"], "properties": { "id": { "type": "string" }, "region": $Region } }"""

private val Owners = """
    "/volumes": { "get": {
      "parameters": [ { "name": "filters", "in": "query", "schema": { "type": "array", "items": ${named("key")} } } ],
      "responses": { "200": ${json(Volume)} }
    } },
    "/problems": { "get": { "responses": {
      "204": { "description": "ok" },
      "404": { "description": "no", "content": {
        "application/json": { "schema": ${named("message")} },
        "application/xml": { "schema": ${named("detail")} }
      } }
    } } },
    "/snapshots": { "get": { "responses": { "200": ${json(named("name"))} } } }
""".trimIndent()

private fun body(path: String, status: String, mediaType: String = "application~1json"): String =
    "#/paths/~1$path/get/responses/$status/content/$mediaType/schema"

/** The targets: the name of each use, the pointer and the schema it leads to. */
private val Targets: Map<String, Pair<String, String>> = mapOf(
    "volume" to Pair(body("volumes", "200"), Volume),
    "region" to Pair(body("volumes", "200") + "/properties/region", Region),
    "detail" to Pair(body("problems", "404", "application~1xml"), named("detail")),
    "snapshot" to Pair(body("snapshots", "200"), named("name")),
)

/** The schema `Desk`, which holds every target as [use] writes it: by its pointer and its schema. */
private fun desk(use: (pointer: String, schema: String) -> String): String = """
    "Desk": { "type": "object", "properties": {
      ${Targets.entries.joinToString(",\n") { [name, target] -> """"$name": ${use(target.first, target.second)}""" }}
    } }
""".trimIndent()

/** `GET /desks`, and for each target a response, a request body and a union, as [use] writes the target. */
private fun uses(use: (pointer: String, schema: String) -> String): String =
    listOf(""""/desks": { "get": { "responses": { "200": ${json(ref("#/components/schemas/Desk"))} } } }""")
        .plus(
            Targets.entries.map { [name, pointed] ->
                val target = use(pointed.first, pointed.second)
                val holder = """{ "type": "object", "required": ["held"], "properties": { "held": $target } }"""
                """
                "/copies/$name": {
                  "get": { "responses": { "200": ${json(target)} } },
                  "post": { "requestBody": { "required": true, "content": { "application/json": { "schema": $target } } }, $NoContent }
                },
                "/pick/$name": { "get": { "responses": { "200": ${json("""{ "oneOf": [ $target, $holder, ${named("other")} ] }""")} } } }
                """.trimIndent()
            }
        ).joinToString(",\n")

private fun document(uses: String, desk: String): String = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": { $Owners,
        $uses },
      "components": { "schemas": { $desk } }
    }
""".trimIndent()

internal val jsonPointerUnsharedResponseDocument = document(uses { pointer, _ -> ref(pointer) }, desk { pointer, _ -> ref(pointer) })
