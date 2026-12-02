package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateModels
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private fun wideSpec(properties: String, required: String) = $$"""
    {"openapi":"3.1.0","info":{"title":"Wide","version":"1"},"paths":{"/sample":{"get":{
    "responses":{"200":{"description":"ok","content":{"application/json":{"schema":{"$ref":"#/components/schemas/Sample"}}}}}}}},
    "components":{"schemas":{"Sample":{"type":"object","properties":{$$properties},"required":[$$required]}}}}
""".trimIndent()

val wideModelSpec by testSuite {
    renderSpec(
        wideSpec(
            $$"""
            "display_name":{"type":["string","null"]},
            "note":{"type":["string","null"]},
            "child":{"$ref":"#/components/schemas/Sample"},
            "count":{"type":"integer","default":42}
            """.trimIndent(),
            """"display_name","count""""
        ),
        "object/wide"
    ) { tree, config -> tree.generateModels(config.copy(maxDataClassJvmSlots = 4)) }

    test("the widest generated signature decides at exactly 255 or 256 slots") {
        // 123 unboxed int64s and four masks plus receiver and marker are 252 slots.
        // Three boxed optional strings reach 255. Another reaches 256, with the primary constructor still legal.
        for ([longs, strings, wide] in listOf(Triple(122, 6, true), Triple(123, 3, false),
                Triple(122, 5, false), Triple(123, 4, true), Triple(123, 5, true))) {
            val names = (1..longs).map { "n$it" }
            val props = names.map { """"$it":{"type":"integer","format":"int64"}""" } +
                (1..strings).map { """"s$it":{"type":"string"}""" }
            val tree = OpenAPI.fromJson(wideSpec(props.joinToString(), names.joinToString { "\"$it\"" })).toApiTree()
            fun usesBuilder(config: RenderConfig) = tree.generateModels(config).single { it.name == "Sample" }
                .toString().contains("class Builder")
            assertEquals(wide, usesBuilder(RenderConfig()))
            val js = RenderConfig(targets = setOf(KmpTarget.JS))
            assertEquals(false, usesBuilder(js))
            assertEquals(wide, usesBuilder(js.copy(maxDataClassJvmSlots = 255)))
        }
    }

    test("value-class fields account for both unboxing and the serialization constructor bridge") {
        suspend fun usesBuilder(properties: String, required: String, slots: Int): Boolean {
            val spec = wideSpec(properties, required).replace(
                "\"schemas\":{", """"schemas":{"Alias":{"type":"integer","format":"int64"},"""
            )
            val tree = OpenAPI.fromJson(spec).toApiTree()
            return tree.generateModels(RenderConfig(maxDataClassJvmSlots = slots))
                .single { it.name == "Sample" }.toString().contains("class Builder")
        }
        val ref = $$"""{"$ref":"#/components/schemas/Alias"}"""
        // Optional Alias? is boxed, but its serialization constructor has a fifth slot for the bridge marker.
        assertEquals(true, usesBuilder(""""a":$ref""", "", 4))
        assertEquals(false, usesBuilder(""""a":$ref""", "", 5))
        // Two required Alias parameters unbox to four slots in copy-default.
        assertEquals(true, usesBuilder(""""a":$ref,"b":$ref""", """"a","b"""", 6))
        assertEquals(false, usesBuilder(""""a":$ref,"b":$ref""", """"a","b"""", 7))
    }

    test("slot budgets outside the JVM range are rejected") {
        for (limit in listOf(0, 256)) assertFailsWith<IllegalArgumentException> { RenderConfig(maxDataClassJvmSlots = limit) }
    }
}
