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
 * - A target inside the body of a response of an operation (`paths`) that generates a type is modelled where the
 *   reference stands, as if it was written there: the operation may declare no class for that body, or may not be
 *   generated at all. The body is named by a [NamingContext.ResponseBody], which says which response it is, and the
 *   registry records that the model is a use of that target ([Registry.responseBodyUses]), so that a renderer whose
 *   operation declares one class for it uses that class. An operation no reference leads into is modelled as before.
 * - A target under `definitions` or `$defs` is a type of the object that holds it ([Model.Object.definitions]), named
 *   after its key ([NamingContext.Definition]); a definition nothing refers to is not modelled.
 * - A target inside the body of a request of an operation (`paths`) is modelled where the reference stands, as if it
 *   was written there: a body that is one JSON object is taken as arguments and declares no type to refer to. The
 *   registry records that the model is a use of that target ([Registry.requestBodyUses]), so that a renderer whose
 *   operation does declare a type for it uses that type.
 * - A target that generates a type its place does not declare as a type of its own is modelled where the reference
 *   stands too: a member of an `allOf`, which is merged into its parent, the item of a component that is a list, a
 *   schema inside a response, a parameter or a request body component, which every operation that uses the component
 *   declares for itself, and the schema of a parameter inside `paths`. For the last the registry records the use
 *   ([Registry.parameterUses]), as for the body of a request.
 * - A parameter, a response or a request body inside `paths` or a component is used as if it was written in place.
 * - A pointer that does not resolve, or resolves to another kind of object, fails naming the reference, where the
 *   `$ref` stands and what is there.
 */
val JsonPointerReferenceSpec by testSuite {
    class Resolved(
        val routes: List<Route>,
        private val models: Map<String, Model>,
        val requestBodyUses: Map<NamingContext, NamingContext>,
        val parameterUses: Map<NamingContext, NamingContext>,
        val responseBodyUses: Map<NamingContext, NamingContext>,
    ) {
        fun model(name: String): Model = models.getValue(name)
        fun route(path: String): Route = routes.single { it.path == path }
        fun component(name: String): Model.Object = assertIs<Model.Object>(models.getValue(name))
    }

    suspend fun resolve(paths: String, components: String = "", vararg generated: String): Resolved {
        val api = OpenAPI.fromJson(pointerDocument(paths, components))
        return Registry(api).use { registry ->
            with(registry) {
                val routes = api.toRoutes()
                val models = generated.associateWith { NamingContext.Reference(it, SchemaContext.Null).toModel() }
                Resolved(routes, models, registry.requestBodyUses(), registry.parameterUses(), registry.responseBodyUses())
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

    // Slice 4: a schema inside the body of a response of an operation (`paths`) that generates a type.

    test("B1: a pointer to the body of the one response of an operation is that schema in place, a use of that body") {
        val pointer = "$UsersGet/responses/200/content/application~1json/schema"
        val users = """"/users/{id}": { "get": { "responses": { "200": ${json(Person)} } } }"""
        fun me(schema: String) = """"/me": { "get": { "responses": { "200": ${json(schema)} } } }"""
        val resolved = resolve("$users, ${me(ref(pointer))}", schemas(holderOf(pointer)), "Holder")
        val inPlace = resolve("$users, ${me(Person)}", schemas(holding(Person)), "Holder")
        // The operation names its body as the target of a reference: it declares it as a type of its own.
        val target = assertIs<Model.Object>(resolved.route("/users/{id}").response(HttpStatusCode.OK))
        assertEquals(resolved.route("/users/{id}").bodyContext("200", isTarget = true), target.context)
        // The response that refers has the schema, under a name that says which of its bodies it is.
        val me = resolved.route("/me")
        val response = assertIs<Model.Object>(me.response(HttpStatusCode.OK))
        assertEquals(me.bodyContext("200", isTarget = false), response.context)
        assertEquals(inPlace.route("/me").response(HttpStatusCode.OK).property("name"), response.property("name"))
        val use = assertIs<Model.Object>(resolved.use())
        assertEquals(inPlace.component("Holder"), resolved.component("Holder"))
        assertEquals(mapOf(response.context to target.context, use.context to target.context), resolved.responseBodyUses)
        assertEquals(emptyMap(), inPlace.responseBodyUses)
    }

    test("B1: a pointer to a body of an operation with several responses is a use of that body, of its status") {
        val body = "content/application~1json/schema"
        val resolved = resolve(
            $$""""/users/{id}": { "get": { "responses": { "200": $${json(Person)}, "404": $${json(Problem)}, "4XX": $${json(Problem)}, "default": $${json(Problem)} } } },
            "/me": { "get": { "responses": {
              "200": $${json(ref("$UsersGet/responses/200/$body"))},
              "404": $${json(ref("$UsersGet/responses/4XX/$body"))},
              "default": $${json(ref("$UsersGet/responses/default/$body"))}
            } } }""",
        )
        val users = resolved.route("/users/{id}")
        val me = resolved.route("/me")
        val ok = assertIs<Model.Object>(users.response(HttpStatusCode.OK))
        assertEquals(users.bodyContext("200", isTarget = true), ok.context)
        val range = assertIs<Model.Object>(users.returns.responseRanges.values.single().types.values.single())
        assertEquals(users.bodyContext("4XX", isTarget = true), range.context)
        val default = assertIs<Model.Object>(requireNotNull(users.returns.default).types.values.single())
        assertEquals(users.bodyContext("default", isTarget = true), default.context)
        // Each response that refers is named after its own status, so each is the use of one body.
        val okUse = assertIs<Model.Object>(me.response(HttpStatusCode.OK))
        val notFoundUse = assertIs<Model.Object>(me.response(HttpStatusCode.NotFound))
        val defaultUse = assertIs<Model.Object>(requireNotNull(me.returns.default).types.values.single())
        assertEquals(setOf("name"), okUse.properties.keys)
        assertEquals(setOf("message"), notFoundUse.properties.keys)
        assertEquals(
            mapOf(
                me.bodyContext("200", isTarget = false) to ok.context,
                me.bodyContext("404", isTarget = false) to range.context,
                me.bodyContext("default", isTarget = false) to default.context,
            ),
            resolved.responseBodyUses,
        )
        assertEquals(
            listOf("200", "404", "default").map { me.bodyContext(it, isTarget = false) },
            listOf(okUse.context, notFoundUse.context, defaultUse.context),
        )
        // The body of `404` is not pointed to: it is named as every body was.
        assertEquals(users.unsharedContext(), assertIs<Model.Object>(users.response(HttpStatusCode.NotFound)).context)
    }

    test("B1: a pointer below the body of a response is a use of the type the body declares for it") {
        val schema = "$UsersGet/responses/200/content/application~1json/schema"
        val company = """{ "type": "object", "properties": { "name": { "type": "string" } } }"""
        val tag = """{ "type": "object", "properties": { "label": { "type": "string" } } }"""
        val office = """{ "type": "object", "properties": { "floor": { "type": "integer" } } }"""
        val person = """{ "allOf": [
          { "type": "object", "properties": { "company": $company, "tags": { "type": "array", "items": $tag } } },
          { "type": "object", "properties": { "office": $office } }
        ] }"""
        fun uses(company: String, tag: String, tags: String, office: String) = """"/uses": { "get": { "responses": { "200": ${
            json("""{ "type": "object", "properties": { "company": $company, "tag": $tag, "tags": $tags, "office": $office } }""")
        } } } }"""
        val users = """"/users/{id}": { "get": { "responses": { "200": ${json(person)}, "404": ${json(Problem)} } } }"""
        val resolved = resolve(
            users + ", " + uses(
                ref("$schema/allOf/0/properties/company"),
                ref("$schema/allOf/0/properties/tags/items"),
                ref("$schema/allOf/0/properties/tags"),
                ref("$schema/allOf/1/properties/office"),
            ),
        )
        val inPlace = resolve(users + ", " + uses(company, tag, """{ "type": "array", "items": $tag }""", office))
        val route = resolved.route("/users/{id}")
        val body = assertIs<Model.Object>(route.response(HttpStatusCode.OK))
        // No reference points to the body itself.
        val context = route.bodyContext("200", isTarget = false)
        assertEquals(context, body.context)
        // What refers is modelled as the schemas written there.
        assertEquals(inPlace.route("/uses"), resolved.route("/uses"))
        val declaredCompany = assertIs<Model.Object>(body.property("company"))
        assertEquals(context.nest(NamingContext.ObjectProperty("company")), declaredCompany.context)
        val declaredTag = assertIs<Model.Object>(assertIs<Model.Collection>(body.property("tags")).inner)
        assertEquals(context.nest(NamingContext.ObjectProperty("tags")), declaredTag.context)
        val declaredOffice = assertIs<Model.Object>(body.property("office"))
        fun use(property: String) = resolved.route("/uses").unsharedContext().nest(NamingContext.ObjectProperty(property))
        assertEquals(
            mapOf(
                use("company") to declaredCompany.context,
                use("tag") to declaredTag.context,
                use("tags") to declaredTag.context,
                use("office") to declaredOffice.context,
            ),
            resolved.responseBodyUses,
        )
    }

    test("B1: a pointer to a body that is a list of objects, and to its items, is a use of the type of the item") {
        val schema = "#/paths/~1tags/get/responses/200/content/application~1json/schema"
        val tagList = """{ "type": "array", "items": { "type": "object", "properties": { "label": { "type": "string" } } } }"""
        val resolved = resolve(
            """"/tags": { "get": { "responses": { "200": ${json(tagList)} } } },
            "/all": { "get": { "responses": { "200": ${json(ref(schema))} } } },
            "/first": { "get": { "responses": { "200": ${json(ref("$schema/items"))} } } }""",
        )
        val tags = resolved.route("/tags")
        val list = assertIs<Model.Collection>(tags.response(HttpStatusCode.OK))
        val item = assertIs<Model.Object>(list.inner)
        assertEquals(tags.bodyContext("200", isTarget = true), item.context)
        val all = resolved.route("/all")
        val allItem = assertIs<Model.Object>(assertIs<Model.Collection>(all.response(HttpStatusCode.OK)).inner)
        assertEquals(all.bodyContext("200", isTarget = false), allItem.context)
        val first = resolved.route("/first")
        val firstItem = assertIs<Model.Object>(first.response(HttpStatusCode.OK))
        assertEquals(first.bodyContext("200", isTarget = false), firstItem.context)
        assertEquals(item.properties, allItem.properties)
        assertEquals(item.properties, firstItem.properties)
        assertEquals(mapOf(allItem.context to item.context, firstItem.context to item.context), resolved.responseBodyUses)
    }

    test("B1: a schema of the body of a response that points to the body is a reference to it, and a copy of the body refers to itself") {
        val schema = "#/paths/~1nodes/get/responses/200/content/application~1json/schema"
        val node = """{ "type": "object", "properties": { "name": { "type": "string" }, "children": { "type": "array", "items": ${ref(schema)} } } }"""
        val resolved = resolve(""""/nodes": { "get": { "responses": { "200": ${json(node)} } } }""", schemas(holderOf(schema)), "Holder")
        val nodes = resolved.route("/nodes")
        val body = assertIs<Model.Object>(nodes.response(HttpStatusCode.OK))
        assertEquals(nodes.bodyContext("200", isTarget = true), body.context)
        assertEquals(body.asReference(), assertIs<Model.Collection>(body.property("children")).inner)
        // The copy is one type too: its children are of the copy.
        val use = assertIs<Model.Object>(resolved.use())
        assertEquals(use.asReference(), assertIs<Model.Collection>(use.property("children")).inner)
        assertEquals(mapOf(use.context to body.context), resolved.responseBodyUses)
    }

    test("B1: a request body and a parameter that point into the body of a response are that schema in place") {
        val schema = "#/paths/~1volumes/get/responses/200/content/application~1json/schema"
        val region = """{ "type": "string", "enum": ["ams", "nyc"] }"""
        val volume = """{ "type": "object", "properties": { "id": { "type": "string", "readOnly": true }, "region": $region } }"""
        val volumes = """"/volumes": { "get": { "responses": { "200": ${json(volume)} } } }"""
        fun uses(body: String, parameter: String) = """${post("/volumes/new", body)},
          "/regions": { "get": { "parameters": [ { "name": "region", "in": "query", "schema": $parameter } ], "responses": { "204": { "description": "ok" } } } }"""
        val resolved = resolve("$volumes, ${uses(ref(schema), ref("$schema/properties/region"))}")
        val inPlace = resolve("$volumes, ${uses(volume, region)}")
        // The body of a request has the shape of a request: without the read-only property of the response.
        assertEquals(inPlace.route("/volumes/new"), resolved.route("/volumes/new"))
        assertEquals(setOf("region"), assertIs<Model.Object>(resolved.route("/volumes/new").requestBody()).properties.keys)
        // The parameter is the enum, sent by its value, and its operation is one the client can send.
        assertEquals(inPlace.route("/regions"), resolved.route("/regions"))
        val parameter = resolved.route("/regions").parameters.single()
        assertIs<Model.Enum>(parameter.type)
        assertEquals(true, parameter.isSupported)
    }

    test("B1: an operation no reference points into is modelled as it was") {
        val users = """"/users/{id}": { "get": { "responses": { "200": ${json(Person)}, "404": ${json(Problem)} } } }"""
        val teams = """"/teams": { "get": { "responses": { "200": ${json(Person)}, "404": ${json(Problem)} } } }"""
        val me = """"/me": { "get": { "responses": { "200": ${json(ref("#/paths/~1teams/get/responses/200/content/application~1json/schema"))} } } }"""
        val route = resolve("$users, $teams, $me").route("/users/{id}")
        assertEquals(resolve(users).route("/users/{id}"), route)
        assertEquals(route.unsharedContext(), assertIs<Model.Object>(route.response(HttpStatusCode.OK)).context)
        assertEquals(route.unsharedContext(), assertIs<Model.Object>(route.response(HttpStatusCode.NotFound)).context)
    }

    // Slice 4, the other side: a schema inside the body of a request of an operation (`paths`).

    test("B5: a request body that points to the body of another operation is that schema in place, a use of that body") {
        val resolved = resolve("${post("/orders", Order)}, ${post("/orders/draft", ref(OrdersPostSchema))}")
        val orders = resolved.route("/orders")
        val draft = resolved.route("/orders/draft")
        val target = assertIs<Model.Object>(orders.requestBody())
        val use = assertIs<Model.Object>(draft.requestBody())
        assertEquals(orders.requestBodyContext(), target.context)
        // The body of the operation that refers is its own: its name, and the names of the types inside it.
        assertEquals(draft.requestBodyContext(), use.context)
        assertEquals(listOf("item", "quantity", "recipient"), use.properties.keys.toList())
        assertEquals(target.property("quantity"), use.property("quantity"))
        assertEquals(
            draft.requestBodyContext().nest(NamingContext.ObjectProperty("recipient")),
            assertIs<Model.Object>(use.property("recipient")).context,
        )
        assertEquals(resolve("${post("/orders", Order)}, ${post("/orders/draft", Order)}").route("/orders/draft"), draft)
        assertEquals(mapOf(use.context to target.context), resolved.requestBodyUses)
    }

    test("B5: a response and a property that point into the body of a request are modelled where they stand") {
        val recipient = "$OrdersPostSchema/properties/recipient"
        val last = """"/orders/last": { "get": { "responses": { "200": ${json(ref(OrdersPostSchema))} } } }"""
        val resolved = resolve(
            "${post("/orders", Order)}, $last",
            schemas(holderOf(recipient), """"Counted": { "type": "object", "properties": { "quantity": ${ref("$OrdersPostSchema/properties/quantity")} } }"""),
            "Holder", "Counted",
        )
        val orders = resolved.route("/orders")
        val body = assertIs<Model.Object>(orders.requestBody())
        val response = assertIs<Model.Object>(resolved.route("/orders/last").response(HttpStatusCode.OK))
        assertEquals(resolved.route("/orders/last").unsharedContext(), response.context)
        assertEquals(body.properties.keys, response.properties.keys)
        val inPlace = resolve(
            """${post("/orders", Order)}, "/orders/last": { "get": { "responses": { "200": ${json(Order)} } } }""",
            schemas(""""Holder": { "type": "object", "properties": { "use": $Recipient } }"""),
            "Holder",
        )
        assertEquals(inPlace.route("/orders/last"), resolved.route("/orders/last"))
        // The property declares the type under its own name, as it does for a schema written there.
        val use = assertIs<Model.Object>(resolved.use())
        assertEquals(NamingContext(NamingContext.Reference("Holder", SchemaContext.Null), listOf(NamingContext.ObjectProperty("use"))), use.context)
        assertEquals(inPlace.component("Holder"), resolved.component("Holder"))
        // A target that generates no type is that type, as everywhere.
        assertEquals(body.property("quantity"), resolved.component("Counted").property("quantity"))
        assertEquals(
            orders.requestBodyContext().nest(NamingContext.ObjectProperty("recipient")),
            resolved.requestBodyUses[use.context],
        )
        assertEquals(orders.requestBodyContext(), resolved.requestBodyUses[response.context])
    }

    test("B5: a response that points to the body of a request has the shape of a response: its read-only properties") {
        val account = """{ "type": "object", "properties": {
          "id": { "type": "string", "readOnly": true },
          "secret": { "type": "string", "writeOnly": true },
          "name": { "type": "string" }
        } }"""
        val schema = "#/paths/~1accounts/post/requestBody/content/application~1json/schema"
        val resolved = resolve(
            """${post("/accounts", account)}, "/accounts/last": { "get": { "responses": { "200": ${json(ref(schema))} } } }"""
        )
        assertEquals(setOf("secret", "name"), assertIs<Model.Object>(resolved.route("/accounts").requestBody()).properties.keys)
        assertEquals(
            setOf("id", "name"),
            assertIs<Model.Object>(resolved.route("/accounts/last").response(HttpStatusCode.OK)).properties.keys,
        )
    }

    test("B5: a pointer to a body that is a list of objects, and to its items, is a use of the type of the item") {
        val schema = "#/paths/~1tags/post/requestBody/content/application~1json/schema"
        val tagList = """{ "type": "array", "items": { "type": "object", "properties": { "label": { "type": "string" } } } }"""
        val resolved = resolve(
            """${post("/tags", tagList)}, ${post("/tags/bulk", ref(schema))}, ${post("/tags/one", ref("$schema/items"))}"""
        )
        val tags = resolved.route("/tags")
        val item = assertIs<Model.Object>(assertIs<Model.Collection>(tags.requestBody()).inner)
        assertEquals(tags.requestBodyContext(), item.context)
        val bulk = resolved.route("/tags/bulk")
        val bulkItem = assertIs<Model.Object>(assertIs<Model.Collection>(bulk.requestBody()).inner)
        assertEquals(bulk.requestBodyContext(), bulkItem.context)
        val one = resolved.route("/tags/one")
        assertEquals(one.requestBodyContext(), assertIs<Model.Object>(one.requestBody()).context)
        assertEquals(
            mapOf(bulk.requestBodyContext() to item.context, one.requestBodyContext() to item.context),
            resolved.requestBodyUses,
        )
    }

    test("B5: the operation whose body a reference points into is modelled as it is without the reference") {
        val orders = post("/orders", Order)
        val referenced = resolve("$orders, ${post("/orders/draft", ref(OrdersPostSchema))}")
        assertEquals(resolve(orders).route("/orders"), referenced.route("/orders"))
        assertEquals(emptyMap(), resolve(orders).requestBodyUses)
    }

    // Slice 5: a target under `definitions` or `$defs`.

    test("A2: a pointer to a definition is a reference to a class of the schema that holds it, named after its key") {
        val resolved = resolve(Ping, schemas(Customer, holderOf("#/components/schemas/Customer/definitions/address")), "Customer", "Holder")
        val customer = resolved.component("Customer")
        val address = assertIs<Model.Object>(customer.definitions.single { it is Model.Object })
        assertEquals(customerContext(NamingContext.Definition("address")), address.context)
        assertEquals(setOf("city", "geo"), address.properties.keys)
        // The schema that holds the definition uses it, and so does another schema.
        assertEquals(address.asReference(), customer.property("home"))
        assertEquals(address.asReference(), resolved.use())
    }

    test("A2: a pointer into \$defs, to an enum, and to a schema inside a definition") {
        val role = "#/components/schemas/Customer/\$defs/role"
        val geo = "#/components/schemas/Customer/definitions/address/properties/geo"
        val uses = """"Uses": { "type": "object", "properties": { "role": ${ref(role)}, "geo": ${ref(geo)} } }"""
        val resolved = resolve(Ping, schemas(Customer, uses), "Customer", "Uses")
        val customer = resolved.component("Customer")
        val declared = assertIs<Model.Enum>(customer.definitions.single { it is Model.Enum })
        assertEquals(customerContext(NamingContext.Definition("role")), declared.context)
        assertEquals(declared.asReference(), resolved.component("Uses").property("role"))
        val address = assertIs<Model.Object>(customer.definitions.single { it is Model.Object })
        val declaredGeo = assertIs<Model.Object>(address.property("geo"))
        assertEquals(customerContext(NamingContext.Definition("address"), NamingContext.ObjectProperty("geo")), declaredGeo.context)
        assertEquals(declaredGeo.asReference(), resolved.component("Uses").property("geo"))
    }

    test("A2: a definition nothing refers to generates nothing, and one that is a primitive is that primitive") {
        val resolved = resolve(Ping, schemas(Customer), "Customer")
        val customer = resolved.component("Customer")
        // `unused` has no reference; `id` is a primitive, which declares no type.
        assertEquals(listOf(customerContext(NamingContext.Definition("address"))), customer.definitions.map { (it as Model.ContextHolder).context })
        val id = assertIs<Model.Primitive.Long>(customer.property("id"))
        assertEquals(1.0, id.constraint?.minimum?.value)
    }

    test("A2: a definition is numbered when a property of its schema already declares a class of that name") {
        val shop = """"Shop": { "type": "object",
          "properties": {
            "address": { "type": "object", "properties": { "street": { "type": "string" } } },
            "billing": ${ref("#/components/schemas/Shop/definitions/address")},
            "shipping": ${ref("#/components/schemas/Shop/\$defs/Address")}
          },
          "definitions": { "address": { "type": "object", "properties": { "city": { "type": "string" } } } },
          "${'$'}defs": { "Address": { "type": "object", "properties": { "zip": { "type": "string" } } } }
        }"""
        val model = resolve(Ping, schemas(shop), "Shop").component("Shop")
        fun context(nested: NamingContext.Nested) = NamingContext(NamingContext.Reference("Shop", SchemaContext.Null), listOf(nested))
        assertEquals(context(NamingContext.ObjectProperty("address")), assertIs<Model.Object>(model.property("address")).context)
        val billing = assertIs<Model.Reference>(model.property("billing"))
        val shipping = assertIs<Model.Reference>(model.property("shipping"))
        assertEquals(context(NamingContext.Definition("address2")), billing.context)
        assertEquals(context(NamingContext.Definition("Address3")), shipping.context)
        assertEquals(setOf(billing.context, shipping.context), model.definitions.mapTo(mutableSetOf()) { (it as Model.ContextHolder).context })
    }

    test("A2: a property that is named as the definition it points to declares no class: the definition has that name") {
        val team = """"Team": { "type": "object",
          "properties": { "role": ${ref("#/components/schemas/Team/\$defs/role")} },
          "${'$'}defs": { "role": { "type": "string", "enum": ["admin", "member"] } }
        }"""
        val model = resolve(Ping, schemas(team), "Team").component("Team")
        val role = assertIs<Model.Enum>(model.definitions.single())
        assertEquals(NamingContext(NamingContext.Reference("Team", SchemaContext.Null), listOf(NamingContext.Definition("role"))), role.context)
        assertEquals(role.asReference(), model.property("role"))
    }

    test("A2: a definition next to allOf is a class of the merged schema, and a definition can refer to itself") {
        val node = """"Node": {
          "allOf": [ { "type": "object", "properties": { "name": { "type": "string" } } } ],
          "properties": { "first": ${ref("#/components/schemas/Node/definitions/link")} },
          "definitions": { "link": { "type": "object", "properties": {
            "next": ${ref("#/components/schemas/Node/definitions/link")},
            "owner": ${ref("#/components/schemas/Node")}
          } } }
        }"""
        val model = resolve(Ping, schemas(node), "Node").component("Node")
        val link = assertIs<Model.Object>(model.definitions.single())
        assertEquals(NamingContext(NamingContext.Reference("Node", SchemaContext.Null), listOf(NamingContext.Definition("link"))), link.context)
        assertEquals(link.asReference(), model.property("first"))
        assertEquals(link.asReference(), link.property("next"))
        assertEquals(NamingContext.reference("Node", SchemaContext.Null), assertIs<Model.Reference>(link.property("owner")).context)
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

    // A `$ref` on the way of a pointer: a Reference Object stands for its target, so the walk continues there.

    test("a pointer that walks through the reference of a response body continues in the component it refers to") {
        val users = """"/users": { "get": { "responses": { "200": ${json(ref("#/components/schemas/User"))} } } }"""
        val body = "#/paths/~1users/get/responses/200/content/application~1json/schema"
        suspend fun through(tail: String) = resolve(users, schemas(User, Admin, holderOf("$body/$tail")), "User", "Admin", "Holder")
        // A target that generates a type is the class its component declares, as for the pointer into the component.
        val address = through("properties/address")
        assertEquals(address.component("User").property("address").asReference(), address.use())
        assertEquals(holder("#/components/schemas/User/properties/address").use(), address.use())
        val role = through("properties/role")
        assertEquals(role.component("User").property("role").asReference(), role.use())
        // A target that generates no type is that type.
        val id = through("properties/id")
        assertEquals(id.component("User").property("id"), id.use())
        // No use of a response body is recorded: the type lives in the component.
        assertEquals(emptyMap(), address.responseBodyUses)
    }

    test("a pointer that walks through a property that is a reference continues in its target, also when that is reached by a pointer") {
        val wrapper = """"Wrapper": { "type": "object", "properties": { "user": ${ref("#/components/schemas/User")} } }"""
        // `Alias.user` is a pointer to `Wrapper.user`, which is a reference to `User`.
        val alias = """"Alias": { "type": "object", "properties": { "user": ${ref("#/components/schemas/Wrapper/properties/user")} } }"""
        // `Far.home` is a pointer whose own way has a reference on it.
        val far = """"Far": { "type": "object", "properties": { "home": ${ref("#/components/schemas/Alias/properties/user/properties/address")} } }"""
        suspend fun through(pointer: String) =
            resolve(Ping, schemas(User, Admin, wrapper, alias, far, holderOf(pointer)), "User", "Admin", "Holder")
        listOf(
            "#/components/schemas/Wrapper/properties/user/properties/address",
            "#/components/schemas/Alias/properties/user/properties/address",
            "#/components/schemas/Far/properties/home",
        ).forEach { pointer ->
            val resolved = through(pointer)
            assertEquals(resolved.component("User").property("address").asReference(), resolved.use(), pointer)
        }
        val city = through("#/components/schemas/Far/properties/home/properties/city")
        assertIs<Model.Primitive.String>(city.use())
    }

    test("a pointer whose way leads back to itself through a reference fails naming the reference it followed") {
        val loop = """"Loop": { "type": "object", "properties": { "a": ${ref("#/components/schemas/Loop/properties/a/properties/x")} } }"""
        val failure = assertFailsWith<IllegalStateException> {
            resolve(Ping, schemas(User, Admin, loop, holderOf("#/components/schemas/Loop/properties/a/properties/x")), "Holder")
        }
        assertEquals(
            "Schema reference #/components/schemas/Loop/properties/a/properties/x at " +
                "#/components/schemas/Loop/properties/a, #/components/schemas/Holder/properties/use does not resolve: " +
                "#/components/schemas/Loop/properties/a is a reference to #/components/schemas/Loop/properties/a/properties/x, " +
                "which is followed to find 'properties' and leads back to itself.",
            failure.message,
        )
    }

    test("a schema pointer that does not resolve fails naming the reference, where it stands and what is there") {
        val failure = assertFailsWith<IllegalStateException> { holder("#/components/schemas/User/properties/nope") }
        assertEquals(
            "Schema reference #/components/schemas/User/properties/nope at #/components/schemas/Holder/properties/use " +
                "does not resolve: #/components/schemas/User/properties is a map without 'nope'.",
            failure.message,
        )
    }

    test("A2: a pointer to a definition that is not there fails naming the reference and what is there") {
        val user = """"User": { "type": "object", "definitions": { "address": { "type": "string" } } }"""
        val missing = assertFailsWith<IllegalStateException> {
            resolve(Ping, schemas(user, holderOf("#/components/schemas/User/definitions/nope")), "Holder")
        }
        assertEquals(
            "Schema reference #/components/schemas/User/definitions/nope at #/components/schemas/Holder/properties/use " +
                "does not resolve: #/components/schemas/User/definitions is a map without 'nope'.",
            missing.message,
        )
        val none = assertFailsWith<IllegalStateException> {
            resolve(Ping, schemas(user, holderOf("#/components/schemas/User/\$defs/address")), "Holder")
        }
        assertEquals(
            "Schema reference #/components/schemas/User/\$defs/address at #/components/schemas/Holder/properties/use " +
                "does not resolve: #/components/schemas/User is a Schema Object without '\$defs'.",
            none.message,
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

    // A target that generates a type, but not one its place declares as its own: the schema is read where the `$ref` stands.

    test("B6: a pointer to the schema of a parameter of an operation that generates a type is modelled where it stands") {
        val users = """"/users": { "get": { "parameters": [ $Sort, $Fields ], "responses": { "204": { "description": "ok" } } } }"""
        fun me(schema: String) = """"/me": { "get": { "responses": { "200": ${json(schema)} } } }"""
        val sort = "#/paths/~1users/get/parameters/0/schema"
        val field = "#/paths/~1users/get/parameters/1/schema/items"
        val resolved = resolve(
            "$users, ${me(ref(sort))}",
            schemas(holderOf(sort), """"Column": { "type": "object", "properties": { "field": ${ref(field)} } }"""),
            "Holder", "Column",
        )
        val inPlace = resolve("$users, ${me(Direction)}", schemas(holding(Direction)), "Holder")
        assertEquals(inPlace.route("/me"), resolved.route("/me"))
        assertEquals(inPlace.component("Holder"), resolved.component("Holder"))
        // The operation that has the parameter is modelled as it is without the references.
        assertEquals(resolve(users).route("/users"), resolved.route("/users"))
        val response = assertIs<Model.Enum>(resolved.route("/me").response(HttpStatusCode.OK))
        assertEquals(resolved.route("/me").unsharedContext(), response.context)
        val use = assertIs<Model.Enum>(resolved.use())
        val column = assertIs<Model.Enum>(resolved.component("Column").property("field"))
        // Each is recorded as a use of the type the operation names for its parameter.
        val parameters = resolved.route("/users").parameters
        val declared = assertIs<Model.Enum>(parameters.first().type)
        val item = assertIs<Model.Enum>(assertIs<Model.Collection>(parameters.last().type).inner)
        assertEquals(
            mapOf(response.context to declared.context, use.context to declared.context, column.context to item.context),
            resolved.parameterUses,
        )
        assertEquals(emptyMap(), resolve(users).parameterUses)
    }

    test("B6: a pointer to the schema of a parameter of a path item, which every operation of it declares, is modelled where it stands") {
        val users = """"/users": { "parameters": [ $Sort ],
          "get": { "responses": { "204": { "description": "ok" } } },
          "delete": { "responses": { "204": { "description": "ok" } } } }"""
        val pointer = "#/paths/~1users/parameters/0/schema"
        val resolved = resolve(users, schemas(holderOf(pointer)), "Holder")
        assertEquals(resolve(users, schemas(holding(Direction)), "Holder").component("Holder"), resolved.component("Holder"))
        assertEquals(resolve(users).routes, resolved.routes)
        assertEquals(emptyMap(), resolved.parameterUses)
    }

    test("A3: a pointer to a schema inside a response, parameter or request body component that generates a type is modelled where it stands") {
        val components = """
          "responses": { "Status": ${json(Problem)} },
          "parameters": { "Sort": $Sort },
          "requestBodies": { "Create": { "required": true, "content": { "application/json": { "schema": $Person } } } }"""
        val users = """"/status": { "post": {
          "parameters": [ ${ref("#/components/parameters/Sort")} ],
          "requestBody": ${ref("#/components/requestBodies/Create")},
          "responses": { "404": ${ref("#/components/responses/Status")} }
        } }"""
        fun uses(status: String, sort: String, create: String) = """
          "/again": { "get": { "responses": { "200": ${json(status)} } } },
          "/sorted": { "get": { "responses": { "200": ${json(sort)} } } },
          ${post("/created", create)}"""
        val resolved = resolve(
            users + ", " + uses(
                ref("#/components/responses/Status/content/application~1json/schema"),
                ref("#/components/parameters/Sort/schema"),
                ref("#/components/requestBodies/Create/content/application~1json/schema"),
            ),
            components,
        )
        val inPlace = resolve(users + ", " + uses(Problem, Direction, Person), components)
        listOf("/again", "/sorted", "/created").forEach { path -> assertEquals(inPlace.route(path), resolved.route(path), path) }
        val again = resolved.route("/again")
        assertEquals(again.unsharedContext(), assertIs<Model.Object>(again.response(HttpStatusCode.OK)).context)
        // The operation that uses the components is modelled as it is without the references.
        assertEquals(resolve(users, components).route("/status"), resolved.route("/status"))
        assertEquals(emptyMap(), resolved.parameterUses)
        assertEquals(emptyMap(), resolved.requestBodyUses)
    }

    test("A1: a pointer to an allOf member, which is merged into its component, is modelled where it stands") {
        val resolved = holder("#/components/schemas/Admin/allOf/1")
        val inPlace = resolve(Ping, schemas(User, Admin, holding(Office)), "User", "Admin", "Holder")
        assertEquals(inPlace.component("Holder"), resolved.component("Holder"))
        val use = assertIs<Model.Object>(resolved.use())
        val holder = NamingContext(NamingContext.Reference("Holder", SchemaContext.Null), listOf(NamingContext.ObjectProperty("use")))
        assertEquals(holder, use.context)
        assertEquals(holder.nest(NamingContext.ObjectProperty("office")), assertIs<Model.Object>(use.property("office")).context)
        // The component that merges the member is modelled as it is without the reference.
        assertEquals(inPlace.component("Admin"), resolved.component("Admin"))
    }

    test("A1: a pointer to the item of a component that is a list is modelled where it stands") {
        val tags = """"Tags": { "type": "array", "items": $Person }"""
        val resolved = resolve(Ping, schemas(tags, holderOf("#/components/schemas/Tags/items")), "Tags", "Holder")
        val inPlace = resolve(Ping, schemas(tags, holding(Person)), "Tags", "Holder")
        assertEquals(inPlace.component("Holder"), resolved.component("Holder"))
        assertEquals(inPlace.model("Tags"), resolved.model("Tags"))
    }

    test("B1: a pointer to an allOf member of the body of a response, which is merged into the body, is modelled where it stands") {
        val users = """"/users": { "get": { "responses": { "200": ${json("""{ "allOf": [ $Person, $Office ] }""")} } } }"""
        val pointer = "#/paths/~1users/get/responses/200/content/application~1json/schema/allOf/1"
        val resolved = resolve(users, schemas(holderOf(pointer)), "Holder")
        assertEquals(resolve(users, schemas(holding(Office)), "Holder").component("Holder"), resolved.component("Holder"))
    }

    test("A2: a pointer to a definition of a schema that is no object, which has no class to declare it in, is modelled where it stands") {
        val roles = """"Roles": { "type": "string", "enum": ["admin", "member"], "definitions": { "scope": $Person } }"""
        val resolved = resolve(Ping, schemas(roles, holderOf("#/components/schemas/Roles/definitions/scope")), "Roles", "Holder")
        val inPlace = resolve(Ping, schemas(roles, holding(Person)), "Roles", "Holder")
        assertEquals(inPlace.component("Holder"), resolved.component("Holder"))
        assertEquals(inPlace.model("Roles"), resolved.model("Roles"))
    }

    // A parameter or a form field whose schema is a pointer to a type: serialized as the schema written there.

    test("a parameter and a form field that point to a type of a component are sent as that type written in place") {
        val prefix = "#/components/schemas/Criteria/properties"
        val resolved = resolve(
            "$Volumes, ${sent(ref("$prefix/status"), ref("$prefix/range"), ref("$prefix/kinds"))}",
            schemas(Criteria),
            "Criteria",
        )
        val inPlace = resolve("$Volumes, ${sent(Status, Range, Kinds)}", schemas(Criteria), "Criteria")
        // The enum of the path is a step per value, the reference is the type the component declares.
        assertEquals(inPlace.routes.map { it.path }, resolved.routes.map { it.path })
        assertEquals(inPlace.routes.map { it.serialization() }, resolved.routes.map { it.serialization() })
        resolved.routes.forEach { route -> assertEquals(emptyList(), route.unsupported(), route.path) }
        val criteria = resolved.component("Criteria")
        val search = resolved.route("/search").parameters.associate { it.name to it.type }
        assertEquals(criteria.property("status").asReference(), search.getValue("status"))
        assertEquals(criteria.property("range").asReference(), search.getValue("range"))
        assertEquals(criteria.property("range").asReference(), search.getValue("X-Range"))
        val kinds = assertIs<Model.Collection>(criteria.property("kinds"))
        assertEquals(kinds.copy(inner = kinds.inner.asReference()), search.getValue("kinds"))
    }

    test("a parameter and a form field that point to a type of the body of a response are sent as that type written in place") {
        val prefix = "#/paths/~1volumes/get/responses/200/content/application~1json/schema/properties"
        val resolved = resolve("$Volumes, ${sent(ref("$prefix/status"), ref("$prefix/range"), ref("$prefix/kinds"))}")
        val inPlace = resolve("$Volumes, ${sent(Status, Range, Kinds)}")
        resolved.routes.forEach { route -> assertEquals(emptyList(), route.unsupported(), route.path) }
        assertEquals(inPlace.routes.filter { it.path != "/volumes" }, resolved.routes.filter { it.path != "/volumes" })
    }

    test("a union case that points to a schema that is modelled where it stands is the case of the schema written there") {
        val paths = """"/users": { "get": { "parameters": [ $Filter ], "responses": { "404": ${ref("#/components/responses/Status")} } } }"""
        val responses = """"responses": { "Status": ${json(Problem)} }"""
        fun pick(case: String) = """"Pick": { "oneOf": [ $case, { "type": "object", "required": ["id"], "properties": { "id": { "type": "integer" } } } ] }"""
        listOf(
            "#/components/schemas/Admin/allOf/1" to Office,
            "#/components/responses/Status/content/application~1json/schema" to Problem,
            "#/paths/~1users/get/parameters/0/schema" to Person,
        ).forEach { [pointer, schema] ->
            val resolved = resolve(paths, "$responses, ${schemas(User, Admin, pick(ref(pointer)))}", "Pick")
            val inPlace = resolve(paths, "$responses, ${schemas(User, Admin, pick(schema))}", "Pick")
            val case = assertIs<Model.Union>(resolved.model("Pick")).cases.first()
            assertIs<Model.Object>(case.model, pointer)
            // Only the case: the other one is named `CaseElse` next to a `$ref`, whatever the `$ref` is.
            assertEquals(assertIs<Model.Union>(inPlace.model("Pick")).cases.first(), case, pointer)
        }
    }
}

private fun Model.property(name: String): Model = (this as Model.Object).properties.getValue(name).model

/** What a reference to the type this model declares is: the same naming context, description, nullability and title. */
private fun Model.asReference(): Model.Reference =
    Model.Reference((this as Model.ContextHolder).context, description, isNullable, title)

private fun Route.requestBody(): Model =
    assertIs<Route.Body.SetBody>(requireNotNull(body).types.getValue(ContentType.Application.Json)).type

/** The name of the body of a request of this operation. */
private fun Route.requestBodyContext(): NamingContext = NamingContext.path(segments, method).nest(NamingContext.RouteBody)

private fun post(path: String, schema: String): String =
    """"$path": { "post": {
      "requestBody": { "required": true, "content": { "application/json": { "schema": $schema } } },
      "responses": { "204": { "description": "ok" } }
    } }"""

private const val OrdersPostSchema = "#/paths/~1orders/post/requestBody/content/application~1json/schema"

private const val Recipient = """{ "type": "object", "required": ["name"], "properties": { "name": { "type": "string" } } }"""

private const val Order = """{ "type": "object", "properties": {
  "item": { "type": "string" },
  "quantity": { "type": "integer", "format": "int64" },
  "recipient": $Recipient
} }"""

private fun Route.response(status: HttpStatusCode): Model =
    returns.responses.getValue(status).types.getValue(ContentType.Application.Json)

/** The name of the JSON body of the response [status] of this operation, which a reference leads into. */
private fun Route.bodyContext(status: String, isTarget: Boolean): NamingContext =
    NamingContext.path(segments, method).nest(NamingContext.ResponseBody(status, "application/json", isTarget))

/** The name of every body of a response of this operation that no reference leads into. */
private fun Route.unsharedContext(): NamingContext = NamingContext.path(segments, method).nest(NamingContext.Response)

private fun customerContext(vararg nested: NamingContext.Nested): NamingContext =
    NamingContext(NamingContext.Reference("Customer", SchemaContext.Null), nested.toList())

/** `home` is `definitions.address` and `id` is the primitive `$defs.id`; nothing refers to `definitions.unused`. */
private const val Customer = """"Customer": { "type": "object",
  "properties": {
    "id": { "${'$'}ref": "#/components/schemas/Customer/${'$'}defs/id" },
    "home": { "${'$'}ref": "#/components/schemas/Customer/definitions/address" }
  },
  "definitions": {
    "address": { "type": "object", "properties": {
      "city": { "type": "string" },
      "geo": { "type": "object", "properties": { "lat": { "type": "number" } } }
    } },
    "unused": { "type": "object", "properties": { "x": { "type": "string" } } }
  },
  "${'$'}defs": {
    "id": { "type": "integer", "format": "int64", "minimum": 1 },
    "role": { "type": "string", "enum": ["admin", "member"] }
  }
}"""

private const val UsersGet ="#/paths/~1users~1%7Bid%7D/get"

private const val Person = """{ "type": "object", "properties": { "name": { "type": "string" } } }"""

private const val Problem = """{ "type": "object", "properties": { "message": { "type": "string" } } }"""

private fun ref(pointer: String): String = """{ "${'$'}ref": "$pointer" }"""

private const val Ping =""""/ping": { "get": { "responses": { "204": { "description": "ok" } } } }"""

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

/** The inline member of the `allOf` of [Admin]. */
private const val Office = """{ "type": "object", "properties": { "office": { "type": "object", "properties": { "floor": { "type": "integer" } } } } }"""

private const val Admin = """"Admin": { "allOf": [
  { "${'$'}ref": "#/components/schemas/User" },
  $Office
] }"""

private const val Status = """{ "type": "string", "enum": ["active", "archived"] }"""

private const val Range = """{ "type": "object", "properties": { "from": { "type": "integer" }, "to": { "type": "integer" } } }"""

private const val Kinds = """{ "type": "array", "items": { "type": "string", "enum": ["a", "b"] } }"""

private const val CriteriaSchema = """{ "type": "object", "properties": { "status": $Status, "range": $Range, "kinds": $Kinds } }"""

private const val Criteria = """"Criteria": $CriteriaSchema"""

private val Volumes = """"/volumes": { "get": { "responses": { "200": ${json(CriteriaSchema)} } } }"""

private const val NoContent = """"responses": { "204": { "description": "ok" } }"""

/**
 * Operations that send an enum, an object and a list of an enum, as [status], [range] and [kinds] write them: as query
 * parameters (the object as `deepObject` and as `form`), as headers, as path parameters and as fields of a form.
 */
private fun sent(status: String, range: String, kinds: String): String = """
  "/search": { "get": { "parameters": [
    { "name": "status", "in": "query", "schema": $status },
    { "name": "range", "in": "query", "style": "deepObject", "explode": true, "schema": $range },
    { "name": "window", "in": "query", "schema": $range },
    { "name": "kinds", "in": "query", "schema": $kinds },
    { "name": "X-Status", "in": "header", "schema": $status },
    { "name": "X-Range", "in": "header", "schema": $range },
    { "name": "X-Kinds", "in": "header", "schema": $kinds }
  ], $NoContent } },
  "/by/{status}": { "get": { "parameters": [ { "name": "status", "in": "path", "required": true, "schema": $status } ], $NoContent } },
  "/items/{kinds}": { "get": { "parameters": [ { "name": "kinds", "in": "path", "required": true, "schema": $kinds } ], $NoContent } },
  "/form": { "post": {
    "requestBody": { "required": true, "content": { "application/x-www-form-urlencoded": {
      "schema": { "type": "object", "properties": { "status": $status, "range": $range, "window": $range, "kinds": $kinds } },
      "encoding": { "range": { "style": "deepObject", "explode": true }, "window": { "style": "form", "explode": true } }
    } } },
    $NoContent
  } }"""

/** The parameters and the form fields of this operation that the client cannot send. */
private fun Route.unsupported(): List<String> =
    parameters.filterNot { it.isSupported }.map { it.name } +
        body?.types?.values.orEmpty().filterIsInstance<Route.Body.FormUrlEncoded>().flatMap { it.unsupportedFields }

/** How each parameter and form field of this operation is sent. */
private fun Route.serialization(): List<String> =
    parameters.map { "${it.input} ${it.name} ${it.style} ${it.explode} ${it.isSupported}" } +
        body?.types?.values.orEmpty().filterIsInstance<Route.Body.FormUrlEncoded>().flatMap { form ->
            form.parameters.map { "form ${it.name} ${form.styleOf(it)}" } + form.unsupportedFields.map { "unsupported $it" }
        }

/** `Holder.use` is [schema], written in place. */
private fun holding(schema: String): String = """"Holder": { "type": "object", "properties": { "use": $schema } }"""

private const val Direction = """{ "type": "string", "enum": ["asc", "desc"] }"""

private const val Sort = """{ "name": "sort", "in": "query", "schema": $Direction }"""

private const val Fields = """{ "name": "fields", "in": "query", "schema": { "type": "array", "items": { "type": "string", "enum": ["id", "name"] } } }"""

/** A query parameter that is an object: `deepObject`. */
private const val Filter = """{ "name": "filter", "in": "query", "style": "deepObject", "explode": true, "schema": $Person }"""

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
