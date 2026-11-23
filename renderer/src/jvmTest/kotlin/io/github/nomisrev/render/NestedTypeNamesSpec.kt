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

/**
 * A property and the type it declares inline never have one name (`issues/property-name-equals-nested-class-name.md`):
 * Kotlin does not allow a property and a nested class of one name in one class. The name of a property capitalised is
 * the name of its type, which a key that starts with a digit or a symbol has no letter for. The type of such a key is
 * named so:
 *
 * 1. a key that starts with a symbol drops it and capitalises the rest: `Context` for `@context`, `Template` for
 *    `$template`, `VrrpGroup` for `{vrrp_group}`;
 * 2. when that name is taken (by the type of another property, or by a property), `@` is spelled `At` and `$` is
 *    spelled `Dollar`: `AtContext` for `@context` next to `context`;
 * 3. a key that starts with a digit is named after the class that declares the type: `Hours0` for `0` in `Hours`,
 *    `OpeningHours0` in `OpeningHours`. The property is `_0`, as it always was;
 * 4. a type that would still have the name of a property of its class is numbered (`Foo2` for `Foo` next to `FOO`).
 *
 * Properties of one Kotlin name spell `$` as they spell `@`: `dollarId` for `$id` next to `id`. A class without such a
 * key is generated as it always was (`Control`). `NestedTypeNamesRuntimeTest` decodes and encodes the classes.
 *
 * - `Hours`: `0`, `1` and `14` declare objects, and the object of `1` has a key `2` of its own.
 * - `OpeningHours`: edrv.io's shape, `0` and `6` are arrays of inline objects.
 * - `Collection`: getpostman.com's shape, a UUID as a key.
 * - `Linked`, `Classification`, `Vrrp`: `@context` (an object), `$template` (an enum), `{vrrp_group}` (an object).
 * - `BothContexts`: `@context` next to `context`, both objects. `DollarId`: `$id` next to `id`.
 * - `Slot`: `0` is a union. `Capital`: `Foo`, an object, next to `FOO`.
 */
val nestedTypeNamesSpec by testSuite {
    renderSpec(nestedTypeNamesDocument, "client/nested-type-names") { apiTree, config ->
        apiTree.render(config)
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun result(): GenerationResult =
        OpenAPI.fromJson(nestedTypeNamesDocument).toApiTree().renderWithDiagnostics(config)

    fun GenerationResult.code(name: String): String = files.single { it.name == name }.toString()

    /** The declaration of each property of this code: `name: Type`, without its default. */
    fun String.properties(): List<String> =
        Regex("""public val (\S+: [^=\n]+?)(?: = [^\n]+)?,\n""").findAll(this).map { it.groupValues[1] }.toList()

    /** The types this code declares: `data class Name`, `enum class Name`, `sealed interface Name`. */
    fun String.declarations(): List<String> =
        Regex("""public ((?:data |enum |value |sealed )?(?:class|interface|object) \w+)""")
            .findAll(this).map { it.groupValues[1] }.toList()

    test("the type of a key that starts with a digit is named after the class that declares it") {
        val hours = result().code("Hours")
        assertEquals(
            listOf("_0: Hours0?", "_1: Hours1?", "_14: Hours14?", "`open`: String?", "close: String?", "_2: Hours12?", "note: String?", "`open`: String?"),
            hours.properties(),
        )
        assertEquals(
            listOf("data class Hours", "data class Hours0", "data class Hours1", "data class Hours12", "data class Hours14"),
            hours.declarations(),
        )
        assertContains(hours, """@SerialName("0")""")
        assertContains(hours, """@SerialName("14")""")
    }

    test("the items of an array under a key that starts with a digit are named the same way") {
        val openingHours = result().code("OpeningHours")
        assertEquals(
            listOf("_0: List<OpeningHours0>?", "_6: List<OpeningHours6>?"),
            openingHours.properties().filter { it.startsWith("_") },
        )
        assertEquals(
            listOf("data class OpeningHours", "data class OpeningHours0", "data class OpeningHours6"),
            openingHours.declarations(),
        )
    }

    test("the type of a key that is a UUID is the class that declares it and the key") {
        val collection = result().code("Collection")
        assertEquals(
            listOf("_2a9b8fa888b74f6eA2d10f0a5b3c9d1e: Collection2a9b8fa888b74f6eA2d10f0a5b3c9d1e?", "name: String?"),
            collection.properties(),
        )
        assertContains(collection, "public data class Collection2a9b8fa888b74f6eA2d10f0a5b3c9d1e(")
    }

    test("the type of a key that starts with a symbol drops the symbol and is capitalised") {
        val result = result()
        val linked = result.code("Linked")
        assertContains(linked, "public val context: Context? = null,")
        assertContains(linked, "public data class Context(")
        val classification = result.code("Classification")
        assertContains(classification, "public val template: Template? = null,")
        assertContains(classification, "public enum class Template(")
        val vrrp = result.code("Vrrp")
        assertContains(vrrp, "public val vrrpGroup: VrrpGroup? = null,")
        assertContains(vrrp, "public data class VrrpGroup(")
    }

    test("the symbol is spelled when the name without it is the type of another property") {
        val both = result().code("BothContexts")
        assertEquals(
            listOf("atContext: AtContext?", "context: Context?", "vocab: String?", "plain: String?"),
            both.properties(),
        )
        assertEquals(
            listOf("data class BothContexts", "data class AtContext", "data class Context"),
            both.declarations(),
        )
    }

    test("properties of one Kotlin name spell a dollar sign") {
        val dollarId = result().code("DollarId")
        assertEquals(listOf("dollarId: String?", "id: String?"), dollarId.properties())
        assertContains(dollarId, "@SerialName(\"\${'$'}id\")")
    }

    test("a union under a key that starts with a digit is named after the class that declares it") {
        val slot = result().code("Slot")
        assertContains(slot, "public val _0: Slot0? = null,")
        assertContains(slot, "public sealed interface Slot0 {")
        assertContains(slot, ") : Slot0")
        assertFalse(Regex("""\b_0\b(?!:)""") in slot, slot)
    }

    test("a type that has the name of a property of its class is numbered") {
        val capital = result().code("Capital")
        assertEquals(listOf("Foo: Foo2?", "FOO: String?", "a: String?"), capital.properties())
        assertEquals(listOf("data class Capital", "data class Foo2"), capital.declarations())
    }

    test("no class has a property with the name of a type it declares") {
        result().files.forEach { file ->
            val code = file.toString()
            val properties = Regex("""\bval `?(\w+)`?:""").findAll(code).map { it.groupValues[1] }.toSet()
            val types = Regex("""\b(?:class|interface|object) (\w+)""").findAll(code).map { it.groupValues[1] }.toSet()
            assertEquals(emptySet(), properties intersect types, "${file.name}:\n$code")
            types.forEach { type -> assertEquals(type.replaceFirstChar(Char::uppercase), type, "${file.name}:\n$code") }
        }
    }

    test("a class without such a key is generated as it always was, without a warning") {
        val result = result()
        val control = result.code("Control")
        assertEquals(
            listOf(
                "firstName: String?", "address: Address?", "kind: Kind?", "tags: List<Tags>?", "choice: Choice?",
                "street: String?", "label: String?",
            ),
            control.properties().filterNot { it.startsWith("`value`") },
        )
        assertFalse(result.diagnostics.any { "Control" in it.message }, result.diagnostics.toString())
        assertEquals(
            listOf("BothContexts", "DollarId", "Capital"),
            result.diagnostics.map { it.message.substringAfter("Class ").substringBefore(":") },
        )
    }
}

internal val nestedTypeNamesDocument = $$"""
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/all": { "get": {
          "responses": { "200": { "description": "ok", "content": { "application/json": {
            "schema": { "$ref": "#/components/schemas/Everything" } } } } }
        } }
      },
      "components": { "schemas": {
        "Everything": { "type": "object", "properties": {
          "hours": { "$ref": "#/components/schemas/Hours" },
          "openingHours": { "$ref": "#/components/schemas/OpeningHours" },
          "collection": { "$ref": "#/components/schemas/Collection" },
          "linked": { "$ref": "#/components/schemas/Linked" },
          "classification": { "$ref": "#/components/schemas/Classification" },
          "vrrp": { "$ref": "#/components/schemas/Vrrp" },
          "bothContexts": { "$ref": "#/components/schemas/BothContexts" },
          "dollarId": { "$ref": "#/components/schemas/DollarId" },
          "slot": { "$ref": "#/components/schemas/Slot" },
          "capital": { "$ref": "#/components/schemas/Capital" },
          "control": { "$ref": "#/components/schemas/Control" } } },
        "Hours": { "type": "object", "properties": {
          "0": { "type": "object", "properties": { "open": { "type": "string" } } },
          "1": { "type": "object", "properties": {
            "close": { "type": "string" },
            "2": { "type": "object", "properties": { "note": { "type": "string" } } } } },
          "14": { "type": "object", "properties": { "open": { "type": "string" } } } } },
        "OpeningHours": { "type": "object", "properties": {
          "0": { "type": "array", "items": { "type": "object", "properties": {
            "open": { "type": "string" }, "close": { "type": "string" } } } },
          "6": { "type": "array", "items": { "type": "object", "properties": { "open": { "type": "string" } } } } } },
        "Collection": { "type": "object", "properties": {
          "2a9b8fa8-88b7-4f6e-a2d1-0f0a5b3c9d1e": { "type": "object", "properties": { "name": { "type": "string" } } } } },
        "Linked": { "type": "object", "properties": {
          "@context": { "type": "object", "properties": { "vocab": { "type": "string" } } },
          "name": { "type": "string" } } },
        "Classification": { "type": "object", "properties": {
          "$template": { "type": "string", "enum": ["securityClassification", "other"] } } },
        "Vrrp": { "type": "object", "properties": {
          "{vrrp_group}": { "type": "object", "properties": { "priority": { "type": "integer", "format": "int32" } } } } },
        "BothContexts": { "type": "object", "properties": {
          "@context": { "type": "object", "properties": { "vocab": { "type": "string" } } },
          "context": { "type": "object", "properties": { "plain": { "type": "string" } } } } },
        "DollarId": { "type": "object", "properties": {
          "$id": { "type": "string" }, "id": { "type": "string" } } },
        "Slot": { "type": "object", "properties": {
          "0": { "oneOf": [ { "type": "string" }, { "type": "integer", "format": "int32" } ] } } },
        "Capital": { "type": "object", "properties": {
          "Foo": { "type": "object", "properties": { "a": { "type": "string" } } },
          "FOO": { "type": "string" } } },
        "Control": { "type": "object", "properties": {
          "first-name": { "type": "string" },
          "address": { "type": "object", "properties": { "street": { "type": "string" } } },
          "kind": { "type": "string", "enum": ["a", "b"] },
          "tags": { "type": "array", "items": { "type": "object", "properties": { "label": { "type": "string" } } } },
          "choice": { "oneOf": [ { "type": "string" }, { "type": "integer", "format": "int32" } ] } } }
      } }
    }
    """.trimIndent()
