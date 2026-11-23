package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.GenerationResult
import io.github.nomisrev.openapi.KmpTarget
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
 * A path parameter that is a closed enum is a step per value (`api.v1.payments`, `api.v1.bulk`), and the operation
 * below it is generated once per value. The types that operation declares are declared once, in a holder that is named
 * after the parameter and stands where the step of the parameter would (`V1.Service.Post.Body` for `/v1/{service}`),
 * and the operation of every value refers to them (`issues/route-inline-type-owner-class-mismatch.md`,
 * `issues/form-inline-enum-under-expanded-path-enum-not-declared.md`). The holder declares types only.
 * `ExpandedPathParameterTypesRuntimeTest` sends the requests.
 *
 * - `POST /v1/{service}`: an inline body with two media types.
 * - `POST /verify/{format}`: a form body with an inline enum field, the parameter is declared by the path.
 * - `POST /{format}`: the same as the first segment of the path, where the holder is a class of the client package.
 * - `PUT /shops/{kind}/items/{id}`: the enum is in the middle of the path, with another parameter below it; the
 *   response declares a type as well.
 * - `POST /taken/{service}` next to `GET /taken/service`: the name of the holder is the class of another path.
 * - `POST /modes/{mode}` with the value `mode`: the name of the holder is the class of one of the values.
 * - `GET /reports/{period}`: an inline enum of a query parameter.
 * - `POST /v2/{payment-service}/{payment-product}`: two enum parameters, a holder in a holder.
 * - `POST /accounts/{id}`: a parameter that is an enum or an integer, a step per value of the enum and the step
 *   `IdPath` for an integer, whose operation is the same one and refers to the same types.
 * - `POST /users/{id}`: the control, a parameter that is not an enum declares its types in the operation.
 */
val expandedPathParameterTypesSpec by testSuite {
    renderSpec(expandedPathParameterTypesDocument, "client/expanded-path-parameter-types") { apiTree, config ->
        apiTree.render(config)
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun result(): GenerationResult =
        OpenAPI.fromJson(expandedPathParameterTypesDocument).toApiTree().renderWithDiagnostics(config)

    fun GenerationResult.code(name: String): String = files.single { it.name == name }.toString()

    fun String.count(text: String): Int = split(text).size - 1

    test("a body with two media types is declared once, in the holder of the parameter") {
        val code = result().code("V1")
        assertContains(code, "public object Service {")
        assertEquals(1, code.count("public data class Body("), code)
        // Written from the class of each value: `V1.Service.Post.Body`.
        assertEquals(2, code.count("fun json(body: Service.Post.Body)"), code)
        assertEquals(2, code.count("fun xml(body: Service.Post.Body)"), code)
        assertFalse("ServicePath" in code, code)
    }

    test("a form field with an inline enum is declared once, in the holder of the parameter") {
        val code = result().code("Verify")
        assertContains(code, "public object Format {")
        assertEquals(1, code.count("public enum class Type("), code)
        assertEquals(2, code.count("invoke(type: Format.Post.Body.Type? = null)"), code)
        assertFalse("FormatPath" in code, code)
    }

    test("the holder of a parameter that is the first segment is a class of the client package") {
        val result = result()
        val holder = result.code("Format")
        assertContains(holder, "public object Format {")
        assertEquals(1, holder.count("public enum class Type("), holder)
        listOf("Json", "Xml").forEach { value ->
            val code = result.code(value)
            assertContains(code, "invoke(type: Format.Post.Body.Type? = null)")
            assertFalse("enum class" in code, code)
            assertFalse("FormatPath" in code, code)
        }
    }

    test("the holder of a parameter in the middle of a path declares the types of the steps below it") {
        val code = result().code("Shops")
        assertContains(code, "public object Kind {")
        assertEquals(1, code.count("public data class Body("), code)
        assertEquals(1, code.count("public data class Response("), code)
        assertEquals(2, code.count("fun json(body: Kind.Items.IdPath.Put.Body): Kind.Items.IdPath.Put.Response"), code)
        assertEquals(2, code.count("fun xml(body: Kind.Items.IdPath.Put.Body): Kind.Items.IdPath.Put.Response"), code)
        assertFalse("KindPath" in code, code)
    }

    test("a holder declares types only") {
        val result = result()
        // A holder in the class of a path: from its declaration to the end of it, two spaces deep.
        listOf("V1" to "Service", "Verify" to "Format", "Shops" to "Kind", "Reports" to "Period").forEach { [file, name] ->
            val code = result.code(file)
            val holder = code.substringAfter("\n  public object $name {\n").substringBefore("\n  }\n")
            assertTrue(holder.isNotEmpty() && holder != code, code)
            listOf("HttpClient", "constructor(", "fun ", " val post", " val get", " val put").forEach { member ->
                assertFalse(member in holder, holder)
            }
        }
        val holder = result.code("Format")
        listOf("HttpClient", "constructor(", "fun ", "import io.ktor").forEach { member -> assertFalse(member in holder, holder) }
    }

    test("a holder whose name is the class of another path is numbered, with a warning") {
        val result = result()
        val code = result.code("Taken")
        assertContains(code, "public class Service internal constructor(")
        assertContains(code, "public object Service2 {")
        assertEquals(2, code.count("fun json(body: Service2.Post.Body)"), code)
        assertEquals(2, code.count("fun xml(body: Service2.Post.Body)"), code)
        assertTrue(
            result.diagnostics.any { "'/taken/{service}'" in it.message && "Service2" in it.message },
            result.diagnostics.toString(),
        )
    }

    test("a holder whose name is the class of one of the values is numbered, with a warning") {
        val result = result()
        val code = result.code("Modes")
        assertContains(code, "public class Mode internal constructor(")
        assertContains(code, "public object Mode2 {")
        assertEquals(2, code.count("invoke(level: Mode2.Post.Body.Level? = null)"), code)
        assertTrue(
            result.diagnostics.any { "'/modes/{mode}'" in it.message && "Mode2" in it.message },
            result.diagnostics.toString(),
        )
        assertEquals(2, result.diagnostics.size, result.diagnostics.toString())
    }

    test("an inline enum of a query parameter is declared once, in the holder of the parameter") {
        val code = result().code("Reports")
        assertContains(code, "public object Period {")
        assertEquals(1, code.count("public enum class Sort("), code)
        assertEquals(2, code.count("invoke(sort: Period.Get.Sort? = null)"), code)
    }

    test("two enum parameters are a holder in a holder") {
        val code = result().code("V2")
        assertContains(code, "public object PaymentService {\n    public object PaymentProduct {\n      public object Post {")
        assertEquals(1, code.count("public data class Body("), code)
        assertEquals(4, code.count("fun json(body: PaymentService.PaymentProduct.Post.Body)"), code)
        assertEquals(4, code.count("fun xml(body: PaymentService.PaymentProduct.Post.Body)"), code)
    }

    test("the step for the values of a union that are not of its enum refers to the types of the holder") {
        val code = result().code("Accounts")
        assertContains(code, "public fun id(id: Long): IdPath = IdPath(__client, id)")
        assertContains(code, "public object Id {")
        assertEquals(1, code.count("public data class Body("), code)
        assertEquals(3, code.count("fun json(body: Id.Post.Body)"), code)
        assertEquals(3, code.count("fun xml(body: Id.Post.Body)"), code)
    }

    test("an operation below a parameter that is not an enum declares its own types") {
        val code = result().code("Users")
        assertContains(code, "public class IdPath internal constructor(")
        assertContains(code, "fun json(body: Body)")
        assertContains(code, "fun xml(body: Body)")
        assertEquals(1, code.count("public data class Body("), code)
        assertFalse("object" in code, code)
    }
}

internal val expandedPathParameterTypesDocument = $$"""
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/v1/{service}": { "post": {
          "parameters": [ { "name": "service", "in": "path", "required": true, "schema": { "type": "string", "enum": ["payments", "bulk"] } } ],
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
            "application/xml": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/verify/{format}": {
          "parameters": [ { "name": "format", "in": "path", "required": true, "schema": { "type": "string", "enum": ["json", "xml"] } } ],
          "post": {
            "requestBody": { "required": true, "content": { "application/x-www-form-urlencoded": { "schema": {
              "type": "object", "properties": { "type": { "type": "string", "enum": ["a", "b"] } } } } } },
            "responses": { "204": { "description": "ok" } }
          }
        },
        "/{format}": { "post": {
          "parameters": [ { "name": "format", "in": "path", "required": true, "schema": { "type": "string", "enum": ["json", "xml"] } } ],
          "requestBody": { "required": true, "content": { "application/x-www-form-urlencoded": { "schema": {
            "type": "object", "properties": { "type": { "type": "string", "enum": ["text", "binary"] } } } } } },
          "responses": { "200": { "description": "ok" } }
        } },
        "/shops/{kind}/items/{id}": { "put": {
          "parameters": [
            { "name": "kind", "in": "path", "required": true, "schema": { "type": "string", "enum": ["retail", "wholesale"] } },
            { "name": "id", "in": "path", "required": true, "schema": { "type": "string" } }
          ],
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "object", "properties": { "name": { "type": "string" } } } },
            "application/xml": { "schema": { "type": "object", "properties": { "name": { "type": "string" } } } } } },
          "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": {
            "type": "object", "properties": { "state": { "type": "string", "enum": ["new", "used"] } } } } } } }
        } },
        "/taken/{service}": { "post": {
          "parameters": [ { "name": "service", "in": "path", "required": true, "schema": { "type": "string", "enum": ["payments", "bulk"] } } ],
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
            "application/xml": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/taken/service": { "get": { "responses": { "204": { "description": "ok" } } } },
        "/modes/{mode}": { "post": {
          "parameters": [ { "name": "mode", "in": "path", "required": true, "schema": { "type": "string", "enum": ["mode", "other"] } } ],
          "requestBody": { "required": true, "content": { "application/x-www-form-urlencoded": { "schema": {
            "type": "object", "properties": { "level": { "type": "string", "enum": ["low", "high"] } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/reports/{period}": { "get": {
          "parameters": [
            { "name": "period", "in": "path", "required": true, "schema": { "type": "string", "enum": ["daily", "weekly"] } },
            { "name": "sort", "in": "query", "schema": { "type": "string", "enum": ["asc", "desc"] } }
          ],
          "responses": { "204": { "description": "ok" } }
        } },
        "/v2/{payment-service}/{payment-product}": { "post": {
          "parameters": [
            { "name": "payment-service", "in": "path", "required": true, "schema": { "type": "string", "enum": ["payments", "bulk-payments"] } },
            { "name": "payment-product", "in": "path", "required": true, "schema": { "type": "string", "enum": ["sepa", "target-2"] } }
          ],
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
            "application/xml": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/accounts/{id}": { "post": {
          "parameters": [ { "name": "id", "in": "path", "required": true, "schema": {
            "oneOf": [ { "type": "string", "enum": ["me", "all"] }, { "type": "integer" } ] } } ],
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
            "application/xml": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/users/{id}": { "post": {
          "parameters": [ { "name": "id", "in": "path", "required": true, "schema": { "type": "string" } } ],
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
            "application/xml": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } }
      }
    }
    """.trimIndent()
