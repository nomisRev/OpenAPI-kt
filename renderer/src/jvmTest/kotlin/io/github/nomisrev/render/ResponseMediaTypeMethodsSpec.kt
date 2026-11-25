package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.renderWithDiagnostics
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * The methods of an operation whose success responses declare several media types
 * (`issues/response-media-type-methods.md`). `ResponseMediaTypeMethodsRuntimeTest` calls each of them.
 *
 * 1. Every response media type gives the same Kotlin type: the operation is not split. It has the methods it has
 *    with one response media type (`invoke`, or a method per request media type), each accepts every response media
 *    type in the order of the document, and the response is read by its `Content-Type`.
 *    - `/same`: one component as JSON and as XML: `invoke(): Pet`.
 *    - `/same-inline`: one inline object as JSON and as XML: `invoke(): Response`, declared once.
 *    - `/same-statuses`: two statuses with JSON and XML each, and a `404`: one sealed `Response`.
 *    - `/same-with-body`: a body as JSON or XML, a response as JSON or XML: `json(body)`, `xml(body)`.
 *    - `/strings`: a string as JSON and as text: `invoke(): String`, a JSON string or the text by the `Content-Type`.
 * 2. The types differ and the request has no choice: a method per response media type, named after it.
 *    - `/different`: a component as JSON, bytes as PDF: `json(): Pet`, `pdf(): ByteArray`.
 *    - `/different-one-request`: the same with a JSON body: `json(body)`, `pdf(body)`.
 * 3. The types differ and the request has several media types: a method named after the request media type, which
 *    accepts the same response media type when the response declares it and the first one declared otherwise, and
 *    `<request>Accepting<Response>` for every other pair.
 *    - `/crossed`: JSON or XML, answered as JSON or PDF: `json(body)`, `xml(body)` (JSON, the first),
 *      `jsonAcceptingPdf(body)`, `xmlAcceptingPdf(body)`.
 *    - `/crossed-first`: XML or a form, answered as PDF or JSON: `xml(body)` and `form(name)` accept PDF, the first.
 *    - `/crossed-optional`: an optional body: `json()` and `pdf()` send none.
 *
 * Where only some response media types give one type, those are one method, named after all of them joined with `Or`
 * in the order of the document (`jsonOrXml`), which accepts them all; the type they share is `Response`, next to `YamlResponse` (as `Body` next to `YamlBody`), and two
 * such groups have the names of their media types (`JsonXmlResponse`, `CborYamlResponse`).
 *    - `/grouped`: a component as JSON and as XML, bytes as PDF: `jsonOrXml(): Pet`, `pdf(): ByteArray`.
 *    - `/grouped-inline`: one inline object as JSON and XML, another as YAML: `jsonOrXml(): Response`,
 *      `yaml(): YamlResponse`.
 *    - `/two-groups`: one inline object as JSON and XML, another as YAML and CBOR: `jsonOrXml()`, `yamlOrCbor()`.
 *    - `/grouped-statuses`: with a `404`: the sealed `Response` and `TextCsvResponse` share the case `NotFound`.
 *    - `/grouped-strings`: a string as JSON and as text, bytes as PDF: `jsonOrTextPlain(): String` reads either by its
 *      `Content-Type`.
 *    - `/grouped-crossed`: JSON or XML, answered as a component as JSON or a string as text or CSV: `json(body)`,
 *      `xml(body)`, `jsonAcceptingTextPlainOrTextCsv(body)`, `xmlAcceptingTextPlainOrTextCsv(body)`.
 *    - `/coverage`: `201` declares JSON only: the result of `xml()` has no case `Created`, so the types differ.
 */
val responseMediaTypeMethodsSpec by testSuite {
    renderSpec(responseMediaTypeMethodsDocument, "client/response-media-type-methods") { apiTree, config ->
        apiTree.render(config)
    }

    suspend fun generated(): List<String> = OpenAPI.fromJson(responseMediaTypeMethodsDocument).toApiTree().renderWithDiagnostics(
        RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
    ).files.map { it.toString() }

    /** The file of the operation class of [path], which is the only class of its file. */
    fun List<String>.fileOf(path: String): String = single { "public class $path internal constructor" in it }

    /** The functions of the operation class of [path], with their return type: `fun json(): Pet`. */
    fun List<String>.functionsOf(path: String): List<String> =
        Regex("""public suspend ((?:operator )?fun \w+\([^)]*\)(?:: [\w.<>?]+)?)""").findAll(fileOf(path))
            .map { match -> match.groupValues[1].lines().joinToString(" ") { it.trim() } }.toList()

    /** The media types each function of this file accepts, in the order of the functions: `[[Application.Json, Application.Xml]]`. */
    fun String.accepted(): List<List<String>> =
        split("public suspend ").drop(1).map { function ->
            Regex("""HttpHeaders\.Accept, ContentType[.(]([^\n]*)""").findAll(function).map { it.groupValues[1].trimEnd(')') }.toList()
        }

    /** How often [declaration], `class Response`, is declared in this file. */
    fun String.count(declaration: String): Int = Regex("""\b${Regex.escape(declaration)}\b""").findAll(this).count()

    val jsonAndXml = listOf("Application.Json", "Application.Xml")
    val json = listOf("Application.Json")
    val pdf = listOf("Application.Pdf")

    test("response media types of one type are one method that accepts each") {
        val files = generated()
        assertEquals(listOf("operator fun invoke(): Pet"), files.functionsOf("Same"))
        assertEquals(listOf(jsonAndXml), files.fileOf("Same").accepted())

        assertEquals(listOf("operator fun invoke(): String"), files.functionsOf("Strings"))
        assertEquals(listOf(listOf("Application.Json", "Text.Plain")), files.fileOf("Strings").accepted())
    }

    test("equal inline objects of two response media types are one Response") {
        val files = generated()
        assertEquals(listOf("operator fun invoke(): Response"), files.functionsOf("SameInline"))
        val file = files.fileOf("SameInline")
        assertEquals(1, file.count("class Response"))
        assertFalse("JsonResponse" in file, file)
        assertFalse("XmlResponse" in file, file)
    }

    test("statuses whose media types each give one type are one sealed Response") {
        val files = generated()
        assertEquals(listOf("operator fun invoke(): Response"), files.functionsOf("SameStatuses"))
        val file = files.fileOf("SameStatuses")
        assertEquals(1, file.count("sealed interface Response"))
        assertEquals(listOf(jsonAndXml), file.accepted())
    }

    test("with response media types of one type the methods are those of the request media types") {
        val files = generated()
        assertEquals(listOf("fun json(body: Pet): Pet", "fun xml(body: Pet): Pet"), files.functionsOf("SameWithBody"))
        assertEquals(listOf(jsonAndXml, jsonAndXml), files.fileOf("SameWithBody").accepted())
    }

    test("response media types of different types are a method each when the request has no choice") {
        val files = generated()
        assertEquals(listOf("fun json(): Pet", "fun pdf(): ByteArray"), files.functionsOf("Different"))
        assertEquals(listOf(json, pdf), files.fileOf("Different").accepted())
        assertEquals(
            listOf("fun json(body: Pet): Pet", "fun pdf(body: Pet): ByteArray"),
            files.functionsOf("DifferentOneRequest"),
        )
    }

    test("with several request media types a method is named after its request media type") {
        val files = generated()
        assertEquals(
            listOf(
                "fun json(body: Pet): Pet",
                "fun xml(body: Pet): Pet",
                "fun jsonAcceptingPdf(body: Pet): ByteArray",
                "fun xmlAcceptingPdf(body: Pet): ByteArray",
            ),
            files.functionsOf("Crossed"),
        )
        assertEquals(listOf(json, json, pdf, pdf), files.fileOf("Crossed").accepted())
        files.forEach { file -> assertFalse(Regex("""fun (jsonJson|jsonXml|xmlXml|pdfJson)\(""").containsMatchIn(file), file) }
    }

    test("a request media type the response does not declare accepts the first response media type") {
        val files = generated()
        assertEquals(
            listOf(
                "fun xml(body: Pet): ByteArray",
                "fun form(name: String): ByteArray",
                "fun xmlAcceptingJson(body: Pet): Pet",
                "fun formAcceptingJson(name: String): Pet",
            ),
            files.functionsOf("CrossedFirst"),
        )
        assertEquals(listOf(pdf, pdf, json, json), files.fileOf("CrossedFirst").accepted())
    }

    test("the methods that send no optional body are named after the response media types") {
        assertEquals(
            listOf(
                "fun json(): Pet",
                "fun json(body: Pet? = null): Pet",
                "fun xml(body: Pet? = null): Pet",
                "fun pdf(): ByteArray",
                "fun jsonAcceptingPdf(body: Pet? = null): ByteArray",
                "fun xmlAcceptingPdf(body: Pet? = null): ByteArray",
            ),
            generated().functionsOf("CrossedOptional"),
        )
    }

    test("the response media types of one type next to another are one method that accepts them") {
        val files = generated()
        assertEquals(listOf("fun jsonOrXml(): Pet", "fun pdf(): ByteArray"), files.functionsOf("Grouped"))
        assertEquals(listOf(jsonAndXml, pdf), files.fileOf("Grouped").accepted())
        assertEquals(listOf("fun jsonOrTextPlain(): String", "fun pdf(): ByteArray"), files.functionsOf("GroupedStrings"))
        assertEquals(listOf(listOf("Application.Json", "Text.Plain"), pdf), files.fileOf("GroupedStrings").accepted())
    }

    test("the inline type several response media types share is Response, next to the type of another") {
        val files = generated()
        assertEquals(listOf("fun jsonOrXml(): Response", "fun yaml(): YamlResponse"), files.functionsOf("GroupedInline"))
        val file = files.fileOf("GroupedInline")
        assertEquals(1, file.count("class Response"))
        assertEquals(1, file.count("class YamlResponse"))

        assertEquals(listOf("fun jsonOrXml(): Response", "fun textCsv(): TextCsvResponse"), files.functionsOf("GroupedStatuses"))
        val statuses = files.fileOf("GroupedStatuses")
        assertEquals(1, statuses.count("sealed interface Response"))
        assertEquals(1, statuses.count("sealed interface TextCsvResponse"))
    }

    test("two groups of response media types have the names of their media types") {
        val files = generated()
        assertEquals(
            listOf("fun jsonOrXml(): JsonXmlResponse", "fun yamlOrCbor(): CborYamlResponse"),
            files.functionsOf("TwoGroups"),
        )
        assertEquals(
            listOf(jsonAndXml, listOf("\"application\", \"yaml\"", "\"application\", \"cbor\"")),
            files.fileOf("TwoGroups").accepted(),
        )
    }

    test("a group of response media types is named after all of them, also after Accepting") {
        val files = generated()
        assertEquals(
            listOf(
                "fun json(body: Pet): Pet",
                "fun xml(body: Pet): Pet",
                "fun jsonAcceptingTextPlainOrTextCsv(body: Pet): String",
                "fun xmlAcceptingTextPlainOrTextCsv(body: Pet): String",
            ),
            files.functionsOf("GroupedCrossed"),
        )
        val text = listOf("Text.Plain", "\"text\", \"csv\"")
        assertEquals(listOf(json, json, text, text), files.fileOf("GroupedCrossed").accepted())
    }

    test("a status that one response media type does not declare makes the types differ") {
        assertEquals(
            listOf("fun json(): JsonResponse", "fun xml(): XmlResponse"),
            generated().functionsOf("Coverage"),
        )
    }
}

private const val PET = """{ "schema": { "${'$'}ref": "#/components/schemas/Pet" } }"""
private const val BYTES = """{ "schema": { "type": "string", "format": "binary" } }"""
private const val A = """{ "schema": { "type": "object", "properties": { "a": { "type": "string" } } } }"""
private const val B = """{ "schema": { "type": "object", "properties": { "b": { "type": "integer" } } } }"""
private const val JSON_OR_XML_BODY = """{ "required": true, "content": { "application/json": $PET, "application/xml": $PET } }"""

internal val responseMediaTypeMethodsDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "1" },
      "paths": {
        "/same": { "get": { "responses": { "200": { "description": "ok", "content": {
          "application/json": $PET, "application/xml": $PET } } } } },
        "/same-inline": { "get": { "responses": { "200": { "description": "ok", "content": {
          "application/json": $A, "application/xml": $A } } } } },
        "/same-statuses": { "get": { "responses": {
          "200": { "description": "ok", "content": { "application/json": $PET, "application/xml": $PET } },
          "201": { "description": "made", "content": { "application/json": $A, "application/xml": $A } },
          "404": { "description": "no", "content": { "application/json": { "schema": { "type": "string" } } } } } } },
        "/same-with-body": { "post": { "requestBody": $JSON_OR_XML_BODY, "responses": {
          "200": { "description": "ok", "content": { "application/json": $PET, "application/xml": $PET } } } } },
        "/strings": { "get": { "responses": { "200": { "description": "ok", "content": {
          "application/json": { "schema": { "type": "string" } },
          "text/plain": { "schema": { "type": "string" } } } } } } },
        "/different": { "get": { "responses": { "200": { "description": "ok", "content": {
          "application/json": $PET, "application/pdf": $BYTES } } } } },
        "/different-one-request": { "post": {
          "requestBody": { "required": true, "content": { "application/json": $PET } },
          "responses": { "200": { "description": "ok", "content": {
            "application/json": $PET, "application/pdf": $BYTES } } } } },
        "/crossed": { "post": { "requestBody": $JSON_OR_XML_BODY, "responses": {
          "200": { "description": "ok", "content": { "application/json": $PET, "application/pdf": $BYTES } } } } },
        "/crossed-first": { "post": {
          "requestBody": { "required": true, "content": {
            "application/xml": $PET,
            "application/x-www-form-urlencoded": { "schema": { "type": "object", "required": ["name"], "properties": {
              "name": { "type": "string" } } } } } },
          "responses": { "200": { "description": "ok", "content": {
            "application/pdf": $BYTES, "application/json": $PET } } } } },
        "/crossed-optional": { "post": {
          "requestBody": { "content": { "application/json": $PET, "application/xml": $PET } },
          "responses": { "200": { "description": "ok", "content": {
            "application/json": $PET, "application/pdf": $BYTES } } } } },
        "/grouped": { "get": { "responses": { "200": { "description": "ok", "content": {
          "application/json": $PET, "application/xml": $PET, "application/pdf": $BYTES } } } } },
        "/grouped-inline": { "get": { "responses": { "200": { "description": "ok", "content": {
          "application/json": $A, "application/xml": $A, "application/yaml": $B } } } } },
        "/two-groups": { "get": { "responses": { "200": { "description": "ok", "content": {
          "application/json": $A, "application/xml": $A, "application/yaml": $B, "application/cbor": $B } } } } },
        "/grouped-statuses": { "get": { "responses": {
          "200": { "description": "ok", "content": {
            "application/json": $PET, "application/xml": $PET, "text/csv": { "schema": { "type": "string" } } } },
          "404": { "description": "no", "content": { "application/json": { "schema": { "type": "string" } } } } } } },
        "/grouped-strings": { "get": { "responses": { "200": { "description": "ok", "content": {
          "application/json": { "schema": { "type": "string" } },
          "text/plain": { "schema": { "type": "string" } },
          "application/pdf": $BYTES } } } } },
        "/grouped-crossed": { "post": { "requestBody": $JSON_OR_XML_BODY, "responses": {
          "200": { "description": "ok", "content": {
            "application/json": $PET,
            "text/plain": { "schema": { "type": "string" } },
            "text/csv": { "schema": { "type": "string" } } } } } } },
        "/coverage": { "get": { "responses": {
          "200": { "description": "ok", "content": { "application/json": $PET, "application/xml": $PET } },
          "201": { "description": "made", "content": { "application/json": $PET } } } } }
      },
      "components": { "schemas": {
        "Pet": { "type": "object", "required": ["name"], "properties": { "name": { "type": "string" } } }
      } }
    }
""".trimIndent()
