package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render

/**
 * A structural union of primitives is decided by its decision ([io.github.nomisrev.openapi.Model.Union.decision]):
 * slice 3 of `issues/design-deterministic-union-deserializers.md`, enum membership, the shape of a number and the
 * format of a string. `UnionDecisionPrimitivesRuntimeTest` decodes and encodes them.
 *
 * - `ColorOrText`: a string enum or a string, at the root (no kind check in between).
 * - `ColorOrTextOrCount`: a string enum, a string or an integer, below the kind.
 * - `ColorOrSize`: two string enums with different values and no string case.
 * - `ColorOrLight`: two string enums that share `green`, which nothing tells apart.
 * - `CodeOrCount`: an integer enum or an integer. `CodeOrColor`: an integer enum next to a string enum.
 * - `FlagOrBit`: a boolean enum, a boolean and a string. `RatioOrAmount`: a number enum or a number.
 *   `QuarterOrAmount`: a `float` enum or a number.
 * - `MaybeCodeOrCount`: an integer enum with a `null` member, which is the nullable integer enum `[300]`, or an
 *   integer: a nullable union.
 * - `SmallOrAmount`: an int32 or a number. `SmallOrBigOrAmount`: int32, int64 or a number. `SmallOrBig`: int32 or
 *   int64, no number.
 * - `WhenOrText`: a date-time or a string. `DayOrIdOrText`: a date, a uuid or a string. `WhenOrId`: a date-time or a
 *   uuid, no string.
 * - `ColorOrSizeOrAnything` and `WhenOrIdOrAnything`: enums, and formats, next to a free-form case.
 * - `ColorOrAnything`, `IdOrAnything` and `SmallOrAnything`: one enum, one format, one integer next to a free-form
 *   case, which every other value of the kind is.
 */
val unionDecisionPrimitivesSpec by testSuite {
    renderSpec(
        unionDecisionPrimitivesDocument,
        "client/union-decision-primitives",
    ) { apiTree, config -> apiTree.render(config) }
}

private val unionNames = listOf(
    "ColorOrText", "ColorOrTextOrCount", "ColorOrSize", "ColorOrLight",
    "CodeOrCount", "CodeOrColor", "FlagOrBit", "RatioOrAmount", "QuarterOrAmount", "MaybeCodeOrCount",
    "SmallOrAmount", "SmallOrBigOrAmount", "SmallOrBig",
    "WhenOrText", "DayOrIdOrText", "WhenOrId",
    "ColorOrSizeOrAnything", "WhenOrIdOrAnything",
    "ColorOrAnything", "IdOrAnything", "SmallOrAnything",
)

private val unionDecisionPrimitivesPaths = unionNames.joinToString(",\n") { name ->
    $$"""
    "/$${name.replaceFirstChar(Char::lowercase)}s": { "get": { "responses": { "200": { "description": "ok", "content": {
      "application/json": { "schema": { "$ref": "#/components/schemas/$$name" } } } } } } }
    """.trimIndent()
}

private val unionDecisionPrimitivesDocument = $$"""
        {
          "openapi": "3.1.0",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            $$unionDecisionPrimitivesPaths
          },
          "components": {
            "schemas": {
              "Color": { "type": "string", "enum": ["red", "green"] },
              "Size": { "type": "string", "enum": ["small", "large"] },
              "Light": { "type": "string", "enum": ["green", "amber"] },
              "Code": { "type": "integer", "enum": [300, 600] },
              "Flag": { "type": "boolean", "enum": [true] },
              "Ratio": { "type": "number", "enum": [0.5, 1.5] },
              "Quarter": { "type": "number", "format": "float", "enum": [0.25] },
              "MaybeCode": { "type": "integer", "enum": [300, null] },

              "ColorOrText": { "oneOf": [{ "$ref": "#/components/schemas/Color" }, { "type": "string" }] },
              "ColorOrTextOrCount": { "oneOf": [
                { "$ref": "#/components/schemas/Color" }, { "type": "string" }, { "type": "integer" }
              ] },
              "ColorOrSize": { "oneOf": [{ "$ref": "#/components/schemas/Color" }, { "$ref": "#/components/schemas/Size" }] },
              "ColorOrLight": { "anyOf": [{ "$ref": "#/components/schemas/Color" }, { "$ref": "#/components/schemas/Light" }] },

              "CodeOrCount": { "oneOf": [{ "$ref": "#/components/schemas/Code" }, { "type": "integer" }] },
              "CodeOrColor": { "oneOf": [{ "$ref": "#/components/schemas/Code" }, { "$ref": "#/components/schemas/Color" }] },
              "FlagOrBit": { "oneOf": [
                { "$ref": "#/components/schemas/Flag" }, { "type": "boolean" }, { "type": "string" }
              ] },
              "RatioOrAmount": { "oneOf": [{ "$ref": "#/components/schemas/Ratio" }, { "type": "number" }] },
              "QuarterOrAmount": { "oneOf": [{ "$ref": "#/components/schemas/Quarter" }, { "type": "number" }] },
              "MaybeCodeOrCount": { "oneOf": [{ "$ref": "#/components/schemas/MaybeCode" }, { "type": "integer" }] },

              "SmallOrAmount": { "oneOf": [{ "type": "integer", "format": "int32" }, { "type": "number" }] },
              "SmallOrBigOrAmount": { "oneOf": [
                { "type": "integer", "format": "int32" }, { "type": "integer", "format": "int64" }, { "type": "number" }
              ] },
              "SmallOrBig": { "oneOf": [{ "type": "integer", "format": "int32" }, { "type": "integer", "format": "int64" }] },

              "WhenOrText": { "oneOf": [{ "type": "string", "format": "date-time" }, { "type": "string" }] },
              "DayOrIdOrText": { "oneOf": [
                { "type": "string", "format": "date" }, { "type": "string", "format": "uuid" }, { "type": "string" }
              ] },
              "WhenOrId": { "oneOf": [{ "type": "string", "format": "date-time" }, { "type": "string", "format": "uuid" }] },

              "ColorOrSizeOrAnything": { "anyOf": [
                { "$ref": "#/components/schemas/Color" }, { "$ref": "#/components/schemas/Size" }, {}
              ] },
              "WhenOrIdOrAnything": { "anyOf": [
                { "type": "string", "format": "date-time" }, { "type": "string", "format": "uuid" }, {}
              ] },
              "ColorOrAnything": { "anyOf": [{ "$ref": "#/components/schemas/Color" }, {}] },
              "IdOrAnything": { "anyOf": [{ "type": "string", "format": "uuid" }, {}] },
              "SmallOrAnything": { "anyOf": [{ "type": "integer", "format": "int32" }, {}] }
            }
          }
        }
        """.trimIndent()
