package exploration

import de.infix.testBalloon.framework.core.testSuite
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import java.nio.file.Files
import kotlin.test.*
import kotlinx.serialization.json.*

val corpusTests by testSuite {
    test("catalog paths encode spaces without double encoding and reuse cached bytes") {
        for (version in listOf("version unknown", "version%20unknown")) {
            val directory = Files.createTempDirectory("corpus-test").toFile()
            var requests = 0
            HttpClient(MockEngine { request ->
                requests++
                assertEquals("https://api.apis.guru/v2/specs/example/version%20unknown/swagger.json", request.url.toString())
                assertEquals("OpenAPI-kt-corpus/1.0", request.headers["User-Agent"])
                respond("{}")
            }).use { client ->
                try {
                    val target = directory.resolve("spec.json")
                    repeat(2) {
                        assertContentEquals("{}".toByteArray(), download(client, "https://api.apis.guru/v2/specs/example/$version/swagger.json", target))
                    }
                    assertEquals("{}", target.readText())
                    assertEquals(1, requests)
                } finally { directory.deleteRecursively() }
            }
        }
    }
    test("failed downloads retry and never cache invalid JSON or oversized documents") {
        for (body in listOf("invalid", "{\"long\":true}")) {
            val directory = Files.createTempDirectory("corpus-test").toFile()
            var requests = 0
            HttpClient(MockEngine { requests++; respond(body) }).use { client ->
                try {
                    val target = directory.resolve("spec.json")
                    assertFails { download(client, "https://api.apis.guru/spec.json", target, maxBytes = 8) }
                    assertEquals(3, requests)
                    assertFalse(target.exists())
                } finally { directory.deleteRecursively() }
            }
        }
    }
    test("HTTP errors retry and unexpected hosts are rejected") {
        val directory = Files.createTempDirectory("corpus-test").toFile()
        var requests = 0
        HttpClient(MockEngine {
            requests++
            if (requests == 1) respond("{}", HttpStatusCode.ServiceUnavailable) else respond("{}")
        }).use { client ->
            try {
                val target = directory.resolve("spec.json")
                assertFailsWith<IllegalArgumentException> { download(client, "https://example.com/spec.json", target) }
                assertEquals(0, requests)
                download(client, "https://api.apis.guru/spec.json", target)
                assertEquals(2, requests)
            } finally { directory.deleteRecursively() }
        }
    }
    test("selection keeps preferred versions, applies filters, and uses stable hashes") {
        val index = Json.parseToJsonElement("""{
            "example": {"preferred":"v2", "versions": {
                "v1":{"openapiVer":"2.0","swaggerUrl":"https://api.apis.guru/v1.json"},
                "v2":{"openapiVer":"3.0.0","swaggerUrl":"https://api.apis.guru/v2.json"}}},
            "other": {"preferred":"v1", "versions": {
                "v1":{"openapiVer":"3.1.0","swaggerUrl":"https://api.apis.guru/other.json"}}}
        }""").jsonObject
        val preferred = selectEntries(index, CorpusOptions())
        assertEquals(2, preferred.size)
        assertEquals("v2", preferred.single { it.string("api") == "example" }.string("version"))
        val all = selectEntries(index, CorpusOptions(allVersions = true))
        assertEquals(3, all.size)
        val hashes = all.map { digest("${it.string("api")}\u0000${it.string("version")}".toByteArray()) }
        assertEquals(hashes.sorted(), hashes)
        assertEquals(all.take(1), selectEntries(index, CorpusOptions(allVersions = true, limit = 1)))
        assertEquals(1, selectEntries(index, CorpusOptions(filter = "other")).size)
    }
    test("shards split the selection into disjoint parts that together are the whole selection") {
        val index = JsonObject((1..10).associate { n ->
            "api$n" to Json.parseToJsonElement("""{"preferred":"v1","versions":{"v1":{"openapiVer":"3.0.0","swaggerUrl":"https://api.apis.guru/$n.json"}}}""")
        })
        val whole = selectEntries(index, CorpusOptions(limit = 7))
        val shards = (1..3).map { selectEntries(index, CorpusOptions(limit = 7, shard = it, shards = 3)) }
        assertEquals(whole.toSet(), shards.flatten().toSet())
        assertEquals(whole.size, shards.sumOf { it.size })
        assertTrue(shards.all { it.size in 2..3 })
    }
    test("invalid CLI bounds are rejected") {
        for (args in listOf(arrayOf("--jobs", "0"), arrayOf("--timeout", "0"), arrayOf("--limit", "-1"), arrayOf("--unknown"), arrayOf("--output"),
            arrayOf("--shard", "0/4"), arrayOf("--shard", "5/4"), arrayOf("--shard", "1"), arrayOf("--shard", "a/b"))) {
            assertFails { parseOptions(args) }
        }
        assertEquals(4, parseOptions(arrayOf("--jobs", "4", "--fetch-only")).jobs)
        val sharded = parseOptions(arrayOf("--shard", "2/4"))
        assertEquals(2 to 4, sharded.shard to sharded.shards)
        assertTrue(parseOptions(arrayOf("--summarize-only")).summarizeOnly)
    }
    test("a document with an operation that is not generated passes the diagnostics phase and emits the others") {
        val directory = Files.createTempDirectory("corpus-test").toFile()
        try {
            val spec = directory.resolve("spec.json")
            spec.writeText(
                """
                { "openapi": "3.1.0", "info": { "title": "Diag", "version": "1" }, "paths": {
                  "/x": { "post": { "requestBody": { "required": true, "content": { "application/x-www-form-urlencoded": { "schema": {
                    "type": "object", "properties": { "p": { "type": "array", "items": { "type": "object", "properties": { "a": { "type": "string" } } } } } } } } },
                    "responses": { "204": { "description": "No content" } } } },
                  "/ok": { "get": { "responses": { "204": { "description": "No content" } } } } } }
                """.trimIndent()
            )
            val output = directory.resolve("out")
            work(spec, output)
            val phases = Json.parseToJsonElement(output.resolve("phases.json").readText()).jsonArray.map {
                it.jsonObject.string("phase") to it.jsonObject.string("status")
            }
            assertEquals(
                listOf("parse" to "pass", "typed" to "pass", "render" to "pass", "diagnostics" to "pass", "emit" to "pass"),
                phases,
            )
            val diagnostic = Json.parseToJsonElement(output.resolve("diagnostics.json").readText()).jsonArray.single().jsonObject
            assertEquals("Warning", diagnostic.string("severity"))
            assertEquals("operation-not-generated", diagnostic.string("category"))
            assertTrue(
                diagnostic.string("message").startsWith(
                    "POST /x is not generated: request body (application/x-www-form-urlencoded) contains form fields [p]"
                )
            )
            val sources = output.resolve("sources").walkTopDown().filter { it.isFile }.map { it.name }.toSet()
            assertTrue("Ok.kt" in sources && "X.kt" !in sources, sources.toString())
        } finally { directory.deleteRecursively() }
    }
    test("a document with an error diagnostic fails the diagnostics phase and emits nothing") {
        val directory = Files.createTempDirectory("corpus-test").toFile()
        try {
            val spec = directory.resolve("spec.json")
            // Six required properties of two cases each: more flattened overloads than the limit, which is an error.
            val unions = (1..6).joinToString(", ") { """"f$it": { "oneOf": [{ "type": "string" }, { "type": "integer" }] }""" }
            val required = (1..6).joinToString(", ") { "\"f$it\"" }
            spec.writeText(
                """
                { "openapi": "3.1.0", "info": { "title": "Diag", "version": "1" }, "paths": {
                  "/x": { "post": { "requestBody": { "required": true, "content": { "application/json": { "schema": {
                    "type": "object", "required": [$required], "properties": { $unions } } } } },
                    "responses": { "204": { "description": "No content" } } } },
                  "/ok": { "get": { "responses": { "204": { "description": "No content" } } } } } }
                """.trimIndent()
            )
            val output = directory.resolve("out")
            val failure = assertFailsWith<IllegalStateException> { work(spec, output) }
            assertTrue("POST /x (application/json) would generate more than 32" in failure.message.orEmpty())
            val phases = Json.parseToJsonElement(output.resolve("phases.json").readText()).jsonArray.map {
                it.jsonObject.string("phase") to it.jsonObject.string("status")
            }
            assertEquals(
                listOf("parse" to "pass", "typed" to "pass", "render" to "pass", "diagnostics" to "fail"),
                phases,
            )
            assertEquals(1, Json.parseToJsonElement(output.resolve("diagnostics.json").readText()).jsonArray.size)
            assertFalse(output.resolve("sources").exists())
        } finally { directory.deleteRecursively() }
    }
    test("summary counts compiler diagnostics once per document and groups phase failures") {
        val directory = Files.createTempDirectory("corpus-test").toFile()
        try {
            directory.resolve("results/key").mkdirs()
            directory.resolve("results/key/compile.log").writeText("a: error: broken\nb: error: broken\n")
            directory.resolve("results.jsonl").writeText("""{"api":"example","key":"key","fetch":"pass","worker":"pass","compile":"fail","phases":[{"phase":"render","status":"fail","exception":"Oops","message":"bad\ntrace"}],"diagnostics":[{"severity":"Error"},{"severity":"Warning"}]}""" + "\n" +
                """{"api":"other","fetch":"pass","status":"unsupported-dialect"}""" + "\n")
            val summary = summarize(directory)
            assertEquals(2, summary.getValue("documents").jsonPrimitive.int)
            assertEquals(1, summary.getValue("counts").jsonObject.getValue("generation-errors").jsonPrimitive.int)
            assertEquals("render: Oops: bad", summary.getValue("failure_groups").jsonArray.single().jsonObject.string("signature"))
            assertEquals(1, summary.getValue("compiler_failure_groups").jsonArray.single().jsonObject.getValue("documents").jsonPrimitive.int)
        } finally { directory.deleteRecursively() }
    }
    test("diagnostics.json has the category of a diagnostic, and unions.json counts the decisions of the unions") {
        val directory = Files.createTempDirectory("corpus-test").toFile()
        try {
            val spec = directory.resolve("spec.json")
            val d = "$"
            spec.writeText(
                """
                { "openapi": "3.1.0", "info": { "title": "Shapes", "version": "1" }, "paths": {
                  "/shape": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
                    "schema": { "${d}ref": "#/components/schemas/Shape" } } } } } } },
                  "/value": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
                    "schema": { "oneOf": [{ "type": "string" }, { "type": "integer" }, {}] } } } } } } } },
                  "components": { "schemas": {
                    "Shape": { "oneOf": [{ "${d}ref": "#/components/schemas/Circle" }, { "${d}ref": "#/components/schemas/RoundThing" }] },
                    "Circle": { "type": "object", "required": ["radius"], "properties": { "radius": { "type": "number" } } },
                    "RoundThing": { "type": "object", "required": ["radius"], "properties": { "radius": { "type": "number" } } } } } }
                """.trimIndent()
            )
            val output = directory.resolve("out")
            work(spec, output)
            val diagnostics = Json.parseToJsonElement(output.resolve("diagnostics.json").readText()).jsonArray.map { it.jsonObject }
            val ambiguous = diagnostics.single { "admit the same values" in it.string("message") }
            assertEquals("ambiguous-union", ambiguous.string("category"))
            assertTrue(diagnostics.filter { it !== ambiguous }.none { "category" in it })
            val unions = Json.parseToJsonElement(output.resolve("unions.json").readText()).jsonObject
            assertEquals(2, unions.getValue("total").jsonPrimitive.int)
            assertEquals(1, unions.getValue("ambiguous").jsonPrimitive.int)
            assertEquals(1, unions.getValue("free_form_fallback").jsonPrimitive.int)
            assertEquals(0, unions.getValue("nested_union_flattening").jsonPrimitive.int)
            assertEquals(
                mapOf("Ambiguous" to 1, "Fallback" to 1),
                unions.getValue("decisions").jsonObject.mapValues { it.value.jsonPrimitive.int },
            )
        } finally { directory.deleteRecursively() }
    }
    test("summary counts diagnostics by category, lists their documents, and adds up the union counts") {
        val directory = Files.createTempDirectory("corpus-test").toFile()
        try {
            fun result(api: String, diagnostics: String, unions: String) =
                """{"api":"$api","key":"$api","fetch":"pass","worker":"pass","compile":"pass","phases":[],""" +
                    """"diagnostics":$diagnostics,"unions":$unions}"""
            directory.resolve("results.jsonl").writeText(
                result(
                    "a",
                    """[{"severity":"Warning","message":"x","category":"ambiguous-union"},""" +
                        """{"severity":"Warning","message":"y","category":"ambiguous-union"},{"severity":"Warning","message":"z"}]""",
                    """{"total":3,"decisions":{"ByKind":2,"Ambiguous":1},"ambiguous":1,"format_parsing":0,"free_form_fallback":1,"nested_union_flattening":0}""",
                ) + "\n" + result(
                    "b",
                    """[{"severity":"Warning","message":"x","category":"ambiguous-union"}]""",
                    """{"total":2,"decisions":{"ByKey":1,"Ambiguous":1},"ambiguous":1,"format_parsing":0,"free_form_fallback":0,"nested_union_flattening":1}""",
                ) + "\n" + result("c", "[]", """{"total":0,"decisions":{},"ambiguous":0,"format_parsing":0,"free_form_fallback":0,"nested_union_flattening":0}""") + "\n"
            )
            val summary = summarize(directory)
            val category = summary.getValue("diagnostic_categories").jsonObject.getValue("ambiguous-union").jsonObject
            assertEquals(2, category.getValue("documents").jsonPrimitive.int)
            assertEquals(3, category.getValue("total").jsonPrimitive.int)
            assertEquals(
                mapOf("a [a]" to 2, "b [b]" to 1),
                category.getValue("by_document").jsonObject.mapValues { it.value.jsonPrimitive.int },
            )
            assertEquals(setOf("ambiguous-union"), summary.getValue("diagnostic_categories").jsonObject.keys)
            val unions = summary.getValue("unions").jsonObject
            assertEquals(2, unions.getValue("documents").jsonPrimitive.int)
            assertEquals(5, unions.getValue("total").jsonPrimitive.int)
            assertEquals(2, unions.getValue("ambiguous").jsonPrimitive.int)
            assertEquals(2, unions.getValue("ambiguous_documents").jsonPrimitive.int)
            assertEquals(1, unions.getValue("free_form_fallback").jsonPrimitive.int)
            assertEquals(1, unions.getValue("nested_union_flattening").jsonPrimitive.int)
            assertEquals(
                mapOf("ByKind" to 2, "Ambiguous" to 2, "ByKey" to 1),
                unions.getValue("decisions").jsonObject.mapValues { it.value.jsonPrimitive.int },
            )
        } finally { directory.deleteRecursively() }
    }
}
