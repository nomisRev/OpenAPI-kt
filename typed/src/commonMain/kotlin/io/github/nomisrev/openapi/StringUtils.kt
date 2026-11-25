package io.github.nomisrev.openapi

fun String.splitToWords(): List<String> {
    val boundaries = setOf(' ', '-', '_', '.', '/', '[', '*', ']')
    val list = mutableListOf<String>()
    val word = StringBuilder()
    for (index in indices) {
        val ch = this[index]
        if (ch in boundaries) {
            list.add(word.toString().also { word.clear() })
        } else {
            if (ch.isDigitOrUpperCase()) {
                val hasPrev = index > 0
                val hasNext = index < length - 1
                val prevLowerCase = hasPrev && this[index - 1].isLowerCase()
                val prevDigitUpperCase = hasPrev && this[index - 1].isDigitOrUpperCase()
                val nextLowerCase = hasNext && this[index + 1].isLowerCase()
                if (prevLowerCase || (prevDigitUpperCase && nextLowerCase)) {
                    list.add(word.toString().also { word.clear() })
                }
            }
            word.append(ch)
        }
    }
    list.add(word.toString().also { word.clear() })
    return list
}

private fun Char.isDigitOrUpperCase(): Boolean = isDigit() || isUpperCase()

fun String.toCamelCase(): String {
    val words = splitToWords()
        .map(String::trim)
        .filter(String::isNotEmpty)
    if (words.isEmpty()) return this
    val head = words.first().lowercase()
    val tail = words.drop(1).joinToString("") { word ->
        word.lowercase().replaceFirstChar { char -> char.titlecase() }
    }
    return head + tail
}

/**
 * The name a path parameter of this name is generated under, for its navigation function and its argument: the camel
 * case name in which a character that is not a letter, a digit or `_` is `_`, left out at the start and the end, so
 * that `insight_id:` is `insightId` and `.format` is `format`. The path is matched and requested by the name as
 * declared, never by this one. A warning about the parameter says this name.
 */
fun String.toPathParameterName(): String = toCamelCase().identifierCharacters()

/** This name with `_` for every character that is not a letter, a digit or `_`, without those at its ends. */
fun String.identifierCharacters(): String =
    map { if (it.isLetterOrDigit() || it == '_') it else '_' }.joinToString("").trim('_').ifEmpty { this }

fun String.toPascalCase(): String =
    splitToWords().joinToString("") { word ->
        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }
