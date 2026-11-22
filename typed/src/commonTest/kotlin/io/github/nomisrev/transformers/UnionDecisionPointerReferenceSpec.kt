package io.github.nomisrev.transformers

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.ApiTree
import io.github.nomisrev.openapi.UnionDecision
import io.github.nomisrev.openapi.UnionDecision.Ambiguous
import io.github.nomisrev.openapi.UnionDecision.ByKey
import io.github.nomisrev.openapi.UnionDecision.ByKind
import io.github.nomisrev.openapi.UnionDecision.Case
import io.github.nomisrev.openapi.UnionDecision.Fallback
import io.github.nomisrev.openapi.UnionDecision.JsonKind
import io.github.nomisrev.openapi.nodes
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.toApiTree
import io.github.nomisrev.openapi.unions
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The decision of a union with a case that is a `$ref` that is a JSON Pointer to a type another place declares
 * (`issues/ref-json-pointer-not-resolved.md`): the reference is the model declared at its place, so the case is
 * decided like the same schema written as a component and referred to by its name. It was a reference the analysis
 * did not resolve, which it reads as a case that admits any value: the fallback of the other cases, never asked.
 *
 * Each document is written twice: with the types declared in place and referred to by a pointer, and with the same
 * types as components. `GET /pick` returns the one union of the document.
 */
val unionDecisionPointerReferenceSpec by testSuite {
    fun ref(pointer: String): String = $$"""{ "$ref": "$$pointer" }"""

    fun obj(required: List<String>, properties: String): String =
        """{ "type": "object", "required": [${required.joinToString { "\"$it\"" }}], "properties": { $properties } }"""

    fun json(schema: String): String =
        """{ "description": "ok", "content": { "application/json": { "schema": $schema } } }"""

    fun tagged(tag: String): String =
        obj(listOf("type"), """"type": { "type": "string", "enum": ["$tag"] }, "name": { "type": "string" }""")

    /** The types a union refers to: the name of the component each is in the second document, the pointer to it in the first, and its schema. */
    val targets: Map<String, Pair<String, String>> = mapOf(
        // A type a component schema declares inside.
        "Address" to ("#/components/schemas/User/properties/address" to
            obj(listOf("street"), """"street": { "type": "string" }, "zip": { "type": "string" }""")),
        // Every property is optional: it reads any object.
        "Prefs" to ("#/components/schemas/User/properties/prefs" to obj(emptyList(), """"theme": { "type": "string" }""")),
        "Cat" to ("#/components/schemas/User/properties/cat" to tagged("cat")),
        "Dog" to ("#/components/schemas/User/properties/dog" to tagged("dog")),
        "Status" to ("#/components/schemas/User/properties/status" to """{ "type": "string", "enum": ["on", "off"] }"""),
        // A definition of a component schema.
        "City" to ("#/components/schemas/Customer/definitions/city" to obj(listOf("city"), """"city": { "type": "string" }""")),
        // The body of a response of another operation.
        "Project" to ("#/paths/~1projects/get/responses/200/content/application~1json/schema" to
            obj(listOf("title"), """"title": { "type": "string" }""")),
        // A class another operation declares for its request body.
        "Tag" to ("#/paths/~1tags/post/requestBody/content/application~1json/schema/items" to
            obj(listOf("label"), """"label": { "type": "string" }""")),
    )

    /** [union], in which `@Name` is a reference to the target of that name: by a pointer, or to a component. */
    fun document(union: String, pointers: Boolean): String {
        fun declared(name: String): String =
            if (pointers) targets.getValue(name).second else ref("#/components/schemas/$name")
        val cases = targets.entries.fold(union) { text, [name, target] ->
            text.replace("@$name", ref(if (pointers) target.first else "#/components/schemas/$name"))
        }
        val components = if (pointers) "" else targets.entries.joinToString("") { [name, target] -> ",\n\"$name\": ${target.second}" }
        val definitions = if (pointers) """, "definitions": { "city": ${targets.getValue("City").second} }""" else ""
        val home = if (pointers) ref("#/components/schemas/Customer/definitions/city") else declared("City")
        return """
        {
          "openapi": "3.1.0",
          "info": { "title": "test", "version": "1.0.0" },
          "paths": {
            "/pick": { "get": { "responses": { "200": ${json(cases)} } } },
            "/users": { "get": { "responses": { "200": ${json(ref("#/components/schemas/User"))} } } },
            "/customers": { "get": { "responses": { "200": ${json(ref("#/components/schemas/Customer"))} } } },
            "/projects": { "get": { "responses": { "200": ${json(declared("Project"))} } } },
            "/tags": { "post": {
              "requestBody": { "required": true, "content": { "application/json": { "schema": {
                "type": "array", "items": ${declared("Tag")} } } } },
              "responses": { "204": { "description": "ok" } }
            } }
          },
          "components": { "schemas": {
            "User": { "type": "object", "required": ["id"], "properties": {
              "id": { "type": "string" },
              "address": ${declared("Address")}, "prefs": ${declared("Prefs")},
              "cat": ${declared("Cat")}, "dog": ${declared("Dog")}, "status": ${declared("Status")}
            } },
            "Customer": { "type": "object", "required": ["id"],
              "properties": { "id": { "type": "string" }, "home": $home }$definitions
            }$components
          } }
        }
        """.trimIndent()
    }

    suspend fun tree(union: String, pointers: Boolean): ApiTree = OpenAPI.fromJson(document(union, pointers)).toApiTree()

    fun ApiTree.decision(): UnionDecision = unions().single().decision!!

    fun ApiTree.unionWarnings(): List<String> = warnings.filter { "Union '" in it }

    /** The decision of [union] with pointer references, which is the one of the same union with component references. */
    suspend fun decided(union: String): UnionDecision {
        val pointed = tree(union, pointers = true)
        val components = tree(union, pointers = false)
        assertEquals(components.decision(), pointed.decision(), "The decision with pointer references is not the one with components")
        assertEquals(components.unionWarnings().size, pointed.unionWarnings().size, pointed.unionWarnings().toString())
        return pointed.decision()
    }

    fun held(target: String): String = obj(listOf("held"), """"held": $target""")
    val other = obj(listOf("other"), """"other": { "type": "string" }""")

    targets.keys.filter { it != "Status" }.forEach { name ->
        test("a case that is a pointer reference is decided like the component it would be: $name") {
            val decision = decided("""{ "oneOf": [ @$name, ${held("@$name")}, $other ] }""")
            assertTrue(decision.nodes().none { it is Fallback }, "The case is a fallback: it is selected without being looked at: $decision")
        }
    }

    test("a value that fits no case selects none: the pointer reference is no fallback") {
        val decision = decided("""{ "oneOf": [ @Address, $other ] }""")
        assertEquals(ByKey(mapOf("street" to Case(0), "other" to Case(1)), otherwise = null), decision)
    }

    test("a pointer reference whose properties are all optional is a case like any other, not one that admits any value") {
        val decision = decided("""{ "oneOf": [ @Prefs, $other ] }""")
        assertTrue(decision.nodes().none { it is Fallback }, decision.toString())
    }

    test("two cases that are pointer references to different objects are told apart by their required keys") {
        val decision = decided("""{ "oneOf": [ @Address, @City ] }""")
        assertEquals(ByKey(mapOf("street" to Case(0), "city" to Case(1)), otherwise = null), decision)
        assertTrue(decision.nodes().none { it is Ambiguous })
    }

    test("pointer references in a component, a definition, a response and a request body are told apart") {
        val decision = decided("""{ "oneOf": [ @Address, @City, @Project, @Tag ] }""")
        assertEquals(
            ByKey(mapOf("street" to Case(0), "city" to Case(1), "title" to Case(2), "label" to Case(3)), otherwise = null),
            decision,
        )
    }

    test("the tags of the targets of pointer references decide") {
        val decision = decided("""{ "oneOf": [ @Cat, @Dog, { "type": "string" } ] }""")
        assertTrue(decision.nodes().none { it is Ambiguous || it is Fallback }, decision.toString())
        assertEquals(setOf(Case(0), Case(1), Case(2)), decision.nodes().filterIsInstance<Case>().toSet())
    }

    test("the JSON kind of the target of a pointer reference decides") {
        assertEquals(
            ByKind(mapOf(JsonKind.Object to Case(0), JsonKind.String to Case(1))),
            decided("""{ "oneOf": [ @Address, { "type": "string" } ] }"""),
        )
        assertEquals(
            ByKind(mapOf(JsonKind.String to Case(0), JsonKind.Number to Case(1))),
            decided("""{ "oneOf": [ @Status, { "type": "integer" } ] }"""),
        )
    }
}
