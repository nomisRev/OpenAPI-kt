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

/**
 * A parameter or a form field whose schema is a `$ref` that is a JSON Pointer to a type declared elsewhere was
 * reported as having no supported serialization, and its operation was left out (digitalocean.com: the query
 * parameter `region` of `GET /v2/volumes`, a pointer to an enum inside the body of a response). It is sent exactly as
 * the same schema written in place: an enum by its value, an object by its properties, a list by its items.
 * `JsonPointerParameterRuntimeTest` sends the requests.
 *
 * The targets are an enum (`status`), an object (`range`) and a list of an enum (`kinds`), each in three places:
 * - `shared`: properties of the component `Criteria`, whose classes the references have (`Criteria.Status`).
 * - `owned`: properties of the body of `GET /volumes`, whose classes the references have
 *   (`Volumes.Get.Response.Status`).
 * - `hidden`: properties of the body of `GET /hidden`, an operation that is not generated: each reference declares its
 *   own class.
 *
 * For each place `<p>`: `GET /<p>/search` takes them as query parameters (the object as `deepObject` and as `form`)
 * and as headers, `GET /<p>/by/{status}` and `GET /<p>/items/{kinds}` as path parameters, `POST /<p>/form` as the
 * fields of a form, and `GET /<p>/pick` returns the enum, the object or `{ "other": ... }`.
 */
val jsonPointerParameterSpec by testSuite {
    renderSpec(jsonPointerParameterDocument, "client/json-pointer-parameter") { apiTree, config ->
        apiTree.render(config)
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun result(document: String = jsonPointerParameterDocument): GenerationResult =
        OpenAPI.fromJson(document).toApiTree().renderWithDiagnostics(config)

    fun GenerationResult.code(name: String): String = files.single { it.name == name }.toString()

    test("no operation is left out for a parameter or a form field that is a pointer to a type") {
        val notGenerated = result().diagnostics.filter { it.category == OperationNotGeneratedCategory }.map { it.message }
        // Only the operation whose parameter is a list of objects.
        assertEquals(1, notGenerated.size, notGenerated.joinToString("\n"))
        assertContains(notGenerated.single(), "GET /hidden is not generated")
    }

    test("a pointer to a type no class is declared for is sent as the schema written there") {
        val inPlace = result(parameterDocument { place, name -> if (place == "hidden") Schemas.getValue(name) else pointer(place, name) })
        // Up to the union: its case next to a `$ref` is named `CaseElse`, whatever the `$ref` is.
        fun String.operations() = substringBefore("  public class Pick internal constructor(")
        assertEquals(inPlace.code("Hidden").operations(), result().code("Hidden").operations())
        assertContains(result().code("Hidden").operations(), "public enum class Status")
        assertContains(result().code("Hidden").operations(), "public val active: Active")
    }

    test("a pointer to a type of a component or of an operation takes the class that is declared there") {
        val result = result()
        val shared = result.code("Shared")
        assertContains(shared, "status: Criteria.Status? = null")
        assertContains(shared, "range: Criteria.Range? = null")
        assertContains(shared, "kinds: List<Criteria.Kinds>? = null")
        val owned = result.code("Owned")
        assertContains(owned, "status: Volumes.Get.Response.Status? = null")
        assertContains(owned, "range: Volumes.Get.Response.Range? = null")
        assertContains(owned, "kinds: List<Volumes.Get.Response.Kinds>? = null")
        listOf(shared, owned).forEach { code ->
            assertFalse("enum class" in code.substringBefore("public class Pick"), code)
            // The enum of the path is a step per value.
            assertContains(code, "public val active: Active")
            assertContains(code, "public val archived: Archived")
        }
    }

    test("every check that a union calls for such a case is generated, and no such case is the fallback of its union") {
        val code = result().files.joinToString("\n") { it.toString() }
        assertContains(code, "(value, json, true) ->", message = "Expected a union that asks its cases")
        val declared = Regex("""fun (admits\w+)\(""").findAll(code).map { it.groupValues[1] }.toSet()
        val called = Regex("""\b(admits\w+)\(""").findAll(code).map { it.groupValues[1] }.toSet()
        assertEquals(emptySet(), called - declared)
        // The case of a pointer is asked, never only read after every other: by its kind, or by its check.
        assertContains(code, "value is JsonPrimitive && value.isString -> CaseStatus(json.decodeCase(\"Shared.Pick.Get.Response\", \"CaseStatus\", Criteria.Status.serializer()")
        assertContains(code, "value is JsonPrimitive && value.isString -> CaseStatus(json.decodeCase(\"Owned.Pick.Get.Response\", \"CaseStatus\", Volumes.Get.Response.Status.serializer()")
        assertContains(code, "admitsCriteria_Range(value, json, true) -> CaseRange(")
        assertContains(code, "admitsVolumes_Get_Response_Range(value, json, true) -> CaseRange(")
        assertContains(code, "admitsHidden_Pick_Get_Response_FromAndTo(value, json, true) ->")
    }
}

private fun ref(pointer: String): String = """{ "${'$'}ref": "$pointer" }"""

private fun json(schema: String, description: String = "ok"): String =
    """{ "description": "$description", "content": { "application/json": { "schema": $schema } } }"""

private const val NoContent = """"responses": { "204": { "description": "ok" } }"""

private val Schemas: Map<String, String> = mapOf(
    "status" to """{ "type": "string", "enum": ["active", "archived"] }""",
    "range" to """{ "type": "object", "required": ["from"], "properties": { "from": { "type": "integer" }, "to": { "type": "integer" } } }""",
    "kinds" to """{ "type": "array", "items": { "type": "string", "enum": ["a", "b"] } }""",
)

private val Criteria = """{ "type": "object", "properties": { ${Schemas.entries.joinToString { [name, schema] -> "\"$name\": $schema" }} } }"""

private val Owners = """
    "/volumes": { "get": { "responses": { "200": ${json(Criteria)} } } },
    "/hidden": { "get": {
      "parameters": [ { "name": "filters", "in": "query", "schema": { "type": "array", "items": ${Schemas.getValue("range")} } } ],
      "responses": { "200": ${json(Criteria)} }
    } }
""".trimIndent()

/** The pointer to the target [name] in [place]. */
private fun pointer(place: String, name: String): String = ref(
    when (place) {
        "shared" -> "#/components/schemas/Criteria/properties/$name"
        "owned" -> "#/paths/~1volumes/get/responses/200/content/application~1json/schema/properties/$name"
        else -> "#/paths/~1hidden/get/responses/200/content/application~1json/schema/properties/$name"
    }
)

/** The operations of [place] that send the targets, each written by [schema]. */
private fun sending(place: String, schema: (name: String) -> String): String {
    val status = schema("status")
    val range = schema("range")
    val kinds = schema("kinds")
    return """
    "/$place/search": { "get": { "parameters": [
      { "name": "status", "in": "query", "schema": $status },
      { "name": "range", "in": "query", "style": "deepObject", "explode": true, "schema": $range },
      { "name": "window", "in": "query", "schema": $range },
      { "name": "kinds", "in": "query", "schema": $kinds },
      { "name": "X-Status", "in": "header", "schema": $status },
      { "name": "X-Range", "in": "header", "schema": $range },
      { "name": "X-Kinds", "in": "header", "schema": $kinds }
    ], $NoContent } },
    "/$place/by/{status}": { "get": { "parameters": [ { "name": "status", "in": "path", "required": true, "schema": $status } ], $NoContent } },
    "/$place/items/{kinds}": { "get": { "parameters": [ { "name": "kinds", "in": "path", "required": true, "schema": $kinds } ], $NoContent } },
    "/$place/form": { "post": {
      "requestBody": { "required": true, "content": { "application/x-www-form-urlencoded": {
        "schema": { "type": "object", "properties": { "status": $status, "range": $range, "window": $range, "kinds": $kinds } },
        "encoding": { "range": { "style": "deepObject", "explode": true }, "window": { "style": "form", "explode": true } }
      } } },
      $NoContent
    } },
    "/$place/pick": { "get": { "responses": { "200": ${json("""{ "oneOf": [ $status, $range,
      { "type": "object", "required": ["other"], "properties": { "other": { "type": "string" } } } ] }""")} } } }
    """.trimIndent()
}

private fun parameterDocument(schema: (place: String, name: String) -> String): String = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": { $Owners,
        ${listOf("shared", "owned", "hidden").joinToString(",\n") { place -> sending(place) { name -> schema(place, name) } }}
      },
      "components": { "schemas": { "Criteria": $Criteria } }
    }
""".trimIndent()

internal val jsonPointerParameterDocument = parameterDocument(::pointer)
