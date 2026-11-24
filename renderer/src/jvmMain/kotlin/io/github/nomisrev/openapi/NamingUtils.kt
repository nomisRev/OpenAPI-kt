package io.github.nomisrev.openapi

private val IdentifierRegex = Regex("^[A-Za-z_][A-Za-z0-9_]*$")
private val InvalidIdentifierCharsRegex = Regex("[^A-Za-z0-9_]+")
private val NegativeNumberRegex = Regex("^-\\d+(?:\\.\\d+)?$")
internal val JsIdentifierRegex = Regex("^[A-Za-z_$][A-Za-z0-9_$]*$")
private val InvalidJsIdentifierCharsRegex = Regex("[^A-Za-z0-9_$]+")

val KOTLIN_KEYWORDS: Set<String> = setOf(
    "as",
    "break",
    "class",
    "continue",
    "do",
    "else",
    "false",
    "for",
    "fun",
    "if",
    "in",
    "interface",
    "is",
    "null",
    "object",
    "package",
    "return",
    "super",
    "this",
    "throw",
    "true",
    "try",
    "typealias",
    "val",
    "var",
    "when",
    "while",
)

fun String.toParamName(): String {
    // Sign-prefixed names (+1, -1, +count, -offset) must be backtick-escaped to preserve the
    // sign distinction. The generic sanitization pipeline would collapse both "+1" and "-1" to
    // the same identifier ("_1"), causing duplicate property names.
    if (startsWith("+") || startsWith("-")) return "`$this`"
    val sanitized = toCamelCase()
        .replace(InvalidIdentifierCharsRegex, "_")
        .trim('_')
        .ifEmpty { "_" }
        .let { if (it.first().isDigit()) "_$it" else it }
    return if (sanitized.isValidParamName()) sanitized else "`$sanitized`"
}

/**
 * The name of the private `HttpClient` a generated path or root class holds. The state of these classes is named with a
 * leading underscore so that it is never the name of a navigation member or an argument, which come from the spec.
 * The client has two, which the state of a path parameter ([toStateName], one underscore and a camel case name, so a
 * path parameter `{client}` is `_client`) does not have.
 */
internal const val ClientStateName = "__client"

/** The name of the private field that holds this path parameter in a generated class: `_realm` for `realm`. */
internal fun String.toStateName(): String = "_" + toPathParamName()

/**
 * The name of the navigation function of this path parameter, and of its argument: the camel case name with the
 * sanitising of [toParamName], so that `insight_id:` is `insightId`. A character that is not a letter, a digit or `_`
 * is `_`, and is left out at the start and the end; the name is not escaped, KotlinPoet escapes a keyword. The path
 * is matched and requested by the name as declared, never by this one.
 */
internal fun String.toPathParamName(): String = toCamelCase().identifierCharacters()

/** The words the class of this path parameter is named from, as [toPathParamName]: `InsightId` for `insight_id:`. */
internal fun String.toPathParamClassWords(): String = toPascalCase().identifierCharacters()

private fun String.identifierCharacters(): String =
    map { if (it.isLetterOrDigit() || it == '_') it else '_' }.joinToString("").trim('_').ifEmpty { this }

fun String.unescapeBackticks(): String =
    if (startsWith("`") && endsWith("`") && length >= 2) substring(1, length - 1) else this

fun String.needsJsName(): Boolean {
    val candidate = unescapeBackticks()
    return candidate.firstOrNull()?.isDigit() == true || !JsIdentifierRegex.matches(candidate)
}

fun String.toJsNameValue(): String {
    val candidate = unescapeBackticks()
    val symbolic = candidate
        .replace("*", "star")
        .replace("/", "slash")
        .replace("+", "plus")
        .replace("-", "minus")
    val sanitized = symbolic.replace(InvalidJsIdentifierCharsRegex, "").ifEmpty { "unnamed" }
    return if (sanitized.firstOrNull()?.isDigit() == true) "_$sanitized" else sanitized
}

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

/** The name [toEnumValueName] has always given a value that has a letter or digit, which may not compile. */
internal fun legacyEnumValueName(rawValue: String): String =
    when (rawValue) {
        "*" -> "Star"
        "/" -> "Slash"
        else -> {
            val pascalCase = if (NegativeNumberRegex.matches(rawValue)) rawValue else rawValue.toPascalCase()
            val sanitized = pascalCase
                .let { if (it.startsWith("[")) it.drop(1) else it }
                .let { if (it.endsWith("]")) it.dropLast(1) else it }
            when {
                pascalCase.isValidClassname() -> pascalCase
                sanitized.isValidClassname() -> sanitized
                else -> "`$sanitized`"
            }
        }
    }

fun String.stringValue(): String = escapeKotlinString()

fun String.escapeKotlinString(): String = buildString {
    for (char in this@escapeKotlinString) {
        append(
            when (char) {
                '\\' -> "\\\\"
                '"' -> "\\\""
                '\n' -> "\\n"
                '\r' -> "\\r"
                '\t' -> "\\t"
                '\b' -> "\\b"
                '\u000C' -> "\\f"
                '$' -> "\\$"
                else -> char.toString()
            }
        )
    }
}

fun String.isValidClassname(): Boolean = matches(IdentifierRegex)

fun String.isValidParamName(): Boolean = matches(IdentifierRegex) && lowercase() !in KOTLIN_KEYWORDS

fun String.sanitize(): String {
    val sanitized = lowercase()
        .replace(InvalidIdentifierCharsRegex, "_")
        .trim('_')
        .ifEmpty { "_" }
        .let { if (it.first().isDigit()) "_$it" else it }
    return if (sanitized in KOTLIN_KEYWORDS) "${sanitized}_" else sanitized
}
