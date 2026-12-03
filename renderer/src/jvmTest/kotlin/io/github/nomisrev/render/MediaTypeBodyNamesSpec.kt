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
import kotlin.test.assertTrue

/**
 * The inline types of the request bodies of an operation with several request media types, each of which is sent by
 * a method of its own (`RequestMediaTypeMethodsSpec`). Every method takes the type of its own body, and every such
 * type is declared:
 *
 * - Equal inline types are declared once, under the name of a body that is the only one, `Body`.
 * - Different inline types are each declared and named after their media type, as their methods are: `JsonBody`,
 *   `XmlBody`, `FormBody`, `MultipartBody`. All of them, so that no name depends on the order of `content`.
 * - Next to them, the one type that several media types share is `Body`. The inline types that it and another body
 *   both have, or that two other bodies have, are declared in that class: there is one `Body`.
 * - A form and a multipart form are arguments and no type themselves. The inline types of their fields are those of
 *   the properties of the object next to them where they are equal. Where one is not, the form differs from the
 *   object: it declares the types of its fields in a namespace named after it, `FormBody`, and the inline type of a
 *   property that both have, and that is equal in each, is declared once, in `Body`.
 * - A `oneOf` body is an overload per case, and declares its inline cases in the class of the operation.
 * - A form whose schema is a `$ref` to a component has the types of the properties of that component.
 *
 * `MediaTypeBodyNamesRuntimeTest` sends each of them.
 *
 * - `/equal`: one inline object as JSON and as XML: `json(body: Body)`, `xml(body: Body)`, one `Body`.
 * - `/different`: an object with `a` as JSON and one with `b` as XML: `JsonBody` and `XmlBody`.
 * - `/remove-bg`: an object as JSON next to a multipart form with the same enum `size` and a file where the object
 *   has a string: the form declares no type the object has not, so `Body`, and `multipart(size: Body.Size)`.
 * - `/click-meter`: one component as JSON and as a form: `form(protocol: Conversion.Protocol)`.
 * - `/shutterstock`: a component as JSON next to an inline form with an enum: `form(grantType: Body.GrantType)`.
 * - `/token`: an inline object as JSON next to an inline form, with `expires` a boolean in one and an enum in the
 *   other, one enum `realm` and two different enums `scope`: `JsonBody`, `FormBody.Expires`, one `Body.Realm`,
 *   `JsonBody.Scope` and `FormBody.Scope`.
 * - `/one-of-or-text`: a `oneOf` of two inline objects as JSON next to a string: `json(body: A)`, `json(body: B)`.
 * - `/one-of-or-multipart`: that `oneOf` next to a multipart form with an inline enum and an inline object:
 *   `multipart(kind: Body.Kind, meta: Body.Meta)`.
 * - `/ref-or-xml`: a component as JSON next to an inline object as XML, which is not the default body: `Body`.
 * - `/three`: one object as JSON and as XML next to another as YAML: `Body` and `YamlBody`.
 * - `/shared-enum`: one object as JSON, as XML and as YAML next to another as CBOR, with one enum `realm` in both and
 *   two different enums `scope`: `Body` with `Body.Realm` and `Body.Scope`, and `CborBody` with `CborBody.Scope`.
 * - `/shared-outside`: one object as JSON and as XML, next to two others as YAML and as CBOR that both have an enum
 *   `mode` it has not: `Body.Mode`, declared in the class `Body`.
 * - `/two-shared`: one object as JSON and as XML and another as YAML and as CBOR. Only one can be `Body`, which is
 *   not decided: `JsonXmlBody` and `CborYamlBody`.
 * - `/every-media-type`: an object as JSON next to another under the range of every media type: `JsonBody` and `AnyBody`.
 * - `/lists`: one list of inline objects as JSON and as XML: one `Item`.
 * - `/one-of-twice`: a `oneOf` as JSON and another as XML, with an equal case `B` and two different cases named `A`:
 *   one `B`, and `JsonA` and `XmlA`.
 * - `/shops/{kind}`: the two different objects below a path parameter that is an enum, whose holder declares them
 *   once for the operations of its values: `Kind.Post.JsonBody` and `Kind.Post.XmlBody`.
 * - `/last`: a response that is a `$ref` into the XML body of `/different` is the class that operation declares
 *   for it, `Different.Post.XmlBody`.
 * - `/single`: one media type: the body is taken as arguments, as it always was.
 */
val mediaTypeBodyNamesSpec by testSuite {
    renderSpec(mediaTypeBodyNamesDocument, "client/media-type-body-names") { apiTree, config ->
        apiTree.render(config)
    }

    suspend fun generated(document: String = mediaTypeBodyNamesDocument): List<String> {
        val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))
        return OpenAPI.fromJson(document).toApiTree().renderWithDiagnostics(config).files.map { it.toString() }
    }

    /** The file of the operation class of [path], which is the only class of its file. */
    fun List<String>.fileOf(path: String): String = single { "public class $path internal constructor" in it }

    /** The signatures of the functions of the operation class of [path]. */
    fun List<String>.functionsOf(path: String): List<String> = fileOf(path).signatures()

    /** How often [declaration], `class Body` or `enum class Size`, is declared in this file. */
    fun String.count(declaration: String): Int = Regex("""\b${Regex.escape(declaration)}\b""").findAll(this).count()

    /** The properties of the data class [name] of this file: `a: String?`. */
    fun String.dataClass(name: String): List<String> =
        substringAfter("public data class $name(", "").lines().drop(1).takeWhile { !it.trim().startsWith(")") }
            .mapNotNull { Regex("""val (\w+: [^=,]+?)(?: =.*)?,?$""").find(it.trim())?.groupValues?.get(1) }

    test("every type of the signature of a method is declared") {
        val files = generated()
        val declared = files.flatMap { file ->
            Regex("""\b(?:class|object|interface)\s+([A-Z][A-Za-z0-9_]*)""").findAll(file).map { it.groupValues[1] }
        }.toSet() + setOf("String", "Long", "Boolean", "ByteArray", "List", "HttpRequestBuilder", "Unit")
        val signatures = files.filter { "internal constructor" in it }.flatMap { file -> file.signatures().map { it to file } }
        assertTrue(signatures.size >= 35, "Expected the methods of every operation, found ${signatures.map { it.first }}")
        signatures.forEach { [signature, file] ->
            Regex("""\b[A-Z][A-Za-z0-9_]*""").findAll(signature.substringAfter("(")).map { it.value }.forEach { name ->
                assertTrue(name in declared, "$name of `$signature` is not declared in:\n$file")
            }
        }
    }

    test("equal inline objects of two media types are one Body") {
        val files = generated()
        assertEquals(listOf("fun json(body: Body)", "fun xml(body: Body)"), files.functionsOf("Equal"))
        assertEquals(1, files.fileOf("Equal").count("class Body"))
        assertEquals(listOf("a: String?"), files.fileOf("Equal").dataClass("Body"))
    }

    test("different inline objects of two media types are each declared, named after their media type") {
        val files = generated()
        assertEquals(listOf("fun json(body: JsonBody)", "fun xml(body: XmlBody)"), files.functionsOf("Different"))
        val file = files.fileOf("Different")
        assertEquals(listOf("a: String?"), file.dataClass("JsonBody"))
        assertEquals(listOf("b: Long?"), file.dataClass("XmlBody"))
        assertEquals(0, file.count("class Body"))
    }

    test("the names of different inline objects do not depend on the order of the media types") {
        fun document(first: String, second: String) = """
            {"openapi":"3.0.3","info":{"title":"Api","version":"1"},"paths":{"/different":{"post":{
              "requestBody":{"required":true,"content":{$first,$second}},"responses":{"204":{"description":"ok"}}}}}}
        """.trimIndent()
        val json = """"application/json":{"schema":{"type":"object","properties":{"a":{"type":"string"}}}}"""
        val xml = """"application/xml":{"schema":{"type":"object","properties":{"b":{"type":"integer"}}}}"""
        listOf(document(json, xml), document(xml, json)).forEach { document ->
            val file = generated(document).fileOf("Different")
            assertEquals(setOf("fun json(body: JsonBody)", "fun xml(body: XmlBody)"), generated(document).functionsOf("Different").toSet())
            assertEquals(listOf("a: String?"), file.dataClass("JsonBody"))
            assertEquals(listOf("b: Long?"), file.dataClass("XmlBody"))
        }
    }

    test("the equal enum of an object and of a multipart form next to it is the one of the object") {
        val files = generated()
        assertEquals(
            listOf("fun json(body: Body)", "fun multipart(size: Body.Size? = null, imageFile: ByteArray? = null)", "fun multipartFiles(size: Body.Size? = null, imageFile: FilePart? = null)"),
            files.functionsOf("RemoveBg"),
        )
        val file = files.fileOf("RemoveBg")
        assertEquals(listOf("size: Size?", "imageUrl: String?"), file.dataClass("Body"))
        assertEquals(1, file.count("enum class Size"))
        assertEquals(1, file.count("class Body"))
        assertEquals(0, file.count("object Body"))
    }

    test("a form that is a reference to a component takes the types of that component") {
        val files = generated()
        assertEquals(
            listOf("fun json(body: Conversion)", "fun form(name: String, protocol: Conversion.Protocol? = null)"),
            files.functionsOf("ClickMeter"),
        )
        assertEquals(0, files.fileOf("ClickMeter").count("enum class Protocol"))
        assertEquals(1, files.sumOf { it.count("enum class Protocol") })
    }

    test("an inline form next to a component declares the types of its fields") {
        val files = generated()
        assertEquals(
            listOf("fun json(body: AccessToken)", "fun form(grantType: Body.GrantType? = null)"),
            files.functionsOf("Shutterstock"),
        )
        assertEquals(1, files.fileOf("Shutterstock").count("object Body"))
        assertEquals(1, files.fileOf("Shutterstock").count("enum class GrantType"))
    }

    test("an inline form with other types than the object next to it declares its own, and an equal enum once") {
        val files = generated()
        assertEquals(
            listOf(
                "fun json(body: JsonBody)",
                "fun form(expires: FormBody.Expires? = null, realm: Body.Realm? = null, scope: FormBody.Scope? = null)",
            ),
            files.functionsOf("Token"),
        )
        val file = files.fileOf("Token")
        assertEquals(listOf("expires: Boolean?", "realm: Body.Realm?", "scope: Scope?"), file.dataClass("JsonBody"))
        assertEquals(1, file.count("enum class Expires"))
        assertEquals(1, file.count("enum class Realm"))
        assertEquals(2, file.count("enum class Scope"))
        assertEquals(1, file.count("object Body"))
        assertEquals(1, file.count("object FormBody"))
    }

    test("the inline cases of a oneOf next to another media type are declared in the operation") {
        val files = generated()
        assertEquals(
            listOf("fun json(body: A)", "fun json(body: B)", "fun textPlain(body: String)"),
            files.functionsOf("OneOfOrText"),
        )
        assertEquals(1, files.fileOf("OneOfOrText").count("data class A"))
        assertEquals(1, files.fileOf("OneOfOrText").count("data class B"))
        assertEquals(
            listOf("fun json(body: A)", "fun json(body: B)", "fun multipart(kind: Body.Kind? = null, meta: Body.Meta? = null)"),
            files.functionsOf("OneOfOrMultipart"),
        )
        val file = files.fileOf("OneOfOrMultipart")
        assertEquals(1, file.count("object Body"))
        assertEquals(1, file.count("enum class Kind"))
        assertEquals(listOf("note: String?"), file.dataClass("Meta"))
    }

    test("the cases of two oneOf bodies are declared once when equal, and after their media type when they differ") {
        val files = generated()
        assertEquals(
            listOf("fun json(body: JsonA)", "fun json(body: B)", "fun xml(body: XmlA)", "fun xml(body: B)", "fun xml(body: C)"),
            files.functionsOf("OneOfTwice"),
        )
        val file = files.fileOf("OneOfTwice")
        assertEquals(listOf("a: String"), file.dataClass("JsonA"))
        assertEquals(listOf("a: Long"), file.dataClass("XmlA"))
        assertEquals(1, file.count("class B"))
    }

    test("the holder of an enum path parameter declares the body of each media type once") {
        val file = generated().fileOf("Shops")
        assertEquals(
            List(2) { listOf("fun json(body: Kind.Post.JsonBody)", "fun xml(body: Kind.Post.XmlBody)") }.flatten(),
            file.signatures(),
        )
        assertEquals(1, file.count("class JsonBody"))
        assertEquals(1, file.count("class XmlBody"))
    }

    test("a reference into the body of a media type is the class the operation declares for that body") {
        val files = generated()
        assertTrue("public suspend operator fun invoke(): Different.Post.XmlBody" in files.fileOf("Last"))
        // Only the two operations with an XML body declare one: the response declares none.
        assertEquals(2, files.sumOf { it.count("data class XmlBody") })
    }

    test("the inline object of a media type that is not the default one is declared") {
        val files = generated()
        assertEquals(listOf("fun json(body: Pet)", "fun xml(body: Body)"), files.functionsOf("RefOrXml"))
        assertEquals(listOf("a: String?"), files.fileOf("RefOrXml").dataClass("Body"))
    }

    test("two media types with one object next to a third with another") {
        val files = generated()
        assertEquals(
            listOf("fun json(body: Body)", "fun xml(body: Body)", "fun yaml(body: YamlBody)"),
            files.functionsOf("Three"),
        )
        val file = files.fileOf("Three")
        assertEquals(1, file.count("class Body"))
        assertEquals(0, file.count("object Body"))
        assertEquals(0, file.count("class JsonXmlBody"))
        assertEquals(listOf("a: String?"), file.dataClass("Body"))
        assertEquals(listOf("b: Long?"), file.dataClass("YamlBody"))
    }

    test("the enum of the shared body and of the body of one media type is declared once, in the one Body") {
        val files = generated()
        assertEquals(
            listOf("fun json(body: Body)", "fun xml(body: Body)", "fun yaml(body: Body)", "fun cbor(body: CborBody)"),
            files.functionsOf("SharedEnum"),
        )
        val file = files.fileOf("SharedEnum")
        assertEquals(1, file.count("class Body") + file.count("object Body"))
        assertEquals(1, file.count("data class Body"))
        assertEquals(listOf("realm: Realm?", "scope: Scope?", "a: String?"), file.dataClass("Body"))
        assertEquals(listOf("realm: Body.Realm?", "scope: Scope?", "b: Long?"), file.dataClass("CborBody"))
        assertEquals(1, file.count("enum class Realm"))
        assertEquals(2, file.count("enum class Scope"))
    }

    test("the enum that two bodies next to the shared body both have is declared in the one Body") {
        val files = generated()
        assertEquals(
            listOf("fun json(body: Body)", "fun xml(body: Body)", "fun yaml(body: YamlBody)", "fun cbor(body: CborBody)"),
            files.functionsOf("SharedOutside"),
        )
        val file = files.fileOf("SharedOutside")
        assertEquals(1, file.count("class Body") + file.count("object Body"))
        assertEquals(1, file.count("data class Body"))
        assertEquals(listOf("a: String?"), file.dataClass("Body"))
        assertEquals(listOf("mode: Body.Mode?", "b: Long?"), file.dataClass("YamlBody"))
        assertEquals(listOf("mode: Body.Mode?", "c: Long?"), file.dataClass("CborBody"))
        assertEquals(1, file.count("enum class Mode"))
    }

    // Not decided: only one type can be `Body`. Until it is, each has the names of its media types.
    test("two objects that two media types each share have the names of their media types") {
        val files = generated()
        assertEquals(
            listOf("fun json(body: JsonXmlBody)", "fun xml(body: JsonXmlBody)", "fun yaml(body: CborYamlBody)", "fun cbor(body: CborYamlBody)"),
            files.functionsOf("TwoShared"),
        )
        assertEquals(0, files.fileOf("TwoShared").count("class Body"))
    }

    test("the object of the range of every media type is named after any") {
        val files = generated()
        assertEquals(listOf("fun json(body: JsonBody)", "fun any(body: AnyBody)"), files.functionsOf("EveryMediaType"))
        assertEquals(listOf("b: Long?"), files.fileOf("EveryMediaType").dataClass("AnyBody"))
        files.forEach { file -> assertFalse("unnamed" in file.lowercase(), "unnamed is generated:\n$file") }
    }

    test("the equal items of the lists of two media types are one Item") {
        val files = generated()
        assertEquals(listOf("fun json(body: List<Item>)", "fun xml(body: List<Item>)"), files.functionsOf("Lists"))
        assertEquals(1, files.fileOf("Lists").count("class Item"))
    }

    test("an operation with one request media type takes its body as it always did") {
        val files = generated()
        assertEquals(listOf("operator fun invoke(a: String? = null)"), files.functionsOf("Single"))
        assertFalse("JsonBody" in files.fileOf("Single"))
    }
}

/** The signatures of the functions of this file, each in one line and without its return type: `fun json(body: Body)`. */
private fun String.signatures(): List<String> =
    Regex("""public suspend ((?:operator )?fun \w+)\(([^)]*)\)""").findAll(this).map { match ->
        val arguments = match.groupValues[2].lines().joinToString(" ") { it.trim() }.trim().removeSuffix(",")
        "${match.groupValues[1]}($arguments)"
    }.toList()

private val mediaTypeBodyNamesDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/equal": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
            "application/xml": { "schema": { "type": "object", "properties": {
              "a": { "type": "string", "description": "The same property, described." } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/different": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
            "application/xml": { "schema": { "type": "object", "properties": { "b": { "type": "integer" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/remove-bg": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "object", "properties": {
              "size": { "type": "string", "enum": ["auto", "full"] },
              "image_url": { "type": "string" } } } },
            "multipart/form-data": { "schema": { "type": "object", "properties": {
              "size": { "type": "string", "enum": ["auto", "full"] },
              "image_file": { "type": "string", "format": "binary" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/click-meter": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Conversion" } },
            "application/x-www-form-urlencoded": { "schema": { "${'$'}ref": "#/components/schemas/Conversion" } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/shutterstock": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "${'$'}ref": "#/components/schemas/AccessToken" } },
            "application/x-www-form-urlencoded": { "schema": { "type": "object", "properties": {
              "grant_type": { "type": "string", "enum": ["authorization_code", "refresh_token"] } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/token": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "object", "properties": {
              "expires": { "type": "boolean" },
              "realm": { "type": "string", "enum": ["customer", "contributor"] },
              "scope": { "type": "string", "enum": ["user", "licenses"] } } } },
            "application/x-www-form-urlencoded": { "schema": { "type": "object", "properties": {
              "expires": { "type": "string", "enum": ["true", "false"] },
              "realm": { "type": "string", "enum": ["customer", "contributor"] },
              "scope": { "type": "string", "enum": ["user", "purchases"] } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/one-of-or-text": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "oneOf": [
              { "type": "object", "required": ["a"], "properties": { "a": { "type": "string" } } },
              { "type": "object", "required": ["b"], "properties": { "b": { "type": "integer" } } } ] } },
            "text/plain": { "schema": { "type": "string" } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/one-of-or-multipart": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "oneOf": [
              { "type": "object", "required": ["a"], "properties": { "a": { "type": "string" } } },
              { "type": "object", "required": ["b"], "properties": { "b": { "type": "integer" } } } ] } },
            "multipart/form-data": { "schema": { "type": "object", "properties": {
              "kind": { "type": "string", "enum": ["invoice", "receipt"] },
              "meta": { "type": "object", "properties": { "note": { "type": "string" } } } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/ref-or-xml": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "${'$'}ref": "#/components/schemas/Pet" } },
            "application/xml": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/three": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
            "application/xml": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
            "application/yaml": { "schema": { "type": "object", "properties": { "b": { "type": "integer" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/shared-enum": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "object", "properties": {
              "realm": { "type": "string", "enum": ["customer", "contributor"] },
              "scope": { "type": "string", "enum": ["user", "licenses"] },
              "a": { "type": "string" } } } },
            "application/xml": { "schema": { "type": "object", "properties": {
              "realm": { "type": "string", "enum": ["customer", "contributor"] },
              "scope": { "type": "string", "enum": ["user", "licenses"] },
              "a": { "type": "string" } } } },
            "application/yaml": { "schema": { "type": "object", "properties": {
              "realm": { "type": "string", "enum": ["customer", "contributor"] },
              "scope": { "type": "string", "enum": ["user", "licenses"] },
              "a": { "type": "string" } } } },
            "application/cbor": { "schema": { "type": "object", "properties": {
              "realm": { "type": "string", "enum": ["customer", "contributor"] },
              "scope": { "type": "string", "enum": ["user", "purchases"] },
              "b": { "type": "integer" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/shared-outside": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
            "application/xml": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
            "application/yaml": { "schema": { "type": "object", "properties": {
              "mode": { "type": "string", "enum": ["fast", "slow"] },
              "b": { "type": "integer" } } } },
            "application/cbor": { "schema": { "type": "object", "properties": {
              "mode": { "type": "string", "enum": ["fast", "slow"] },
              "c": { "type": "integer" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/two-shared": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
            "application/xml": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
            "application/yaml": { "schema": { "type": "object", "properties": { "b": { "type": "integer" } } } },
            "application/cbor": { "schema": { "type": "object", "properties": { "b": { "type": "integer" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/every-media-type": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
            "*/*": { "schema": { "type": "object", "properties": { "b": { "type": "integer" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/lists": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "array", "items": {
              "type": "object", "properties": { "a": { "type": "string" } } } } },
            "application/xml": { "schema": { "type": "array", "items": {
              "type": "object", "properties": { "a": { "type": "string" } } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/one-of-twice": { "post": {
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "oneOf": [
              { "type": "object", "required": ["a"], "properties": { "a": { "type": "string" } } },
              { "type": "object", "required": ["b"], "properties": { "b": { "type": "integer" } } } ] } },
            "application/xml": { "schema": { "oneOf": [
              { "type": "object", "required": ["a"], "properties": { "a": { "type": "integer" } } },
              { "type": "object", "required": ["b"], "properties": { "b": { "type": "integer" } } },
              { "type": "object", "required": ["c"], "properties": { "c": { "type": "string" } } } ] } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/shops/{kind}": { "post": {
          "parameters": [ { "name": "kind", "in": "path", "required": true,
            "schema": { "type": "string", "enum": ["food", "books"] } } ],
          "requestBody": { "required": true, "content": {
            "application/json": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } },
            "application/xml": { "schema": { "type": "object", "properties": { "b": { "type": "integer" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } },
        "/last": { "get": {
          "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": {
            "${'$'}ref": "#/paths/~1different/post/requestBody/content/application~1xml/schema" } } } } }
        } },
        "/single": { "post": {
          "requestBody": { "required": true, "content": {
            "application/xml": { "schema": { "type": "object", "properties": { "a": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } }
      },
      "components": { "schemas": {
        "Pet": { "type": "object", "required": ["name"], "properties": { "name": { "type": "string" } } },
        "AccessToken": { "type": "object", "properties": { "code": { "type": "string" } } },
        "Conversion": { "type": "object", "required": ["name"], "properties": {
          "name": { "type": "string" },
          "protocol": { "type": "string", "enum": ["http", "https"] } } }
      } }
    }
    """.trimIndent()
