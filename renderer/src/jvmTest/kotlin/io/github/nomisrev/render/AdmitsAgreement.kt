package io.github.nomisrev.render

import io.ktor.serialization.kotlinx.json.DefaultJson
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.assertTrue

/*
 * What the tests of the generated checks share (`UnionAdmitsRuntimeTest`, `UnionDecisionAskedRuntimeTest`): the `Json`
 * configurations, the values, and the comparison of a check with the serializer it stands for.
 */

@OptIn(ExperimentalSerializationApi::class)
internal val admitsConfigurations: Map<String, Json> = linkedMapOf(
    "default" to Json,
    "ignoreUnknownKeys" to Json { ignoreUnknownKeys = true },
    "isLenient" to Json { isLenient = true },
    "coerceInputValues" to Json { coerceInputValues = true },
    "explicitNulls = false" to Json { explicitNulls = false },
    "coerceInputValues, explicitNulls = false" to Json { coerceInputValues = true; explicitNulls = false },
    "decodeEnumsCaseInsensitive" to Json { decodeEnumsCaseInsensitive = true },
    "allowSpecialFloatingPointValues" to Json { allowSpecialFloatingPointValues = true },
    "Ktor's DefaultJson" to DefaultJson,
    "every setting" to Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
        decodeEnumsCaseInsensitive = true
        allowSpecialFloatingPointValues = true
    },
)

internal fun parseJson(text: String): JsonElement = Json.parseToJsonElement(text)

/** Values of every JSON kind, and the spellings a serializer may or may not read as another kind. */
internal val admitsAtoms: List<JsonElement> = listOf(
    "null", "true", "false", "\"true\"", "0", "1", "-1", "2", "1.0", "1.5", "0.5", "1e2", "1E400", "\"1\"", "\"1.5\"",
    "2147483648", "9007199254740993", "9223372036854775808", "200", "\"\"", "\"a\"", "\"red\"", "\"RED\"", "\"null\"",
    "\"NaN\"", "\"Infinity\"", "\"happy\"", "\"card\"", "\"cat\"", "\"2024-01-02\"", "\"2024-01-02T03:04:05Z\"",
    "\"2024-13-02\"", "\"2024-02-30\"", "\"2024-1-2\"", "\"20240102\"", "\"+12024-01-02\"", "\"-0001-01-01\"",
    "\"12024-01-02\"", "\"2024-01-02T03:04:05\"", "\"2024-01-02t03:04:05z\"", "\"2024-01-02T03:04:05.123456789+01:30\"",
    "\"2024-01-02T24:00:00Z\"", "\"2024-01-02 03:04:05Z\"", "\" 2024-01-02\"",
    "\"123e4567-e89b-12d3-a456-426614174000\"", "\"123e4567e89b12d3a456426614174000\"",
    "\"123E4567-E89B-12D3-A456-42661417400\"", "\"{123e4567-e89b-12d3-a456-426614174000}\"",
    "[]", "[1]", "[\"a\"]", "[null]", "[[]]", "{}", "{\"a\":1}", "{\"id\":1}", "{\"name\":\"x\"}",
).map(::parseJson) + listOf(
    // What a lenient parser reads from an unquoted word: a literal that is no string.
    Json { isLenient = true }.parseToJsonElement("word"),
    Json { isLenient = true }.parseToJsonElement("red"),
)

/** [this] with each of its parts in turn removed, replaced by each atom, or joined by another. */
internal fun JsonElement.admitsVariants(): Sequence<JsonElement> = sequence {
    yieldAll(admitsAtoms)
    when (val value = this@admitsVariants) {
        is JsonObject -> {
            yield(JsonObject(value + ("unknownKey" to JsonPrimitive(1))))
            value.forEach { [key, part] ->
                yield(JsonObject(value - key))
                part.admitsVariants().forEach { yield(JsonObject(value + (key to it))) }
            }
        }
        is JsonArray -> {
            yield(JsonArray(emptyList()))
            admitsAtoms.forEach { yield(JsonArray(value + it)) }
            value.forEachIndexed { index, part ->
                part.admitsVariants().forEach { variant -> yield(JsonArray(value.toMutableList().also { it[index] = variant })) }
            }
        }
        else -> Unit
    }
}

/**
 * The check and the serializer agree on every value, under every configuration; and under each, the values have
 * one the serializer reads and one it refuses.
 */
internal fun <T> assertAgree(
    name: String,
    serializer: KSerializer<T>,
    vararg examples: String,
    check: (JsonElement, Json, Boolean) -> Boolean,
) {
    val seeds = examples.map(::parseJson)
    val values = (admitsAtoms + seeds + seeds.flatMap { it.admitsVariants() }).distinct()
    val disagreements = mutableListOf<String>()
    admitsConfigurations.forEach { [configuration, json] ->
        var read = 0
        values.forEach { value ->
            val reads = try {
                json.decodeFromJsonElement(serializer, value)
                true
            } catch (e: IllegalArgumentException) {
                false
            } catch (e: IndexOutOfBoundsException) {
                // kotlinx.serialization, for a primitive serializer that is given an object or an array.
                false
            }
            if (reads) read++
            // What a check admits exactly, as it is written, it admits.
            if (check(value, json, true) && !check(value, json, false)) {
                disagreements += "[$configuration] $value: the check admits it exactly, and does not admit it"
            }
            if (check(value, json, false) != reads) {
                disagreements += "[$configuration] $value: the serializer ${if (reads) "reads" else "refuses"} it, the check " +
                    if (reads) "refuses it" else "admits it"
            }
        }
        assertTrue(read > 0, "$name [$configuration]: no value is read, of ${values.size}")
        assertTrue(read < values.size, "$name [$configuration]: every value is read, of ${values.size}")
    }
    assertTrue(
        disagreements.isEmpty(),
        "$name: the check and the serializer disagree on ${disagreements.size} of ${values.size * admitsConfigurations.size}:\n" +
            disagreements.take(25).joinToString("\n"),
    )
}

