package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.AmbiguousUnionCategory
import io.github.nomisrev.openapi.GenerationDiagnostic
import io.github.nomisrev.openapi.GenerationDiagnosticSeverity
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.renderWithDiagnostics
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val D = "$"

/**
 * A warning `typed` records with a category is a [GenerationDiagnostic] with that category, so the census can count
 * and list them together: every warning about a union whose cases admit the same values is of category
 * [AmbiguousUnionCategory]. A warning without a category, as most are, is a diagnostic without one.
 */
val diagnosticCategorySpec by testSuite {
    val ambiguousShape = """
        { "openapi": "3.1.0", "info": { "title": "Shapes", "version": "1" },
          "paths": { "/shape": { "get": { "responses": { "200": { "description": "ok",
            "content": { "application/json": { "schema": { "${D}ref": "#/components/schemas/Shape" } } } } } } } },
          "components": { "schemas": {
            "Shape": { "oneOf": [{ "${D}ref": "#/components/schemas/Circle" }, { "${D}ref": "#/components/schemas/RoundThing" }] },
            "Circle": { "type": "object", "required": ["radius"], "properties": { "radius": { "type": "number" } } },
            "RoundThing": { "type": "object", "required": ["radius"], "properties": { "radius": { "type": "number" } } },
            "Orphan": { "type": "string" } } } }
    """.trimIndent()

    test("a typed warning keeps its category, and one without a category has none") {
        val result = OpenAPI.fromJson(ambiguousShape).toApiTree().renderWithDiagnostics(
            RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))
        )
        assertTrue(
            GenerationDiagnostic(
                GenerationDiagnosticSeverity.Warning,
                "Union 'Shape': cases 'Circle' and 'RoundThing' admit the same values (identical shapes). Such a value " +
                    "is read as 'Circle'. To tell them apart, give each case a required property with its own `enum` " +
                    "or `const` value, or declare a `discriminator`.",
                AmbiguousUnionCategory,
            ) in result.diagnostics,
            result.diagnostics.toString(),
        )
        val unreferenced = result.diagnostics.single { "not referenced" in it.message }
        assertEquals(null, unreferenced.category)
        assertEquals(
            listOf(AmbiguousUnionCategory),
            result.diagnostics.mapNotNull { it.category },
        )
    }
}
