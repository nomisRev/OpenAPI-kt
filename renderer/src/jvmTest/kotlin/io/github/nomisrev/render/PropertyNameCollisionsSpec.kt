package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.GenerationDiagnosticSeverity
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

private const val ADVICE =
    "Each has its own name on the wire; check that the document means them to be different properties."

/**
 * Two properties of one schema whose JSON names are one Kotlin name (`issues/property-kotlin-name-collisions.md`) are
 * both properties of the class, each with its own name on the wire. The names of a class are given out together:
 *
 * 1. a property whose JSON name is a Kotlin identifier has that name as written (`id`, `caller_name`, `_version`);
 * 2. the first of the others keeps the camel case name (`callerName` for `caller-name`), when it is still free;
 * 3. a property that starts with `@` or `$` spells it `at` or `dollar` (`atId` for `@id`, `dollarType` for `$type`);
 * 4. what is left is numbered in the order of the document (`xAxis2` for `x-axis` next to `xAxis`).
 *
 * A class without such properties is generated as it always was (`Control`), and each class with them is one warning.
 * `PropertyNameCollisionsRuntimeTest` decodes and encodes the classes.
 *
 * - `AtId` to `Prefs`: one pair each. `ThreeWay`: `@type`, `type` and `$type`.
 * - `Alert`: alertersystem.com's shape, a required `@id` next to an optional and nullable `id`.
 * - `Caller`: nexmo.com:number-insight's shape, each property of a pair declares an inline enum, or an inline object.
 * - `Shape`: a discriminated base whose properties are a pair, members of the sealed interface under the names its
 *   cases give them, and a case, `Square`, with a pair of its own.
 * - `POST /calls`: an inline body with a pair, whose properties are the arguments of the operation.
 */
val propertyNameCollisionsSpec by testSuite {
    renderSpec(propertyNameCollisionsDocument, "client/property-name-collisions") { apiTree, config ->
        apiTree.render(config)
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun result(): GenerationResult =
        OpenAPI.fromJson(propertyNameCollisionsDocument).toApiTree().renderWithDiagnostics(config)

    fun GenerationResult.code(name: String): String = files.single { it.name == name }.toString()

    /** The constructor parameters of the class [name] of this code: `@SerialName` and name, in order. */
    fun String.properties(name: String): List<String> {
        val body = substringAfter("class $name(").let { it.substring(0, Regex("\n\\s*\\)").find(it)!!.range.first) }
        return Regex("""(?:@SerialName\("([^"]+)"\)\s+)?(?:@\w+(?:\([^)]*\))?\s+)*(?:public )?(?:override )?val (\S+):""")
            .findAll(body)
            .map { match -> match.groupValues[2] + match.groupValues[1].let { if (it.isEmpty()) "" else " <- $it" } }
            .toList()
    }

    test("each property of a pair has its own Kotlin name and its own name on the wire") {
        val result = result()
        assertEquals(listOf("atId <- @id", "id"), result.code("AtId").properties("AtId"))
        assertEquals(listOf("callerName <- caller-name", "caller_name"), result.code("CallerName").properties("CallerName"))
        assertEquals(listOf("_version", "version"), result.code("Version").properties("Version"))
        assertEquals(listOf("xAxis2 <- x-axis", "xAxis"), result.code("Axis").properties("Axis"))
        assertEquals(listOf("_id", "id"), result.code("UnderscoreId").properties("UnderscoreId"))
        assertEquals(
            listOf("prefsBackground <- prefs/background", "prefs_background"),
            result.code("Prefs").properties("Prefs"),
        )
    }

    test("three properties of one Kotlin name: the identifier, the one spelled 'at' and the one spelled 'dollar'") {
        assertEquals(
            listOf("atType <- @type", "type", "dollarType <- \${'\$'}type", "name"),
            result().code("ThreeWay").properties("ThreeWay"),
        )
    }

    test("a required property next to an optional and nullable one keeps its own type and default") {
        val alert = result().code("Alert")
        assertEquals(listOf("atId <- @id", "id"), alert.properties("Alert"))
        assertContains(alert, "public val atId: String,")
        assertTrue(Regex("""public val id: Optional<String\??> = Optional\.Absent,""") in alert, alert)
    }

    test("the inline types of the properties of a pair are different classes") {
        val caller = result().code("Caller")
        assertEquals(
            listOf("callerType <- caller-type", "caller_type", "callerInfo <- caller-info", "caller_info"),
            caller.properties("Caller"),
        )
        assertContains(caller, "public val callerType: CallerType? = null,")
        assertContains(caller, "public val caller_type: Caller_type? = null,")
        assertContains(caller, "public val callerInfo: CallerInfo? = null,")
        assertContains(caller, "public val caller_info: Caller_info? = null,")
        listOf("enum class CallerType(", "enum class Caller_type(", "data class CallerInfo(", "data class Caller_info(")
            .forEach { declaration ->
                assertEquals(1, caller.split(declaration).size - 1, "'$declaration' is declared once:\n$caller")
            }
    }

    test("a discriminated base and its cases name the properties of a pair alike") {
        val shape = result().code("Shape")
        assertContains(shape, "public val xAxis2: Int?")
        assertContains(shape, "public val xAxis: Int?")
        val circle = shape.properties("Circle")
        assertTrue(circle.containsAll(listOf("radius", "xAxis2 <- x-axis", "xAxis")), circle.toString())
        val square = shape.properties("Square")
        assertTrue(
            square.containsAll(listOf("sideLength <- side-length", "side_length", "xAxis2 <- x-axis", "xAxis")),
            square.toString(),
        )
        assertEquals(square.distinct(), square)
        assertContains(shape, "override val xAxis2: Int? = null,")
        assertContains(shape, "override val xAxis: Int? = null,")
    }

    test("the arguments of a flattened body are named as the properties of the body") {
        val calls = result().code("Calls")
        assertEquals(listOf("callerName <- caller-name", "caller_name", "to"), calls.properties("Body"))
        assertContains(calls, "callerName: String? = null,")
        assertContains(calls, "caller_name: String? = null,")
        assertContains(calls, "callerName = callerName")
        assertContains(calls, "caller_name = caller_name")
        assertFalse("callerName2" in calls, calls)
    }

    test("a class without such properties is generated as it always was, without a warning") {
        val result = result()
        assertEquals(
            listOf("firstName <- first-name", "lastName <- last_name", "id <- @id"),
            result.code("Control").properties("Control"),
        )
        assertFalse(result.diagnostics.any { "Control" in it.message }, result.diagnostics.toString())
    }

    test("each class with such properties is one warning that names the properties and their Kotlin names") {
        val diagnostics = result().diagnostics
        assertTrue(diagnostics.all { it.severity == GenerationDiagnosticSeverity.Warning }, diagnostics.toString())
        assertEquals(
            setOf(
                "Class AtId: properties '@id' and 'id' have the Kotlin name 'id', so they are generated as 'atId' " +
                    "and 'id'. $ADVICE",
                "Class CallerName: properties 'caller-name' and 'caller_name' have the Kotlin name 'callerName', so " +
                    "they are generated as 'callerName' and 'caller_name'. $ADVICE",
                "Class Version: properties '_version' and 'version' have the Kotlin name 'version', so they are " +
                    "generated as '_version' and 'version'. $ADVICE",
                "Class Axis: properties 'x-axis' and 'xAxis' have the Kotlin name 'xAxis', so they are generated as " +
                    "'xAxis2' and 'xAxis'. $ADVICE",
                "Class UnderscoreId: properties '_id' and 'id' have the Kotlin name 'id', so they are generated as " +
                    "'_id' and 'id'. $ADVICE",
                "Class Prefs: properties 'prefs/background' and 'prefs_background' have the Kotlin name " +
                    "'prefsBackground', so they are generated as 'prefsBackground' and 'prefs_background'. $ADVICE",
                "Class ThreeWay: properties '@type', 'type' and '\$type' have the Kotlin name 'type', so they are " +
                    "generated as 'atType', 'type' and 'dollarType'. $ADVICE",
                "Class Alert: properties '@id' and 'id' have the Kotlin name 'id', so they are generated as 'atId' " +
                    "and 'id'. $ADVICE",
                "Class Caller: properties 'caller-type' and 'caller_type' have the Kotlin name 'callerType', so they " +
                    "are generated as 'callerType' and 'caller_type'; properties 'caller-info' and 'caller_info' " +
                    "have the Kotlin name 'callerInfo', so they are generated as 'callerInfo' and 'caller_info'. $ADVICE",
                "Class Shape.Circle: properties 'x-axis' and 'xAxis' have the Kotlin name 'xAxis', so they are " +
                    "generated as 'xAxis2' and 'xAxis'. $ADVICE",
                "Class Shape.Square: properties 'x-axis' and 'xAxis' have the Kotlin name 'xAxis', so they are " +
                    "generated as 'xAxis2' and 'xAxis'; properties 'side-length' and 'side_length' have the Kotlin " +
                    "name 'sideLength', so they are generated as 'sideLength' and 'side_length'. $ADVICE",
                "Class Calls.Post.Body: properties 'caller-name' and 'caller_name' have the Kotlin name " +
                    "'callerName', so they are generated as 'callerName' and 'caller_name'. $ADVICE",
            ),
            diagnostics.map { it.message }.toSet(),
        )
        assertEquals(12, diagnostics.size, "one warning for each class: $diagnostics")
        assertContains(
            diagnostics.map { it.message },
            "Class CallerName: properties 'caller-name' and 'caller_name' have the Kotlin name 'callerName', so they " +
                "are generated as 'callerName' and 'caller_name'. Each has its own name on the wire; check that the " +
                "document means them to be different properties.",
        )
    }
}

internal val propertyNameCollisionsDocument = $$"""
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/all": { "get": {
          "responses": { "200": { "description": "ok", "content": { "application/json": {
            "schema": { "$ref": "#/components/schemas/Everything" } } } } }
        } },
        "/calls": { "post": {
          "requestBody": { "required": true, "content": { "application/json": { "schema": {
            "type": "object", "required": ["to"], "properties": {
              "caller-name": { "type": "string" },
              "caller_name": { "type": "string" },
              "to": { "type": "string" } } } } } },
          "responses": { "204": { "description": "ok" } }
        } }
      },
      "components": { "schemas": {
        "Everything": { "type": "object", "properties": {
          "atId": { "$ref": "#/components/schemas/AtId" },
          "callerName": { "$ref": "#/components/schemas/CallerName" },
          "version": { "$ref": "#/components/schemas/Version" },
          "axis": { "$ref": "#/components/schemas/Axis" },
          "underscoreId": { "$ref": "#/components/schemas/UnderscoreId" },
          "prefs": { "$ref": "#/components/schemas/Prefs" },
          "threeWay": { "$ref": "#/components/schemas/ThreeWay" },
          "alert": { "$ref": "#/components/schemas/Alert" },
          "caller": { "$ref": "#/components/schemas/Caller" },
          "shape": { "$ref": "#/components/schemas/Shape" },
          "control": { "$ref": "#/components/schemas/Control" } } },
        "AtId": { "type": "object", "properties": {
          "@id": { "type": "string" }, "id": { "type": "string" } } },
        "CallerName": { "type": "object", "properties": {
          "caller-name": { "type": "string" }, "caller_name": { "type": "string" } } },
        "Version": { "type": "object", "properties": {
          "_version": { "type": "string" }, "version": { "type": "string" } } },
        "Axis": { "type": "object", "properties": {
          "x-axis": { "type": "string" }, "xAxis": { "type": "string" } } },
        "UnderscoreId": { "type": "object", "properties": {
          "_id": { "type": "string" }, "id": { "type": "string" } } },
        "Prefs": { "type": "object", "properties": {
          "prefs/background": { "type": "string" }, "prefs_background": { "type": "string" } } },
        "ThreeWay": { "type": "object", "properties": {
          "@type": { "type": "string" }, "type": { "type": "string" }, "$type": { "type": "string" },
          "name": { "type": "string" } } },
        "Alert": { "type": "object", "required": ["@id"], "properties": {
          "@id": { "type": "string" }, "id": { "type": "string", "nullable": true } } },
        "Caller": { "type": "object", "properties": {
          "caller-type": { "type": "string", "enum": ["business", "consumer"] },
          "caller_type": { "type": "string", "enum": ["landline", "mobile"] },
          "caller-info": { "type": "object", "properties": { "first": { "type": "string" } } },
          "caller_info": { "type": "object", "properties": { "second": { "type": "string" } } } } },
        "Shape": {
          "type": "object", "required": ["kind"],
          "discriminator": { "propertyName": "kind", "mapping": {
            "circle": "#/components/schemas/Circle", "square": "#/components/schemas/Square" } },
          "properties": {
            "kind": { "type": "string" },
            "x-axis": { "type": "integer", "format": "int32" },
            "xAxis": { "type": "integer", "format": "int32" } } },
        "Circle": { "allOf": [
          { "$ref": "#/components/schemas/Shape" },
          { "type": "object", "properties": { "radius": { "type": "integer", "format": "int32" } } } ] },
        "Square": { "allOf": [
          { "$ref": "#/components/schemas/Shape" },
          { "type": "object", "properties": {
            "side-length": { "type": "integer", "format": "int32" },
            "side_length": { "type": "integer", "format": "int32" } } } ] },
        "Control": { "type": "object", "properties": {
          "first-name": { "type": "string" }, "last_name": { "type": "string" }, "@id": { "type": "string" } } }
      } }
    }
    """.trimIndent()
