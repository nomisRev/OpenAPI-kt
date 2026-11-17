package io.github.nomisrev.transformers

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.registry.DefaultDiscriminatorValueExtensions
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.toModel
import io.github.nomisrev.openapi.routes.SchemaContext
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * A discriminator without a `mapping` on a base with `properties` that component schemas extend through `allOf`: the
 * implicit mapping, whose tag is the schema name of a subtype (bitbucket.org `object`, vmware.local:vrni `BaseEntity`,
 * nexmo.com:reports `report_request`, windows.net:graphrbac `DirectoryObject`, flat.io `UserBasics`, britbox.co.uk
 * `ItemSummary`, beezup.com, betfair.com). Each subtype is a case under its schema name, and the base is a `Default`
 * case for every other tag. A case's tag is confirmed when the schema says it: a single-value `enum` or `const` of the
 * discriminator property in the subtype, a configured extension of the subtype that names it (AutoRest's
 * `x-ms-discriminator-value` by default), or the base's `enum` of it listing the subtype's name. A confirmed case is a
 * case like one of a mapping; any other case keeps the property, and its serializer checks nothing
 * ([Model.DiscriminatedObject.ImplicitMapping]). A base without subtypes stays a plain object, and a base with a
 * mapping, also a partial one, is unchanged.
 */
val discriminatorWithoutMappingSpec by testSuite {
    fun ref(name: String): String = $$"""{ "$ref": "#/components/schemas/$$name" }"""

    fun document(schemas: Map<String, String>, version: String = "3.0.3"): String = """
        {
          "openapi": "$version",
          "info": { "title": "test", "version": "1.0.0" },
          "paths": {},
          "components": { "schemas": { ${schemas.entries.joinToString(",\n") { [name, schema] -> "\"$name\": $schema" }} } }
        }
        """.trimIndent()

    /** A base whose discriminator `type` has no mapping; [type] is the declaration of `type`. */
    fun base(
        properties: String = """"name": { "type": "string" }""",
        type: String = """{ "type": "string" }""",
        extra: String = "",
    ): String = """
        {
          "type": "object",
          "required": ["type"],
          "properties": { "type": $type, $properties },
          "discriminator": { "propertyName": "type" }$extra
        }
        """.trimIndent()

    fun extends(parent: String, properties: String = ""): String =
        """{ "allOf": [${ref(parent)}, { "type": "object", "properties": { $properties } }] }"""

    suspend fun model(
        name: String,
        schemas: Map<String, String>,
        version: String = "3.0.3",
        context: SchemaContext = SchemaContext.Write,
        extensions: List<String> = DefaultDiscriminatorValueExtensions,
    ): Pair<Model, List<String>> =
        Registry(OpenAPI.fromJson(document(schemas, version)), discriminatorValueExtensions = extensions).use { registry ->
            val model = with(registry) {
                ReferenceOr.schema(name).toModel(NamingContext.reference(name, SchemaContext.Null), context)
            }
            model to registry.warnings()
        }

    suspend fun discriminated(
        name: String,
        schemas: Map<String, String>,
        version: String = "3.0.3",
        context: SchemaContext = SchemaContext.Write,
        extensions: List<String> = DefaultDiscriminatorValueExtensions,
    ): Pair<Model.DiscriminatedObject, List<String>> {
        val [model, warnings] = model(name, schemas, version, context, extensions)
        return assertIs<Model.DiscriminatedObject>(model) to warnings
    }

    fun Model.DiscriminatedObject.names(): List<String> =
        subtypes.map { (it.context.nested.last() as NamingContext.DiscriminatedObjectCase).discriminator }

    fun Model.DiscriminatedObject.case(name: String): Model.Object = subtypes.single {
        (it.context.nested.last() as NamingContext.DiscriminatedObjectCase).discriminator == name
    }

    fun implicit(default: String = "Default", unchecked: Set<String>, ambiguous: Set<String> = emptySet()) =
        Model.DiscriminatedObject.ImplicitMapping(default, unchecked, ambiguous)

    test("a base without a mapping is a hierarchy of its subtypes by schema name, and Default for every other tag") {
        val [pet, warnings] = discriminated(
            "Pet",
            mapOf(
                "Pet" to base(),
                "Cat" to extends("Pet", """"huntingSkill": { "type": "string" }"""),
                "Dog" to extends("Pet", """"packSize": { "type": "integer" }"""),
            ),
        )
        assertEquals(listOf("Default", "Cat", "Dog"), pet.names())
        assertEquals(implicit(unchecked = setOf("Cat", "Dog")), pet.implicitMapping)
        assertEquals(emptyMap(), pet.caseTags)
        // An unconfirmed case keeps its tag as an ordinary property, as the flat class of the subtype has it.
        assertEquals(setOf("type", "name", "huntingSkill"), pet.case("Cat").properties.keys)
        assertEquals(setOf("type", "name", "packSize"), pet.case("Dog").properties.keys)
        assertEquals(setOf("type", "name"), pet.case("Default").properties.keys)
        assertEquals(true, pet.case("Default").properties.getValue("type").isRequired)
        // The interface exposes the discriminator only when every case has it (the renderer checks the types).
        assertEquals(setOf("type", "name"), pet.abstractProperties.keys)
        assertEquals(emptyList(), warnings)
    }

    test("the base's enum of the discriminator that lists a subtype's name confirms its tag") {
        val [pet, _] = discriminated(
            "Pet",
            mapOf(
                "Pet" to base(type = """{ "type": "string", "enum": ["Cat", "Dog", "Fish"] }"""),
                "Cat" to extends("Pet", """"huntingSkill": { "type": "string" }"""),
                "Dog" to extends("Pet", """"packSize": { "type": "integer" }"""),
            ),
        )
        assertEquals(listOf("Default", "Cat", "Dog"), pet.names())
        assertEquals(implicit(unchecked = emptySet()), pet.implicitMapping)
        assertEquals(setOf("name", "huntingSkill"), pet.case("Cat").properties.keys)
        assertEquals(setOf("type", "name"), pet.case("Default").properties.keys)
        assertEquals(emptyMap(), pet.caseTags)
    }

    test("an enum of the base's discriminator behind a \$ref confirms the subtypes it lists") {
        val [pet, _] = discriminated(
            "Pet",
            mapOf(
                "PetType" to """{ "type": "string", "enum": ["Cat", "Other"] }""",
                "Pet" to base(type = ref("PetType")),
                "Cat" to extends("Pet", """"huntingSkill": { "type": "string" }"""),
                "Dog" to extends("Pet", """"packSize": { "type": "integer" }"""),
            ),
        )
        assertEquals(implicit(unchecked = setOf("Dog")), pet.implicitMapping)
        assertEquals(setOf("name", "huntingSkill"), pet.case("Cat").properties.keys)
        assertEquals(setOf("type", "name", "packSize"), pet.case("Dog").properties.keys)
    }

    test("a single-value enum or const of the discriminator in a subtype confirms its tag, the case keeps its name") {
        val [pet, _] = discriminated(
            "Pet",
            mapOf(
                "Pet" to base(),
                "Cat" to """
                    { "allOf": [${ref("Pet")}, { "type": "object", "properties": {
                      "type": { "type": "string", "enum": ["feline"] }, "huntingSkill": { "type": "string" } } }] }
                """.trimIndent(),
                "Dog" to """
                    { "allOf": [${ref("Pet")}], "properties": { "type": { "const": "Dog" } } }
                """.trimIndent(),
            ),
            version = "3.1.0",
        )
        assertEquals(listOf("Default", "Cat", "Dog"), pet.names())
        assertEquals(implicit(unchecked = emptySet()), pet.implicitMapping)
        assertEquals(mapOf("Cat" to listOf("feline")), pet.caseTags)
        assertEquals(setOf("name", "huntingSkill"), pet.case("Cat").properties.keys)
        assertEquals(setOf("name"), pet.case("Dog").properties.keys)
    }

    test("confirmed and unconfirmed cases mix in one hierarchy") {
        val [entity, _] = discriminated(
            "BaseEntity",
            mapOf(
                "BaseEntity" to base(type = """{ "type": "string", "enum": ["Host", "Flow"] }"""),
                "Host" to extends("BaseEntity", """"ip": { "type": "string" }"""),
                "Vm" to extends("BaseEntity", """"cpu": { "type": "integer" }"""),
            ),
        )
        assertEquals(implicit(unchecked = setOf("Vm")), entity.implicitMapping)
        assertEquals(setOf("name", "ip"), entity.case("Host").properties.keys)
        assertEquals(setOf("type", "name", "cpu"), entity.case("Vm").properties.keys)
    }

    test("a subtype's multi-value enum of the discriminator is no set of tags: the case stays unconfirmed") {
        val [selector, _] = discriminated(
            "Object",
            mapOf(
                "Object" to base(),
                "PipelineSelector" to """
                    { "allOf": [${ref("Object")}, { "type": "object", "properties": {
                      "type": { "type": "string", "enum": ["branches", "tags", "default"] }, "pattern": { "type": "string" } } }] }
                """.trimIndent(),
            ),
        )
        assertEquals(implicit(unchecked = setOf("PipelineSelector")), selector.implicitMapping)
        val type = selector.case("PipelineSelector").properties.getValue("type").model
        assertIs<Model.Enum>(type)
        assertEquals(emptyMap(), selector.caseTags)
    }

    test("a base without a mapping and without subtypes stays a plain object") {
        val [model, warnings] = model("Pet", mapOf("Pet" to base()))
        assertEquals(setOf("type", "name"), assertIs<Model.Object>(model).properties.keys)
        assertEquals(emptyList(), warnings)
    }

    test("a subtype of an intermediate parent is a case of the top base with the properties of every parent") {
        val [obj, _] = discriminated(
            "Object",
            mapOf(
                "Object" to base(),
                "Account" to extends("Object", """"username": { "type": "string" }"""),
                "Team" to extends("Account", """"members": { "type": "integer" }"""),
            ),
        )
        assertEquals(listOf("Default", "Account", "Team"), obj.names())
        assertEquals(setOf("type", "name", "username", "members"), obj.case("Team").properties.keys)
        assertEquals(implicit(unchecked = setOf("Account", "Team")), obj.implicitMapping)
    }

    test("a subtype with two allOf \$refs, redeclaring the base's enum of tags by \$ref, is confirmed by it") {
        // nexmo.com:reports: `report_request` lists every subtype in the enum of `product`, and each subtype is
        // `allOf: [report_request, <filters>]` and redeclares `product` as the same enum by `$ref`.
        val [report, _] = discriminated(
            "report_request",
            mapOf(
                "product" to """{ "type": "string", "enum": ["sms", "voice"] }""",
                "report_request" to """
                    { "type": "object", "required": ["product"], "properties": {
                      "product": ${ref("product")}, "account_id": { "type": "string" } },
                      "discriminator": { "propertyName": "product" } }
                """.trimIndent(),
                "filters" to """{ "type": "object", "properties": { "direction": { "type": "string" } } }""",
                "sms" to """
                    { "allOf": [${ref("report_request")}, ${ref("filters")}],
                      "properties": { "product": ${ref("product")} } }
                """.trimIndent(),
                "voice" to """{ "allOf": [${ref("report_request")}, ${ref("filters")}] }""",
            ),
        )
        assertEquals(listOf("Default", "sms", "voice"), report.names())
        assertEquals(implicit(unchecked = emptySet()), report.implicitMapping)
        assertEquals(setOf("account_id", "direction"), report.case("sms").properties.keys)
    }

    test("a subtype with type: object and properties next to allOf has them, and the base's additionalProperties") {
        // windows.net:graphrbac `DirectoryObject`: readOnly `objectId`, `additionalProperties: {type: object}`.
        val [directory, _] = discriminated(
            "DirectoryObject",
            mapOf(
                "DirectoryObject" to base(
                    properties = """"objectId": { "type": "string", "readOnly": true }""",
                    extra = """, "additionalProperties": { "type": "object" }""",
                ),
                "User" to """
                    { "type": "object", "allOf": [${ref("DirectoryObject")}],
                      "properties": { "mail": { "type": "string" } } }
                """.trimIndent(),
            ),
            context = SchemaContext.Read,
        )
        assertEquals(setOf("type", "objectId", "mail"), directory.case("User").properties.keys)
        val user = directory.case("User").additionalProperties
        val default = directory.case("Default").additionalProperties
        assertIs<Model.Object.AdditionalProperties.Schema>(user)
        assertIs<Model.Object.AdditionalProperties.Schema>(default)
    }

    test("a readOnly property of the base is in the response cases and not in the request cases") {
        val schemas = mapOf(
            "DirectoryObject" to base(properties = """"objectId": { "type": "string", "readOnly": true }"""),
            "User" to extends("DirectoryObject", """"mail": { "type": "string" }"""),
        )
        val [read, _] = discriminated("DirectoryObject", schemas, context = SchemaContext.Read)
        val [write, _] = discriminated("DirectoryObject", schemas, context = SchemaContext.Write)
        assertEquals(setOf("type", "objectId", "mail"), read.case("User").properties.keys)
        assertEquals(setOf("type", "mail"), write.case("User").properties.keys)
        assertEquals(setOf("type", "objectId"), read.case("Default").properties.keys)
        assertEquals(setOf("type"), write.case("Default").properties.keys)
    }

    suspend fun referenced(schemas: Map<String, String>): NamingContext =
        Registry(OpenAPI.fromJson(document(schemas + ("Holder" to """
            { "type": "object", "properties": { "pet": ${ref("Target")} } }
        """.trimIndent())))).use { registry ->
            val holder = with(registry) {
                ReferenceOr.schema("Holder").toModel(NamingContext.reference("Holder", SchemaContext.Null), SchemaContext.Write)
            }
            assertIs<Model.Reference>(assertIs<Model.Object>(holder).properties.getValue("pet").model).context
        }

    test("a \$ref to a subtype is its case by schema name, also when its tag is confirmed under another value") {
        val case = NamingContext.reference("Pet", SchemaContext.Write).nest(NamingContext.DiscriminatedObjectCase("Target"))
        assertEquals(case, referenced(mapOf("Pet" to base(), "Target" to extends("Pet"))))
        assertEquals(
            case,
            referenced(
                mapOf(
                    "Pet" to base(),
                    "Target" to extends("Pet", """"type": { "type": "string", "enum": ["feline"] }"""),
                )
            ),
        )
    }

    test("two cases that confirm one tag are selected by neither, with a warning") {
        val [pet, warnings] = discriminated(
            "Pet",
            mapOf(
                "Pet" to base(),
                "Cat" to extends("Pet", """"type": { "type": "string", "enum": ["feline"] }"""),
                "Lion" to extends("Pet", """"type": { "type": "string", "enum": ["feline"] }"""),
            ),
        )
        assertEquals(implicit(unchecked = emptySet(), ambiguous = setOf("feline")), pet.implicitMapping)
        assertEquals(
            listOf(
                "Discriminator of 'Pet' without mapping: 'Cat' and 'Lion' both have the tag 'feline'; the base " +
                    "selects neither by it."
            ),
            warnings,
        )
    }

    test("a confirmed tag that is another case's schema name selects the confirmed case, with a warning") {
        val [pet, warnings] = discriminated(
            "Pet",
            mapOf(
                "Pet" to base(),
                "Cat" to extends("Pet", """"type": { "type": "string", "enum": ["Dog"] }"""),
                "Dog" to extends("Pet", """"packSize": { "type": "integer" }"""),
            ),
        )
        assertEquals(implicit(unchecked = setOf("Dog")), pet.implicitMapping)
        assertEquals(mapOf("Cat" to listOf("Dog")), pet.caseTags)
        assertEquals(
            listOf(
                "Discriminator of 'Pet' without mapping: 'Cat' has the tag 'Dog', which is also the schema name of " +
                    "'Dog'; the base selects 'Cat' by it."
            ),
            warnings,
        )
    }

    test("a subtype named Default keeps its name, and the base's own case takes another") {
        val [pet, _] = discriminated("Pet", mapOf("Pet" to base(), "Default" to extends("Pet")))
        assertEquals(listOf("Default2", "Default"), pet.names())
        assertEquals(implicit(default = "Default2", unchecked = setOf("Default")), pet.implicitMapping)
    }

    /** A subtype of [parent] with `type: object` and [properties] next to `allOf`, and the extensions [extensions]. */
    fun tagged(parent: String, extensions: String, properties: String = """"displayName": { "type": "string" }"""): String =
        """{ "type": "object", "allOf": [${ref(parent)}], "properties": { $properties }, $extensions }"""

    test("x-ms-discriminator-value of a subtype confirms its tag, the case keeps its schema name") {
        // windows.net:graphrbac: `ADGroup` has `x-ms-discriminator-value: Group`, `AppRoleAssignment` its own name,
        // `User` none.
        val [directory, warnings] = discriminated(
            "DirectoryObject",
            mapOf(
                "DirectoryObject" to base(properties = """"objectId": { "type": "string" }"""),
                "ADGroup" to tagged("DirectoryObject", """"x-ms-discriminator-value": "Group""""),
                "AppRoleAssignment" to tagged(
                    "DirectoryObject",
                    """"x-ms-discriminator-value": "AppRoleAssignment"""",
                    """"principalId": { "type": "string" }""",
                ),
                "User" to tagged("DirectoryObject", """"x-ms-other": "Person"""", """"mail": { "type": "string" }"""),
            ),
        )
        assertEquals(listOf("Default", "ADGroup", "AppRoleAssignment", "User"), directory.names())
        assertEquals(implicit(unchecked = setOf("User")), directory.implicitMapping)
        assertEquals(mapOf("ADGroup" to listOf("Group")), directory.caseTags)
        assertEquals(setOf("objectId", "displayName"), directory.case("ADGroup").properties.keys)
        assertEquals(setOf("objectId", "principalId"), directory.case("AppRoleAssignment").properties.keys)
        assertEquals(setOf("type", "objectId", "mail"), directory.case("User").properties.keys)
        assertEquals(emptyList(), warnings)
    }

    test("a single-value enum of the discriminator wins over a different extension value, with a warning") {
        val [pet, warnings] = discriminated(
            "Pet",
            mapOf(
                "Pet" to base(),
                "Cat" to tagged(
                    "Pet",
                    """"x-ms-discriminator-value": "cat"""",
                    """"type": { "type": "string", "enum": ["feline"] }""",
                ),
                "Dog" to tagged("Pet", """"x-ms-discriminator-value": "Dog"""", """"type": { "const": "Dog" }"""),
            ),
            version = "3.1.0",
        )
        assertEquals(implicit(unchecked = emptySet()), pet.implicitMapping)
        assertEquals(mapOf("Cat" to listOf("feline")), pet.caseTags)
        assertEquals(
            listOf(
                "Discriminator of 'Pet' without mapping: 'Cat' declares the tag 'feline' as 'type' and 'cat' as " +
                    "x-ms-discriminator-value; the base selects it by 'feline'."
            ),
            warnings,
        )
    }

    test("an extension value that is a number or boolean is its text, any other value is ignored with a warning") {
        val [pet, warnings] = discriminated(
            "Pet",
            mapOf(
                "Pet" to base(),
                "Cat" to tagged("Pet", """"x-ms-discriminator-value": 7"""),
                "Dog" to tagged("Pet", """"x-ms-discriminator-value": true"""),
                "Fish" to tagged("Pet", """"x-ms-discriminator-value": { "value": "fish" }"""),
                "Bird" to tagged("Pet", """"x-ms-discriminator-value": null"""),
            ),
        )
        assertEquals(implicit(unchecked = setOf("Fish", "Bird")), pet.implicitMapping)
        assertEquals(mapOf("Cat" to listOf("7"), "Dog" to listOf("true")), pet.caseTags)
        assertEquals(setOf("type", "name", "displayName"), pet.case("Fish").properties.keys)
        assertEquals(
            listOf(
                """Discriminator of 'Pet' without mapping: x-ms-discriminator-value of 'Fish' is {"value":"fish"}, """ +
                    "which is no tag; it is ignored.",
                "Discriminator of 'Pet' without mapping: x-ms-discriminator-value of 'Bird' is null, which is no " +
                    "tag; it is ignored.",
            ),
            warnings,
        )
    }

    test("the configured extensions name the tag, the first one a subtype carries wins, and none is read when empty") {
        val schemas = mapOf(
            "Pet" to base(),
            "Cat" to tagged("Pet", """"x-ms-discriminator-value": "cat", "x-tag": "feline""""),
            "Dog" to tagged("Pet", """"x-ms-discriminator-value": "dog""""),
        )
        val [custom, _] = discriminated("Pet", schemas, extensions = listOf("x-tag", "x-ms-discriminator-value"))
        assertEquals(mapOf("Cat" to listOf("feline"), "Dog" to listOf("dog")), custom.caseTags)
        assertEquals(implicit(unchecked = emptySet()), custom.implicitMapping)
        val [only, _] = discriminated("Pet", schemas, extensions = listOf("x-tag"))
        assertEquals(mapOf("Cat" to listOf("feline")), only.caseTags)
        assertEquals(implicit(unchecked = setOf("Dog")), only.implicitMapping)
        val [none, warnings] = discriminated("Pet", schemas, extensions = emptyList())
        assertEquals(emptyMap(), none.caseTags)
        assertEquals(implicit(unchecked = setOf("Cat", "Dog")), none.implicitMapping)
        assertEquals(setOf("type", "name", "displayName"), none.case("Cat").properties.keys)
        assertEquals(emptyList(), warnings)
    }

    test("two subtypes with one extension value are selected by neither, with a warning") {
        val [directory, warnings] = discriminated(
            "DirectoryObject",
            mapOf(
                "DirectoryObject" to base(),
                "ADGroup" to tagged("DirectoryObject", """"x-ms-discriminator-value": "Group""""),
                "Team" to tagged("DirectoryObject", """"x-ms-discriminator-value": "Group""""),
            ),
        )
        assertEquals(implicit(unchecked = emptySet(), ambiguous = setOf("Group")), directory.implicitMapping)
        assertEquals(
            listOf(
                "Discriminator of 'DirectoryObject' without mapping: 'ADGroup' and 'Team' both have the tag 'Group'; " +
                    "the base selects neither by it."
            ),
            warnings,
        )
    }

    test("an extension on an inline allOf member of the subtype confirms its tag, unless the member is a parent") {
        // appcenter.ms inlines a parent, with its discriminator and its own x-ms-discriminator-value, as a member.
        val [pet, warnings] = discriminated(
            "Pet",
            mapOf(
                "Pet" to base(),
                "Cat" to """
                    { "allOf": [${ref("Pet")}, { "type": "object", "x-ms-discriminator-value": "kitty",
                      "properties": { "huntingSkill": { "type": "string" } } }] }
                """.trimIndent(),
                "Dog" to """
                    { "allOf": [${ref("Pet")}, { "type": "object", "x-ms-discriminator-value": "mammal",
                      "discriminator": { "propertyName": "kind" }, "properties": { "kind": { "type": "string" } } }] }
                """.trimIndent(),
            ),
        )
        assertEquals(implicit(unchecked = setOf("Dog")), pet.implicitMapping)
        assertEquals(mapOf("Cat" to listOf("kitty")), pet.caseTags)
        assertEquals(setOf("name", "huntingSkill"), pet.case("Cat").properties.keys)
        assertEquals(emptyList(), warnings)
    }

    test("an intermediate parent's extension is its own tag, not its subtype's") {
        val [obj, _] = discriminated(
            "Object",
            mapOf(
                "Object" to base(),
                "Account" to tagged("Object", """"x-ms-discriminator-value": "user"""", """"username": { "type": "string" }"""),
                "Team" to extends("Account", """"members": { "type": "integer" }"""),
            ),
        )
        assertEquals(mapOf("Account" to listOf("user")), obj.caseTags)
        assertEquals(implicit(unchecked = setOf("Team")), obj.implicitMapping)
    }

    test("a base with a mapping is unchanged by the extension of a subtype it does not list") {
        val mapped = """
            {
              "type": "object",
              "required": ["type"],
              "properties": { "type": { "type": "string" }, "name": { "type": "string" } },
              "discriminator": { "propertyName": "type", "mapping": { "cat": "#/components/schemas/Cat" } }
            }
        """.trimIndent()
        val [pet, warnings] = discriminated(
            "Pet",
            mapOf(
                "Pet" to mapped,
                "Cat" to tagged("Pet", """"x-ms-discriminator-value": "kitty"""", """"huntingSkill": { "type": "string" }"""),
                "Dog" to tagged("Pet", """"x-ms-discriminator-value": "doggo"""", """"packSize": { "type": "integer" }"""),
            ),
        )
        assertEquals(listOf("cat", "Dog"), pet.names())
        assertNull(pet.implicitMapping)
        assertEquals(emptyMap(), pet.caseTags)
        assertEquals(setOf("name", "packSize"), pet.case("Dog").properties.keys)
        assertEquals(emptyList(), warnings)
    }

    test("a base with a mapping, also a partial one, is unchanged: no Default and every case checked") {
        val partial = """
            {
              "type": "object",
              "required": ["type"],
              "properties": { "type": { "type": "string" }, "name": { "type": "string" } },
              "discriminator": { "propertyName": "type", "mapping": { "cat": "#/components/schemas/Cat" } }
            }
        """.trimIndent()
        val [pet, warnings] = discriminated(
            "Pet",
            mapOf(
                "Pet" to partial,
                "Cat" to extends("Pet", """"huntingSkill": { "type": "string" }"""),
                "Dog" to extends("Pet", """"packSize": { "type": "integer" }"""),
            ),
        )
        assertEquals(listOf("cat", "Dog"), pet.names())
        assertNull(pet.implicitMapping)
        assertEquals(emptyMap(), pet.caseTags)
        assertEquals(setOf("name"), pet.abstractProperties.keys)
        assertEquals(setOf("name", "packSize"), pet.case("Dog").properties.keys)
        assertEquals(emptyList(), warnings)
    }
}
