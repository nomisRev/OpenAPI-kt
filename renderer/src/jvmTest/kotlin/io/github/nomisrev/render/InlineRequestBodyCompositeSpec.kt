package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite

/**
 * An inline request body that writes `type: object` next to a composite is generated like the composite anywhere else
 * (`issues/inline-request-body-composite-members-dropped.md`): `allOf: [{$ref: Firewall}]` with `required` and
 * `properties` next to it (linode.com) is flattened into parameters for the properties of `Firewall` and its own, and a
 * `oneOf` of object branches without properties next to it (portfoliooptimizer.io) is an overload per branch.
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
