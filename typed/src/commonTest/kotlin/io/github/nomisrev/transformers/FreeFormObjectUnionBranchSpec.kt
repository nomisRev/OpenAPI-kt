package io.github.nomisrev.transformers

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.ApiTree
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.UnionDecision.ByKey
import io.github.nomisrev.openapi.UnionDecision.ByKind
import io.github.nomisrev.openapi.UnionDecision.Case
import io.github.nomisrev.openapi.UnionDecision.Fallback
import io.github.nomisrev.openapi.UnionDecision.JsonKind
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

/**
 * A `oneOf`/`anyOf` branch (or a branch of a 3.1 type array) that is a free-form object, `type: object` without
 * properties and with `additionalProperties` absent or `true`, admits any JSON object and nothing else: it is a
 * [Model.FreeFormJson] with [Model.FreeFormJson.isObject], the object-level fallback of the union, rather than a case
 * that admits any JSON value. A branch without `type` still admits any value, and `type: object` outside a union
 * (a property, a parameter, a component) stays any JSON value.
 */
val freeFormObjectUnionBranchSpec by testSuite {
    fun ref(name: String): String = $$"""{ "$ref": "#/components/schemas/$$name" }"""

    val cat = """{ "type": "object", "required": ["name"], "properties": { "name": { "type": "string" } } }"""

    fun document(schemas: Map<String, String>, openapi: String = "3.1.0", parameter: String? = null): String = """
        {
          "openapi": "$openapi",
          "info": { "title": "test", "version": "1.0.0" },
          "paths": { "/u": { "get": {
            "parameters": [${parameter.orEmpty()}],
            "responses": { "200": { "description": "ok",
            "content": { "application/json": { "schema": ${ref("U")} } } } } } } },
          "components": { "schemas": { ${schemas.entries.joinToString(",\n") { [name, schema] -> "\"$name\": $schema" }} } }
        }
        """.trimIndent()

    suspend fun tree(schemas: Map<String, String>, openapi: String = "3.1.0", parameter: String? = null): ApiTree =
        OpenAPI.fromJson(document(schemas, openapi, parameter)).toApiTree()

    fun ApiTree.top(name: String = "U"): Model = models.single {
        (it as? Model.ContextHolder)?.context?.let { context ->
            (context.head as? NamingContext.Reference)?.name == name && context.nested.isEmpty()
        } == true
    }

    fun Model.caseModels(): List<Model> = assertIs<Model.Union>(this).cases.map { it.model }

    val objectOrString = ByKind(mapOf(JsonKind.Object to Case(0), JsonKind.String to Case(1)))

    suspend fun assertObjectOrString(branch: String, openapi: String = "3.1.0", union: String = "oneOf") {
        val u = tree(mapOf("U" to """{ "$union": [$branch, { "type": "string" }] }"""), openapi).top()
        val [obj, string] = u.caseModels()
        val freeForm = assertIs<Model.FreeFormJson>(obj)
        assertEquals(true, freeForm.isObject, "$branch is an object-only case")
        assertEquals(false, freeForm.isPrimitive)
        assertIs<Model.Primitive.String>(string)
        assertEquals(objectOrString, (u as Model.Union).decision)
    }

    test("oneOf [{type: object}, {type: string}]: the object branch admits any object, and only objects") {
        assertObjectOrString("""{ "type": "object" }""")
    }

    test("a free-form object branch with additionalProperties: true admits any object") {
        val schema = """{ "oneOf": [{ "type": "object", "additionalProperties": true }, { "type": "string" }] }"""
        val union = assertIs<Model.Union>(tree(mapOf("U" to schema)).top())
        assertIs<Model.Dictionary>(union.cases.first().model)
        assertEquals(objectOrString, union.decision)
    }

    test("a free-form object branch with empty properties admits any object") {
        assertObjectOrString("""{ "type": "object", "properties": {} }""")
    }

    test("a nullable free-form object branch admits any object, and null is the union's") {
        val u = tree(
            mapOf("U" to """{ "oneOf": [{ "type": "object", "nullable": true }, { "type": "string" }] }"""),
            openapi = "3.0.3",
        ).top()
        assertEquals(true, u.isNullable)
        assertEquals(true, assertIs<Model.FreeFormJson>(u.caseModels().first()).isObject)
    }

    test("a free-form object branch keeps its description") {
        val u = tree(
            mapOf("U" to """{ "oneOf": [{ "type": "object", "description": "Any object" }, { "type": "string" }] }"""),
        ).top()
        val freeForm = assertIs<Model.FreeFormJson>(u.caseModels().first())
        assertEquals(true, freeForm.isObject)
        assertEquals("Any object", freeForm.description)
    }

    test("anyOf [{type: object}, {type: string}]: the object branch admits any object, and only objects") {
        assertObjectOrString("""{ "type": "object" }""", union = "anyOf")
    }

    test("a 3.1 type array [object, string] has an object-only case") {
        val u = tree(mapOf("U" to """{ "type": ["object", "string"] }""")).top()
        val [obj, string] = u.caseModels()
        assertEquals(true, assertIs<Model.FreeFormJson>(obj).isObject)
        assertIs<Model.Primitive.String>(string)
        assertEquals(objectOrString, (u as Model.Union).decision)
    }

    test("oneOf [{type: object}, Cat]: the free-form object is the fallback of the objects") {
        val u = tree(mapOf("U" to """{ "oneOf": [{ "type": "object" }, ${ref("Cat")}] }""", "Cat" to cat)).top()
        assertEquals(true, assertIs<Model.FreeFormJson>(u.caseModels().first()).isObject)
        assertEquals(
            Fallback(ByKey(mapOf("name" to Case(1)), otherwise = null), fallback = Case(0)),
            (u as Model.Union).decision,
        )
    }

    test("unchanged: a branch without a type admits any JSON value") {
        val u = tree(mapOf("U" to """{ "oneOf": [{}, { "type": "string" }] }""")).top()
        assertEquals(false, assertIs<Model.FreeFormJson>(u.caseModels().first()).isObject)
        assertEquals(
            Fallback(ByKind(mapOf(JsonKind.String to Case(1))), fallback = Case(0)),
            (u as Model.Union).decision,
        )
    }

    test("unchanged: a property {type: object} admits any JSON value") {
        val u = tree(mapOf("U" to """{ "type": "object", "properties": { "value": { "type": "object" } } }""")).top()
        val value = assertIs<Model.Object>(u).properties.getValue("value").model
        assertEquals(false, assertIs<Model.FreeFormJson>(value).isObject)
    }

    test("unchanged: a component {type: object} is a wrapper around any JSON value") {
        val u = tree(mapOf("U" to """{ "type": "object" }""")).top()
        val value = assertIs<Model.Object>(u).properties.getValue("value").model
        assertEquals(false, assertIs<Model.FreeFormJson>(value).isObject)
    }

    test("unchanged: a query parameter {type: object} is a map of primitives") {
        val tree = tree(
            mapOf("U" to """{ "type": "string" }"""),
            parameter = """{ "name": "filter", "in": "query", "schema": { "type": "object" } }""",
        )
        val route = tree.children.flatMap { it.operations.values }.ifEmpty { tree.operations.values.toList() }.single()
        // An object parameter is a map of its pairs, each value a string on the wire.
        val filter = assertIs<Model.Dictionary>(route.parameters.single { it.name == "filter" }.type)
        val value = assertIs<Model.FreeFormJson>(filter.inner)
        assertEquals(true, value.isPrimitive)
        assertEquals(false, value.isObject)
    }

    test("a free-form JSON value cannot be both a primitive and an object") {
        assertFailsWith<IllegalArgumentException> {
            Model.FreeFormJson(null, null, false, null, isPrimitive = true, isObject = true)
        }
    }
}
