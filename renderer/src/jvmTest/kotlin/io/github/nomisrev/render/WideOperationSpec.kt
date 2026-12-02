package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateClient
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private fun searchSpec(parameters: String, otherMethods: String = "") = """
    {"openapi":"3.1.0","info":{"title":"Api","version":"1"},"paths":{"/search":{$otherMethods"get":{
      "parameters":[$parameters],"responses":{"204":{"description":"ok"}}}}}}
""".trimIndent()

val wideOperationSpec by testSuite {
    renderSpec(searchSpec("""
        {"in":"query","name":"address__city","schema":{"type":"string"}},
        {"in":"query","name":"limit","schema":{"type":"integer","default":10}},
        {"in":"header","name":"batch","required":true,"schema":{"type":"integer","format":"int64"}}
    """.trimIndent(), otherMethods = """
        "post":{
            "parameters":[{"in":"query","name":"token","required":true,"schema":{"type":"string"}}],
            "requestBody":{"content":{"application/json":{"schema":{"type":"object","required":["label"],
                "properties":{"label":{"type":["string","null"]},"comment":{"type":"string"}}}}}},
            "responses":{"204":{"description":"ok"}}
        },
    """.trimIndent()), "client/wide-operation") { tree, config ->
        tree.generateClient(config.copy(maxOperationJvmSlots = 2))
    }

    test("receiver, continuation, primitive widths and default masks decide the inclusive cutoff") {
        // 120 required longs + 8/9 optional references + receiver + continuation + 4/5 masks + marker.
        for ([longCount, strings] in listOf(120 to 7, 120 to 8, 121 to 7, 120 to 9)) {
            val longs = (1..longCount).map {
                """{"in":"query","name":"n$it","required":true,"schema":{"type":"integer","format":"int64"}}"""
            }
            val optional = (1..strings).map { """{"in":"query","name":"s$it","schema":{"type":"string"}}""" }
            val tree = OpenAPI.fromJson(searchSpec((longs + optional).joinToString())).toApiTree()
            fun usesBuilder(config: RenderConfig) = tree.generateClient(config).single { it.name == "Search" }
                .toString().contains("class Request")
            val widest = 2 * longCount + strings + 2 + (longCount + strings + 31) / 32 + 1
            assertEquals(widest > 255, usesBuilder(RenderConfig()))
            val js = RenderConfig(targets = setOf(KmpTarget.JS))
            assertEquals(false, usesBuilder(js))
            assertEquals(widest > 254, usesBuilder(js.copy(maxOperationJvmSlots = 254)))
        }
    }

    test("a request builder shares its operation class with child path steps") {
        val spec = """
            {"openapi":"3.1.0","info":{"title":"Api","version":"1"},"paths":{
                "/search":{"get":{"parameters":[{"in":"query","name":"q","schema":{"type":"string"}}],
                    "responses":{"204":{"description":"ok"}}}},
                "/search/get/request":{"delete":{"responses":{"204":{"description":"ok"}}}}
            }}
        """.trimIndent()
        val tree = OpenAPI.fromJson(spec).toApiTree()
        val search = tree.generateClient(RenderConfig(maxOperationJvmSlots = 4)).single { it.name == "Search" }.toString()
        kotlin.test.assertContains(search, "configure: Request2.() -> Unit")
        kotlin.test.assertContains(search, "val request: Request")
    }

    test("operation slot budget must fit the JVM limit") {
        for (limit in listOf(0, 256)) assertFailsWith<IllegalArgumentException> { RenderConfig(maxOperationJvmSlots = limit) }
    }
}
