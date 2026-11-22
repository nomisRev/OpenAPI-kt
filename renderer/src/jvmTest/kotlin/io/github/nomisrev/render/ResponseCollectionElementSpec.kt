package io.github.nomisrev.render

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterizedTypeName
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateClientWithDiagnostics
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertContains
import kotlin.test.assertEquals

/**
 * The inline element of a response that is a list or a map is a declared type of its own, with a fixed name: `Item`
 * for the item of a list, `Value` for the value of a map, whether it is an object, a union or an enum. It was referred
 * to by the name of its place, `<Method>.Response`: a name nobody declares when the response is the only one
 * (mist.com, tisane.ai), and the name of the sealed response itself when there is a second one (slack.com), which
 * compiled and decoded no element. `ResponseCollectionElementRuntimeTest` decodes the responses.
 *
 * - `/oneOfDefault`: a list of an inline `oneOf` of two inline objects next to a `default`: a union (slack.com).
 * - `/anyOfDefault`: a list of an inline `anyOf` of two inline objects next to a `default`. Its branches can hold
 *   together, so it is one object with the properties of both (`anyof-combined`), and an `Item` like any object.
 * - `/mapSecond`: a map of an inline object next to a second response.
 * - `/oneOfOnly`, `/anyOfOnly`, `/mapOnly`: the same three as the only response.
 * - `/objects`, `/enums`: a list of an inline object, and of an inline enum.
 * - `/nullable`: a list of an inline object or `null`: the item is nullable in the list.
 * - `/refUnion`: a list of an inline `oneOf` of two components (mist.com).
 * - `/nestedUnion`: a list of lists of an inline `anyOf` of two primitives (tisane.ai).
 * - `/nestedMapUnion`: a list of maps of that union: the element is the value of the innermost collection, a map.
 * - `/different`: two cases with different items, numbered in the order of the document, and a map of the first.
 * - `/unions`: the same with unions: two lists of different unions, and a map of the first.
 * - `/equal`: two cases with equal items, which share one type.
 * - `/range`: a list of an inline object as the body of a range of statuses.
 * - `/mediaTypes`: a list of an inline object as one of two media types of a response.
 * - `/taken`: a list of an inline object in an operation that declares an `Item` already, for a parameter.
 */
val responseCollectionElementSpec by testSuite {
    renderSpec(responseCollectionElementDocument, "client/response-collection-element") { apiTree, config ->
        apiTree.render(config)
    }

    suspend fun generated() = OpenAPI.fromJson(responseCollectionElementDocument).toApiTree().generateClientWithDiagnostics(
        RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
    )

    test("the inline element of a response collection has a fixed name, and the type keeps every level") {
        val result = generated()
        assertEquals(listOf<String?>("anyof-combined"), result.diagnostics.map { it.category }.distinct())
        val code = result.files.associate { it.name to it.toString() }
        fun assertIn(file: String, expected: String) = assertContains(code.getValue(file), expected)
        assertIn("OneOfDefault", "val `value`: List<Item>")
        assertIn("OneOfDefault", "sealed interface Item")
        assertIn("AnyOfDefault", "val `value`: List<Item>")
        assertIn("AnyOfDefault", "data class Item(")
        assertIn("MapSecond", "val `value`: Map<String, Value>")
        assertIn("MapSecond", "data class Value(")
        assertIn("OneOfOnly", "invoke(): List<Item>")
        assertIn("OneOfOnly", "sealed interface Item")
        assertIn("AnyOfOnly", "invoke(): List<Item>")
        assertIn("AnyOfOnly", "data class Item(")
        assertIn("MapOnly", "invoke(): Map<String, Value>")
        assertIn("MapOnly", "data class Value(")
        assertIn("Objects", "invoke(): List<Item>")
        assertIn("Objects", "data class Item(")
        assertIn("Enums", "invoke(): List<Item>")
        assertIn("Enums", "enum class Item(")
        assertIn("Nullable", "invoke(): List<Item?>")
        assertIn("RefUnion", "invoke(): List<Item>")
        assertIn("RefUnion", "sealed interface Item")
        assertIn("NestedUnion", "invoke(): List<List<Item>>")
        assertIn("NestedMapUnion", "invoke(): List<Map<String, Value>>")
        assertIn("Range", "val `value`: List<Item>?")
        assertIn("MediaTypes", "json(): List<Item>")
        assertIn("Taken", "invoke(item: Item? = null): List<Item2>")
    }

    test("two cases with different elements are numbered in the order of the document, equal elements share a type") {
        val code = generated().files.associate { it.name to it.toString() }
        val different = code.getValue("Different")
        assertContains(different, Regex("""data class Item\(\s+@EncodeDefault\(EncodeDefault.Mode.NEVER\)\s+public val a: String"""))
        assertContains(different, Regex("""data class Item2\(\s+@EncodeDefault\(EncodeDefault.Mode.NEVER\)\s+public val b: Long"""))
        assertContains(different, Regex("""data class Value\(\s+@EncodeDefault\(EncodeDefault.Mode.NEVER\)\s+public val a: String"""))
        assertContains(different, Regex("""data class Ok\(\s+public val `value`: List<Item>,"""))
        assertContains(different, Regex("""data class Created\(\s+public val `value`: List<Item2>,"""))
        assertContains(different, Regex("""data class Accepted\(\s+public val `value`: Map<String, Value>,"""))
        val unions = code.getValue("Unions")
        assertContains(unions, Regex("""sealed interface Item \{\s+@Serializable\s+@JvmInline\s+public value class CaseA\("""))
        assertContains(unions, Regex("""sealed interface Item2 \{\s+@Serializable\s+@JvmInline\s+public value class CaseDouble\("""))
        assertContains(unions, Regex("""sealed interface Value \{\s+@Serializable\s+@JvmInline\s+public value class CaseA\("""))
        assertContains(unions, Regex("""data class Ok\(\s+public val `value`: List<Item>,"""))
        assertContains(unions, Regex("""data class Created\(\s+public val `value`: List<Item2>,"""))
        assertContains(unions, "public val `value`: Map<String, Value>,")
        val equal = code.getValue("Equal")
        assertContains(equal, Regex("""data class Ok\(\s+public val `value`: List<Item>,"""))
        assertContains(equal, Regex("""data class Created\(\s+public val `value`: List<Item>,"""))
        assertEquals(1, Regex("""data class Item\d*\(""").findAll(equal).count())
    }

    test("no case of a sealed response has a property of the type of the sealed response itself") {
        fun TypeName.classNames(): List<ClassName> = when (this) {
            is ClassName -> listOf(this)
            is ParameterizedTypeName -> listOf(rawType) + typeArguments.flatMap { it.classNames() }
            else -> emptyList()
        }

        fun TypeSpec.selfTyped(self: ClassName): List<String> {
            val own = if (kind == TypeSpec.Kind.INTERFACE && KModifier.SEALED in modifiers) {
                typeSpecs.flatMap { case ->
                    case.propertySpecs
                        .filter { property -> property.type.classNames().any { it.canonicalName == self.canonicalName } }
                        .map { property -> "${self.canonicalName}.${case.name}.${property.name}: ${property.type}" }
                }
            } else {
                emptyList()
            }
            return own + typeSpecs.flatMap { nested -> nested.selfTyped(self.nestedClass(requireNotNull(nested.name))) }
        }

        val selfTyped = generated().files.flatMap { file ->
            file.members.filterIsInstance<TypeSpec>()
                .flatMap { it.selfTyped(ClassName(file.packageName, requireNotNull(it.name))) }
        }
        assertEquals(emptyList(), selfTyped)
    }
}

private const val ObjectA = """{ "type": "object", "properties": { "a": { "type": "string" } } }"""
private const val ObjectB = """{ "type": "object", "properties": { "b": { "type": "integer" } } }"""
private const val RequiredA = """{ "type": "object", "required": ["a"], "properties": { "a": { "type": "string" } } }"""
private const val RequiredB = """{ "type": "object", "required": ["b"], "properties": { "b": { "type": "integer" } } }"""
private const val InlineOneOf = """{ "oneOf": [ $RequiredA, $RequiredB ] }"""
private const val InlineAnyOf = """{ "anyOf": [ $ObjectA, $ObjectB ] }"""
private const val RefOneOf =
    """{ "oneOf": [ { "${'$'}ref": "#/components/schemas/A" }, { "${'$'}ref": "#/components/schemas/B" } ] }"""
private const val DefaultError = """{ "type": "object", "properties": { "m": { "type": "string" } } }"""
private const val PrimitiveUnion = """{ "anyOf": [ { "type": "number" }, { "type": "string" } ] }"""

private fun listOf(items: String): String = """{ "type": "array", "items": $items }"""

private fun mapOf(values: String): String = """{ "type": "object", "additionalProperties": $values }"""

private fun json(schema: String): String =
    """{ "description": "ok", "content": { "application/json": { "schema": $schema } } }"""

private fun get(responses: String, parameters: String = ""): String =
    """{ "get": { $parameters"responses": { $responses } } }"""

private val responseCollectionElementDocument = """
    {
      "openapi": "3.1.0",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/oneOfDefault": ${get(""""200": ${json(listOf(InlineOneOf))}, "default": ${json(DefaultError)}""")},
        "/anyOfDefault": ${get(""""200": ${json(listOf(InlineAnyOf))}, "default": ${json(DefaultError)}""")},
        "/mapSecond": ${get(""""200": ${json(mapOf(ObjectA))}, "404": { "description": "none" }""")},
        "/oneOfOnly": ${get(""""200": ${json(listOf(InlineOneOf))}""")},
        "/anyOfOnly": ${get(""""200": ${json(listOf(InlineAnyOf))}""")},
        "/mapOnly": ${get(""""200": ${json(mapOf(ObjectA))}""")},
        "/objects": ${get(""""200": ${json(listOf(ObjectA))}""")},
        "/enums": ${get(""""200": ${json(listOf("""{ "type": "string", "enum": ["x", "y"] }"""))}""")},
        "/nullable": ${get(""""200": ${json(listOf("""{ "type": ["object", "null"], "properties": { "a": { "type": "string" } } }"""))}""")},
        "/refUnion": ${get(""""200": ${json(listOf(RefOneOf))}""")},
        "/nestedUnion": ${get(""""200": ${json(listOf(listOf(PrimitiveUnion)))}""")},
        "/nestedMapUnion": ${get(""""200": ${json(listOf(mapOf(PrimitiveUnion)))}""")},
        "/different": ${get(""""200": ${json(listOf(ObjectA))}, "201": ${json(listOf(ObjectB))}, "202": ${json(mapOf(ObjectA))}""")},
        "/unions": ${get(""""200": ${json(listOf(RefOneOf))}, "201": ${json(listOf(PrimitiveUnion))}, "default": ${json(mapOf(RefOneOf))}""")},
        "/equal": ${get(""""200": ${json(listOf(ObjectA))}, "201": ${json(listOf(ObjectA))}""")},
        "/range": ${get(""""2XX": ${json(listOf(ObjectA))}""")},
        "/mediaTypes": ${get(""""200": { "description": "ok", "content": { "application/json": { "schema": ${listOf(ObjectA)} }, "text/plain": { "schema": { "type": "string" } } } }""")},
        "/taken": ${get(""""200": ${json(listOf(ObjectA))}""", """"parameters": [ { "name": "item", "in": "query", "schema": { "type": "string", "enum": ["p", "q"] } } ], """)}
      },
      "components": { "schemas": {
        "A": { "type": "object", "required": ["a"], "properties": { "a": { "type": "string" } } },
        "B": { "type": "object", "required": ["b"], "properties": { "b": { "type": "integer" } } }
      } }
    }
    """.trimIndent()
