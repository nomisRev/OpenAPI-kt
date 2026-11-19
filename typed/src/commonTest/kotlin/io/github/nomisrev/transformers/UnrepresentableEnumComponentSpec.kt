package io.github.nomisrev.transformers

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.ApiTree
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * A component enum that cannot be a Kotlin enum (`Loose: {enum: ["a", 1]}`, no `type` and members of different JSON
 * types; `TS: {type: string, enum: ["a", ["x"]]}`, a member that is no primitive) keeps its component identity: it is
 * the value class every other `$ref`-able schema that is no object or enum is, around the type its `enum` is dropped
 * to (`JsonElement` for `Loose`, as `Free: {}`; `String` for `TS`, as `Text: {type: string}`), and every `$ref` to it
 * is a reference to that class. The warning that it is no Kotlin enum is recorded once, for the component.
 */
val unrepresentableEnumComponentSpec by testSuite {
    fun ref(name: String): String = $$"""{ "$ref": "#/components/schemas/$$name" }"""

    val document = $$"""
        {
          "openapi": "3.1.0",
          "info": { "title": "test", "version": "1.0.0" },
          "paths": { "/h": { "post": {
            "parameters": [
              { "name": "q", "in": "query", "schema": $${ref("Loose")} },
              { "name": "X-Ts", "in": "header", "schema": $${ref("TS")} }
            ],
            "requestBody": { "required": true, "content": { "application/json": { "schema": $${ref("Loose")} } } },
            "responses": { "200": { "description": "ok",
              "content": { "application/json": { "schema": $${ref("Holder")} } } } } } } },
          "components": { "schemas": {
            "Loose": { "enum": ["a", 1] },
            "TS": { "type": "string", "enum": ["a", ["x"]] },
            "Free": {},
            "Text": { "type": "string" },
            "U": { "oneOf": [$${ref("Loose")}, { "type": "integer" }] },
            "Holder": { "type": "object", "required": ["requiredLoose"], "properties": {
              "loose": $${ref("Loose")},
              "requiredLoose": $${ref("Loose")},
              "nullableLoose": { "anyOf": [$${ref("Loose")}, { "type": "null" }] },
              "list": { "type": "array", "items": $${ref("Loose")} },
              "map": { "type": "object", "additionalProperties": $${ref("Loose")} },
              "u": $${ref("U")},
              "ts": $${ref("TS")},
              "free": $${ref("Free")},
              "nullableFree": { "anyOf": [$${ref("Free")}, { "type": "null" }] },
              "listFree": { "type": "array", "items": $${ref("Free")} },
              "mapFree": { "type": "object", "additionalProperties": $${ref("Free")} },
              "text": $${ref("Text")}
            } }
          } }
        }
        """.trimIndent()

    suspend fun tree(): ApiTree = OpenAPI.fromJson(document).toApiTree()

    fun ApiTree.component(name: String): Model =
        models.single { (it as? Model.ContextHolder)?.context?.let { c -> c.nested.isEmpty() && (c.head as? NamingContext.Reference)?.name == name } == true }

    fun NamingContext.renamed(name: String): NamingContext = copy(head = (head as NamingContext.Reference).copy(name = name))

    /** This model of a component, as the model of the component [name] of the same schema. */
    fun Model.renamed(name: String): Model = when (this) {
        is Model.Object -> copy(context = context.renamed(name))
        is Model.Reference -> copy(context = context.renamed(name))
        else -> error("Not a component model: $this")
    }

    test("Loose is declared as the JsonElement value class a free-form component Free is") {
        val tree = tree()
        val loose = assertIs<Model.Object>(tree.component("Loose"))
        assertTrue(loose.isTransparentWrapper && loose.isScalarWrapper, loose.toString())
        assertIs<Model.FreeFormJson>(loose.properties.getValue("value").model)
        assertEquals(tree.component("Free").renamed("Loose"), loose)
    }

    test("TS is declared as the String value class a string component Text is") {
        val tree = tree()
        val ts = assertIs<Model.Object>(tree.component("TS"))
        assertTrue(ts.isTransparentWrapper && ts.isScalarWrapper, ts.toString())
        assertIs<Model.Primitive.String>(ts.properties.getValue("value").model)
        assertEquals(tree.component("Text").renamed("TS"), ts)
    }

    test("every property that refers to Loose or TS is a reference to the declared class, as for Free and Text") {
        val holder = assertIs<Model.Object>(tree().component("Holder"))
        fun named(property: String): Model = holder.properties.getValue(property).model

        fun Model.referenceName(): String = (assertIs<Model.Reference>(this).context.head as NamingContext.Reference).name
        assertEquals("Loose", named("loose").referenceName())
        assertEquals("Loose", named("requiredLoose").referenceName())
        // `anyOf: [{$ref}, {type: null}]` is the referenced component's own model, made nullable, as for Free.
        val nullableLoose = assertIs<Model.Object>(named("nullableLoose"))
        assertTrue(nullableLoose.isNullable, nullableLoose.toString())
        assertEquals(
            assertIs<Model.Object>(named("nullableFree")).renamed("Loose").with(description = null),
            nullableLoose.with(description = null),
        )
        // Array items and map values are what they are for Free.
        val listItem = assertIs<Model.Collection>(named("list")).inner
        assertEquals(assertIs<Model.Collection>(named("listFree")).inner.renamed("Loose"), listItem)
        val mapValue = assertIs<Model.Dictionary>(named("map")).inner
        assertEquals(assertIs<Model.Dictionary>(named("mapFree")).inner.renamed("Loose"), mapValue)
        assertEquals("TS", named("ts").referenceName())
        assertEquals("Free", named("free").referenceName())
        assertEquals("Text", named("text").referenceName())
    }

    test("the union case of Loose is a reference to the declared class") {
        val union = assertIs<Model.Union>(tree().component("U"))
        val refs = union.cases.mapNotNull { (it.model as? Model.Reference)?.context?.head as? NamingContext.Reference }
        assertEquals(listOf("Loose"), refs.map { it.name })
    }

    test("every model the tree refers to is declared") {
        val tree = tree()
        val declared = tree.models.mapNotNullTo(mutableSetOf()) {
            ((it as? Model.ContextHolder)?.context?.head as? NamingContext.Reference)?.name
        }
        assertTrue(declared.containsAll(setOf("Loose", "TS", "Holder", "U")), declared.toString())
    }

    test("the warning that Loose and TS are no Kotlin enum is recorded once for each component") {
        val warnings = tree().warnings.filter { "not generated as a Kotlin enum" in it }
        assertEquals(1, warnings.count { "Loose" in it && "its values are kept as JSON" in it }, warnings.toString())
        assertEquals(1, warnings.count { "TS" in it && "the declared type is used" in it }, warnings.toString())
        assertEquals(2, warnings.size, warnings.toString())
    }
}
