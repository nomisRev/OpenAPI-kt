package io.github.nomisrev.transformers

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.UnionDispatch
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.toModel
import io.github.nomisrev.openapi.routes.SchemaContext
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * OpenAPI 3.2 `discriminator.defaultMapping` names the schema of a value whose discriminating property is absent, or
 * has a value that no mapping selects (`issues/discriminator-default-mapping-oas32.md`). In a `oneOf` it is the case
 * without a tag: it keeps the property, optional, with the tag it was read with; the other cases have no property for
 * their tag, which their serializer writes.
 */
val discriminatorDefaultMappingSpec by testSuite {
    fun ref(name: String): String = """{ "${'$'}ref": "#/components/schemas/$name" }"""

    fun pets(union: String): String = """
        "Cat": { "type": "object", "required": ["petType"], "properties": { "petType": { "type": "string" }, "meows": { "type": "boolean" } } },
        "Dog": { "type": "object", "required": ["petType"], "properties": { "petType": { "type": "string" }, "barks": { "type": "boolean" } } },
        "OtherPet": { "type": "object", "required": ["petType"], "properties": { "petType": { "type": "string" }, "name": { "type": "string" } } },
        "Pet": $union
    """.trimIndent()

    suspend fun modelAndWarnings(schemas: String): Pair<Model, List<String>> {
        val document = """
            {
              "openapi": "3.2.0",
              "info": { "title": "test", "version": "1.0.0" },
              "paths": {},
              "components": { "schemas": { $schemas } }
            }
        """.trimIndent()
        return Registry(OpenAPI.fromJson(document)).use { registry ->
            val model = with(registry) {
                ReferenceOr.schema("Pet").toModel(NamingContext.reference("Pet", SchemaContext.Null), SchemaContext.Read)
            }
            model to registry.warnings()
        }
    }

    val mapping = """"mapping": { "cat": "#/components/schemas/Cat", "dog": "#/components/schemas/Dog" }"""

    /** The properties of each case, `!` for a required one. */
    fun Model.Union.caseProperties(): List<List<String>> = cases.map { case ->
        assertIs<Model.Object>(case.model, "${case.model}").properties.map { [name, property] ->
            if (property.isRequired) "$name!" else name
        }
    }

    test("the default case has no tag and keeps the property, optional; the others have no property for their tag") {
        val [model, warnings] = modelAndWarnings(
            pets(
                """{ "oneOf": [${ref("Cat")}, ${ref("Dog")}, ${ref("OtherPet")}], "discriminator": {
                  "propertyName": "petType", $mapping, "defaultMapping": "#/components/schemas/OtherPet" } }"""
            )
        )
        val union = assertIs<Model.OneOf>(model)
        assertEquals(UnionDispatch.TaggedCustom("petType"), union.dispatch)
        assertEquals(listOf(setOf("cat"), setOf("dog"), emptySet()), union.cases.map { it.discriminatorValues })
        assertEquals(listOf(listOf("meows"), listOf("barks"), listOf("petType", "name")), union.caseProperties())
        assertEquals(emptyList(), warnings)
    }

    test("a default that is no branch of the oneOf is one more case") {
        val [model, _] = modelAndWarnings(
            pets(
                """{ "oneOf": [${ref("Cat")}, ${ref("Dog")}], "discriminator": {
                  "propertyName": "petType", $mapping, "defaultMapping": "OtherPet" } }"""
            )
        )
        val union = assertIs<Model.OneOf>(model)
        assertEquals(listOf(setOf("cat"), setOf("dog"), emptySet()), union.cases.map { it.discriminatorValues })
        assertEquals(listOf("petType", "name"), union.caseProperties().last())
    }

    test("a default that does not declare the property has it, for the tag it is read with") {
        val [model, _] = modelAndWarnings(
            """
            "Cat": { "type": "object", "properties": { "meows": { "type": "boolean" } } },
            "Unknown": { "type": "object", "properties": { "name": { "type": "string" } } },
            "Pet": { "oneOf": [${ref("Cat")}, ${ref("Unknown")}], "discriminator": { "propertyName": "petType",
              "mapping": { "cat": "#/components/schemas/Cat" }, "defaultMapping": "#/components/schemas/Unknown" } }
            """
        )
        assertEquals(listOf(listOf("meows"), listOf("name", "petType")), assertIs<Model.OneOf>(model).caseProperties())
    }

    // A base whose children extend it through `allOf`.
    fun vehicles(default: String): String = """
        "Pet": { "type": "object", "required": ["kind"],
          "properties": { "kind": { "type": "string" }, "wheels": { "type": "integer" } },
          "discriminator": { "propertyName": "kind", "mapping": { "car": "#/components/schemas/Car" },
            "defaultMapping": "$default" } },
        "Car": { "allOf": [${ref("Pet")}, { "type": "object", "properties": { "doors": { "type": "integer" } } }] },
        "Other": { "allOf": [${ref("Pet")}, { "type": "object", "properties": { "label": { "type": "string" } } }] }
    """.trimIndent()

    fun Model.DiscriminatedObject.cases(): Map<String, List<String>> = subtypes.associate { subtype ->
        (subtype.context.nested.last() as NamingContext.DiscriminatedObjectCase).discriminator to
            subtype.properties.map { [name, property] -> if (property.isRequired) "$name!" else name }
    }

    test("a base whose default is the base itself has a Default case with the tag, optional") {
        val [model, warnings] = modelAndWarnings(vehicles("#/components/schemas/Pet"))
        val base = assertIs<Model.DiscriminatedObject>(model)
        assertEquals("Default", base.defaultCase)
        assertEquals(listOf("kind", "wheels"), base.cases().getValue("Default"))
        assertEquals(listOf("wheels", "doors"), base.cases().getValue("car"))
        assertEquals(emptyList(), warnings)
    }

    test("a base whose default is one of its children: that case keeps the tag, optional") {
        val [model, warnings] = modelAndWarnings(vehicles("Other"))
        val base = assertIs<Model.DiscriminatedObject>(model)
        assertEquals("Other", base.defaultCase)
        assertEquals(listOf("kind", "wheels", "label"), base.cases().getValue("Other"))
        assertEquals(emptyList(), warnings)
    }

    test("a default of a base that is neither the base nor one of its children is reported and ignored") {
        val [model, warnings] = modelAndWarnings(
            vehicles("#/components/schemas/Stranger") + """, "Stranger": { "type": "object" }"""
        )
        assertEquals(null, assertIs<Model.DiscriminatedObject>(model).defaultCase)
        assertEquals(1, warnings.count { "defaultMapping" in it && "ignored" in it }, warnings.toString())
    }
}
