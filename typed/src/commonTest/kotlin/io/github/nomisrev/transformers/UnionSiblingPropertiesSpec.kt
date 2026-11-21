package io.github.nomisrev.transformers

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.toModel
import io.github.nomisrev.openapi.routes.SchemaContext
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * The keywords of a schema object all apply, `oneOf` / `anyOf` being one of them: a value validates against the
 * `properties` and `required` next to the union and against a branch. So each case is its branch with the properties
 * declared next to the union, as if every branch were `allOf: [<the keywords next to the union>, <the branch>]`
 * (`issues/union-sibling-properties-dropped.md`). A branch that already declares them stays what it is, a `$ref`
 * included.
 */
val unionSiblingPropertiesSpec by testSuite {
    fun ref(name: String): String = $$"""{ "$ref": "#/components/schemas/$$name" }"""

    fun document(schemas: String): String = """
        {
          "openapi": "3.1.0",
          "info": { "title": "test", "version": "1.0.0" },
          "paths": {},
          "components": { "schemas": { $schemas } }
        }
    """.trimIndent()

    suspend fun modelAndWarnings(name: String, schemas: String): Pair<Model, List<String>> =
        Registry(OpenAPI.fromJson(document(schemas))).use { registry ->
            val model = with(registry) {
                ReferenceOr.schema(name).toModel(NamingContext.reference(name, SchemaContext.Null), SchemaContext.Read)
            }
            model to registry.warnings()
        }

    /** The properties of each case, `!` for a required one: `[issue!, fixed, projects!]`. */
    fun Model.cases(): List<List<String>> = assertIs<Model.Union>(this, "$this").cases.map { case ->
        when (val model = case.model) {
            is Model.Object -> model.properties.map { [name, property] -> if (property.isRequired) "$name!" else name }
            is Model.Reference -> listOf("-> ${(model.context.head as NamingContext.Reference).name}")
            else -> listOf(model.toString())
        }
    }

    test("snyk.io: each case has the properties next to the union and those of its branch") {
        val [model, warnings] = modelAndWarnings(
            "Result",
            """
            "Result": {
              "type": "object",
              "required": ["issue"],
              "properties": { "issue": { "type": "string" }, "fixed": { "type": "boolean" } },
              "oneOf": [
                { "required": ["projects"], "properties": { "projects": { "type": "array", "items": { "type": "string" } } } },
                { "required": ["project"], "properties": { "project": { "type": "string" } } }
              ]
            }
            """,
        )
        assertEquals(listOf(listOf("issue!", "fixed", "projects!"), listOf("issue!", "fixed", "project!")), model.cases())
        assertEquals(emptyList(), warnings.filterNot { "named" in it })
    }

    test("wealthreader.com: anyOf branches that can both hold are the object, with the properties next to them") {
        val [model, _] = modelAndWarnings(
            "EntityData",
            """
            "EntityData": {
              "type": "object",
              "required": ["success"],
              "properties": { "success": { "type": "boolean" } },
              "anyOf": [
                { "properties": { "portfolios": { "type": "array", "items": { "type": "string" } } } },
                { "properties": { "accounts": { "type": "array", "items": { "type": "string" } } } }
              ]
            }
            """,
        )
        // A value may have `portfolios` and `accounts`: one object, not a case of each (`AnyOfCombinedSpec`).
        val properties = assertIs<Model.Object>(model, "$model").properties
        assertEquals(listOf("success", "portfolios", "accounts"), properties.keys.toList())
        assertEquals(listOf("success"), properties.filterValues { it.isRequired }.keys.toList())
    }

    test("anyOf branches that exclude each other each have the properties next to the union") {
        val [model, _] = modelAndWarnings(
            "EntityData",
            """
            "EntityData": {
              "type": "object",
              "required": ["success"],
              "properties": { "success": { "type": "boolean" } },
              "anyOf": [
                { "additionalProperties": false, "required": ["portfolios"],
                  "properties": { "success": { "type": "boolean" }, "portfolios": { "type": "array", "items": { "type": "string" } } } },
                { "additionalProperties": false, "required": ["accounts"],
                  "properties": { "success": { "type": "boolean" }, "accounts": { "type": "array", "items": { "type": "string" } } } }
              ]
            }
            """,
        )
        assertIs<Model.AnyOf>(model)
        assertEquals(listOf(listOf("success!", "portfolios!"), listOf("success!", "accounts!")), model.cases())
    }

    test("github.com check-runs: a branch narrows and requires a property declared next to the union") {
        val [model, warnings] = modelAndWarnings(
            "CheckRun",
            """
            "CheckRun": {
              "type": "object",
              "required": ["name"],
              "properties": {
                "name": { "type": "string" },
                "status": { "type": "string", "enum": ["queued", "in_progress", "completed"] },
                "conclusion": { "type": "string" }
              },
              "oneOf": [
                { "properties": { "status": { "enum": ["completed"] } }, "required": ["status", "conclusion"],
                  "additionalProperties": true },
                { "properties": { "status": { "enum": ["queued", "in_progress"] } }, "additionalProperties": true }
              ]
            }
            """,
        )
        assertEquals(listOf(listOf("name!", "status!", "conclusion!"), listOf("name!", "status", "conclusion")), model.cases())
        val statuses = assertIs<Model.Union>(model).cases.map { case ->
            val status = assertIs<Model.Object>(case.model).properties.getValue("status").model
            assertIs<Model.Enum>(status, "$status").values.map { it.rawValue }
        }
        assertEquals(listOf(listOf("completed"), listOf("queued", "in_progress")), statuses)
        assertEquals(emptyList(), warnings)
    }

    test("rebilly.com: a `\$ref` branch with the properties next to the union is a case of its own, with both") {
        val [model, _] = modelAndWarnings(
            "ReadyToPay",
            """
            "Amount": { "type": "object", "required": ["amount"], "properties": { "amount": { "type": "number" } } },
            "Items": { "type": "object", "required": ["items"],
              "properties": { "items": { "type": "array", "items": { "type": "string" } } } },
            "ReadyToPay": {
              "type": "object",
              "required": ["websiteId"],
              "properties": { "websiteId": { "type": "string" } },
              "oneOf": [${ref("Amount")}, ${ref("Items")}]
            }
            """,
        )
        assertEquals(listOf(listOf("websiteId!", "amount!"), listOf("websiteId!", "items!")), model.cases())
    }

    test("vercel.com, atlassian.com: a branch that declares what is next to the union stays what it is") {
        val [model, warnings] = modelAndWarnings(
            "Record",
            """
            "A": { "type": "object", "required": ["kind", "value"],
              "properties": { "kind": { "type": "string" }, "value": { "type": "string" } } },
            "Mx": { "type": "object", "required": ["kind", "priority"],
              "properties": { "kind": { "type": "string" }, "priority": { "type": "integer" } } },
            "Record": {
              "required": ["kind"],
              "properties": { "kind": { "type": "string" } },
              "oneOf": [${ref("A")}, ${ref("Mx")}]
            }
            """,
        )
        assertEquals(listOf(listOf("-> A"), listOf("-> Mx")), model.cases())
        assertEquals(emptyList(), warnings)
    }

    test("atlassian.com: `additionalProperties: false` next to the union does not close the branches") {
        val [model, warnings] = modelAndWarnings(
            "Variable",
            """
            "User": { "type": "object", "required": ["type", "accountId"],
              "properties": { "type": { "type": "string" }, "accountId": { "type": "string" } } },
            "Issue": { "type": "object", "required": ["type"],
              "properties": { "type": { "type": "string" }, "key": { "type": "string" } } },
            "Variable": {
              "type": "object",
              "additionalProperties": false,
              "required": ["type"],
              "properties": { "type": { "type": "string" } },
              "oneOf": [${ref("User")}, ${ref("Issue")}]
            }
            """,
        )
        assertEquals(listOf(listOf("-> User"), listOf("-> Issue")), model.cases())
        assertEquals(emptyList(), warnings)
    }

    test("webflow.com: cases that would share a name are still named by the enum that tells them apart") {
        val [model, warnings] = modelAndWarnings(
            "Execution",
            """
            "Execution": {
              "type": "object",
              "properties": { "status": { "type": "string" }, "output": { "type": "string" } },
              "oneOf": [
                { "type": "object", "properties": { "status": { "type": "string", "enum": ["succeeded"] } } },
                { "type": "object", "properties": { "status": { "type": "string", "enum": ["failed", "retry"] } } }
              ]
            }
            """,
        )
        val names = assertIs<Model.Union>(model).cases.map { case ->
            (assertIs<Model.Object>(case.model).context.nested.last() as NamingContext.UnionCase).value
        }
        assertEquals(listOf("Succeeded", "FailedOrRetry"), names)
        assertEquals(listOf(listOf("status", "output"), listOf("status", "output")), model.cases())
        assertEquals(emptyList(), warnings)
    }

    test("webflow.com: as an anyOf, an object without the optional status is both: one object") {
        val [model, _] = modelAndWarnings(
            "Execution",
            """
            "Execution": {
              "type": "object",
              "properties": { "status": { "type": "string" }, "output": { "type": "string" } },
              "anyOf": [
                { "type": "object", "properties": { "status": { "type": "string", "enum": ["succeeded"] } } },
                { "type": "object", "properties": { "status": { "type": "string", "enum": ["failed", "retry"] } } }
              ]
            }
            """,
        )
        val properties = assertIs<Model.Object>(model, "$model").properties
        assertEquals(setOf("status", "output"), properties.keys)
        // The values of both branches: one enum.
        val status = assertIs<Model.Enum>(properties.getValue("status").model, "${properties.getValue("status").model}")
        assertEquals(listOf("succeeded", "failed", "retry"), status.values.map { it.rawValue.toString() })
    }

    test("github.com create check run: with a discriminator, the case of several tags is named by them too") {
        val [model, _] = modelAndWarnings(
            "CheckRun",
            """
            "CheckRun": {
              "type": "object",
              "required": ["name"],
              "properties": {
                "name": { "type": "string" },
                "status": { "type": "string", "enum": ["queued", "in_progress", "completed"] }
              },
              "discriminator": { "propertyName": "status" },
              "oneOf": [
                { "properties": { "status": { "enum": ["completed"] } }, "required": ["status"] },
                { "properties": { "status": { "enum": ["queued", "in_progress"] } } }
              ]
            }
            """,
        )
        val names = assertIs<Model.Union>(model).cases.map { case ->
            (assertIs<Model.Object>(case.model).context.nested.last() as NamingContext.UnionCase).value
        }
        assertEquals(listOf("completed", "QueuedOrInProgress"), names)
    }

    test("wealthreader.com transactions: branches that add nothing leave the object of the properties") {
        val [model, _] = modelAndWarnings(
            "Transaction",
            """
            "Transaction": {
              "type": "object",
              "required": ["uuid"],
              "properties": { "uuid": { "type": "string" }, "isin": { "type": "string" }, "dgs": { "type": "string" } },
              "oneOf": [
                { "properties": { "isin": { "type": "string" } } },
                { "properties": { "dgs": { "type": "string" } } }
              ]
            }
            """,
        )
        val transaction = assertIs<Model.Object>(model, "$model")
        assertEquals(listOf("uuid", "isin", "dgs"), transaction.properties.keys.toList())
        assertEquals(NamingContext.reference("Transaction", SchemaContext.Null), transaction.context)
    }

    test("a branch that is no object is not given the properties: they say nothing about a string") {
        val [model, warnings] = modelAndWarnings(
            "NameOrPerson",
            """
            "NameOrPerson": {
              "properties": { "id": { "type": "string" } },
              "oneOf": [
                { "type": "string" },
                { "type": "object", "required": ["name"], "properties": { "name": { "type": "string" } } }
              ]
            }
            """,
        )
        val cases = assertIs<Model.Union>(model).cases.map { it.model }
        assertIs<Model.Primitive.String>(cases[0])
        assertEquals(listOf("id", "name"), assertIs<Model.Object>(cases[1]).properties.keys.toList())
        assertEquals(emptyList(), warnings)
    }

    /** The properties each case has from next to the union with the type declared there: `[issue, fixed]`. */
    fun Model.inherited(): List<Set<String>> =
        assertIs<Model.Union>(this, "$this").cases.map { assertIs<Model.Object>(it.model).inherited }

    test("the properties every case has as they are declared next to the union are inherited from it") {
        val [model, _] = modelAndWarnings(
            "Result",
            """
            "Result": {
              "type": "object",
              "required": ["issue"],
              "properties": { "issue": { "type": "string" }, "fixed": { "type": "boolean" } },
              "oneOf": [
                { "required": ["projects"], "properties": { "projects": { "type": "array", "items": { "type": "string" } } } },
                { "required": ["project"], "properties": { "project": { "type": "string" } } }
              ]
            }
            """,
        )
        assertEquals(listOf(setOf("issue", "fixed"), setOf("issue", "fixed")), model.inherited())
    }

    test("a property a branch narrows is not inherited; one a branch only requires is") {
        val [model, _] = modelAndWarnings(
            "CheckRun",
            """
            "CheckRun": {
              "type": "object",
              "required": ["name"],
              "properties": {
                "name": { "type": "string" },
                "status": { "type": "string", "enum": ["queued", "in_progress", "completed"] },
                "conclusion": { "type": "string" }
              },
              "oneOf": [
                { "properties": { "status": { "enum": ["completed"] } }, "required": ["status", "conclusion"] },
                { "properties": { "status": { "enum": ["queued", "in_progress"] } } }
              ]
            }
            """,
        )
        assertEquals(listOf(setOf("name", "conclusion"), setOf("name", "conclusion")), model.inherited())
    }

    test("the inline type of an inherited property is one type of the union, not one of each case") {
        val [model, _] = modelAndWarnings(
            "Result",
            """
            "Result": {
              "type": "object",
              "properties": {
                "detail": { "type": "object", "properties": { "url": { "type": "string" } } }
              },
              "oneOf": [
                { "required": ["projects"], "properties": { "projects": { "type": "array", "items": { "type": "string" } } } },
                { "required": ["project"], "properties": { "project": { "type": "string" } } }
              ]
            }
            """,
        )
        val union = assertIs<Model.Union>(model)
        val details = union.cases.map { case ->
            assertIs<Model.Object>(assertIs<Model.Object>(case.model).properties.getValue("detail").model)
        }
        val expected = union.context.nest(NamingContext.ObjectProperty("detail"))
        assertEquals(listOf(expected, expected), details.map { it.context })
        // A case does not declare it: the union does.
        assertEquals(listOf(emptySet(), emptySet()), union.cases.map { assertIs<Model.Object>(it.model).inline })
        assertEquals(setOf(expected), union.inline.filterIsInstance<Model.Object>().map { it.context }.toSet() - union.cases.map { (it.model as Model.Object).context }.toSet())
    }

    /** What each case inherits: an object of the union by its model, a `$ref` by the case. */
    fun Model.inheritedByCase(): List<Set<String>> = assertIs<Model.Union>(this, "$this").cases.map { case ->
        (case.model as? Model.Object)?.inherited ?: case.inherited
    }

    test("a case that is a reference inherits the properties it declares as they are declared next to the union") {
        val [model, warnings] = modelAndWarnings(
            "Notice",
            """
            "Email": { "type": "object", "required": ["id", "address"],
              "properties": { "id": { "type": "string" }, "sent": { "type": "boolean" }, "address": { "type": "string" } } },
            "Sms": { "type": "object", "required": ["id", "number"],
              "properties": { "id": { "type": "string" }, "sent": { "type": "boolean" }, "number": { "type": "string" } } },
            "Notice": {
              "properties": { "id": { "type": "string" }, "sent": { "type": "boolean" } },
              "required": ["id"],
              "oneOf": [${ref("Email")}, ${ref("Sms")}]
            }
            """,
        )
        assertEquals(listOf(listOf("-> Email"), listOf("-> Sms")), model.cases())
        assertEquals(listOf(setOf("id", "sent"), setOf("id", "sent")), model.inheritedByCase())
        assertEquals(emptyList(), warnings)
    }

    test("a reference next to an object of the union: both inherit") {
        val [model, _] = modelAndWarnings(
            "Mixed",
            """
            "Whole": { "type": "object", "required": ["id", "whole"],
              "properties": { "id": { "type": "string" }, "whole": { "type": "boolean" } } },
            "Mixed": {
              "properties": { "id": { "type": "string" } },
              "required": ["id"],
              "oneOf": [${ref("Whole")}, { "required": ["part"], "properties": { "part": { "type": "string" } } }]
            }
            """,
        )
        val cases = assertIs<Model.Union>(model).cases.map { it.model }
        assertIs<Model.Reference>(cases[0])
        assertEquals(listOf(setOf("id"), setOf("id")), model.inheritedByCase())
    }

    test("a reference that declares the property as another type does not inherit it, nor do the cases next to it") {
        val [model, _] = modelAndWarnings(
            "Notice",
            """
            "Email": { "type": "object", "required": ["id"],
              "properties": { "id": { "type": "integer" }, "detail": { "type": "object", "properties": { "url": { "type": "string" } } } } },
            "Sms": { "type": "object", "required": ["id"],
              "properties": { "id": { "type": "string" }, "detail": { "type": "object", "properties": { "url": { "type": "string" } } } } },
            "Notice": {
              "properties": { "id": { "type": "string" }, "detail": { "type": "object", "properties": { "url": { "type": "string" } } } },
              "oneOf": [${ref("Email")}, ${ref("Sms")}]
            }
            """,
        )
        // `id` is an integer in one; `detail` is an inline type of each class, `Email.Detail` and `Sms.Detail`.
        assertEquals(listOf(emptySet(), emptySet()), model.inheritedByCase())
    }

    test("github.com create check run: with a discriminator the inline types of inherited properties are shared too") {
        val [model, _] = modelAndWarnings(
            "CheckRun",
            """
            "CheckRun": {
              "type": "object",
              "required": ["name"],
              "properties": {
                "name": { "type": "string" },
                "status": { "type": "string", "enum": ["queued", "in_progress", "completed"] },
                "output": { "type": "object", "required": ["title"], "properties": {
                  "title": { "type": "string" },
                  "annotations": { "type": "array", "items": { "type": "object", "properties": {
                    "level": { "type": "string", "enum": ["notice", "warning"] } } } }
                } },
                "actions": { "type": "array", "items": { "type": "object", "properties": { "label": { "type": "string" } } } }
              },
              "discriminator": { "propertyName": "status" },
              "oneOf": [
                { "properties": { "status": { "enum": ["completed"] } }, "required": ["status"], "additionalProperties": true },
                { "properties": { "status": { "enum": ["queued", "in_progress"] } }, "additionalProperties": true }
              ]
            }
            """,
        )
        assertEquals(listOf(setOf("name", "output", "actions"), setOf("name", "output", "actions")), model.inherited())
    }

    test("gerermesaffaires.com: `required` alone next to the union is required of each case that declares the property") {
        val [model, warnings] = modelAndWarnings(
            "Statement",
            """
            "Statement": {
              "required": ["documentId"],
              "oneOf": [
                { "type": "object", "properties": { "documentId": { "type": "string" }, "balance": { "type": "number" } } },
                { "type": "object", "properties": { "documentId": { "type": "string" }, "author": { "type": "string" } } }
              ]
            }
            """,
        )
        assertEquals(listOf(listOf("documentId!", "balance"), listOf("documentId!", "author")), model.cases())
        assertEquals(emptyList(), warnings.filterNot { "named" in it })
    }

    test("shipengine.com: a `required` that names a property of another branch leaves the branch as it is") {
        val [model, warnings] = modelAndWarnings(
            "Rates",
            """
            "ById": { "type": "object", "properties": { "shipment_id": { "type": "string" } } },
            "ByShipment": { "type": "object", "required": ["shipment"], "properties": { "shipment": { "type": "string" } } },
            "Rates": {
              "type": "object",
              "required": ["shipment_id", "shipment"],
              "oneOf": [${ref("ById")}, ${ref("ByShipment")}]
            }
            """,
        )
        // `ById` declares `shipment_id` as optional, so its case requires it; `ByShipment` requires `shipment` already.
        assertEquals(listOf(listOf("shipment_id!"), listOf("-> ByShipment")), model.cases())
        assertEquals(emptyList(), warnings)
    }

    test("telnyx.com: a `required` the branches already satisfy changes nothing") {
        val [model, warnings] = modelAndWarnings(
            "Record",
            """
            "Call": { "type": "object", "required": ["kind"], "properties": { "kind": { "type": "string" }, "to": { "type": "string" } } },
            "Text": { "type": "object", "required": ["kind"], "properties": { "kind": { "type": "string" }, "body": { "type": "string" } } },
            "Record": { "type": "object", "required": ["kind"], "oneOf": [${ref("Call")}, ${ref("Text")}] }
            """,
        )
        assertEquals(listOf(listOf("-> Call"), listOf("-> Text")), model.cases())
        assertEquals(emptyList(), warnings)
    }

    // `allOf` next to the union (`issues/allof-next-to-oneof-drops-the-branches.md`): its members are keywords next
    // to the union as `properties` are.
    val shipments = """
        "Options": { "type": "object", "properties": { "rate_options": { "type": "object", "properties": { "carrier": { "type": "string" } } } } },
        "ById": { "type": "object", "properties": { "shipment_id": { "type": "string" } } },
        "ByShipment": { "type": "object", "properties": { "shipment": { "type": "string" } } }
    """.trimIndent()

    test("shipengine.com: each case of a union next to `allOf` has the properties of the `allOf` and of its branch") {
        val [model, warnings] = modelAndWarnings(
            "Rates",
            """
            $shipments,
            "Rates": {
              "type": "object",
              "additionalProperties": false,
              "required": ["shipment_id", "shipment"],
              "allOf": [${ref("Options")}],
              "oneOf": [${ref("ById")}, ${ref("ByShipment")}]
            }
            """,
        )
        assertIs<Model.OneOf>(model)
        assertEquals(listOf(listOf("rate_options", "shipment_id!"), listOf("rate_options", "shipment!")), model.cases())
        assertEquals(listOf(setOf("rate_options"), setOf("rate_options")), model.inherited())
        assertEquals(emptyList(), warnings)
    }

    test("shipengine.com: `required` next to the union applies to a property of the `allOf`, and the same for anyOf") {
        val [model, warnings] = modelAndWarnings(
            "Rates",
            """
            $shipments,
            "Rates": {
              "required": ["rate_options"],
              "properties": { "note": { "type": "string" } },
              "allOf": [${ref("Options")}],
              "anyOf": [${ref("ById")}, ${ref("ByShipment")}]
            }
            """,
        )
        // `ById` and `ByShipment` can both hold, as branches of an `anyOf`: one object.
        val properties = assertIs<Model.Object>(model, "$model").properties
        assertEquals(setOf("rate_options", "note", "shipment_id", "shipment"), properties.keys)
        assertEquals(setOf("rate_options"), properties.filterValues { it.isRequired }.keys)
        assertEquals(emptyList(), warnings.filterNot { "can hold for one value together" in it })
    }

    test("branches next to `allOf` that only constrain it leave the object of the `allOf`") {
        val [model, warnings] = modelAndWarnings(
            "Rates",
            """
            "Both": { "type": "object", "properties": { "shipment_id": { "type": "string" }, "shipment": { "type": "string" } } },
            "Rates": {
              "allOf": [${ref("Both")}],
              "properties": { "note": { "type": "string" } },
              "anyOf": [{ "required": ["shipment_id"] }, { "required": ["shipment"] }]
            }
            """,
        )
        assertEquals(setOf("shipment_id", "shipment", "note"), assertIs<Model.Object>(model).properties.keys)
        assertEquals(emptyList(), warnings)
    }

    test("a union next to an `allOf` that declares no properties is not generated, with a warning") {
        val [model, warnings] = modelAndWarnings(
            "Code",
            """
            "Code": {
              "allOf": [{ "type": "string", "minLength": 2 }],
              "oneOf": [{ "type": "string", "format": "uuid" }, { "type": "string", "maxLength": 3 }]
            }
            """,
        )
        // The named string the `allOf` is, as before.
        assertEquals(false, model is Model.Union, "$model")
        assertEquals(1, warnings.count { "oneOf" in it && "allOf" in it }, "$warnings")
    }

    // `type` next to the union applies to each branch too (`issues/review-allof-oneof-anyof-2026-11-21.md`, 9).
    test("wealthreader.com: a branch without a type has the type next to the union") {
        val [model, warnings] = modelAndWarnings(
            "Code",
            """
            "Code": { "type": "string", "oneOf": [{ "enum": ["a", "b"] }, { "format": "uuid" }] }
            """,
        )
        val cases = assertIs<Model.Union>(model).cases.map { it.model }
        assertIs<Model.Enum>(cases[0], "${cases[0]}")
        assertIs<Model.Uuid>(cases[1], "${cases[1]}")
        assertEquals(emptyList(), warnings)
    }

    test("an integer next to the union is the type of a branch that only bounds it") {
        val [model, _] = modelAndWarnings(
            "Level",
            """
            "Level": { "type": "integer", "anyOf": [{ "minimum": 0, "maximum": 10 }, { "enum": [99] }] }
            """,
        )
        val cases = assertIs<Model.Union>(model).cases.map { it.model }
        assertEquals(1, cases.count { it is Model.Primitive.Int || it is Model.Primitive.Long }, cases.toString())
        assertEquals(0, cases.count { it is Model.FreeFormJson }, cases.toString())
    }

    test("a branch with a type of its own keeps it") {
        val [model, _] = modelAndWarnings(
            "Value",
            """
            "Value": { "type": ["string", "integer"], "oneOf": [{ "type": "string" }, { "type": "integer" }] }
            """,
        )
        val cases = assertIs<Model.Union>(model).cases.map { it.model }
        assertIs<Model.Primitive.String>(cases[0])
    }
}
