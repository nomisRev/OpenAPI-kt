package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.render

/**
 * A structural union's deserializer is its decision ([io.github.nomisrev.openapi.Model.Union.decision]): checks on the
 * JSON value select one case, which is decoded once. Slice 2 of `issues/design-deterministic-union-deserializers.md`:
 * the JSON kind, a tag, a required key, a declared key and a free-form fallback. Where these do not tell the cases
 * apart, or are no proof of the case (a key, a check next to a free-form case), the cases are asked whether they admit
 * the value (`issues/design-union-admits-predicates.md`). `UnionDecisionDeserializerRuntimeTest` decodes and encodes
 * them.
 *
 * - `Shape`: a required key only one case has.
 * - `Pet`: a key only one case declares, optional; an object with neither is the first case.
 * - `Event`: a key a group of cases requires (`label`), decided further by a key of each.
 * - `Coord`: a key only some cases require (`x`); the cases that require it are asked for an object with it.
 * - `Payment`: an inferred tag (`method`), with a second enum property so that no discriminator is inferred.
 * - `Fit`: `Both` requires `b`, `One` does not declare it.
 * - `Owner` and `Profile`: a typed object next to any object, with and without a required key.
 * - `Mixed`: an enum and a plain string (by the members of the enum), objects decided by a key.
 * - `Twin`: objects of identical shape (ambiguous: the first is read) next to an integer.
 * - `Maybe`: a nullable union, whose `null` is the union's own.
 */
val unionDecisionDeserializerSpec by testSuite {
    renderSpec(
        unionDecisionDocument,
        "client/union-decision",
    ) { apiTree, config -> apiTree.render(config) }

    renderSpec(
        unionDecisionWriteOnlyDocument,
        "client/union-decision-write-only",
    ) { apiTree, config -> apiTree.render(config) }
}

private val unionDecisionDocument = $$"""
        {
          "openapi": "3.1.0",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            "/shapes": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "$ref": "#/components/schemas/Shape" } } } } } } },
            "/pets": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "$ref": "#/components/schemas/Pet" } } } } } } },
            "/events": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "$ref": "#/components/schemas/Event" } } } } } } },
            "/coords": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "$ref": "#/components/schemas/Coord" } } } } } } },
            "/payments": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "$ref": "#/components/schemas/Payment" } } } } } } },
            "/fits": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "$ref": "#/components/schemas/Fit" } } } } } } },
            "/owners": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "$ref": "#/components/schemas/Owner" } } } } } } },
            "/profiles": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "$ref": "#/components/schemas/Profile" } } } } } } },
            "/mixeds": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "$ref": "#/components/schemas/Mixed" } } } } } } },
            "/twins": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "$ref": "#/components/schemas/Twin" } } } } } } },
            "/maybes": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
              "schema": { "$ref": "#/components/schemas/Maybe" } } } } } } }
          },
          "components": {
            "schemas": {
              "Shape": { "oneOf": [{ "$ref": "#/components/schemas/Circle" }, { "$ref": "#/components/schemas/Square" }] },
              "Circle": { "type": "object", "required": ["radius"],
                "properties": { "radius": { "type": "number" }, "color": { "type": "string" } } },
              "Square": { "type": "object", "required": ["side"],
                "properties": { "side": { "type": "number" }, "color": { "type": "string" } } },

              "Pet": { "oneOf": [{ "$ref": "#/components/schemas/Cat" }, { "$ref": "#/components/schemas/Dog" }] },
              "Cat": { "type": "object", "properties": { "meow": { "type": "string" }, "name": { "type": "string" } } },
              "Dog": { "type": "object", "properties": { "bark": { "type": "string" }, "name": { "type": "string" } } },

              "Event": { "oneOf": [
                { "$ref": "#/components/schemas/Labeled" },
                { "$ref": "#/components/schemas/Unlabeled" },
                { "$ref": "#/components/schemas/Assigned" }
              ] },
              "Labeled": { "type": "object", "required": ["event", "label", "color"], "properties": {
                "event": { "type": "string" }, "label": { "type": "string" }, "color": { "type": "string" } } },
              "Unlabeled": { "type": "object", "required": ["event", "label", "by"], "properties": {
                "event": { "type": "string" }, "label": { "type": "string" }, "by": { "type": "string" } } },
              "Assigned": { "type": "object", "required": ["event", "assignee"], "properties": {
                "event": { "type": "string" }, "assignee": { "type": "string" } } },

              "Coord": { "oneOf": [{ "$ref": "#/components/schemas/Full" }, { "$ref": "#/components/schemas/Half" }] },
              "Full": { "type": "object", "required": ["x", "y"],
                "properties": { "x": { "type": "string" }, "y": { "type": "string" } } },
              "Half": { "type": "object", "required": ["y"],
                "properties": { "x": { "type": "string" }, "y": { "type": "string" } } },

              "Payment": { "oneOf": [{ "$ref": "#/components/schemas/Card" }, { "$ref": "#/components/schemas/Bank" }] },
              "Card": { "type": "object", "required": ["method", "channel", "number"], "properties": {
                "method": { "type": "string", "enum": ["card"] },
                "channel": { "type": "string", "enum": ["web"] },
                "number": { "type": "string" } } },
              "Bank": { "type": "object", "required": ["method", "channel", "iban"], "properties": {
                "method": { "type": "string", "enum": ["bank"] },
                "channel": { "type": "string", "enum": ["branch"] },
                "iban": { "type": "string" } } },

              "Fit": { "oneOf": [{ "$ref": "#/components/schemas/Both" }, { "$ref": "#/components/schemas/One" }] },
              "Both": { "type": "object", "required": ["a", "b"],
                "properties": { "a": { "type": "integer" }, "b": { "type": "integer" } } },
              "One": { "type": "object", "required": ["a"], "properties": { "a": { "type": "integer" } } },

              "Owner": { "anyOf": [{ "$ref": "#/components/schemas/User" }, { "type": "object" }] },
              "User": { "type": "object", "required": ["id"],
                "properties": { "id": { "type": "integer" }, "name": { "type": "string" } } },
              "Profile": { "anyOf": [{ "$ref": "#/components/schemas/Bio" }, { "type": "object" }] },
              "Bio": { "type": "object",
                "properties": { "nick": { "type": "string" }, "about": { "type": "string" } } },

              "Mixed": { "oneOf": [
                { "$ref": "#/components/schemas/Icon" },
                { "type": "string" },
                { "$ref": "#/components/schemas/Circle" },
                { "$ref": "#/components/schemas/Square" }
              ] },
              "Icon": { "type": "string", "enum": ["icon://appstore", "icon://bitcoin"] },

              "Twin": { "oneOf": [
                { "$ref": "#/components/schemas/Left" },
                { "$ref": "#/components/schemas/Right" },
                { "type": "integer" }
              ] },
              "Left": { "type": "object", "required": ["x"], "properties": { "x": { "type": "string" } } },
              "Right": { "type": "object", "required": ["x"], "properties": { "x": { "type": "string" } } },

              "Maybe": { "oneOf": [{ "type": "string" }, { "$ref": "#/components/schemas/Circle" }, { "type": "null" }] }
            }
          }
        }
        """.trimIndent()

/** A case that requires a `writeOnly` key: a response does not have it, and is still that case. */
private val unionDecisionWriteOnlyDocument = $$"""
        {
          "openapi": "3.1.0",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            "/credentials": {
              "get": { "responses": { "200": { "description": "ok", "content": { "application/json": {
                "schema": { "$ref": "#/components/schemas/Credential" } } } } } },
              "post": {
                "requestBody": { "required": true, "content": { "application/json": {
                  "schema": { "$ref": "#/components/schemas/Credential" } } } },
                "responses": { "204": { "description": "sent" } }
              }
            }
          },
          "components": {
            "schemas": {
              "Credential": { "oneOf": [{ "$ref": "#/components/schemas/Password" }, { "$ref": "#/components/schemas/Token" }] },
              "Password": { "type": "object", "required": ["secret", "login"], "properties": {
                "secret": { "type": "string", "writeOnly": true },
                "login": { "type": "string" } } },
              "Token": { "type": "object", "required": ["token"], "properties": { "token": { "type": "string" } } }
            }
          }
        }
        """.trimIndent()
