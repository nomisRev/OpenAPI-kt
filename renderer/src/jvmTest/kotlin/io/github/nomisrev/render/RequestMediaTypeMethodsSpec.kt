package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateClientWithDiagnostics
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * An operation with more than one request media type has one method per media type, whatever the Kotlin signatures of
 * its bodies: `json(body)`, `xml(body)`, `textPlain(body)`, `octetStream(body)`, `vndFlux(body)`, and `form(…)` and
 * `multipart(…)` for `application/x-www-form-urlencoded` and `multipart/form-data`. No body is an `invoke` overload,
 * and none is chosen through a `requestType` argument. An operation with one request media type is `invoke`.
 * `RequestMediaTypeMethodsRuntimeTest` sends each of them.
 *
 * - `/json-or-xml`: one `$ref` schema as JSON and as XML: `json(body: Pet)` and `xml(body: Pet)`.
 * - `/json-or-form`: an object as JSON, and a form of other fields: `json(body: Pet)` and `form(name)`.
 * - `/form-or-multipart`: a form and a multipart form of the same fields: `form(name, note)`, `multipart(name, note)`.
 * - `/text-or-form`: a string, and a form of one required string field: `textPlain(body)` and `form(text)`.
 * - `/bytes-or-multipart`: bytes, and a multipart form of one binary field: `octetStream(body)`, `multipart(media)`.
 * - `/json-or-flux`: an object as JSON, and a string under a vendor media type: `json(body: Pet)`, `vndFlux(body)`.
 * - `/one-of-or-text`: a `oneOf` of two `$ref` schemas as JSON, and a string: an overload of `json` per case,
 *   `json(body: Query)` and `json(body: InfluxQlQuery)`, and `textPlain(body)`.
 * - `/optional`: an optional body as JSON or as a form: `invoke()` sends none, `json(body: Pet? = null)`, `form(name)`.
 * - `/optional-json-or-xml`, `/optional-schemaless`, `/optional-one-of`: an optional body of several media types
 *   always has the `invoke()` that sends none, also where a `body: T? = null` argument leaves the body out: one
 *   `$ref` schema as JSON and as XML, a JSON string next to a media type without a schema, and a `oneOf` next to text.
 * - `/negotiated`: three request media types and two response media types of one type: the methods of the request
 *   media types, `xml`, `form`, `multipart`, each accepting both (`ResponseMediaTypeMethodsSpec` has the responses of
 *   different types).
 * - `/form-charsets`: a form with and without `charset=utf-8`: `form(name)` and `form2(name)`, numbered in the order
 *   of the document, each sending the `Content-Type` it is declared under.
 * - `/image-or-video`, `/any-or-json`, `/application-or-text`: a media type range is named after its type, `image`,
 *   `video`, `application`, and the range of every media type is `any`.
 * - `/multipart-range`: the range of every `multipart` subtype before `multipart/form-data`, which keeps `multipart`:
 *   the range is numbered, `multipart2`.
 * - `/ranged-response`: the response media type ranges of every `image` subtype and of every media type, both bytes,
 *   with a JSON body or a form: `json`, `form`, each accepting both ranges.
 * - `/single`: one media type: `invoke(body: Pet)`.
 */
val requestMediaTypeMethodsSpec by testSuite {
    renderSpec(requestMediaTypeMethodsDocument, "client/request-media-type-methods") { apiTree, config ->
        apiTree.render(config)
    }

    suspend fun generated(): List<String> =
        OpenAPI.fromJson(requestMediaTypeMethodsDocument).toApiTree().generateClientWithDiagnostics(
            RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
        ).files.map { it.toString() }

    /** The signatures of the functions of the operation class of [path], which is the only class of its file. */
    fun List<String>.functionsOf(path: String): List<String> =
        single { "public class $path internal constructor" in it }
            .lines()
            .filter { "suspend " in it }
            .map { it.trim().removePrefix("public suspend ").substringBeforeLast(" {").substringBefore("): ").removeSuffix(")") + ")" }

    test("no generated file has a RequestType or an argument named requestType") {
        generated().forEach { file ->
            assertFalse("RequestType" in file, "RequestType is generated:\n$file")
            assertFalse("requestType" in file, "requestType is generated:\n$file")
        }
    }

    test("an operation with several request media types has a method per media type") {
        val files = generated()
        assertEquals(listOf("fun json(body: Pet)", "fun xml(body: Pet)"), files.functionsOf("JsonOrXml"))
        assertEquals(listOf("fun json(body: Pet)", "fun form(name: String)"), files.functionsOf("JsonOrForm"))
        assertEquals(
            listOf("fun form(name: String, note: String? = null)", "fun multipart(name: String, note: String? = null)"),
            files.functionsOf("FormOrMultipart"),
        )
        assertEquals(listOf("fun textPlain(body: String)", "fun form(text: String)"), files.functionsOf("TextOrForm"))
        assertEquals(
            listOf("fun octetStream(body: ByteArray)", "fun multipart(media: ByteArray? = null)", "fun multipartFiles(media: FilePart? = null)"),
            files.functionsOf("BytesOrMultipart"),
        )
        assertEquals(listOf("fun json(body: Pet)", "fun vndFlux(body: String)"), files.functionsOf("JsonOrFlux"))
        assertEquals(listOf("fun form(name: String)", "fun form2(name: String)"), files.functionsOf("FormCharsets"))
    }

    test("two request media types with one name are numbered, with a warning") {
        val messages = OpenAPI.fromJson(requestMediaTypeMethodsDocument).toApiTree().generateClientWithDiagnostics(
            RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
        ).diagnostics.map { it.message }
        assertEquals(
            listOf(
                "POST /form-charsets: the request media types application/x-www-form-urlencoded and " +
                    "application/x-www-form-urlencoded; charset=utf-8 would both be the method 'form', so " +
                    "application/x-www-form-urlencoded; charset=utf-8 is 'form2'.",
            ),
            messages.filter { "/form-charsets" in it },
        )
        assertEquals(
            listOf(
                "POST /multipart-range: the request media types multipart/form-data and multipart/* would both be the " +
                    "method 'multipart', so multipart/* is 'multipart2'.",
            ),
            messages.filter { "/multipart-range" in it },
        )
        // A name that is not numbered is no warning.
        assertEquals(emptyList(), messages.filter { "/json-or-xml" in it })
    }

    test("a oneOf body under one of several media types is an overload per case of the method of its media type") {
        assertEquals(
            listOf("fun json(body: Query)", "fun json(body: InfluxQlQuery)", "fun textPlain(body: String)"),
            generated().functionsOf("OneOfOrText"),
        )
    }

    test("an optional body keeps the invoke that sends none") {
        assertEquals(
            listOf("operator fun invoke()", "fun json(body: Pet? = null)", "fun form(name: String)"),
            generated().functionsOf("Optional"),
        )
    }

    test("an optional body of several media types always has the invoke that sends none") {
        val files = generated()
        assertEquals(
            listOf("operator fun invoke()", "fun json(body: Pet? = null)", "fun xml(body: Pet? = null)"),
            files.functionsOf("OptionalJsonOrXml"),
        )
        assertEquals(
            listOf("operator fun invoke()", "fun json(body: String? = null)", "fun pdf(block: HttpRequestBuilder.() -> Unit)"),
            files.functionsOf("OptionalSchemaless"),
        )
        assertEquals(
            listOf("operator fun invoke()", "fun json(body: Query)", "fun json(body: InfluxQlQuery)", "fun textPlain(body: String? = null)"),
            files.functionsOf("OptionalOneOf"),
        )
        // A required body has none.
        assertFalse("fun invoke" in files.single { "public class JsonOrXml internal constructor" in it })
    }

    test("response media types of one type leave the methods of the request media types as they are") {
        assertEquals(
            listOf("fun xml(body: Pet)", "fun form(name: String)", "fun multipart(name: String)"),
            generated().functionsOf("Negotiated"),
        )
    }

    test("a media type range is named after its type, and the range of every media type is any") {
        val files = generated()
        assertEquals(
            listOf("fun image(body: ByteArray, contentType: ContentType)", "fun video(body: ByteArray, contentType: ContentType)"),
            files.functionsOf("ImageOrVideo"),
        )
        assertEquals(listOf("fun any(body: ByteArray)", "fun json(body: Pet)"), files.functionsOf("AnyOrJson"))
        assertEquals(listOf("fun application(body: String)", "fun textPlain(body: String)"), files.functionsOf("ApplicationOrText"))
    }

    test("multipart/form-data keeps its name next to the range of every multipart subtype, which is numbered") {
        assertEquals(
            listOf("fun multipart2(body: ByteArray?)", "fun multipart2Files(body: FilePart)", "fun multipart(name: String)"),
            generated().functionsOf("MultipartRange"),
        )
    }

    test("response media type ranges of one type leave the methods of the request media types as they are") {
        assertEquals(
            listOf("json", "form"),
            generated().functionsOf("RangedResponse").map { it.removePrefix("fun ").substringBefore("(") },
        )
    }

    test("no generated identifier is named unnamed") {
        generated().forEach { file -> assertFalse("unnamed" in file.lowercase(), "unnamed is generated:\n$file") }
    }

    test("an operation with one request media type is invoke") {
        val files = generated()
        assertEquals(listOf("operator fun invoke(body: Pet)"), files.functionsOf("Single"))
        assertContains(files.single { "public class Single internal constructor" in it }, "contentType(ContentType.Application.Json)")
    }
}

private val requestMediaTypeMethodsDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/json-or-xml": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } },
            "application/xml": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/json-or-form": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } },
            "application/x-www-form-urlencoded": { "schema": { "type": "object", "required": ["name"], "properties": {
              "name": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/form-or-multipart": { "post": {
          "requestBody": { "required": true, "content": {
            "application/x-www-form-urlencoded": { "schema": { "type": "object", "required": ["name"], "properties": {
              "name": { "type": "string" }, "note": { "type": "string" } } } },
            "multipart/form-data": { "schema": { "type": "object", "required": ["name"], "properties": {
              "name": { "type": "string" }, "note": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/text-or-form": { "post": {
          "requestBody": { "required": true, "content": {
            "text/plain": { "schema": { "type": "string" } },
            "application/x-www-form-urlencoded": { "schema": { "type": "object", "required": ["text"], "properties": {
              "text": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/bytes-or-multipart": { "post": {
          "requestBody": { "required": true, "content": {
            "application/octet-stream": { "schema": { "type": "string", "format": "binary" } },
            "multipart/form-data": { "schema": { "type": "object", "properties": {
              "media": { "type": "string", "format": "binary" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/json-or-flux": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } },
            "application/vnd.flux": { "schema": { "type": "string" } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/one-of-or-text": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "oneOf": [
              { "${'$'}ref": "#/components/schemas/Query" },
              { "${'$'}ref": "#/components/schemas/InfluxQlQuery" } ] } },
            "text/plain": { "schema": { "type": "string" } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/optional": { "post": {
          "requestBody": { "content": {
            "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } },
            "application/x-www-form-urlencoded": { "schema": { "type": "object", "required": ["name"], "properties": {
              "name": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/optional-json-or-xml": { "post": {
          "requestBody": { "content": {
            "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } },
            "application/xml": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/optional-schemaless": { "post": {
          "requestBody": { "content": {
            "application/json": { "schema": { "type": "string" } },
            "application/pdf": {} } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/optional-one-of": { "post": {
          "requestBody": { "content": {
            "application/json": { "schema": { "oneOf": [
              { "${'$'}ref": "#/components/schemas/Query" },
              { "${'$'}ref": "#/components/schemas/InfluxQlQuery" } ] } },
            "text/plain": { "schema": { "type": "string" } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/negotiated": { "post": {
          "requestBody": { "required": true, "content": {
            "application/xml": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } },
            "application/x-www-form-urlencoded": { "schema": { "type": "object", "required": ["name"], "properties": {
              "name": { "type": "string" } } } },
            "multipart/form-data": { "schema": { "type": "object", "required": ["name"], "properties": {
              "name": { "type": "string" } } } } } },
          "responses": { "200": { "description": "ok", "content": {
            "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } },
            "application/xml": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } } } } }
        } },
        "/form-charsets": { "post": {
          "requestBody": { "required": true, "content": {
            "application/x-www-form-urlencoded": { "schema": { "type": "object", "required": ["name"], "properties": {
              "name": { "type": "string" } } } },
            "application/x-www-form-urlencoded; charset=utf-8": { "schema": { "type": "object", "required": ["name"],
              "properties": { "name": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/image-or-video": { "post": {
          "requestBody": { "required": true, "content": {
            "image/*": { "schema": { "type": "string", "format": "binary" } },
            "video/*": { "schema": { "type": "string", "format": "binary" } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/any-or-json": { "post": {
          "requestBody": { "required": true, "content": {
            "*/*": { "schema": { "type": "string", "format": "binary" } },
            "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/application-or-text": { "post": {
          "requestBody": { "required": true, "content": {
            "application/*": { "schema": { "type": "string" } },
            "text/plain": { "schema": { "type": "string" } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/multipart-range": { "post": {
          "requestBody": { "required": true, "content": {
            "multipart/*": { "schema": { "type": "string", "format": "binary", "nullable": true } },
            "multipart/form-data": { "schema": { "type": "object", "required": ["name"], "properties": {
              "name": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/ranged-response": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } },
            "application/x-www-form-urlencoded": { "schema": { "type": "object", "required": ["name"], "properties": {
              "name": { "type": "string" } } } } } },
          "responses": { "200": { "description": "ok", "content": {
            "image/*": { "schema": { "type": "string", "format": "binary" } },
            "*/*": { "schema": { "type": "string", "format": "binary" } } } } }
        } },
        "/single": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } } } },
          "responses": { "204": { "description": "ok" } }
        } }
      },
      "components": { "schemas": {
        "Pet": { "type": "object", "required": ["name"], "properties": { "name": { "type": "string" } } },
        "Query": { "type": "object", "required": ["query"], "properties": { "query": { "type": "string" } } },
        "InfluxQlQuery": { "type": "object", "required": ["influxQl"], "properties": {
          "influxQl": { "type": "string" } } }
      } }
    }
    """.trimIndent()
