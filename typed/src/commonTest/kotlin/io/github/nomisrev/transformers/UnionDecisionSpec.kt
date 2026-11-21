package io.github.nomisrev.transformers

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.AmbiguousUnionCategory
import io.github.nomisrev.openapi.ApiTree
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.UnionDecision
import io.github.nomisrev.openapi.UnionDecision.Ambiguous
import io.github.nomisrev.openapi.UnionDecision.ByEnum
import io.github.nomisrev.openapi.UnionDecision.ByFirstElement
import io.github.nomisrev.openapi.UnionDecision.ByFormat
import io.github.nomisrev.openapi.UnionDecision.ByKey
import io.github.nomisrev.openapi.UnionDecision.ByKind
import io.github.nomisrev.openapi.UnionDecision.ByNumberShape
import io.github.nomisrev.openapi.UnionDecision.ByNullProperty
import io.github.nomisrev.openapi.UnionDecision.ByProperty
import io.github.nomisrev.openapi.UnionDecision.ByTag
import io.github.nomisrev.openapi.UnionDecision.Case
import io.github.nomisrev.openapi.UnionDecision.Fallback
import io.github.nomisrev.openapi.UnionDecision.IntegerRange
import io.github.nomisrev.openapi.UnionDecision.JsonKind
import io.github.nomisrev.openapi.UnionDecision.Limit
import io.github.nomisrev.openapi.UnionDecision.MostSpecific
import io.github.nomisrev.openapi.UnionDecision.StringFormat
import io.github.nomisrev.openapi.nodes
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Every union of the finished tree gets a decision ([Model.Union.decision]): a tree of checks on the JSON value whose
 * leaves are its cases, so that one value always selects one case. The most specific case wins, for `oneOf` and
 * `anyOf` alike. A value two cases admit is a warning of category [AmbiguousUnionCategory] only where the choice can be
 * wrong: identical shapes, a case that is another plus optional properties, or the analysis stopping at its depth limit
 * or at a cycle. An integral number between an integer and a number case, an empty array between two array cases and
 * an object without the optional property that distinguishes two cases lose nothing and are no warning.
 *
 * Slice 1 of `issues/design-deterministic-union-deserializers.md`: analysis and diagnostics only, the generated code
 * does not change.
 */
val unionDecisionSpec by testSuite {
    fun ref(name: String): String = $$"""{ "$ref": "#/components/schemas/$$name" }"""

    /** A document whose one operation responds with [root], so that [root] and what it refers to are generated. */
    fun document(schemas: Map<String, String>, root: String): String = """
        {
          "openapi": "3.1.0",
          "info": { "title": "test", "version": "1.0.0" },
          "paths": { "/u": { "get": { "responses": { "200": { "description": "ok",
            "content": { "application/json": { "schema": ${ref(root)} } } } } } } },
          "components": { "schemas": { ${schemas.entries.joinToString(",\n") { [name, schema] -> "\"$name\": $schema" }} } }
        }
        """.trimIndent()

    suspend fun tree(schemas: Map<String, String>, root: String = "U"): ApiTree =
        OpenAPI.fromJson(document(schemas, root)).toApiTree()

    fun ApiTree.union(name: String = "U"): Model.Union = models.filterIsInstance<Model.Union>().single {
        (it.context.head as NamingContext.Reference).name == name && it.context.nested.isEmpty()
    }

    fun ApiTree.unionWarnings(): List<String> = warnings.filter { "admit the same values" in it }
    val tellObjectsApart = "To tell them apart, give each case a required property with its own `enum` or `const` value, " +
        "or declare a `discriminator`."

    suspend fun decision(schemas: Map<String, String>, root: String = "U"): Pair<UnionDecision?, List<String>> {
        val tree = tree(schemas, root)
        return tree.union(root).decision to tree.unionWarnings()
    }

    fun obj(required: List<String>, properties: String): String =
        """{ "type": "object", "required": [${required.joinToString { "\"$it\"" }}], "properties": { $properties } }"""

    val shapes = mapOf(
        "Circle" to obj(listOf("radius"), """"radius": { "type": "number" }, "color": { "type": "string" }"""),
        "Square" to obj(listOf("side"), """"side": { "type": "number" }, "color": { "type": "string" }"""),
    )

    test("cases of different JSON kinds are selected by the kind of the value") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [
                  { "type": "string" }, { "type": "integer" },
                  { "type": "object", "properties": { "a": { "type": "string" } } },
                  { "type": "array", "items": { "type": "string" } }, { "type": "boolean" } ] }""",
            )
        )
        assertEquals(
            ByKind(
                mapOf(
                    JsonKind.String to Case(0),
                    JsonKind.Number to Case(1),
                    JsonKind.Object to Case(2),
                    JsonKind.Array to Case(3),
                    JsonKind.Boolean to Case(4),
                )
            ),
            decision,
        )
        assertEquals(emptyList(), warnings)
    }

    test("a declared discriminator selects its cases by tag") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("A")}, ${ref("B")}], "discriminator": { "propertyName": "type",
                  "mapping": { "a": "#/components/schemas/A", "b": "#/components/schemas/B" } } }""",
                "A" to obj(listOf("type"), """"type": { "type": "string" }, "x": { "type": "string" }"""),
                "B" to obj(listOf("type"), """"type": { "type": "string" }, "y": { "type": "string" }"""),
            )
        )
        assertEquals(ByTag("type", mapOf("a" to Case(0), "b" to Case(1))), decision)
        assertEquals(emptyList(), warnings)
    }

    test("a tag that two cases of a discriminator have selects them, and they are decided among themselves") {
        fun tagged(tags: String, key: String): String =
            obj(listOf("type", key), """"type": { "type": "string", "enum": [$tags] }, "$key": { "type": "string" }""")
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "anyOf": [${ref("Remote")}, ${ref("Local")}, ${ref("Leaf")}],
                  "discriminator": { "propertyName": "type" } }""",
                "Remote" to tagged(""""node", "remote"""", "remoteId"),
                "Local" to tagged(""""node", "local"""", "path"),
                "Leaf" to tagged(""""leaf"""", "name"),
            )
        )
        assertEquals(
            ByTag(
                "type",
                mapOf(
                    "node" to ByKey(mapOf("remoteId" to Case(0), "path" to Case(1)), otherwise = null),
                    "remote" to Case(0),
                    "local" to Case(1),
                    "leaf" to Case(2),
                ),
            ),
            decision,
        )
        assertEquals(emptyList(), warnings)
    }

    test("two cases with one tag and the same shape are ambiguous, with a warning") {
        fun message(): String =
            obj(listOf("type"), """"type": { "type": "string", "enum": ["message"] }, "text": { "type": "string" }""")
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("Sent")}, ${ref("Received")}, ${ref("Note")}],
                  "discriminator": { "propertyName": "type" } }""",
                "Sent" to message(),
                "Received" to message(),
                "Note" to obj(listOf("type"), """"type": { "type": "string", "enum": ["note"] }"""),
            )
        )
        val tags = (decision as ByTag).tags
        assertEquals(Case(2), tags["note"])
        assertEquals(listOf(0, 1), (tags["message"] as Ambiguous).cases)
        assertTrue(warnings.single().let { "'Sent'" in it && "'Received'" in it }, warnings.toString())
    }

    test("github.com check runs: an object without the tag is the case that does not require it") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("Completed")}, ${ref("Pending")}],
                  "discriminator": { "propertyName": "status" } }""",
                "Completed" to obj(
                    listOf("status", "conclusion"),
                    """"status": { "type": "string", "enum": ["completed"] }, "conclusion": { "type": "string" }""",
                ),
                "Pending" to obj(
                    emptyList(),
                    """"status": { "type": "string", "enum": ["queued", "in_progress"] }, "conclusion": { "type": "string" }""",
                ),
            )
        )
        assertEquals(
            ByKey(
                mapOf("status" to ByTag("status", mapOf("completed" to Case(0), "queued" to Case(1), "in_progress" to Case(1)))),
                otherwise = Case(1),
            ),
            decision,
        )
        assertEquals(emptyList(), warnings)
    }

    test("the cases without a tag of a discriminator are the fallback of the tags") {
        val [decision, warnings] = decision(
            mapOf(
                // An inline case has no schema name to be its tag; a reference without a tag has its name.
                "U" to """{ "oneOf": [
                  ${ref("Cat")},
                  ${obj(listOf("barks"), """"barks": { "type": "boolean" }""")},
                  ${obj(listOf("sings"), """"sings": { "type": "boolean" }""")}
                ], "discriminator": { "propertyName": "type" } }""",
                "Cat" to obj(listOf("type"), """"type": { "type": "string", "enum": ["cat"] }"""),
            )
        )
        assertEquals(
            Fallback(
                ByTag("type", mapOf("cat" to Case(0))),
                ByKey(mapOf("barks" to Case(1), "sings" to Case(2)), otherwise = null),
            ),
            decision,
        )
        assertEquals(emptyList(), warnings)
    }

    test("the cases of a nested union with a discriminator have its property, though their models do not declare it") {
        // The property of a native discriminator is the class discriminator, not a property of the case's model: an
        // object of `Text` or `Call` still always has `kind`, so `kind` does not tell `Plain` apart from them.
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("Plain")}, ${ref("Item")}] }""",
                "Plain" to obj(listOf("kind", "role"), """"kind": { "type": "string" }, "role": { "type": "string" }"""),
                "Item" to """{ "oneOf": [${ref("Text")}, ${ref("Call")}], "discriminator": { "propertyName": "kind" } }""",
                "Text" to obj(listOf("kind"), """"kind": { "type": "string", "enum": ["text"] }, "text": { "type": "string" }"""),
                "Call" to obj(listOf("kind"), """"kind": { "type": "string", "enum": ["call"] }, "id": { "type": "string" }"""),
            )
        )
        val keys = (decision as ByKey).keys
        assertTrue("kind" !in keys, decision.toString())
        assertEquals(Case(0), keys["role"])
        assertEquals(emptyList(), warnings)
    }

    test("objects are selected by a required key only one case declares") {
        val [decision, warnings] = decision(shapes + ("U" to """{ "oneOf": [${ref("Circle")}, ${ref("Square")}] }"""))
        assertEquals(ByKey(mapOf("radius" to Case(0), "side" to Case(1)), otherwise = null), decision)
        assertEquals(emptyList(), warnings)
    }

    test("a key that several cases require and no other declares selects them, and only they can be ambiguous") {
        // github.com `issue-event-for-issue`: `labeled` and `unlabeled` both require `label`, `assigned` `assignee`.
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("Labeled")}, ${ref("Unlabeled")}, ${ref("Assigned")}] }""",
                "Labeled" to obj(listOf("event", "label"), """"event": { "type": "string" }, "label": { "type": "string" }"""),
                "Unlabeled" to obj(listOf("event", "label"), """"event": { "type": "string" }, "label": { "type": "string" }"""),
                "Assigned" to obj(listOf("event", "assignee"), """"event": { "type": "string" }, "assignee": { "type": "string" }"""),
            )
        )
        assertEquals(
            ByKey(mapOf("label" to Ambiguous(listOf(0, 1), "identical shapes", alike = true), "assignee" to Case(2)), otherwise = null),
            decision,
        )
        assertEquals(
            listOf("Union 'U': cases 'Labeled' and 'Unlabeled' admit the same values (identical shapes). Such a value is read as 'Labeled'. $tellObjectsApart"),
            warnings,
        )
    }

    test("anyOf whose branches exclude each other is decided like oneOf") {
        // Closed: no object is both a circle and a square. Open ones are one type (`AnyOfCombinedSpec`).
        val closed = shapes.mapValues { it.value.replace("\"type\": \"object\"", "\"type\": \"object\", \"additionalProperties\": false") }
        val [oneOf, _] = decision(closed + ("U" to """{ "oneOf": [${ref("Circle")}, ${ref("Square")}] }"""))
        val [anyOf, warnings] = decision(closed + ("U" to """{ "anyOf": [${ref("Circle")}, ${ref("Square")}] }"""))
        assertEquals(oneOf, anyOf)
        assertEquals(emptyList(), warnings)
    }

    test("linqr.app: a string in the enum's values selects the enum case, any other string the string case") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "anyOf": [${ref("Icon")}, { "type": "string" }] }""",
                "Icon" to """{ "type": "string", "enum": ["icon://appstore", "icon://bitcoin"] }""",
            )
        )
        assertEquals(
            ByEnum(mapOf("icon://appstore" to Case(0), "icon://bitcoin" to Case(0)), otherwise = Case(1)),
            decision,
        )
        assertEquals(emptyList(), warnings)
    }

    test("an integral number in the integer case's range selects it, any other number the number case, no warning") {
        val [decision, warnings] = decision(mapOf("U" to """{ "oneOf": [{ "type": "integer" }, { "type": "number" }] }"""))
        assertEquals(ByNumberShape(Case(0), IntegerRange.Int64, otherwise = Case(1)), decision)
        assertEquals(emptyList(), warnings)

        val [ranges, _] = decision(
            mapOf(
                "U" to """{ "oneOf": [{ "type": "number" }, { "type": "integer", "format": "int64" },
                  { "type": "integer", "format": "int32" }] }"""
            )
        )
        assertEquals(
            ByNumberShape(Case(2), IntegerRange.Int32, ByNumberShape(Case(1), IntegerRange.Int64, otherwise = Case(0))),
            ranges,
        )
    }

    test("a string is decided by the formats that are typed, date-time, date and uuid, and else is the plain string") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [{ "type": "string", "format": "date-time" }, { "type": "string", "format": "date" },
                  { "type": "string", "format": "uuid" }, { "type": "string" }] }"""
            )
        )
        assertEquals(
            ByFormat(
                mapOf(StringFormat.DateTime to Case(0), StringFormat.Date to Case(1), StringFormat.Uuid to Case(2)),
                otherwise = Case(3),
            ),
            decision,
        )
        // A malformed date decodes as the plain string case: accepted, with a warning.
        assertEquals(
            listOf(
                "Union 'U': cases 'DateTime', 'Date', 'Uuid' and 'String' admit the same values " +
                    "(a string is told apart by parsing it as date-time, date or uuid; one that does not parse is the plain string)."
            ),
            warnings,
        )
    }

    test("formats without a plain string case are told apart without a warning") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [{ "type": "string", "format": "date-time" }, { "type": "string", "format": "uuid" }] }"""
            )
        )
        assertEquals(ByFormat(mapOf(StringFormat.DateTime to Case(0), StringFormat.Uuid to Case(1)), otherwise = null), decision)
        assertEquals(emptyList(), warnings)
    }

    test("arrays are selected by their first element, and an empty array is the first array case without a warning") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [{ "type": "array", "items": { "type": "string" } },
                  { "type": "array", "items": { "type": "integer" } }] }"""
            )
        )
        assertEquals(
            ByFirstElement(
                ByKind(mapOf(JsonKind.String to Case(0), JsonKind.Number to Case(1))),
                empty = MostSpecific(Case(0), listOf(0, 1), "an empty array"),
            ),
            decision,
        )
        assertEquals(emptyList(), warnings)
    }

    test("github.com: validation-error and validation-error-simple are told apart by the first element of errors") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("validation-error")}, ${ref("validation-error-simple")}] }""",
                "validation-error" to obj(
                    listOf("message", "documentation_url"),
                    """"message": { "type": "string" }, "documentation_url": { "type": "string" },
                      "errors": { "type": "array", "items": { "type": "object", "required": ["code"], "properties": {
                        "resource": { "type": "string" }, "code": { "type": "string" } } } }""",
                ),
                "validation-error-simple" to obj(
                    listOf("message", "documentation_url"),
                    """"message": { "type": "string" }, "documentation_url": { "type": "string" },
                      "errors": { "type": "array", "items": { "type": "string" } }""",
                ),
            )
        )
        assertEquals(
            ByProperty(
                "errors",
                ByFirstElement(
                    ByKind(mapOf(JsonKind.Object to Case(0), JsonKind.String to Case(1))),
                    empty = MostSpecific(Case(0), listOf(0, 1), "an empty array"),
                ),
                absent = MostSpecific(Case(0), listOf(0, 1), "an object without 'errors'"),
            ),
            decision,
        )
        assertEquals(emptyList(), warnings)
    }

    test("objects with the same keys, of which one admits null for a property, are told apart by null there") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("Unassigned")}, ${ref("Assigned")}] }""",
                "Unassigned" to obj(listOf("actor", "app"), """"actor": { "type": "string" }, "app": { "type": ["string", "null"] }"""),
                "Assigned" to obj(listOf("actor", "app"), """"actor": { "type": "string" }, "app": { "type": "string" }"""),
            )
        )
        val byNull = assertIs<ByNullProperty>(decision, decision.toString())
        assertEquals("app", byNull.property)
        assertEquals(Case(0), byNull.isNull)
        // Any other value both read alike: the case that does not admit `null` is the more specific one.
        val otherwise = assertIs<Ambiguous>(byNull.otherwise)
        assertEquals(listOf(0, 1), otherwise.cases)
        assertEquals(1, otherwise.selected)
        assertEquals(
            listOf(
                "Union 'U': cases 'Unassigned' and 'Assigned' admit the same values (no key or property tells apart an " +
                    "object with 'app'). Such a value is read as 'Assigned'. $tellObjectsApart"
            ),
            warnings,
        )
    }

    test("a property that is not required reads null as absent: null there tells nothing apart") {
        val [decision, _] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("A")}, ${ref("B")}] }""",
                "A" to obj(listOf("actor"), """"actor": { "type": "string" }, "app": { "type": ["string", "null"] }"""),
                "B" to obj(listOf("actor"), """"actor": { "type": "string" }, "app": { "type": "string" }"""),
            )
        )
        assertIs<Ambiguous>(decision, decision.toString())
    }

    test("maps whose values differ are decided by their first value, as arrays by their first element") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("Texts")}, ${ref("Numbers")}] }""",
                "Texts" to """{ "type": "object", "additionalProperties": { "type": "string" } }""",
                "Numbers" to """{ "type": "object", "additionalProperties": { "type": "number" } }""",
            )
        )
        assertEquals(
            ByFirstElement(
                ByKind(mapOf(JsonKind.String to Case(0), JsonKind.Number to Case(1))),
                MostSpecific(Case(0), listOf(0, 1), "an empty object"),
                ofMap = true,
            ),
            decision,
        )
        assertEquals(emptyList(), warnings)
    }

    test("maps whose values nothing tells apart are the first declared, with a warning about their values") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("Texts")}, ${ref("Names")}, ${ref("Numbers")}] }""",
                "Texts" to """{ "type": "object", "additionalProperties": { "type": "string" } }""",
                "Names" to """{ "type": "object", "additionalProperties": { "type": "string", "minLength": 1 } }""",
                "Numbers" to """{ "type": "object", "additionalProperties": { "type": "number" } }""",
            )
        )
        val node = assertIs<ByFirstElement>(decision, decision.toString())
        val strings = assertIs<Ambiguous>(assertIs<ByKind>(node.element).kinds[JsonKind.String])
        assertEquals(listOf(0, 1), strings.cases)
        assertEquals(null, strings.limit)
        assertEquals(1, warnings.size, warnings.toString())
        assertTrue("their values" in warnings.single(), warnings.single())
        assertTrue("is read as 'Texts'" in warnings.single(), warnings.single())
    }

    test("influxdata.com: a property that is a map in one case, an object in another and an array in a third") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("Query")}, ${ref("Constant")}, ${ref("Mapped")}] }""",
                "Query" to obj(emptyList(), """"values": { "type": "object", "properties": {
                    "query": { "type": "string" }, "language": { "type": "string" } } }"""),
                "Constant" to obj(emptyList(), """"values": { "type": "array", "items": { "type": "string" } }"""),
                "Mapped" to obj(emptyList(), """"values": { "type": "object", "additionalProperties": { "type": "string" } }"""),
            )
        )
        // No case is tried: an object with a key `Query` declares is its, any other object with a value the map.
        val property = assertIs<ByProperty>(decision, decision.toString())
        assertEquals(emptyList(), property.nodes().filterIsInstance<Ambiguous>().filter { it.limit != null }.toList())
        val objects = assertIs<ByKey>(assertIs<ByKind>(property.value).kinds[JsonKind.Object])
        assertEquals(
            ByFirstElement(Case(2), MostSpecific(Case(0), listOf(0, 2), "an empty object"), ofMap = true),
            objects.otherwise,
        )
        assertEquals(emptyList(), warnings.filter { "tried in turn" in it })
    }

    test("OpenAPI 3.2 defaultMapping: any tag no mapping selects, and no tag, is the default case") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("Cat")}, ${ref("Dog")}, ${ref("Other")}], "discriminator": { "propertyName": "petType",
                  "mapping": { "cat": "#/components/schemas/Cat", "dog": "#/components/schemas/Dog" },
                  "defaultMapping": "#/components/schemas/Other" } }""",
                "Cat" to obj(listOf("petType"), """"petType": { "type": "string" }, "meows": { "type": "boolean" }"""),
                "Dog" to obj(listOf("petType"), """"petType": { "type": "string" }, "barks": { "type": "boolean" }"""),
                "Other" to obj(listOf("petType"), """"petType": { "type": "string" }, "name": { "type": "string" }"""),
            )
        )
        assertEquals(Fallback(ByTag("petType", mapOf("cat" to Case(0), "dog" to Case(1))), Case(2)), decision)
        assertEquals(emptyList(), warnings)
    }

    test("subtypes of one discriminated base are told apart by the tag of the base") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("Cat")}, ${ref("Dog")}] }""",
                "Pet" to """{ "type": "object", "required": ["petType"],
                  "properties": { "petType": { "type": "string" }, "name": { "type": "string" } },
                  "discriminator": { "propertyName": "petType", "mapping": {
                    "cat": "#/components/schemas/Cat", "dog": "#/components/schemas/Dog" } } }""",
                "Cat" to """{ "allOf": [${ref("Pet")}, { "type": "object", "properties": { "meows": { "type": "boolean" } } }] }""",
                "Dog" to """{ "allOf": [${ref("Pet")}, { "type": "object", "properties": { "barks": { "type": "boolean" } } }] }""",
            )
        )
        // Not by `meows` and `barks`, which a cat or a dog may not have.
        assertEquals(ByTag("petType", mapOf("cat" to Case(0), "dog" to Case(1))), decision)
        assertEquals(emptyList(), warnings)
    }

    test("a required boolean or integer enum of each case decides before a key only one case declares") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("Ok")}, ${ref("Err")}] }""",
                "Ok" to obj(listOf("success"), """"success": { "type": "boolean", "enum": [true] }, "data": { "type": "string" }"""),
                "Err" to obj(listOf("success"), """"success": { "type": "boolean", "enum": [false] }, "error": { "type": "string" }"""),
            )
        )
        // `{"success": false, "data": null, "error": "x"}` is an `Err`: `data` is not what tells them apart.
        val property = assertIs<ByProperty>(decision, decision.toString())
        assertEquals("success", property.property)
        assertNull(property.absent)
        assertEquals(ByEnum(mapOf("true" to Case(0), "false" to Case(1)), otherwise = null), property.value)
        assertEquals(emptyList(), warnings)
    }

    test("ideal-postcodes.co.uk: a property that tells every object apart is preferred to an earlier one that does not") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("PhoneNumber")}, ${ref("InvalidPhoneNumber")}] }""",
                "Carrier" to """{ "type": ["object", "null"], "required": ["name"],
                  "properties": { "name": { "type": "string" } } }""",
                "PhoneNumber" to obj(
                    listOf("carrier", "valid"),
                    """"carrier": ${ref("Carrier")}, "valid": { "type": "boolean", "enum": [true] }""",
                ),
                "InvalidPhoneNumber" to obj(
                    listOf("valid"),
                    """"carrier": { "type": ["string", "null"], "enum": [null] },
                      "valid": { "type": "boolean", "enum": [false] }""",
                ),
            )
        )
        // `carrier` is `null` in both: only `valid` tells an object with `"carrier": null` apart.
        assertEquals(
            ByProperty("valid", ByEnum(mapOf("true" to Case(0), "false" to Case(1)), otherwise = null), absent = null),
            decision,
        )
        assertEquals(emptyList(), warnings)
    }

    test("objects with the same keys are told apart by recursing into a shared property") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("A")}, ${ref("B")}] }""",
                "A" to obj(listOf("data"), """"data": ${obj(listOf("a"), """"a": { "type": "string" }""")}"""),
                "B" to obj(listOf("data"), """"data": ${obj(listOf("b"), """"b": { "type": "integer" }""")}"""),
            )
        )
        assertEquals(
            ByProperty("data", ByKey(mapOf("a" to Case(0), "b" to Case(1)), otherwise = null), absent = null),
            decision,
        )
        assertEquals(emptyList(), warnings)
    }

    test("the most specific case wins: an object that requires a key the other does not declare") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("Both")}, ${ref("One")}] }""",
                "Both" to obj(listOf("a", "b"), """"a": { "type": "string" }, "b": { "type": "string" }"""),
                "One" to obj(listOf("a"), """"a": { "type": "string" }"""),
            )
        )
        assertEquals(ByKey(mapOf("b" to Case(0)), otherwise = Case(1)), decision)
        assertEquals(emptyList(), warnings)
    }

    test("a free-form case is the fallback: selected for every value no more specific case admits, no warning") {
        val [decision, warnings] = decision(
            mapOf("U" to """{ "oneOf": [{ "type": "string" }, { "type": "integer" }, {}] }""")
        )
        assertEquals(
            // `1.5` is no integer: it is the free-form case.
            Fallback(
                ByKind(mapOf(JsonKind.String to Case(0), JsonKind.Number to ByNumberShape(Case(1), IntegerRange.Int64, otherwise = null))),
                fallback = Case(2),
            ),
            decision,
        )
        assertEquals(emptyList(), warnings)
    }

    test("a typed object next to any JSON value is selected by its keys, like next to any object") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [{}, ${ref("Cat")}] }""",
                "Cat" to obj(listOf("meow"), """"meow": { "type": "string" }, "name": { "type": "string" }"""),
            )
        )
        assertEquals(
            Fallback(
                ByKind(mapOf(JsonKind.Object to ByKey(mapOf("meow" to Case(1)), otherwise = null))),
                fallback = Case(0),
            ),
            decision,
        )
        assertEquals(emptyList(), warnings)
    }

    test("an enum, a format or an integer next to any JSON value is selected only for the values it admits") {
        val [enum, enumWarnings] = decision(
            mapOf(
                "U" to """{ "anyOf": [${ref("Color")}, {}] }""",
                "Color" to """{ "type": "string", "enum": ["red", "green"] }""",
            )
        )
        assertEquals(
            Fallback(
                ByKind(mapOf(JsonKind.String to ByEnum(mapOf("red" to Case(0), "green" to Case(0)), otherwise = null))),
                fallback = Case(1),
            ),
            enum,
        )
        assertEquals(emptyList(), enumWarnings)

        val [format, _] = decision(mapOf("U" to """{ "anyOf": [{ "type": "string", "format": "uuid" }, {}] }"""))
        assertEquals(
            Fallback(
                ByKind(mapOf(JsonKind.String to ByFormat(mapOf(StringFormat.Uuid to Case(0)), otherwise = null))),
                fallback = Case(1),
            ),
            format,
        )

        val [integer, _] = decision(mapOf("U" to """{ "anyOf": [{ "type": "integer", "format": "int32" }, {}] }"""))
        assertEquals(
            Fallback(
                ByKind(mapOf(JsonKind.Number to ByNumberShape(Case(0), IntegerRange.Int32, otherwise = null))),
                fallback = Case(1),
            ),
            integer,
        )

        val [plain, _] = decision(mapOf("U" to """{ "anyOf": [{ "type": "string" }, { "type": "number" }, { "type": "boolean" }, {}] }"""))
        assertEquals(
            Fallback(
                ByKind(mapOf(JsonKind.String to Case(0), JsonKind.Number to Case(1), JsonKind.Boolean to Case(2))),
                fallback = Case(3),
            ),
            plain,
        )
    }

    test("a free-form object case admits only objects: the fallback of the objects, not of every kind") {
        val [decision, warnings] = decision(
            mapOf("U" to """{ "oneOf": [{ "type": "string" }, { "type": "object" }, {}] }""")
        )
        assertEquals(
            Fallback(ByKind(mapOf(JsonKind.String to Case(0), JsonKind.Object to Case(1))), fallback = Case(2)),
            decision,
        )
        assertEquals(emptyList(), warnings)
    }

    test("a free-form object case and a map of any JSON admit the same objects, and are one case") {
        val tree = tree(
            mapOf(
                "U" to """{ "oneOf": [{ "type": "object", "additionalProperties": {} }, { "type": "object" }, { "type": "string" }] }"""
            )
        )
        val union = tree.union()
        assertEquals(2, union.cases.size)
        assertTrue(union.cases[0].model is Model.Dictionary)
        assertTrue(union.cases[1].model is Model.Primitive.String)
        assertEquals(ByKind(mapOf(JsonKind.Object to Case(0), JsonKind.String to Case(1))), union.decision)
        assertEquals(emptyList(), tree.unionWarnings())
    }

    test("the cases of a union that is a case are part of the decision, and select that case") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("Inner")}, { "type": "boolean" }] }""",
                "Inner" to """{ "oneOf": [{ "type": "string" }, { "type": "integer" }] }""",
            )
        )
        assertEquals(
            ByKind(
                mapOf(
                    JsonKind.String to Case(0, listOf(0)),
                    JsonKind.Number to Case(0, listOf(1)),
                    JsonKind.Boolean to Case(1),
                )
            ),
            decision,
        )
        assertEquals(emptyList(), warnings)
    }

    test("identical shapes are ambiguous, with a warning of category ambiguous-union naming the cases") {
        val tree = tree(
            mapOf(
                "Shape" to """{ "oneOf": [${ref("Circle")}, ${ref("RoundThing")}] }""",
                "Circle" to obj(listOf("radius"), """"radius": { "type": "number" }"""),
                "RoundThing" to obj(listOf("radius"), """"radius": { "type": "number" }"""),
            ),
            root = "Shape",
        )
        assertEquals(Ambiguous(listOf(0, 1), "identical shapes", alike = true), tree.union("Shape").decision)
        val warning = "Union 'Shape': cases 'Circle' and 'RoundThing' admit the same values (identical shapes). Such a value is read as 'Circle'. $tellObjectsApart"
        assertEquals(listOf(warning), tree.unionWarnings())
        assertEquals(AmbiguousUnionCategory, tree.warningCategories[warning])
    }

    test("an object case that is another plus optional properties is ambiguous for the values both admit") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("Plain")}, ${ref("Detailed")}] }""",
                "Plain" to obj(listOf("message"), """"message": { "type": "string" }"""),
                "Detailed" to obj(
                    listOf("message"),
                    """"message": { "type": "string" }, "detail": { "type": "string" }""",
                ),
            )
        )
        assertEquals(
            ByKey(
                mapOf("detail" to Case(1)),
                otherwise = Ambiguous(listOf(0, 1), "'Detailed' is 'Plain' plus optional properties", alike = true),
            ),
            decision,
        )
        assertEquals(
            listOf(
                "Union 'U': cases 'Plain' and 'Detailed' admit the same values ('Detailed' is 'Plain' plus optional " +
                    "properties). Such a value is read as 'Plain'. $tellObjectsApart"
            ),
            warnings,
        )
    }

    val xy = """"x": { "type": "string" }, "y": { "type": "string" }"""

    test("a key both cases declare and only one requires: an object without it is the other case") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("A")}, ${ref("B")}] }""",
                "A" to obj(listOf("x", "y"), xy),
                "B" to obj(listOf("y"), xy),
            )
        )
        assertEquals(
            ByKey(
                mapOf("x" to Ambiguous(listOf(0, 1), "no key or property tells apart an object with 'x'")),
                otherwise = Case(1),
            ),
            decision,
        )
        assertEquals(
            listOf("Union 'U': cases 'A' and 'B' admit the same values (no key or property tells apart an object with 'x'). Such a value is read as 'A'. $tellObjectsApart"),
            warnings,
        )
    }

    test("a key only some cases require narrows an object without it to the others, which can still be ambiguous") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("A")}, ${ref("B")}, ${ref("C")}] }""",
                "A" to obj(listOf("x", "y"), xy),
                "B" to obj(listOf("y"), xy),
                "C" to obj(listOf("y"), xy),
            )
        )
        assertEquals(
            ByKey(
                mapOf("x" to Ambiguous(listOf(0, 1, 2), "no key or property tells apart an object with 'x'")),
                otherwise = Ambiguous(listOf(1, 2), "identical shapes", alike = true),
            ),
            decision,
        )
        assertEquals(
            listOf(
                "Union 'U': cases 'A', 'B' and 'C' admit the same values (no key or property tells apart an object with 'x'). Such a value is read as 'A'. $tellObjectsApart",
                "Union 'U': cases 'B' and 'C' admit the same values (identical shapes). Such a value is read as 'B'. $tellObjectsApart",
            ).sorted(),
            warnings.sorted(),
        )
    }

    test("a key only some cases require narrows an object without it to the others, which another key tells apart") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("A")}, ${ref("B")}, ${ref("C")}] }""",
                "A" to obj(listOf("x", "y"), """$xy, "z": { "type": "string" }"""),
                "B" to obj(listOf("y", "z"), """$xy, "z": { "type": "string" }"""),
                "C" to obj(listOf("y"), xy),
            )
        )
        assertEquals(
            ByKey(
                mapOf("x" to Ambiguous(listOf(0, 1, 2), "no key or property tells apart an object with 'x'")),
                otherwise = ByKey(mapOf("z" to Case(1)), otherwise = Case(2)),
            ),
            decision,
        )
        assertEquals(
            listOf("Union 'U': cases 'A', 'B' and 'C' admit the same values (no key or property tells apart an object with 'x'). Such a value is read as 'A'. $tellObjectsApart"),
            warnings,
        )
    }

    test("several keys only some cases require are applied one after the other") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("A")}, ${ref("B")}, ${ref("C")}] }""",
                "A" to obj(listOf("x", "y"), xy),
                "B" to obj(listOf("y"), xy),
                "C" to obj(emptyList(), xy),
            )
        )
        assertEquals(
            ByKey(
                mapOf(
                    "x" to ByKey(
                        mapOf("y" to Ambiguous(listOf(0, 1, 2), "no key or property tells apart an object with 'x' and 'y'")),
                        otherwise = Case(2),
                    )
                ),
                otherwise = ByKey(
                    mapOf("y" to Ambiguous(listOf(1, 2), "no key or property tells apart an object with 'y'")),
                    otherwise = Case(2),
                ),
            ),
            decision,
        )
        assertEquals(
            listOf(
                "Union 'U': cases 'A', 'B' and 'C' admit the same values (no key or property tells apart an object with 'x' and 'y'). Such a value is read as 'A'. $tellObjectsApart",
                "Union 'U': cases 'B' and 'C' admit the same values (no key or property tells apart an object with 'y'). Such a value is read as 'B'. $tellObjectsApart",
            ).sorted(),
            warnings.sorted(),
        )
    }

    test("a key only some cases require, before a free-form object case: the other case still rejects other objects") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("A")}, ${ref("B")}, { "type": "object" }] }""",
                "A" to obj(listOf("x", "y"), xy),
                "B" to obj(listOf("y"), xy),
            )
        )
        assertEquals(
            Fallback(
                ByKey(
                    mapOf("x" to Ambiguous(listOf(0, 1), "no key or property tells apart an object with 'x'")),
                    otherwise = ByKey(mapOf("y" to Case(1)), otherwise = null),
                ),
                fallback = Case(2),
            ),
            decision,
        )
        assertEquals(
            listOf("Union 'U': cases 'A' and 'B' admit the same values (no key or property tells apart an object with 'x'). Such a value is read as 'A'. $tellObjectsApart"),
            warnings,
        )
    }

    test("keys that every case or no case requires do not tell the cases apart") {
        val [none, noneWarnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("A")}, ${ref("B")}] }""",
                "A" to obj(emptyList(), xy),
                "B" to obj(emptyList(), xy),
            )
        )
        assertEquals(Ambiguous(listOf(0, 1), "identical shapes", alike = true), none)
        assertEquals(listOf("Union 'U': cases 'A' and 'B' admit the same values (identical shapes). Such a value is read as 'A'. $tellObjectsApart"), noneWarnings)

        val [all, allWarnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("A")}, ${ref("B")}] }""",
                "A" to obj(listOf("x", "y"), xy),
                "B" to obj(listOf("x", "y"), xy),
            )
        )
        assertEquals(Ambiguous(listOf(0, 1), "identical shapes", alike = true), all)
        assertEquals(listOf("Union 'U': cases 'A' and 'B' admit the same values (identical shapes). Such a value is read as 'A'. $tellObjectsApart"), allWarnings)
    }

    test("cases that differ only below the depth limit are ambiguous, with a warning") {
        fun nested(levels: Int, leaf: String): String =
            if (levels == 0) leaf else obj(listOf("p"), """"p": ${nested(levels - 1, leaf)}""")
        val tree = tree(
            mapOf(
                "U" to """{ "oneOf": [${ref("A")}, ${ref("B")}] }""",
                "A" to nested(4, obj(listOf("a"), """"a": { "type": "string" }""")),
                "B" to nested(4, obj(listOf("b"), """"b": { "type": "string" }""")),
            )
        )
        val decision = tree.union().decision
        assertEquals(
            Ambiguous(listOf(0, 1), "nothing tells them apart within the depth limit of 3", Limit.Depth),
            decision,
        )
        val warning =
            "Union 'U': cases 'A' and 'B' admit the same values (nothing tells them apart within the depth limit of 3). The cases are tried in turn, and the first that reads the value is selected. $tellObjectsApart"
        assertEquals(listOf(warning), tree.unionWarnings())
        assertEquals(AmbiguousUnionCategory, tree.warningCategories[warning])
    }

    test("cases that differ only through a cycle are ambiguous, with a warning") {
        val tree = tree(
            mapOf(
                "U" to """{ "oneOf": [${ref("A")}, ${ref("B")}] }""",
                "A" to obj(listOf("child", "name"), """"child": ${ref("A")}, "name": { "type": "string" }"""),
                "B" to obj(listOf("child", "name"), """"child": ${ref("B")}, "name": { "type": "string" }"""),
            )
        )
        assertEquals(
            Ambiguous(listOf(0, 1), "nothing tells them apart before the cycle through 'child'", Limit.Cycle),
            tree.union().decision,
        )
        val warning =
            "Union 'U': cases 'A' and 'B' admit the same values (nothing tells them apart before the cycle through 'child'). The cases are tried in turn, and the first that reads the value is selected. $tellObjectsApart"
        assertEquals(listOf(warning), tree.unionWarnings())
        assertEquals(AmbiguousUnionCategory, tree.warningCategories[warning])
    }

    test("two plain string cases are ambiguous, a format that is not typed is a plain string") {
        val [decision, warnings] = decision(
            mapOf(
                "U" to """{ "oneOf": [${ref("Email")}, ${ref("Name")}] }""",
                "Email" to """{ "type": "string", "format": "email" }""",
                "Name" to """{ "type": "string" }""",
            )
        )
        assertEquals(Ambiguous(listOf(0, 1), "identical shapes", alike = true), decision)
        assertEquals(
            listOf("Union 'U': cases 'Email' and 'Name' admit the same values (identical shapes). Such a value is read as 'Email'."),
            warnings,
        )
    }

    test("every union of the tree is decided: nested in an object property, and in a route") {
        val tree = tree(
            mapOf(
                "U" to obj(
                    emptyList(),
                    """"value": { "oneOf": [{ "type": "string" }, { "type": "integer" }] }""",
                ),
            )
        )
        val holder = tree.models.filterIsInstance<Model.Object>().single()
        val union = holder.properties.getValue("value").model as Model.Union
        assertEquals(ByKind(mapOf(JsonKind.String to Case(0), JsonKind.Number to Case(1))), union.decision)
    }

    test("existing warnings have no category, every warning of the analysis has the category ambiguous-union") {
        val tree = tree(
            mapOf(
                "Shape" to """{ "oneOf": [${ref("Circle")}, ${ref("RoundThing")}] }""",
                "Circle" to obj(listOf("radius"), """"radius": { "type": "number" }"""),
                "RoundThing" to obj(listOf("radius"), """"radius": { "type": "number" }"""),
                "Orphan" to """{ "type": "string" }""",
            ),
            root = "Shape",
        )
        val unreferenced = tree.warnings.single { "not referenced" in it }
        assertNull(tree.warningCategories[unreferenced])
        assertTrue(tree.unionWarnings().isNotEmpty())
        assertEquals(
            tree.unionWarnings().associateWith { AmbiguousUnionCategory },
            tree.warningCategories,
        )
    }

    test("a union built outside toApiTree has no decision") {
        val union = Model.OneOf(
            NamingContext.reference("U", io.github.nomisrev.openapi.routes.SchemaContext.Null),
            emptyList(),
            default = null,
            description = null,
            title = null,
            dispatch = io.github.nomisrev.openapi.UnionDispatch.Structural,
            isNullable = false,
        )
        assertNull(union.decision)
    }
}
