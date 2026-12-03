package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite

val binaryJsonSpec by testSuite {
    renderSpec(
        $$"""
        {
          "openapi": "3.0.3",
          "info": {"title": "Api", "version": "1"},
          "paths": {"/forecast": {"post": {
            "requestBody": {"required": true, "content": {
              "application/json": {"schema": {"$ref": "#/components/schemas/Wind"}},
              "multipart/form-data": {"schema": {"$ref": "#/components/schemas/Wind"}}
            }},
            "responses": {"200": {"description": "ok", "content": {
              "application/json": {"schema": {"$ref": "#/components/schemas/Wind"}}
            }}}
          }}},
          "components": {"schemas": {"Wind": {
            "type": "object", "required": ["dir", "images"],
            "properties": {
              "dir": {"type": "string", "format": "binary"},
              "images": {"oneOf": [
                {"type": "string", "format": "binary"},
                {"type": "array", "items": {"type": "string", "format": "binary"}}
              ]}
            }
          }}}
        }
        """.trimIndent(),
        "client/binary-json",
    )
}
