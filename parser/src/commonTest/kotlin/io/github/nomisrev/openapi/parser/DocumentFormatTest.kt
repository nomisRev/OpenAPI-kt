package io.github.nomisrev.openapi.parser

import kotlin.test.Test
import kotlin.test.assertEquals

class DocumentFormatTest {
  @Test
  fun aFileExtensionNamesItsFormat() {
    assertEquals(DocumentFormat.Json, DocumentFormat.ofFileExtension("json"))
    assertEquals(DocumentFormat.Json, DocumentFormat.ofFileExtension("JSON"))
    assertEquals(DocumentFormat.Yaml, DocumentFormat.ofFileExtension("yaml"))
    assertEquals(DocumentFormat.Yaml, DocumentFormat.ofFileExtension("yml"))
    assertEquals(DocumentFormat.Yaml, DocumentFormat.ofFileExtension("YML"))
    assertEquals(null, DocumentFormat.ofFileExtension("txt"))
  }
}
