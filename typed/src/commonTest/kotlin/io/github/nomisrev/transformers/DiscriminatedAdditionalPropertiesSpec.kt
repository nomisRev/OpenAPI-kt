package io.github.nomisrev.transformers

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.Model.Object.AdditionalProperties.Allowed
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.toModel
import io.github.nomisrev.openapi.routes.SchemaContext
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * The `additionalProperties` of a case of a discriminated hierarchy (`Cat: {allOf: [{$ref: Pet}, ...]}`, `Pet` with a
 * discriminator). A value the tag selects as `Cat` validates against all of `Cat`'s `allOf`, so the case's
 * `additionalProperties` is what an `allOf` merge of the chain gives: the base's, every intermediate parent's and the
 * subtype's own, merged by the same rules as the plain (non-discriminated) `allOf` of the same schemas, which is the
 * flat class this spec compares against. The base's own case (`Default`, when the mapping lists the base) has the
 * base's `additionalProperties`.
 */
val discriminatedAdditionalPropertiesSpec by testSuite {
    fun ref(name: String): String = $$"""{ "$ref": "#/components/schemas/$$name" }"""

    fun document(schemas: Map<String, String>): String = """
        {
          "openapi": "3.0.3",
          "info": { "title": "test", "version": "1.0.0" },
          "paths": {},
          "components": { "schemas": { ${schemas.entries.joinToString(",\n") { [name, schema] -> "\"$name\": $schema" }} } }
        }
        """.trimIndent()

    /** `Pet`, discriminated by `type` when [mapping] is not null, with `additionalProperties` [additional] if any. */
    fun pet(additional: String?, mapping: String? = """"cat": "#/components/schemas/Cat""""): String = """
        {
          "type": "object",
          "required": ["type"],
          "properties": { "type": { "type": "string" }, "name": { "type": "string" } }
          ${additional?.let { ""","additionalProperties": $it""" }.orEmpty()}
          ${mapping?.let { ""","discriminator": { "propertyName": "type", "mapping": { $it } }""" }.orEmpty()}
        }
        """.trimIndent()

    /** A subtype of [parent] that declares `huntingSkill`, and `additionalProperties` [additional] if any. */
    fun extends(parent: String, additional: String? = null, property: String = "huntingSkill"): String = """
        { "allOf": [${ref(parent)}, {
          "type": "object", "properties": { "$property": { "type": "string" } }
          ${additional?.let { ""","additionalProperties": $it""" }.orEmpty()}
        }] }
        """.trimIndent()

    suspend fun model(name: String, schemas: Map<String, String>): Pair<Model, List<String>> =
        Registry(OpenAPI.fromJson(document(schemas))).use { registry ->
            val model = with(registry) {
                ReferenceOr.schema(name).toModel(NamingContext.reference(name, SchemaContext.Null), SchemaContext.Write)
            }
            model to registry.warnings()
        }

    fun Model.DiscriminatedObject.case(tag: String): Model.Object = subtypes.single {
        (it.context.nested.last() as NamingContext.DiscriminatedObjectCase).discriminator == tag
    }

    /** The case `cat` of `Pet`, and the warnings. */
    suspend fun cat(schemas: Map<String, String>): Pair<Model.Object, List<String>> {
        val [pet, warnings] = model("Pet", schemas)
        return assertIs<Model.DiscriminatedObject>(pet).case("cat") to warnings
    }

    /** `Cat` merged as a plain `allOf`: `Pet` without its discriminator. */
    suspend fun flatCat(schemas: Map<String, String>, base: String): Pair<Model.Object, List<String>> {
        val [cat, warnings] = model("Cat", schemas + ("Pet" to base))
        return assertIs<Model.Object>(cat) to warnings
    }

    fun Model.Object.AdditionalProperties.valueModel(): Model =
        assertIs<Model.Object.AdditionalProperties.Schema>(this).value

    fun Model.Object.AdditionalProperties.assertSchema() {
        assertIs<Model.Object.AdditionalProperties.Schema>(this)
    }

    // The base's `additionalProperties` × a subtype that declares none: the case has the base's.
    listOf(
        "true" to Allowed(true),
        """{ "type": "object" }""" to null,
        """{ "type": "integer" }""" to null,
        "false" to Allowed(false),
    ).forEach { [additional, expected] ->
        test("a subtype that declares no additionalProperties has the base's $additional") {
            val schemas = mapOf("Pet" to pet(additional), "Cat" to extends("Pet"))
            val [case, _] = cat(schemas)
            val [flat, _] = flatCat(schemas, pet(additional, mapping = null))
            assertEquals(flat.additionalProperties, case.additionalProperties)
            if (expected != null) assertEquals(expected, case.additionalProperties)
            else case.additionalProperties.assertSchema()
            assertEquals(setOf("name", "huntingSkill"), case.properties.keys)
        }
    }

    test("a closed base warns of the subtype's properties, as the plain allOf does") {
        val schemas = mapOf("Pet" to pet("false"), "Cat" to extends("Pet"))
        val [_, warnings] = cat(schemas)
        val [_, flatWarnings] = flatCat(schemas, pet("false", mapping = null))
        assertTrue(flatWarnings.isNotEmpty(), "the plain allOf warns: $flatWarnings")
        assertEquals(flatWarnings, warnings)
    }

    test("a closed subtype warns of the base's properties, as the plain allOf does") {
        val schemas = mapOf("Pet" to pet(null), "Cat" to extends("Pet", "false"))
        val [case, warnings] = cat(schemas)
        val [_, flatWarnings] = flatCat(schemas, pet(null, mapping = null))
        assertEquals(Allowed(false), case.additionalProperties)
        assertTrue(flatWarnings.isNotEmpty(), "the plain allOf warns: $flatWarnings")
        assertEquals(flatWarnings, warnings)
    }

    // The base's `additionalProperties` × the subtype's own, which agree: the case is what the plain allOf merges.
    listOf(
        "true" to """{ "type": "integer" }""",
        """{ "type": "integer" }""" to """{ "type": "integer" }""",
        """{ "type": "integer" }""" to "true",
        """{ "type": "integer" }""" to "false",
        "true" to "false",
        "false" to "true",
        "false" to """{ "type": "integer" }""",
    ).forEach { [base, own] ->
        test("a subtype with additionalProperties $own next to the base's $base has their allOf merge") {
            val schemas = mapOf("Pet" to pet(base), "Cat" to extends("Pet", own))
            val [case, _] = cat(schemas)
            val [flat, _] = flatCat(schemas, pet(base, mapping = null))
            assertEquals(flat.additionalProperties, case.additionalProperties)
        }
    }

    test("a closed base keeps a subtype closed whose additionalProperties is true or a schema") {
        listOf("true", """{ "type": "integer" }""").forEach { own ->
            val [case, _] = cat(mapOf("Pet" to pet("false"), "Cat" to extends("Pet", own)))
            assertEquals(Allowed(false), case.additionalProperties, own)
        }
    }

    test("a subtype whose additionalProperties contradicts the base's has its own, with a warning") {
        val [case, warnings] =
            cat(mapOf("Pet" to pet("""{ "type": "integer" }"""), "Cat" to extends("Pet", """{ "type": "string" }""")))
        assertIs<Model.Primitive.String>(case.additionalProperties.valueModel())
        assertTrue(
            warnings.any { "'Cat'" in it && "additionalProperties" in it },
            "a warning names Cat's additionalProperties: $warnings",
        )
    }

    test("a subtype of an intermediate parent has the intermediate's additionalProperties") {
        val schemas = mapOf(
            "Pet" to pet(null, """"cat": "#/components/schemas/Cat", "feline": "#/components/schemas/Feline""""),
            "Feline" to extends("Pet", """{ "type": "integer" }""", property = "whiskers"),
            "Cat" to extends("Feline"),
        )
        val [case, _] = cat(schemas)
        val [flat, _] = flatCat(schemas, pet(null, mapping = null))
        assertEquals(flat.additionalProperties, case.additionalProperties)
        case.additionalProperties.assertSchema()
        assertEquals(setOf("name", "whiskers", "huntingSkill"), case.properties.keys)
    }

    test("a subtype of an intermediate parent and a base with additionalProperties has their merge") {
        val schemas = mapOf(
            "Pet" to pet("true", """"cat": "#/components/schemas/Cat", "feline": "#/components/schemas/Feline""""),
            "Feline" to extends("Pet", "false", property = "whiskers"),
            "Cat" to extends("Feline"),
        )
        val [case, _] = cat(schemas)
        val [flat, _] = flatCat(schemas, pet("true", mapping = null))
        assertEquals(Allowed(false), flat.additionalProperties)
        assertEquals(flat.additionalProperties, case.additionalProperties)
    }

    listOf("true" to Allowed(true), "false" to Allowed(false), null to Allowed(false)).forEach { [additional, expected] ->
        test("the base in its own mapping is a case with the base's additionalProperties $additional") {
            val [pet, _] = model(
                "Pet",
                mapOf(
                    "Pet" to pet(additional, """"pet": "#/components/schemas/Pet", "cat": "#/components/schemas/Cat""""),
                    "Cat" to extends("Pet"),
                ),
            )
            assertEquals(expected, assertIs<Model.DiscriminatedObject>(pet).case("pet").additionalProperties)
        }
    }

    test("the base in its own mapping is a case with the base's additionalProperties schema") {
        val [pet, _] = model(
            "Pet",
            mapOf(
                "Pet" to pet("""{ "type": "integer" }""", """"Pet": "#/components/schemas/Pet""""),
                "Cat" to extends("Pet"),
            ),
        )
        assertIs<Model.DiscriminatedObject>(pet).case("Default").additionalProperties.assertSchema()
    }

    test("a case of a base without additionalProperties has the subtype's own, or none") {
        val [none, _] = cat(mapOf("Pet" to pet(null), "Cat" to extends("Pet")))
        assertEquals(Allowed(false), none.additionalProperties)
        val [own, _] = cat(mapOf("Pet" to pet(null), "Cat" to extends("Pet", "true")))
        assertEquals(Allowed(true), own.additionalProperties)
    }
}
