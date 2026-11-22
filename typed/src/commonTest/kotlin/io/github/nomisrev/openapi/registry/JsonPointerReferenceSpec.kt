package io.github.nomisrev.openapi.registry

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.parser.Parameter
import io.github.nomisrev.openapi.routes.Route
import io.github.nomisrev.openapi.routes.SchemaContext
import io.github.nomisrev.openapi.routes.toRoutes
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

/**
 * A `$ref` is a JSON Pointer (RFC 6901, percent-decoded) into the document, not only `#/components/<section>/<name>`.
 * A reference is transparent: it resolves to what its target already generates, at the target's own place.
 *
 * - A target that generates no type (a primitive, a list of them) is that type at the reference, with the target's
 *   format, constraints, default and nullability.
 * - A target inside a component schema that generates a type (an object, an enum, a union) is that type: the
 *   reference is a [Model.Reference] to the context the target has in its component (`User.Address`), so nothing is
 *   declared a second time.
 * - A parameter, a response or a request body inside `paths` or a component is used as if it was written in place.
 * - A pointer that does not resolve, or resolves to another kind of object, fails naming the reference, where the
 *   `$ref` stands and what is there.
 */
val JsonPointerReferenceSpec by testSuite {
    class Resolved(val routes: List<Route>, private val models: Map<String, Model>) {
        fun route(path: String): Route = routes.single { it.path == path }
        fun component(name: String): Model.Object = assertIs<Model.Object>(models.getValue(name))
    }

    suspend fun resolve(paths: String, components: String = "", vararg generated: String): Resolved {
        val api = OpenAPI.fromJson(pointerDocument(paths, components))
        return Registry(api).use { registry ->
            with(registry) {
                Resolved(
                    api.toRoutes(),
                    generated.associateWith { NamingContext.Reference(it, SchemaContext.Null).toModel() },
                )
            }
        }
    }

    /** `Holder.use` is a `$ref` to [pointer]; `User`, `Admin` and `Holder` as the document generates them. */
    suspend fun holder(pointer: String): Resolved =
        resolve(Ping, schemas(User, Admin, holderOf(pointer)), "User", "Admin", "Holder")

    fun Resolved.use(): Model = component("Holder").property("use")

    // Slice 2: a target that generates no type.

    test("A1: a path parameter that points to a primitive property has the model of that property") {
        val resolved = resolve(
            $$""""/users/{id}": { "get": {
              "parameters": [ { "name": "id", "in": "path", "required": true, "schema": { "$ref": "#/components/schemas/User/properties/id" } } ],
              "responses": { "200": $${json($$"""{ "$ref": "#/components/schemas/User" }""")} }
            } }""",
            schemas(User),
            "User",
        )
        val id = resolved.route("/users/{id}").parameters.single()
        val target = resolved.component("User").property("id")
        assertIs<Model.Primitive.Long>(target)
        assertEquals(1.0, target.constraint?.minimum?.value)
        assertEquals<Model.Default<Long>?>(Model.Default.Value(7L), target.default)
        assertEquals(target, id.type)
        assertEquals(Parameter.Input.Path, id.input)
    }

    test("A1: a property that points to a list of strings is that list") {
        val resolved = holder("#/components/schemas/User/properties/names")
        assertEquals(resolved.component("User").property("names"), resolved.use())
        assertIs<Model.Primitive.String>(assertIs<Model.Collection>(resolved.use()).inner)
    }

    test("A3: a property that points to the schema of a parameter component has the model of that schema") {
        val resolved = resolve(
            $$""""/users": { "get": {
              "parameters": [ { "$ref": "#/components/parameters/companyId" } ],
              "responses": { "200": $${json($$"""{ "type": "object", "properties": { "companyId": { "$ref": "#/components/parameters/companyId/schema" } } }""")} }
            } }""",
            """"parameters": { "companyId": { "name": "companyId", "in": "query", "schema": { "type": "string", "format": "uuid" } } }""",
        )
        val route = resolved.route("/users")
        val response = route.returns.responses.getValue(HttpStatusCode.OK).types.getValue(ContentType.Application.Json)
        assertEquals(route.parameters.single().type, response.property("companyId"))
        assertIs<Model.Uuid>(response.property("companyId"))
    }

    test("A3: a response that points to the schema of a response component has the model of that schema") {
        val resolved = resolve(
            $$""""/ids": { "get": { "responses": { "200": { "$ref": "#/components/responses/Ids" } } } },
            "/again": { "get": { "responses": { "200": $${json($$"""{ "$ref": "#/components/responses/Ids/content/application~1json/schema" }""")} } } }""",
            """"responses": { "Ids": ${json("""{ "type": "array", "items": { "type": "string", "format": "uuid" } }""")} }""",
        )
        assertEquals(resolved.route("/ids").returns.responses, resolved.route("/again").returns.responses)
    }

    test("B1: a schema that points to a primitive schema inside paths, percent-encoded, has the model of that schema") {
        val resolved = resolve(
            $$""""/users/{id}": { "get": {
              "parameters": [ { "name": "id", "in": "path", "required": true, "schema": { "type": "string", "format": "uuid" } } ],
              "responses": { "204": { "description": "ok" } }
            } },
            "/me": { "get": { "responses": { "200": $${json($$"""{ "$ref": "#/paths/~1users~1%7Bid%7D/get/parameters/0/schema" }""")} } } }""",
        )
        val target = resolved.route("/users/{id}").parameters.single().type
        assertIs<Model.Uuid>(target)
        assertEquals(target, resolved.route("/me").returns.responses.getValue(HttpStatusCode.OK).types.getValue(ContentType.Application.Json))
    }

    // Slice 3: a target inside a component schema that generates a type.

    test("A1: a property that points to an inline object of a component is a reference to the class it generates") {
        val resolved = holder("#/components/schemas/User/properties/address")
        val target = assertIs<Model.Object>(resolved.component("User").property("address"))
        assertEquals(
            NamingContext(NamingContext.Reference("User", SchemaContext.Null), listOf(NamingContext.ObjectProperty("address"))),
            target.context,
        )
        assertEquals(Model.Reference(target.context, "Where they live", false, null), resolved.use())
    }

    test("A1: a response, a request body and a parameter that point into a component use the class of the target") {
        val resolved = resolve(
            $$""""/address": { "put": {
              "parameters": [ { "name": "role", "in": "query", "schema": { "$ref": "#/components/schemas/User/properties/role" } } ],
              "requestBody": { "required": true, "content": { "application/json": { "schema": { "$ref": "#/components/schemas/User/properties/address" } } } },
              "responses": { "200": $${json($$"""{ "$ref": "#/components/schemas/User/properties/address" }""")} }
            } }""",
            schemas(User),
            "User",
        )
        val route = resolved.route("/address")
        val address = resolved.component("User").property("address").asReference()
        val body = assertIs<Route.Body.SetBody>(requireNotNull(route.body).types.getValue(ContentType.Application.Json))
        assertEquals(address, body.type)
        assertEquals(address, route.returns.responses.getValue(HttpStatusCode.OK).types.getValue(ContentType.Application.Json))
        val role = route.parameters.single()
        assertEquals(resolved.component("User").property("role").asReference(), role.type)
        assertEquals(true, role.isSupported)
    }

    test("A1: a pointer to an enum, a union, the item of a list, the value of a map and a case of a union") {
        suspend fun assertShared(pointer: String, target: (Model.Object) -> Model) {
            val resolved = holder(pointer)
            val declared = target(resolved.component("User"))
            assertIs<Model.ContextHolder>(declared, pointer)
            assertEquals(NamingContext.Reference("User", SchemaContext.Null), declared.context.head, pointer)
            assertEquals(declared.asReference(), resolved.use(), pointer)
        }
        assertShared("#/components/schemas/User/properties/role") { assertIs<Model.Enum>(it.property("role")) }
        assertShared("#/components/schemas/User/properties/contact") { assertIs<Model.Union>(it.property("contact")) }
        assertShared("#/components/schemas/User/properties/tags/items") { assertIs<Model.Collection>(it.property("tags")).inner }
        assertShared("#/components/schemas/User/properties/labels/additionalProperties") {
            assertIs<Model.Dictionary>(it.property("labels")).inner
        }
        assertShared("#/components/schemas/User/properties/contact/oneOf/0") {
            assertIs<Model.Union>(it.property("contact")).cases.first().model
        }
    }

    test("A1: a pointer to a list of an inline object is a list of the class of that object") {
        val resolved = holder("#/components/schemas/User/properties/tags")
        val tags = assertIs<Model.Collection>(resolved.component("User").property("tags"))
        assertEquals(tags.copy(inner = tags.inner.asReference()), resolved.use())
    }

    test("A1: a pointer through allOf to a property of the member is the class the merged component declares") {
        val resolved = holder("#/components/schemas/Admin/allOf/1/properties/office")
        val office = assertIs<Model.Object>(resolved.component("Admin").property("office"))
        assertEquals(NamingContext.Reference("Admin", SchemaContext.Null), office.context.head)
        assertEquals(office.asReference(), resolved.use())
    }

    test("A1: a pointer to a property that is a \$ref to a component is that component") {
        val resolved = resolve(
            Ping,
            schemas(User, $$""""Team": { "type": "object", "properties": { "lead": { "$ref": "#/components/schemas/User" } } }""",
                holderOf("#/components/schemas/Team/properties/lead")),
            "Team", "Holder",
        )
        assertEquals(resolved.component("Team").property("lead"), resolved.component("Holder").property("use"))
        assertEquals(NamingContext.reference("User", SchemaContext.Null), assertIs<Model.Reference>(resolved.use()).context)
    }

    test("A1: a pointer as the item of a list, the value of a map, a case of a union and a member of allOf") {
        val address = $$"""{ "$ref": "#/components/schemas/User/properties/address" }"""
        val uses = $$""""Uses": { "type": "object", "properties": {
          "list": { "type": "array", "items": $$address },
          "map": { "type": "object", "additionalProperties": $$address },
          "union": { "oneOf": [ $$address, { "type": "string" } ] },
          "nullable": { "$ref": "#/components/schemas/User/properties/address", "nullable": true },
          "merged": { "allOf": [ $$address, { "type": "object", "properties": { "floor": { "type": "integer" } } } ] }
        } }"""
        val resolved = resolve(Ping, schemas(User, uses), "User", "Uses")
        val shared = resolved.component("User").property("address").asReference()
        val used = resolved.component("Uses")
        assertEquals(shared, assertIs<Model.Collection>(used.property("list")).inner)
        assertEquals(shared, assertIs<Model.Dictionary>(used.property("map")).inner)
        assertEquals(listOf(shared), assertIs<Model.Union>(used.property("union")).cases.map { it.model }.filterIsInstance<Model.Reference>())
        assertEquals(shared.copy(isNullable = true), used.property("nullable"))
        // `allOf` merges its members into the type that declares it: that type is declared where it is written.
        val merged = assertIs<Model.Object>(used.property("merged"))
        assertEquals(setOf("city", "floor"), merged.properties.keys)
        assertEquals(NamingContext.Reference("Uses", SchemaContext.Null), merged.context.head)
    }

    test("A1: a pointer into a component with a read and a write shape uses the type of the shape it is used in") {
        val account = $$""""Account": { "type": "object", "properties": {
          "id": { "type": "string", "readOnly": true },
          "owner": { "type": "object", "properties": { "name": { "type": "string" }, "secret": { "type": "string", "writeOnly": true } } }
        } }"""
        val api = OpenAPI.fromJson(pointerDocument(Ping, schemas(account, holderOf("#/components/schemas/Account/properties/owner"))))
        Registry(api).use { registry ->
            with(registry) {
                listOf(SchemaContext.Read, SchemaContext.Write).forEach { context ->
                    val owner = NamingContext.Reference("Account", context).toModel().property("owner")
                    assertEquals(NamingContext.Reference("Account", context), assertIs<Model.Object>(owner).context.head)
                    // `Holder` holds a type of `Account`, so it has the two shapes of `Account` too.
                    assertEquals(componentReference("Holder", context), NamingContext.Reference("Holder", context))
                    assertEquals(owner.asReference(), NamingContext.Reference("Holder", context).toModel().property("use"))
                }
            }
        }
    }

    // Recursion.

    test("a pointer into the component that is being expanded resolves to the class of its target (nexmo `channel`)") {
        val channel = $$""""channel": { "type": "object", "properties": {
          "from": { "oneOf": [
            { "type": "object", "required": ["number"], "properties": { "number": { "type": "string" } } },
            { "type": "object", "required": ["uri"], "properties": { "uri": { "type": "string" } } }
          ] },
          "to": { "$ref": "#/components/schemas/channel/properties/from/oneOf/0" }
        } }"""
        val resolved = resolve(Ping, schemas(channel), "channel")
        val from = assertIs<Model.Union>(resolved.component("channel").property("from"))
        assertEquals(from.cases.first().model.asReference(), resolved.component("channel").property("to"))
    }

    test("a pointer to a schema that contains the reference terminates, as a reference to that schema's class") {
        val node = $$""""Node": { "type": "object", "properties": {
          "child": { "type": "object", "properties": {
            "name": { "type": "string" },
            "parent": { "$ref": "#/components/schemas/Node/properties/child" }
          } }
        } }"""
        val resolved = resolve(Ping, schemas(node, holderOf("#/components/schemas/Node/properties/child")), "Node", "Holder")
        val child = assertIs<Model.Object>(resolved.component("Node").property("child"))
        assertEquals(child.asReference(), child.property("parent"))
        assertEquals(child.asReference(), resolved.use())
    }

    // Slice 1: objects that are no schema.

    test("B3: a parameter that points to a parameter inside paths is that parameter") {
        val resolved = resolve(
            $$""""/users": { "get": { "parameters": [ $$Limit ], "responses": { "200": { "description": "ok" } } } },
            "/groups": { "get": { "parameters": [ { "$ref": "#/paths/~1users/get/parameters/0" } ], "responses": { "200": { "description": "ok" } } } },
            "/teams/{id}": { "parameters": [ { "$ref": "#/paths/~1users/get/parameters/0" } ], "get": { "responses": { "200": { "description": "ok" } } } }"""
        )
        val limit = resolved.route("/users").parameters.single()
        assertEquals("limit", limit.name)
        assertEquals(listOf(limit), resolved.route("/groups").parameters)
        assertEquals(limit, resolved.route("/teams/{id}").parameters.single { it.name == "limit" })
    }

    test("B2: a response that points to a response inside paths is used as if it was written in place") {
        val unauthorized = json("""{ "type": "object", "properties": { "message": { "type": "string" } } }""")
        fun groups(response: String) =
            """"/groups": { "get": { "responses": { "200": { "description": "ok" }, "401": $response, "4XX": $response, "default": $response } } }"""
        val users = """"/users": { "get": { "responses": { "200": { "description": "ok" }, "401": $unauthorized } } }"""
        val referenced = resolve(users + ", " + groups($$"""{ "$ref": "#/paths/~1users/get/responses/401" }"""))
        val inPlace = resolve(users + ", " + groups(unauthorized))
        assertEquals(inPlace.route("/groups"), referenced.route("/groups"))
        val model = referenced.route("/groups").returns.responses.getValue(HttpStatusCode.Unauthorized).types.getValue(ContentType.Application.Json)
        assertIs<NamingContext.Path>(assertIs<Model.Object>(model).context.head)
    }

    test("a request body that points to a request body inside paths is used as if it was written in place") {
        val body = """{ "required": true, "content": { "application/json": { "schema": { "type": "array", "items": { "type": "string" } } } } }"""
        fun groups(requestBody: String) =
            """"/groups": { "post": { "requestBody": $requestBody, "responses": { "204": { "description": "ok" } } } }"""
        val users = """"/users": { "post": { "requestBody": $body, "responses": { "204": { "description": "ok" } } } }"""
        val referenced = resolve(users + ", " + groups($$"""{ "$ref": "#/paths/~1users/post/requestBody" }"""))
        assertEquals(resolve(users + ", " + groups(body)).route("/groups"), referenced.route("/groups"))
    }

    test("a parameter and a response that point into another component are used as if they were written in place") {
        val paths = $$""""/a": { "get": {
          "parameters": [ { "$ref": "#/components/pathItems/Shared/get/parameters/0" } ],
          "responses": { "200": { "$ref": "#/components/pathItems/Shared/get/responses/200" } }
        } }"""
        val inPlace = $$""""/a": { "get": { "parameters": [ $$Limit ], "responses": { "200": $${json("""{ "type": "string" }""")} } } }"""
        val shared = $$""""pathItems": { "Shared": { "get": { "parameters": [ $$Limit ], "responses": { "200": $${json("""{ "type": "string" }""")} } } } }"""
        assertEquals(resolve(inPlace).route("/a"), resolve(paths, shared).route("/a"))
    }

    // Diagnostics.

    test("a schema pointer that does not resolve fails naming the reference, where it stands and what is there") {
        val failure = assertFailsWith<IllegalStateException> { holder("#/components/schemas/User/properties/nope") }
        assertEquals(
            "Schema reference #/components/schemas/User/properties/nope at #/components/schemas/Holder/properties/use " +
                "does not resolve: #/components/schemas/User/properties is a map without 'nope'.",
            failure.message,
        )
    }

    test("A2: a pointer into `definitions`, which the parser does not keep, fails naming the reference") {
        val user = $$""""User": { "type": "object",
          "properties": { "address": { "$ref": "#/components/schemas/User/definitions/address" } },
          "definitions": { "address": { "type": "object", "properties": { "city": { "type": "string" } } } }
        }"""
        val failure = assertFailsWith<IllegalStateException> { resolve(Ping, schemas(user), "User") }
        assertEquals(
            "Schema reference #/components/schemas/User/definitions/address at #/components/schemas/User/properties/address " +
                "does not resolve: #/components/schemas/User is a Schema Object without 'definitions' " +
                "(`definitions` and `\$defs` are not read yet).",
            failure.message,
        )
    }

    test("X: a schema reference to a response component fails naming both ends, not a truncated name") {
        val failure = assertFailsWith<IllegalStateException> {
            resolve(
                $$""""/tags": { "post": { "responses": { "200": $${json($$"""{ "$ref": "#/components/responses/StatusMessage" }""")} } } }""",
                """"responses": { "StatusMessage": { "description": "Summary of operation results" } },
                   "schemas": { "StatusMessage": { "type": "object" } }""",
            )
        }
        assertEquals(
            "Schema reference #/components/responses/StatusMessage at " +
                "#/paths/~1tags/post/responses/200/content/application~1json/schema points to a Response Object, not a schema.",
            failure.message,
        )
    }

    test("a parameter pointer that does not resolve, or points to a schema, fails naming the reference") {
        fun groups(ref: String) =
            $$""""/users": { "get": { "parameters": [ $$Limit ], "responses": { "200": { "description": "ok" } } } },
            "/groups": { "get": { "parameters": [ { "$ref": "$$ref" } ], "responses": { "200": { "description": "ok" } } } }"""
        val dangling = assertFailsWith<IllegalArgumentException> { resolve(groups("#/paths/~1users/get/parameters/3")) }
        assertEquals(
            "Parameter reference #/paths/~1users/get/parameters/3 at #/paths/~1groups/get/parameters/0 does not resolve: " +
                "#/paths/~1users/get/parameters is a list without '3'.",
            dangling.message,
        )
        val schema = assertFailsWith<IllegalArgumentException> { resolve(groups("#/paths/~1users/get/parameters/0/schema")) }
        assertEquals(
            "Parameter reference #/paths/~1users/get/parameters/0/schema at #/paths/~1groups/get/parameters/0 points to " +
                "a Schema Object, not a parameter.",
            schema.message,
        )
    }

    test("a response pointer that points to a parameter fails naming the reference") {
        val failure = assertFailsWith<IllegalArgumentException> {
            resolve(
                $$""""/users": { "get": { "parameters": [ $$Limit ], "responses": { "200": { "$ref": "#/paths/~1users/get/parameters/0" } } } }"""
            )
        }
        assertEquals(
            "Response reference #/paths/~1users/get/parameters/0 at #/paths/~1users/get/responses/200 points to " +
                "a Parameter Object, not a response.",
            failure.message,
        )
    }

    // Not supported yet: each fails with the reference, where it stands and why.

    test("B1: a pointer to a schema inside paths that generates a type fails saying so") {
        val failure = assertFailsWith<IllegalStateException> {
            resolve(
                $$""""/users/{id}": { "get": { "responses": { "200": $${json("""{ "type": "object", "properties": { "name": { "type": "string" } } }""")} } } },
                "/me": { "get": { "responses": { "200": $${json($$"""{ "$ref": "#/paths/~1users~1%7Bid%7D/get/responses/200/content/application~1json/schema" }""")} } } }"""
            )
        }
        assertEquals(
            "Schema reference #/paths/~1users~1%7Bid%7D/get/responses/200/content/application~1json/schema at " +
                "#/paths/~1me/get/responses/200/content/application~1json/schema points to a schema inside `paths` that " +
                "generates a type. Sharing the type of an operation is not supported yet.",
            failure.message,
        )
    }

    test("A3: a pointer to a schema inside another component that generates a type fails saying so") {
        val failure = assertFailsWith<IllegalStateException> {
            resolve(
                $$""""/again": { "get": { "responses": { "200": $${json($$"""{ "$ref": "#/components/responses/Status/content/application~1json/schema" }""")} } } }""",
                """"responses": { "Status": ${json("""{ "type": "object", "properties": { "ok": { "type": "boolean" } } }""")} }""",
            )
        }
        assertEquals(
            "Schema reference #/components/responses/Status/content/application~1json/schema at " +
                "#/paths/~1again/get/responses/200/content/application~1json/schema points to a schema inside " +
                "#/components/responses/Status that generates a type. That type is declared by every operation that uses " +
                "the component, so there is no one type to share: not supported yet.",
            failure.message,
        )
    }

    test("A1: a pointer to an allOf member that is merged into its component, and declares no type, fails saying so") {
        val failure = assertFailsWith<IllegalStateException> { holder("#/components/schemas/Admin/allOf/1") }
        assertEquals(
            "Schema reference #/components/schemas/Admin/allOf/1 at #/components/schemas/Holder/properties/use points " +
                "to a schema that generates a type, but not one of its own inside #/components/schemas/Admin (it is " +
                "merged into another type, or it is the item of a component that is a list): not supported yet.",
            failure.message,
        )
    }
}

private fun Model.property(name: String): Model = (this as Model.Object).properties.getValue(name).model

/** What a reference to the type this model declares is: the same naming context, description, nullability and title. */
private fun Model.asReference(): Model.Reference =
    Model.Reference((this as Model.ContextHolder).context, description, isNullable, title)

private const val Ping = """"/ping": { "get": { "responses": { "204": { "description": "ok" } } } }"""

private const val Limit = """{ "name": "limit", "in": "query", "schema": { "type": "integer", "maximum": 100 } }"""

private const val User = """"User": { "type": "object", "properties": {
  "id": { "type": "integer", "format": "int64", "minimum": 1, "default": 7 },
  "names": { "type": "array", "items": { "type": "string" } },
  "address": { "type": "object", "description": "Where they live", "properties": { "city": { "type": "string" } } },
  "role": { "type": "string", "enum": ["admin", "member"] },
  "tags": { "type": "array", "items": { "type": "object", "properties": { "label": { "type": "string" } } } },
  "labels": { "type": "object", "additionalProperties": { "type": "object", "properties": { "text": { "type": "string" } } } },
  "contact": { "oneOf": [
    { "type": "object", "required": ["email"], "properties": { "email": { "type": "string" } } },
    { "type": "object", "required": ["phone"], "properties": { "phone": { "type": "string" } } }
  ] }
} }"""

private const val Admin = """"Admin": { "allOf": [
  { "${'$'}ref": "#/components/schemas/User" },
  { "type": "object", "properties": { "office": { "type": "object", "properties": { "floor": { "type": "integer" } } } } }
] }"""

private fun holderOf(pointer: String): String =
    """"Holder": { "type": "object", "properties": { "use": { "${'$'}ref": "$pointer" } } }"""

private fun schemas(vararg entries: String): String = """"schemas": { ${entries.joinToString(", ")} }"""

private fun json(schema: String): String =
    """{ "description": "ok", "content": { "application/json": { "schema": $schema } } }"""

private fun pointerDocument(paths: String, components: String): String = """
{
  "openapi": "3.1.0",
  "info": { "title": "Api", "version": "0.0.1" },
  "paths": { $paths },
  "components": { $components }
}
""".trimIndent()
