package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite

val operationServersSpec by testSuite {
    renderSpec(
        """
        {
          "openapi": "3.0.3",
          "info": {"title": "Api", "version": "1"},
          "servers": [{"url":"https://api.example.com"}],
          "paths": {
            "/ordinary": {"get":{"responses":{"204":{"description":"ok"}}}},
            "/relative": {"get":{"servers":[{"url":"../relative"}],"responses":{"204":{"description":"ok"}}}},
            "/files/{id}": {
              "parameters":[{"in":"path","name":"id","required":true,"schema":{"type":"string"}}],
              "servers":[{"url":"https://files.example.com/{version}", "variables":{"version":{"default":"v1"}}},
                         {"url":"https://files-backup.example.com"}],
              "get":{"responses":{"204":{"description":"ok"}}},
              "post":{"servers":[{"url":"https://uploads.example.com:8443/media/?token=abc"}],
                      "responses":{"204":{"description":"ok"}}}
            }
          }
        }
        """.trimIndent(),
        "client/operation-servers",
    )
}
