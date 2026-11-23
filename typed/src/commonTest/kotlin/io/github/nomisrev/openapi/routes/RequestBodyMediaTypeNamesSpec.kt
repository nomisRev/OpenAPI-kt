package io.github.nomisrev.openapi.routes

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.registry.Registry
import io.ktor.http.ContentType
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * The names of the inline types of the request bodies of an operation with several request media types.
 *
 * - Equal inline types have one name, the name of the type of a body that is the only one ([NamingContext.RouteBody]):
 *   a description is not part of a type, `required`, `nullable`, a default and a format are.
 * - Different inline types of two media types are each named after their media type
 *   ([NamingContext.MediaTypeBody]), all of them, whatever the order of `content`.
 * - A form is taken as arguments and is no type itself: the inline types of its fields are the types of the
 *   properties of the object next to it where they are equal, and the two differ where one of them is not.
 * - The inline type of a property that two different bodies both have, and that is equal in each, keeps the one name
 *   under [NamingContext.RouteBody]; one that only one has, or that differs, is named in its own body.
 * - A body that is a `oneOf` the operation takes a case of at a time ([Route.Body.OverloadedBody]) declares no type
 *   for the union, so it takes no name from the body of another media type.
 * - A form whose schema is a `$ref` to a component has the types of the properties of that component.
 * - An operation with one request media type is named as it always was.
 */
val RequestBodyMediaTypeNamesSpec by testSuite {
    class Resolved(val route: Route, val requestBodyUses: Map<NamingContext, NamingContext>, val routes: List<Route>)

    suspend fun resolve(content: String, components: String = "", otherPaths: String = ""): Resolved {
        val document = """{"openapi":"3.0.3","info":{"title":"t","version":"1"},
          "paths":{"/p":{"post":{"requestBody":{"required":true,"content":{$content}},
            "responses":{"204":{"description":"ok"}}}}$otherPaths},
          "components":{"schemas":{$components}}}"""
        val api = OpenAPI.fromJson(document)
        return Registry(api).use { registry ->
            with(registry) {
                val routes = api.toRoutes()
                Resolved(routes.single { it.path == "/p" }, registry.requestBodyUses(), routes)
            }
        }
    }

    fun Route.body(mediaType: String): Route.Body = requireNotNull(body).types.getValue(ContentType.parse(mediaType))
    fun Route.sent(mediaType: String): Model = assertIs<Route.Body.SetBody>(body(mediaType)).type
    fun Route.name(vararg nested: NamingContext.Nested): NamingContext =
        NamingContext(NamingContext.Path(segments, method), nested.toList())

    fun media(type: String, schema: String) = """"$type":{"schema":$schema}"""
    fun obj(properties: String, required: String = "") =
        """{"type":"object",${if (required.isEmpty()) "" else """"required":[$required],"""}"properties":{$properties}}"""

    val a = obj(""""a":{"type":"string"}""")
    val b = obj(""""b":{"type":"integer"}""")
    val size = """"size":{"type":"string","enum":["auto","full"]}"""
    val oneBody = NamingContext.RouteBody
    fun bodyOf(mediaType: String) = NamingContext.MediaTypeBody(mediaType)
    fun property(name: String) = NamingContext.ObjectProperty(name)
    fun Model.context(): NamingContext = assertIs<Model.ContextHolder>(this).context
    fun Route.field(mediaType: String, name: String): Model = when (val body = body(mediaType)) {
        is Route.Body.FormUrlEncoded -> body.parameters.single { it.name == name }.type
        is Route.Body.Multipart.Value -> body.parameters.single { it.name == name }.type
        else -> error("No form: $body")
    }

    test("equal inline objects of two media types have the one name of a body") {
        val described = obj(""""a":{"type":"string","description":"The a."}""")
        val route = resolve("${media("application/json", a)},${media("application/xml", described)}").route
        assertEquals(route.name(oneBody), route.sent("application/json").context())
        assertEquals(route.name(oneBody), route.sent("application/xml").context())
    }

    test("different inline objects of two media types are each named after their media type, in either order") {
        listOf(
            "${media("application/json", a)},${media("application/xml", b)}",
            "${media("application/xml", b)},${media("application/json", a)}",
        ).forEach { content ->
            val route = resolve(content).route
            val json = assertIs<Model.Object>(route.sent("application/json"))
            val xml = assertIs<Model.Object>(route.sent("application/xml"))
            assertEquals(route.name(bodyOf("Json")), json.context)
            assertEquals(setOf("a"), json.properties.keys)
            assertEquals(route.name(bodyOf("Xml")), xml.context)
            assertEquals(setOf("b"), xml.properties.keys)
        }
    }

    test("objects that differ in required, nullable, a default or a format are different types") {
        listOf(
            obj(""""a":{"type":"string"}""", required = """"a""""),
            obj(""""a":{"type":"string","nullable":true}"""),
            obj(""""a":{"type":"string","default":"x"}"""),
            obj(""""a":{"type":"string","format":"date"}"""),
        ).forEach { other ->
            val route = resolve("${media("application/json", a)},${media("application/xml", other)}").route
            assertEquals(route.name(bodyOf("Json")), route.sent("application/json").context(), other)
            assertEquals(route.name(bodyOf("Xml")), route.sent("application/xml").context(), other)
        }
    }

    test("the equal inline type of a property of two different bodies has one name, a different one is of its body") {
        val json = obj("""$size,"a":{"type":"string"},"mode":{"type":"string","enum":["x"]}""")
        val multipart = obj("""$size,"file":{"type":"string","format":"binary"},"mode":{"type":"string","enum":["y"]},"kind":{"type":"string","enum":["k"]}""")
        val route = resolve("${media("application/json", json)},${media("multipart/form-data", multipart)}").route
        val sent = assertIs<Model.Object>(route.sent("application/json"))
        assertEquals(route.name(bodyOf("Json")), sent.context)
        assertEquals(route.name(oneBody, property("size")), sent.properties.getValue("size").model.context())
        assertEquals(route.name(oneBody, property("size")), route.field("multipart/form-data", "size").context())
        assertEquals(route.name(bodyOf("Json"), property("mode")), sent.properties.getValue("mode").model.context())
        assertEquals(route.name(bodyOf("Multipart"), property("mode")), route.field("multipart/form-data", "mode").context())
        assertEquals(route.name(bodyOf("Multipart"), property("kind")), route.field("multipart/form-data", "kind").context())
    }

    test("a form whose fields have the types of the properties of the object next to it leaves every name as it is") {
        val json = obj("""$size,"image_url":{"type":"string"}""")
        val multipart = obj("""$size,"image_file":{"type":"string","format":"binary"}""")
        val plain = obj(""""name":{"type":"string"}""")
        listOf("multipart/form-data" to multipart, "application/x-www-form-urlencoded" to plain).forEach { [mediaType, form] ->
            val route = resolve("${media("application/json", json)},${media(mediaType, form)}").route
            val sent = assertIs<Model.Object>(route.sent("application/json"))
            assertEquals(route.name(oneBody), sent.context, mediaType)
            assertEquals(route.name(oneBody, property("size")), sent.properties.getValue("size").model.context(), mediaType)
        }
        val route = resolve("${media("application/json", json)},${media("multipart/form-data", multipart)}").route
        assertEquals(route.name(oneBody, property("size")), route.field("multipart/form-data", "size").context())
    }

    test("a form with a field type that the object next to it does not have differs from it") {
        val form = obj(""""expires":{"type":"string","enum":["true","false"]}""")
        val json = obj(""""expires":{"type":"boolean"}""")
        val route = resolve("${media("application/json", json)},${media("application/x-www-form-urlencoded", form)}").route
        assertEquals(route.name(bodyOf("Json")), route.sent("application/json").context())
        assertEquals(
            route.name(bodyOf("Form"), property("expires")),
            route.field("application/x-www-form-urlencoded", "expires").context(),
        )
    }

    test("the forms of two media types without an object next to them keep the names of their field types") {
        val form = obj("""$size,"kind":{"type":"string","enum":["k"]}""")
        val multipart = obj("""$size,"mode":{"type":"string","enum":["m"]}""")
        val route = resolve(
            "${media("application/x-www-form-urlencoded", form)},${media("multipart/form-data", multipart)}"
        ).route
        assertEquals(route.name(oneBody, property("size")), route.field("application/x-www-form-urlencoded", "size").context())
        assertEquals(route.name(oneBody, property("kind")), route.field("application/x-www-form-urlencoded", "kind").context())
        assertEquals(route.name(oneBody, property("mode")), route.field("multipart/form-data", "mode").context())
    }

    test("a form with the object of the body of another media type has its one name") {
        val schema = obj(size)
        val route = resolve("${media("application/json", schema)},${media("application/x-www-form-urlencoded", schema)}").route
        assertEquals(route.name(oneBody), route.sent("application/json").context())
        assertEquals(route.name(oneBody, property("size")), route.field("application/x-www-form-urlencoded", "size").context())
    }

    test("media types with one type, next to one with another, have one name") {
        val route = resolve(
            "${media("application/xml", a)},${media("application/json", a)},${media("application/yaml", b)}"
        ).route
        assertEquals(route.name(bodyOf("JsonXml")), route.sent("application/json").context())
        assertEquals(route.name(bodyOf("JsonXml")), route.sent("application/xml").context())
        assertEquals(route.name(bodyOf("Yaml")), route.sent("application/yaml").context())
    }

    test("a body that is taken a case at a time leaves the name of a body to the body of another media type") {
        val union = """{"oneOf":[$a,$b]}"""
        val route = resolve("${media("application/json", union)},${media("application/xml", obj(size))}").route
        val overloaded = assertIs<Route.Body.OverloadedBody>(route.body("application/json"))
        assertEquals(route.name(bodyOf("Json")), overloaded.type.context)
        overloaded.cases.forEach { case -> assertEquals(bodyOf("Json"), case.model.context().nested.first()) }
        assertEquals(route.name(oneBody), route.sent("application/xml").context())
    }

    test("the items of the bodies of two media types that are lists keep the name of a body") {
        val list = """{"type":"array","items":$a}"""
        val route = resolve("${media("application/json", list)},${media("application/xml", list)}").route
        listOf("application/json", "application/xml").forEach { mediaType ->
            assertEquals(route.name(oneBody), assertIs<Model.Collection>(route.sent(mediaType)).inner.context())
        }
    }

    test("a form that is a reference to a component, next to another media type, has the types of that component") {
        val conversion = """"Conversion":${obj(""""protocol":{"type":"string","enum":["http","https"]}""")}"""
        val ref = """{"${'$'}ref":"#/components/schemas/Conversion"}"""
        val route = resolve(
            "${media("application/json", ref)},${media("application/x-www-form-urlencoded", ref)}",
            conversion,
        ).route
        val protocol = assertIs<Model.Enum>(route.field("application/x-www-form-urlencoded", "protocol"))
        assertEquals(
            NamingContext(NamingContext.Reference("Conversion", SchemaContext.Null), listOf(property("protocol"))),
            protocol.context,
        )
        // The only request media type of an operation: named as it always was.
        val alone = resolve(media("application/x-www-form-urlencoded", ref), conversion).route
        assertEquals(alone.name(oneBody, property("protocol")), alone.field("application/x-www-form-urlencoded", "protocol").context())
    }

    test("a reference into the body of a media type is a use of the type that body is named") {
        val other = ""","/q":{"post":{"requestBody":{"required":true,"content":{"application/json":{"schema":
          {"${'$'}ref":"#/paths/~1p/post/requestBody/content/application~1xml/schema"}}}},
          "responses":{"204":{"description":"ok"}}}}"""
        val resolved = resolve("${media("application/json", a)},${media("application/xml", b)}", otherPaths = other)
        val use = resolved.routes.single { it.path == "/q" }
        assertEquals(
            mapOf(use.name(oneBody) to resolved.route.name(bodyOf("Xml"))),
            resolved.requestBodyUses,
        )
    }

    test("an operation with one request media type names its body as it always did") {
        val route = resolve(media("application/xml", obj("$size,\"a\":{\"type\":\"string\"}"))).route
        val sent = assertIs<Model.Object>(route.sent("application/xml"))
        assertEquals(route.name(oneBody), sent.context)
        assertEquals(route.name(oneBody, property("size")), sent.properties.getValue("size").model.context())
    }
}
