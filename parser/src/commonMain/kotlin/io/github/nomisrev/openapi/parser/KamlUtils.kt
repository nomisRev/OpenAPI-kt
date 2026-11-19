package io.github.nomisrev.openapi.parser

import com.charleskorn.kaml.YamlList
import com.charleskorn.kaml.YamlMap
import com.charleskorn.kaml.YamlNode
import com.charleskorn.kaml.YamlNull
import com.charleskorn.kaml.YamlScalar
import com.charleskorn.kaml.YamlTaggedNode
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal fun YamlMap.getOrNull(key: String): YamlNode? =
  entries.firstNotNullOfOrNull { [scalar, node] -> if (scalar.content == key) node else null }

/**
 * The JSON value of this node, by the YAML 1.2 core schema: a plain scalar is resolved by what it spells
 * ([yamlScalarToJsonPrimitive]); a quoted or block scalar is a string ([styles]); a map key is always a string. A scalar
 * with a standard tag is read as that tag says: `!!str 1` is the string `1`, `!!int '1'` the number 1 (`!!int`,
 * `!!float` and `!!bool` resolve the text by the core schema, quoted or not), `!!null` is null; any other tag is
 * ignored and the scalar is read by its style.
 */
internal fun YamlNode.toJsonElement(styles: YamlScalarStyles): JsonElement =
  when (this) {
    is YamlScalar -> scalarToJsonElement(styles.scalarAt(location), null, content)
    is YamlNull -> scalarToJsonElement(styles.scalarAt(location), null, null)
    is YamlList -> JsonArray(this.items.map { it.toJsonElement(styles) })
    is YamlMap ->
      JsonObject(this.entries.mapKeys { it.key.content }.mapValues { it.value.toJsonElement(styles) })
    is YamlTaggedNode ->
      when (val inner = innerNode) {
        is YamlScalar -> scalarToJsonElement(styles.scalarAt(location), tag, inner.content)
        is YamlNull -> scalarToJsonElement(styles.scalarAt(location), tag, null)
        else -> inner.toJsonElement(styles)
      }
  }

private const val coreTag = "tag:yaml.org,2002:"
private const val strTag = "${coreTag}str"
private const val nullTag = "${coreTag}null"
private val coreResolvedTags = setOf("${coreTag}bool", "${coreTag}int", "${coreTag}float")

/**
 * A scalar of [content] (`null` for kaml's [YamlNull]: a plain `null`, `~` or empty scalar). [source] is what the text
 * says about it beyond kaml's node, `null` for an untagged plain scalar; [tag] the tag kaml kept, when it kept the
 * node: kaml unwraps a tagged node before a deserializer sees it, so the tag of a value is known from [source] only.
 */
private fun scalarToJsonElement(source: YamlScalarStyles.Scalar?, tag: String?, content: String?): JsonElement {
  val text = source?.text ?: content.orEmpty()
  return when (source?.tag ?: tag) {
    // `!` is the non-specific tag, which makes any scalar a string.
    "!", strTag -> JsonPrimitive(text)
    nullTag -> JsonNull
    in coreResolvedTags -> yamlScalarToJsonPrimitive(text)
    else ->
      when {
        content == null -> JsonNull
        source != null && !source.plain -> JsonPrimitive(content)
        else -> yamlScalarToJsonPrimitive(content)
      }
  }
}

private val yamlTrue = setOf("true", "True", "TRUE")
private val yamlFalse = setOf("false", "False", "FALSE")
private val yamlDecimalInt = Regex("[-+]?[0-9]+")
private val yamlOctalInt = Regex("0o[0-7]+")
private val yamlHexInt = Regex("0x[0-9a-fA-F]+")
private val yamlFloat = Regex("[-+]?(\\.[0-9]+|[0-9]+(\\.[0-9]*)?)([eE][-+]?[0-9]+)?")

/**
 * Resolves a plain scalar by the YAML 1.2 core schema (https://yaml.org/spec/1.2.2/#103-core-schema), not by what
 * `String.toDouble` accepts: on the JVM that also reads `1d`, `1f`, `NaN`, `Infinity` and hex floats as numbers, which
 * turned the string `1d` into `1.0`. `.inf` and `.nan` have no JSON number and stay text.
 */
private fun yamlScalarToJsonPrimitive(content: String): JsonPrimitive =
  when {
    content in yamlTrue -> JsonPrimitive(true)
    content in yamlFalse -> JsonPrimitive(false)
    yamlDecimalInt.matches(content) ->
      content.toLongOrNull()?.let { JsonPrimitive(it) } ?: JsonPrimitive(content.toDouble())
    yamlOctalInt.matches(content) ->
      content.drop(2).toLongOrNull(8)?.let { JsonPrimitive(it) } ?: JsonPrimitive(content)
    yamlHexInt.matches(content) ->
      content.drop(2).toLongOrNull(16)?.let { JsonPrimitive(it) } ?: JsonPrimitive(content)
    yamlFloat.matches(content) -> JsonPrimitive(content.toDouble())
    else -> JsonPrimitive(content)
  }
