package io.github.nomisrev.transformers

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.ApiTree
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.UnionDecision
import io.github.nomisrev.openapi.dependsOnFreeFormFallback
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * An enum whose only member is `null` (`{"enum": [null]}`, the `NullEnum` of Django REST framework / drf-spectacular)
 * admits only `null`. As a branch of a `oneOf` or `anyOf` it is a `null` branch, exactly as `{"type": "null"}`: the
 * union is nullable and has no case for it, so it is decided among its other branches (never by a free-form case).
 * Used directly as a type, it is the nullable type of its other keywords; a `$ref` to it is never a class that no file
 * declares.
 */
val onlyNullEnumSpec by testSuite {
    fun ref(name: String): String = $$"""{ "$ref": "#/components/schemas/$$name" }"""

    val drf = mapOf(
        "SourceEnum" to """{ "type": "string", "enum": ["a", "b"] }""",
        "BlankEnum" to """{ "enum": [""] }""",
        "NullEnum" to """{ "enum": [null] }""",
        "TypeNull" to """{ "type": "null" }""",
    )

    fun document(version: String, schemas: Map<String, String>, property: String): String = """
        {
          "openapi": "$version",
          "info": { "title": "test", "version": "1.0.0" },
          "paths": { "/h": { "get": { "responses": { "200": { "description": "ok",
            "content": { "application/json": { "schema": ${ref("Holder")} } } } } } } },
          "components": { "schemas": {
            ${(schemas + ("Holder" to """{ "type": "object", "properties": { "source": $property } }""")).entries
                .joinToString(",\n") { [name, schema] -> "\"$name\": $schema" }}
          } }
        }
        """.trimIndent()

    suspend fun tree(version: String, property: String, schemas: Map<String, String> = drf): ApiTree =
        OpenAPI.fromJson(document(version, schemas, property)).toApiTree()

    fun ApiTree.source(): Model.Object.Property =
        models.filterIsInstance<Model.Object>()
            .single { (it.context.head as? NamingContext.Reference)?.name == "Holder" && it.context.nested.isEmpty() }
            .properties.getValue("source")

    fun Model.caseNames(): List<String> = assertIs<Model.Union>(this).cases.map { case ->
        when (val model = case.model) {
            is Model.Reference -> (model.context.head as NamingContext.Reference).name
            is Model.ContextHolder -> (model.context.head as? NamingContext.Reference)?.name ?: model.toString()
            else -> model.toString()
        }
    }

    fun oneOf(vararg branches: String, keyword: String = "oneOf", nullable: Boolean = false) =
        """{ ${if (nullable) "\"nullable\": true, " else ""}"$keyword": [${branches.joinToString()}] }"""

    val source = ref("SourceEnum")
    val blank = ref("BlankEnum")
    val nullEnum = ref("NullEnum")
    val typeNull = ref("TypeNull")

    data class Case(val label: String, val version: String, val withNullEnum: String, val withTypeNull: String)

    val cases = listOf(
        Case("3.0 drf, nullable: true", "3.0.3",
            oneOf(source, blank, nullEnum, nullable = true), oneOf(source, blank, typeNull, nullable = true)),
        Case("3.0 drf, without nullable", "3.0.3", oneOf(source, blank, nullEnum), oneOf(source, blank, typeNull)),
        Case("3.1 drf", "3.1.0", oneOf(source, blank, nullEnum), oneOf(source, blank, typeNull)),
        Case("an inline { enum: [null] } branch", "3.1.0",
            oneOf(source, blank, """{ "enum": [null] }"""), oneOf(source, blank, """{ "type": "null" }""")),
        Case("a typed inline { type: string, enum: [null] } branch", "3.1.0",
            oneOf(source, blank, """{ "type": "string", "enum": [null] }"""),
            oneOf(source, blank, """{ "type": "null" }""")),
        Case("anyOf", "3.1.0", oneOf(source, blank, nullEnum, keyword = "anyOf"),
            oneOf(source, blank, typeNull, keyword = "anyOf")),
    )

    for (case in cases) {
        test("${case.label}: NullEnum is a null branch, not a case, as { type: null } is") {
            val withNullEnum = tree(case.version, case.withNullEnum)
            val property = withNullEnum.source()
            assertTrue(property.model.isNullable, property.toString())
            assertEquals(listOf("SourceEnum", "BlankEnum"), property.model.caseNames())
            val decision = assertIs<Model.Union>(property.model).decision
            assertTrue(decision != null && !decision.dependsOnFreeFormFallback, decision.toString())
            assertEquals(tree(case.version, case.withTypeNull).source(), property)
        }
    }

    test("two branches [SourceEnum, NullEnum] are the nullable SourceEnum, as [SourceEnum, { type: null }] is") {
        val property = tree("3.1.0", oneOf(source, nullEnum)).source()
        assertTrue(property.model.isNullable, property.toString())
        assertIs<Model.Enum>(property.model)
        assertEquals(tree("3.1.0", oneOf(source, typeNull)).source(), property)
    }

    test("a union decided among the other branches is decided by enum membership, without a free-form fallback") {
        val decision = assertIs<Model.Union>(tree("3.1.0", oneOf(source, blank, nullEnum)).source().model).decision
        assertTrue(decision is UnionDecision.ByEnum || decision?.dependsOnFreeFormFallback == false, decision.toString())
    }

    test("a property that is a \$ref to NullEnum is the nullable free-form JSON NullEnum is read as, no class") {
        val tree = tree("3.1.0", nullEnum)
        val model = tree.source().model
        assertTrue(model !is Model.Reference && model.isNullable, model.toString())
        assertIs<Model.FreeFormJson>(model)
    }

    test("a property that is a \$ref to a typed only-null enum is the nullable declared type, no class") {
        val tree = tree("3.1.0", ref("NullText"), drf + ("NullText" to """{ "type": "string", "enum": [null] }"""))
        val model = tree.source().model
        assertEquals(Model.Primitive.String(null, null, null, true, null), model.with(description = null))
    }
}
