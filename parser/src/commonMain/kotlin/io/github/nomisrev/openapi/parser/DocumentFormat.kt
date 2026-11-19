package io.github.nomisrev.openapi.parser

/**
 * The text an [OpenAPI] document was read from. It matters where the reading loses information: the YAML reading drops
 * the quoting of a scalar, so `'1'` and `1` are one value there (see
 * `issues/enum-and-default-values-stored-as-strings.md`). [Unknown] is a document handed over already parsed, which
 * is treated as [Yaml] wherever the two differ: nothing a JSON reading would know is assumed.
 */
public enum class DocumentFormat {
  Json,
  Yaml,
  Unknown;

  public companion object {
    /** The format of a file with [extension] (`json`, `yaml`, `yml`, in any case); `null` for any other. */
    public fun ofFileExtension(extension: String): DocumentFormat? =
      when (extension.lowercase()) {
        "json" -> Json
        "yaml", "yml" -> Yaml
        else -> null
      }
  }
}
