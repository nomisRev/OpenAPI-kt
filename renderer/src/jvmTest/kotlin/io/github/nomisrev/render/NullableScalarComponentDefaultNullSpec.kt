package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertContains
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

/**
 * A component that is a nullable scalar with `default: null` (`issues/nullable-scalar-component-default-null.md`).
 * The component is a value class around the scalar, and its `null` lives in the uses of the component (`W?`): the
 * wrapped value is not nullable and has no default. It kept the default `null` (`value class W(val value: Long =
 * null)`), which did not compile. `NullableScalarComponentDefaultNullRuntimeTest` decodes and sends the values.
 *
 * - `W`, `S`: an integer and a string, nullable, `default: null`.
 * - `N`: nullable without a default, and `F`: nullable with the default `5`, both as before.
 * - `L`: a nullable list with `default: null`, whose wrapper keeps its nullable value, as before.
 * - `Holder`: an optional and a required property that refer to `W`.
 * - `/search`: an optional and a required query parameter that refer to `W`.
 */
val nullableScalarComponentDefaultNullSpec by testSuite {
    renderSpec(
        nullableScalarComponentDefaultNullDocument,
        "client/nullable-scalar-component-default",
    ) { apiTree, config -> apiTree.render(config) }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))
    val notNullWithNullDefault = Model.Primitive.Long(Model.Default.Null, null, null, isNullable = false, title = null)

    test("the component default `null` is no default of a parameter or a property that refers to the component") {
        val code = OpenAPI.fromJson(nullableScalarComponentDefaultNullDocument).toApiTree().render(config)
            .joinToString("\n") { it.toString() }
        // A parameter is the scalar itself: `null` by its own optionality, and none when it is required.
        assertContains(code, "public suspend operator fun invoke(req: Long?, w: Long? = null)")
        // A property is the component: optional and nullable are three states, required is `W?` without a default.
        assertContains(code, "val w: Optional<W> = Optional.Absent,")
        assertContains(code, "val req: W?,")
        assertContains(code, "public value class W(\n  public val `value`: Long,\n)")
        assertContains(code, "public value class S(\n  public val `value`: String,\n)")
        // A default that is a value stays the default of the wrapped value.
        assertContains(code, "public val `value`: Long = 5L,")
        assertFalse("Long = null" in code || "String = null" in code, code)
    }

    // The typed layer no longer builds these models; the renderer refuses them instead of writing `Long = null`.
    test("a property that is not nullable with the default `null` is an error of the renderer") {
        val tree = OpenAPI.fromJson(nullableScalarComponentDefaultNullDocument).toApiTree()
        val broken = tree.copy(
            models = tree.models.map { model ->
                if (model is Model.Object && model.context.toString().contains("W") && model.isScalarWrapper) {
                    model.copy(properties = mapOf("value" to Model.Object.Property(notNullWithNullDefault, true)))
                } else model
            },
        )
        val error = assertFailsWith<IllegalStateException> { broken.render(config) }
        assertContains(error.message.orEmpty(), "The default of property 'value' of W is `null`")
        assertContains(error.message.orEmpty(), "is not nullable")
    }

    test("a parameter that is not nullable with the default `null` is an error of the renderer") {
        val tree = OpenAPI.fromJson(nullableScalarComponentDefaultNullDocument).toApiTree()
        val broken = tree.copy(
            children = tree.children.map { node ->
                node.copy(
                    operations = node.operations.mapValues { [_, route] ->
                        route.copy(
                            parameters = route.parameters.map {
                                if (it.name == "req") it.copy(type = notNullWithNullDefault) else it
                            },
                        )
                    },
                )
            },
        )
        val error = assertFailsWith<IllegalStateException> { broken.render(config) }
        assertContains(error.message.orEmpty(), "The default of parameter 'req' (req) is `null`")
    }
}

private val nullableScalarComponentDefaultNullDocument = $$"""
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/timeout": {
          "get": { "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": {
            "$ref": "#/components/schemas/W" } } } } } }
        },
        "/holders": {
          "get": { "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": {
            "$ref": "#/components/schemas/Holder" } } } } } }
        },
        "/search": {
          "get": {
            "parameters": [
              { "in": "query", "name": "w", "schema": { "$ref": "#/components/schemas/W" } },
              { "in": "query", "name": "req", "required": true, "schema": { "$ref": "#/components/schemas/W" } }
            ],
            "responses": { "204": { "description": "ok" } }
          }
        }
      },
      "components": {
        "schemas": {
          "W": { "type": "integer", "nullable": true, "default": null, "minimum": 0, "maximum": 30 },
          "S": { "type": "string", "nullable": true, "default": null },
          "N": { "type": "integer", "nullable": true },
          "F": { "type": "integer", "nullable": true, "default": 5 },
          "L": { "type": "array", "items": { "type": "string" }, "nullable": true, "default": null },
          "Holder": {
            "type": "object",
            "required": ["req"],
            "properties": {
              "w": { "$ref": "#/components/schemas/W" },
              "req": { "$ref": "#/components/schemas/W" },
              "s": { "$ref": "#/components/schemas/S" },
              "n": { "$ref": "#/components/schemas/N" },
              "f": { "$ref": "#/components/schemas/F" },
              "l": { "$ref": "#/components/schemas/L" }
            }
          }
        }
      }
    }
    """.trimIndent()
