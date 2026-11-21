package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render

/**
 * A structural union of arrays is decided by the first element of the array
 * ([io.github.nomisrev.openapi.UnionDecision.ByFirstElement]): slice 4 of
 * `issues/design-deterministic-union-deserializers.md`. `UnionDecisionArraysRuntimeTest` decodes and encodes them.
 *
 * - `NamesOrPets`: an array of strings or of objects, by the kind of the first element.
 * - `CatsOrDogs`: arrays of objects told apart by a required key. `CardsOrBanks`: by a tag.
 * - `NamesOrCounts`: an array of strings or of integers.
 * - `ColorsOrSizes`: arrays of two string enums with different values.
 * - `ColorsOrNames`: an array of an enum or of strings, `ColorsOrSizesOrNames` of two enums or of strings,
 *   `CodesOrCounts` of an integer enum or of integers, `MaybeColorsOrMaybeNames` of a nullable enum or of nullable
 *   strings: the enum items when every element is a member of the enum (`["red", "blue"]` is the strings).
 * - `CountsOrAmounts`: an array of integers or of numbers, `SmallsOrBigsOrAmounts` of int32, int64 or numbers: the
 *   narrowest whose range every element is in (`[1, 1.5]` is the numbers).
 * - `SharesOrAmounts` (a number enum with `1`), `PortionsOrAmounts` (a `float` enum with `1`), `FlagsOrBits` (a
 *   boolean enum): the enum items when every element is a member.
 * - `TextRowsOrCountRows`: arrays of arrays, by the first element of the first inner array that is not empty.
 *   `MaybeTextRowsOrMaybeCountRows`: of nullable items, where an inner array of only `null` decides nothing either.
 * - `PetsOrMaybeNamesOrMaybeCounts`: an array of only `null` is the first nullable items, an empty one the objects.
 * - `NameOrNamesOrPets`: arrays next to a string.
 * - `NamesOrPetsOrAnything`: arrays next to a free-form case, which an array no array case admits is.
 * - `NamesOrAnything`: one array next to a free-form case (no decision on the elements).
 * - `PetsOrObjects` (optimade): an array of a named object or of any object: the pets when every element has the key
 *   a pet requires, so that a malformed pet is its own error and not, silently, any object.
 * - `NamesOrValues`: an array of strings or of any JSON value: the strings when every element is a string.
 * - `MaybeNamesOrPets`: nullable items next to objects. `MaybeNamesOrMaybeCounts`: two nullable items, decided by the
 *   first element that is not `null`.
 * - `PetsOrAnimals`: items of the same shape under different names: the first declared, which reads every element as
 *   the other does.
 * - `PetsOrPuppies`: items told apart by an optional key: the puppies when any element has it, otherwise the pets.
 *   `PetsOrPuppiesOrKittens`: two such keys.
 * - `BytesOrChunks`: a `binary` or an array of them (OpenAI's `image`): a `ByteArray` is an array of numbers in JSON,
 *   so the first element is a number or an array.
 * - `Tree`: `oneOf [string, array of Tree]`; `Forest`: `oneOf [array of string, array of Forest]`: the element
 *   descriptor of the array of itself is deferred (`issues/recursive-union-descriptor-crash.md`).
 */
val unionDecisionArraysSpec by testSuite {
    renderSpec(
        unionDecisionArraysDocument,
        "client/union-decision-arrays",
    ) { apiTree, config -> apiTree.render(config) }
}

private val unionNames = listOf(
    "NamesOrPets", "CatsOrDogs", "CardsOrBanks", "NamesOrCounts", "ColorsOrSizes", "ColorsOrNames", "CountsOrAmounts",
    "ColorsOrSizesOrNames", "CodesOrCounts", "MaybeColorsOrMaybeNames", "SmallsOrBigsOrAmounts",
    "SharesOrAmounts", "PortionsOrAmounts", "FlagsOrBits", "MaybeTextRowsOrMaybeCountRows",
    "PetsOrMaybeNamesOrMaybeCounts", "PetsOrPuppiesOrKittens",
    "TextRowsOrCountRows", "NameOrNamesOrPets", "NamesOrPetsOrAnything", "NamesOrAnything", "NamesOrValues",
    "MaybeNamesOrPets", "MaybeNamesOrMaybeCounts", "PetsOrAnimals", "PetsOrPuppies", "Tree", "Forest", "BytesOrChunks",
    "PetsOrObjects", "PetsOrPetsAndNames",
)

private val unionDecisionArraysPaths = unionNames.joinToString(",\n") { name ->
    $$"""
    "/$${name.replaceFirstChar(Char::lowercase)}s": { "get": { "responses": { "200": { "description": "ok", "content": {
      "application/json": { "schema": { "$ref": "#/components/schemas/$$name" } } } } } } }
    """.trimIndent()
}

private val unionDecisionArraysDocument = $$"""
        {
          "openapi": "3.1.0",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            $$unionDecisionArraysPaths
          },
          "components": {
            "schemas": {
              "Pet": { "type": "object", "required": ["name"], "properties": { "name": { "type": "string" } } },
              "Animal": { "type": "object", "required": ["name"], "properties": { "name": { "type": "string" } } },
              "Puppy": { "type": "object", "required": ["name"], "properties": {
                "name": { "type": "string" }, "tricks": { "type": "integer" }
              } },
              "Cat": { "type": "object", "required": ["meow"], "properties": { "meow": { "type": "string" } } },
              "Dog": { "type": "object", "required": ["bark"], "properties": { "bark": { "type": "string" } } },
              "Card": { "type": "object", "required": ["type", "number"], "properties": {
                "type": { "type": "string", "enum": ["card"] }, "number": { "type": "string" }
              } },
              "Bank": { "type": "object", "required": ["type", "iban"], "properties": {
                "type": { "type": "string", "enum": ["bank"] }, "iban": { "type": "string" }
              } },
              "Color": { "type": "string", "enum": ["red", "green"] },
              "Size": { "type": "string", "enum": ["small", "large"] },
              "Code": { "type": "integer", "enum": [300, 600] },
              "Share": { "type": "number", "enum": [0.5, 1] },
              "Portion": { "type": "number", "format": "float", "enum": [0.25, 1] },
              "Flag": { "type": "boolean", "enum": [true] },
              "Kitten": { "type": "object", "required": ["name"], "properties": {
                "name": { "type": "string" }, "naps": { "type": "integer" }
              } },

              "NamesOrPets": { "oneOf": [
                { "type": "array", "items": { "type": "string" } },
                { "type": "array", "items": { "$ref": "#/components/schemas/Pet" } }
              ] },
              "CatsOrDogs": { "oneOf": [
                { "type": "array", "items": { "$ref": "#/components/schemas/Cat" } },
                { "type": "array", "items": { "$ref": "#/components/schemas/Dog" } }
              ] },
              "CardsOrBanks": { "oneOf": [
                { "type": "array", "items": { "$ref": "#/components/schemas/Card" } },
                { "type": "array", "items": { "$ref": "#/components/schemas/Bank" } }
              ] },
              "NamesOrCounts": { "oneOf": [
                { "type": "array", "items": { "type": "string" } },
                { "type": "array", "items": { "type": "integer" } }
              ] },
              "ColorsOrSizes": { "oneOf": [
                { "type": "array", "items": { "$ref": "#/components/schemas/Color" } },
                { "type": "array", "items": { "$ref": "#/components/schemas/Size" } }
              ] },
              "ColorsOrNames": { "oneOf": [
                { "type": "array", "items": { "$ref": "#/components/schemas/Color" } },
                { "type": "array", "items": { "type": "string" } }
              ] },
              "CountsOrAmounts": { "oneOf": [
                { "type": "array", "items": { "type": "integer" } },
                { "type": "array", "items": { "type": "number" } }
              ] },
              "ColorsOrSizesOrNames": { "oneOf": [
                { "type": "array", "items": { "$ref": "#/components/schemas/Color" } },
                { "type": "array", "items": { "$ref": "#/components/schemas/Size" } },
                { "type": "array", "items": { "type": "string" } }
              ] },
              "CodesOrCounts": { "oneOf": [
                { "type": "array", "items": { "$ref": "#/components/schemas/Code" } },
                { "type": "array", "items": { "type": "integer" } }
              ] },
              "MaybeColorsOrMaybeNames": { "oneOf": [
                { "type": "array", "items": { "oneOf": [{ "$ref": "#/components/schemas/Color" }, { "type": "null" }] } },
                { "type": "array", "items": { "type": ["string", "null"] } }
              ] },
              "SmallsOrBigsOrAmounts": { "oneOf": [
                { "type": "array", "items": { "type": "integer", "format": "int32" } },
                { "type": "array", "items": { "type": "integer", "format": "int64" } },
                { "type": "array", "items": { "type": "number" } }
              ] },
              "SharesOrAmounts": { "oneOf": [
                { "type": "array", "items": { "$ref": "#/components/schemas/Share" } },
                { "type": "array", "items": { "type": "number" } }
              ] },
              "PortionsOrAmounts": { "oneOf": [
                { "type": "array", "items": { "$ref": "#/components/schemas/Portion" } },
                { "type": "array", "items": { "type": "number" } }
              ] },
              "FlagsOrBits": { "oneOf": [
                { "type": "array", "items": { "$ref": "#/components/schemas/Flag" } },
                { "type": "array", "items": { "type": "boolean" } }
              ] },
              "MaybeTextRowsOrMaybeCountRows": { "oneOf": [
                { "type": "array", "items": { "type": "array", "items": { "type": ["string", "null"] } } },
                { "type": "array", "items": { "type": "array", "items": { "type": ["integer", "null"] } } }
              ] },
              "PetsOrMaybeNamesOrMaybeCounts": { "oneOf": [
                { "type": "array", "items": { "$ref": "#/components/schemas/Pet" } },
                { "type": "array", "items": { "type": ["string", "null"] } },
                { "type": "array", "items": { "type": ["integer", "null"] } }
              ] },
              "PetsOrPuppiesOrKittens": { "anyOf": [
                { "type": "array", "items": { "$ref": "#/components/schemas/Pet" } },
                { "type": "array", "items": { "$ref": "#/components/schemas/Puppy" } },
                { "type": "array", "items": { "$ref": "#/components/schemas/Kitten" } }
              ] },
              "TextRowsOrCountRows": { "oneOf": [
                { "type": "array", "items": { "type": "array", "items": { "type": "string" } } },
                { "type": "array", "items": { "type": "array", "items": { "type": "integer" } } }
              ] },
              "NameOrNamesOrPets": { "oneOf": [
                { "type": "string" },
                { "type": "array", "items": { "type": "string" } },
                { "type": "array", "items": { "$ref": "#/components/schemas/Pet" } }
              ] },
              "NamesOrPetsOrAnything": { "anyOf": [
                { "type": "array", "items": { "type": "string" } },
                { "type": "array", "items": { "$ref": "#/components/schemas/Pet" } },
                {}
              ] },
              "PetsOrObjects": { "anyOf": [
                { "type": "array", "items": { "$ref": "#/components/schemas/Pet" } },
                { "type": "array", "items": { "type": "object" } }
              ] },
              "PetsOrPetsAndNames": { "oneOf": [
                { "type": "array", "items": { "$ref": "#/components/schemas/Pet" } },
                { "type": "array", "items": { "oneOf": [{ "$ref": "#/components/schemas/Pet" }, { "type": "string" }] } }
              ] },
              "NamesOrAnything": { "anyOf": [{ "type": "array", "items": { "type": "string" } }, {}] },
              "NamesOrValues": { "oneOf": [
                { "type": "array", "items": { "type": "string" } },
                { "type": "array", "items": {} }
              ] },
              "MaybeNamesOrPets": { "oneOf": [
                { "type": "array", "items": { "type": ["string", "null"] } },
                { "type": "array", "items": { "$ref": "#/components/schemas/Pet" } }
              ] },
              "MaybeNamesOrMaybeCounts": { "oneOf": [
                { "type": "array", "items": { "type": ["string", "null"] } },
                { "type": "array", "items": { "type": ["integer", "null"] } }
              ] },
              "PetsOrAnimals": { "oneOf": [
                { "type": "array", "items": { "$ref": "#/components/schemas/Pet" } },
                { "type": "array", "items": { "$ref": "#/components/schemas/Animal" } }
              ] },
              "BytesOrChunks": { "oneOf": [
                { "type": "string", "format": "binary" },
                { "type": "array", "items": { "type": "string", "format": "binary" } }
              ] },
              "PetsOrPuppies": { "anyOf": [
                { "type": "array", "items": { "$ref": "#/components/schemas/Pet" } },
                { "type": "array", "items": { "$ref": "#/components/schemas/Puppy" } }
              ] },
              "Tree": { "oneOf": [
                { "type": "string" },
                { "type": "array", "items": { "$ref": "#/components/schemas/Tree" } }
              ] },
              "Forest": { "oneOf": [
                { "type": "array", "items": { "type": "string" } },
                { "type": "array", "items": { "$ref": "#/components/schemas/Forest" } }
              ] }
            }
          }
        }
        """.trimIndent()
