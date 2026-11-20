package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite

/**
 * An inline request body that writes `type: object` next to a composite is generated like the composite anywhere else
 * (`issues/inline-request-body-composite-members-dropped.md`): `allOf: [{$ref: Firewall}]` with `required` and
 * `properties` next to it (linode.com) is flattened into parameters for the properties of `Firewall` and its own, and a
 * `oneOf` of object branches without properties next to it (portfoliooptimizer.io) is an overload per branch. So is
 * one with properties next to it (GitHub's `check-runs`), where each branch has those properties
 * (`issues/union-sibling-properties-dropped.md`): a completed check run requires its `conclusion`.
 * `InlineRequestBodyCompositeRuntimeTest` sends these bodies.
 */
val inlineRequestBodyCompositeSpec by testSuite {
    renderSpec(
        $$"""
        {
          "openapi": "3.0.3",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": {
            "/firewalls": {
              "post": {
                "requestBody": {
                  "required": true,
                  "content": {
                    "application/json": {
                      "schema": {
                        "type": "object",
                        "allOf": [{ "$ref": "#/components/schemas/Firewall" }],
                        "required": ["label"],
                        "properties": {
                          "devices": {
                            "type": "object",
                            "properties": { "linodes": { "type": "array", "items": { "type": "integer" } } }
                          }
                        }
                      }
                    }
                  }
                },
                "responses": { "204": { "description": "Created" } }
              }
            },
            "/check-runs": {
              "post": {
                "requestBody": {
                  "required": true,
                  "content": {
                    "application/json": {
                      "schema": {
                        "type": "object",
                        "required": ["name", "head_sha"],
                        "properties": {
                          "name": { "type": "string" },
                          "head_sha": { "type": "string" },
                          "status": { "type": "string", "enum": ["queued", "in_progress", "completed"] },
                          "conclusion": { "type": "string", "enum": ["success", "failure"] }
                        },
                        "oneOf": [
                          {
                            "properties": { "status": { "enum": ["completed"] } },
                            "required": ["status", "conclusion"],
                            "additionalProperties": true
                          },
                          { "properties": { "status": { "enum": ["queued", "in_progress"] } }, "additionalProperties": true }
                        ]
                      }
                    }
                  }
                },
                "responses": { "204": { "description": "Created" } }
              },
              "put": {
                "requestBody": {
                  "required": true,
                  "content": {
                    "application/json": {
                      "schema": {
                        "type": "object",
                        "required": ["name"],
                        "properties": {
                          "name": { "type": "string" },
                          "status": { "type": "string", "enum": ["queued", "in_progress", "completed"] },
                          "conclusion": { "type": "string" }
                        },
                        "discriminator": { "propertyName": "status" },
                        "oneOf": [
                          { "properties": { "status": { "enum": ["completed"] } }, "required": ["status", "conclusion"] },
                          { "properties": { "status": { "enum": ["queued", "in_progress"] } } }
                        ]
                      }
                    }
                  }
                },
                "responses": { "204": { "description": "Replaced" } }
              }
            },
            "/attestations/delete-request": {
              "post": {
                "requestBody": {
                  "required": true,
                  "content": {
                    "application/json": {
                      "schema": {
                        "type": "object",
                        "oneOf": [
                          {
                            "type": "object",
                            "properties": { "subject_digests": { "type": "array", "items": { "type": "string" } } },
                            "required": ["subject_digests"]
                          },
                          {
                            "type": "object",
                            "properties": { "attestation_ids": { "type": "array", "items": { "type": "integer" } } },
                            "required": ["attestation_ids"]
                          }
                        ]
                      }
                    }
                  }
                },
                "responses": { "204": { "description": "Deleted" } }
              }
            }
          },
          "components": {
            "schemas": {
              "Firewall": {
                "type": "object",
                "description": "A firewall.",
                "properties": {
                  "label": { "type": "string" },
                  "tags": { "type": "array", "items": { "type": "string" } }
                }
              }
            }
          }
        }
        """.trimIndent(),
        "client/inline-body-composite"
    )
}
