package io.github.nomisrev.openapi

/**
 * The Kotlin entry names of one enum, chosen for all of its values together ([enumEntryNames]). [nameOf] is the entry
 * of a wire value, and every place that names an entry (the declaration, `@SerialName`, the serializers, a default
 * value) asks this table, never [toEnumValueName] alone: two values of one enum can have one name there.
 */
internal class EnumEntryNames(
    private val byWireValue: Map<String, String>,
    val renames: List<EnumEntryRename>,
    /** The entries of an enum of JSON values by [jsonText], where `"1"` and `1` are two entries of one wire value. */
    private val byJsonText: Map<String, String> = emptyMap(),
) {
    /**
     * The entry of [wireValue]. Of an enum of JSON values ([isJsonPrimitiveEnum]) it is the first member of that
     * text, whatever its JSON type.
     *
     * A value the enum does not have has no entry, and no name is invented for it: the name of the value alone could
     * be no entry, or the entry of another value (`no` next to ` no`). A default that is no member is ignored with a
     * warning before it gets here (the typed layer for a schema, [hasUsableDefault] for a server variable), so this
     * fails for a caller that missed that.
     */
    fun nameOf(wireValue: String): String =
        byWireValue[wireValue] ?: error(
            "'$wireValue' is no value of the enum ${byWireValue.keys.joinToString(", ", "[", "]") { "'$it'" }}, so it " +
                "has no entry. This is a bug in the generator: a default that is no member is ignored before it is named."
        )

    /** The entry of the member [value]: of an enum of JSON values, the member of its JSON type. */
    fun nameOf(value: Model.EnumValue): String = byJsonText[value.jsonText()] ?: nameOf(value.wireValue())
}

/** A member as JSON: a string in quotes, a number or a boolean as declared. */
internal fun Model.EnumValue.jsonText(): String = when (this) {
    is Model.EnumValue.String -> kotlinx.serialization.json.JsonPrimitive(value).toString()
    else -> wireValue()
}

/** A value whose entry is not the name its own text gives it, because another value of the enum has that name. */
internal data class EnumEntryRename(
    val wireValue: String,
    val entryName: String,
    val plainName: String,
    val reason: EnumRenameReason,
) {
    val explanation: String
        get() = when (reason) {
            EnumRenameReason.SpelledSymbols ->
                "another value has the same Kotlin name ('${plainName.unescapeBackticks()}'), " +
                    "so the symbols of this value are spelled out."
            EnumRenameReason.Numbered ->
                "an earlier value has the same Kotlin name, so the first free number from 2 is appended."
            EnumRenameReason.StringOfJsonValue ->
                "a number or boolean member has the same Kotlin name, so the name of this string member ends in 'String'."
        }
}

internal enum class EnumRenameReason { SpelledSymbols, Numbered, StringOfJsonValue }

internal fun Model.Enum.entryNames(): EnumEntryNames =
    if (isJsonPrimitiveEnum) jsonValueEntryNames(values) else enumEntryNames(values.map { it.wireValue() })

/**
 * The entry names of an enum of JSON values ([isJsonPrimitiveEnum]), whose string `"1"` and number `1` are two members.
 * The string members are named together as the values of a string enum are, and so are the number and boolean members
 * ([enumEntryNames]); a string member whose name a number or boolean member has too keeps its name with `String`
 * appended (`"1"` is `` `1String` `` next to `1`, `"true"` is `TrueString` next to `true`), then the first free number
 * from 2 if that is taken as well (`"1String"` declared after `"1"` and `1` is `` `1String2` ``). Numbers and booleans
 * keep their names.
 */
private fun jsonValueEntryNames(values: List<Model.EnumValue>): EnumEntryNames {
    val [strings, others] = values.partition { it is Model.EnumValue.String }
    val otherNames = enumEntryNames(others.map { it.wireValue() })
    val stringNames = enumEntryNames(strings.map { it.wireValue() })
    val byJsonText = linkedMapOf<String, String>()
    others.forEach { byJsonText[it.jsonText()] = otherNames.nameOf(it.wireValue()) }
    val taken = byJsonText.values.mapTo(mutableSetOf()) { it.unescapeBackticks() }
    val stringRenames = mutableListOf<EnumEntryRename>()
    val otherPlain = taken.toSet()
    strings.forEach { value ->
        val name = stringNames.nameOf(value.wireValue()).unescapeBackticks()
        // A string member whose own name an earlier `String` name took (`"1String"` after `"1"`) is numbered too.
        val base = if (name in otherPlain) "${name}String" else name
        val final = if (base !in taken) base else generateSequence(2) { it + 1 }.map { "$base$it" }.first { it !in taken }
        taken += final
        val entryName = final.asEntryName()
        if (final != name) {
            val reason = if (name in otherPlain) EnumRenameReason.StringOfJsonValue else EnumRenameReason.Numbered
            stringRenames += EnumEntryRename(value.jsonText(), entryName, name.asEntryName(), reason)
        }
        byJsonText[value.jsonText()] = entryName
    }
    // A wire value that is the text of two members names the first declared one.
    val byWireValue = values.reversed().associate { it.wireValue() to byJsonText.getValue(it.jsonText()) }
    return EnumEntryNames(byWireValue, otherNames.renames + stringNames.renames + stringRenames, byJsonText)
}

/**
 * Names the values of one enum together, so that every value is an entry whatever the order of the values:
 *
 * 1. A value is named by [toEnumValueName]: the name it has always had when that compiles, else its words, where a
 *    character that cannot be in a name is a word break (`aws:kms` is `AwsKms`), and a value without a letter or digit
 *    is spelled out (`<=` is `LessThanOrEqual`, `""` is `Empty`, `" "` is `Blank`).
 * 2. Of values that get one name, those with symbols spell them (`-last_activity` is `MinusLastActivity` next to
 *    `last_activity`, `aws:kms` and `aws-kms` are `AwsColonKms` and `AwsMinusKms`); a value without symbols keeps its name.
 * 3. Of what still has one name, the first declared keeps it and each later value gets the first free number from 2.
 */
internal fun enumEntryNames(wireValues: List<String>): EnumEntryNames {
    val values = wireValues.distinct()
    val plain = values.map { it.toEnumEntryName() }
    val names = plain.toMutableList()
    val reasons = arrayOfNulls<EnumRenameReason>(values.size)

    for (group in values.indices.groupBy { plain[it] }.values.filter { it.size > 1 }) {
        for (index in group) {
            if (values[index].none(Char::isEnumSymbol)) continue
            val spelled = values[index].toSpelledEntryName()
            if (spelled != names[index]) {
                names[index] = spelled
                reasons[index] = EnumRenameReason.SpelledSymbols
            }
        }
    }

    val taken = names.mapTo(mutableSetOf()) { it }
    val seen = mutableSetOf<String>()
    for (index in values.indices) {
        if (seen.add(names[index])) continue
        val base = names[index]
        val numbered = generateSequence(2) { it + 1 }.map { "$base$it" }.first { it !in taken }
        names[index] = numbered
        reasons[index] = EnumRenameReason.Numbered
        taken += numbered
        seen += numbered
    }

    val finalNames = names.map { it.asEntryName() }
    val renames = values.indices.mapNotNull { index ->
        reasons[index]?.let { EnumEntryRename(values[index], finalNames[index], plain[index].asEntryName(), it) }
    }
    return EnumEntryNames(values.zip(finalNames).toMap(), renames)
}

/**
 * The name of a value of an enum alone: what it has always been when that compiles, else a name built from the words
 * of the value, and for a value without a letter or digit the spelled-out symbols. Never empty, never a name that
 * Kotlin rejects.
 */
fun toEnumValueName(rawValue: String): String = rawValue.toEnumEntryName().asEntryName()

private fun String.toEnumEntryName(): String {
    if (none(Char::isLetterOrDigit)) return toSymbolEntryName()
    val legacy = legacyEnumValueName(this)
    if (legacy.compilesAsEntryName()) return legacy.unescapeBackticks()
    return toEntryWords(spellSymbols = false).ifEmpty { toSymbolEntryName() }
}

private fun String.toSpelledEntryName(): String =
    toEntryWords(spellSymbols = true).ifEmpty { toEnumEntryName() }

/** A value without letter or digit: its symbols spelled out, `Empty` for no characters, `Blank` for only whitespace. */
private fun String.toSymbolEntryName(): String = when {
    isEmpty() -> "Empty"
    isBlank() -> "Blank"
    else -> toEntryWords(spellSymbols = true).ifEmpty { "Underscore" }
}

/** `name` as written in code: in backticks when it is not an identifier (a leading digit, for one). */
private fun String.asEntryName(): String = if (isValidClassname()) this else "`$this`"

/** The characters a name in backticks cannot have on the JVM, and whitespace, which the name would not survive. */
private const val IllegalInBackticks = ".;[]/<>:\\`"

private fun String.compilesAsEntryName(): Boolean {
    if (isValidClassname()) return true
    if (length < 3 || !startsWith("`") || !endsWith("`")) return false
    return substring(1, length - 1).none { it in IllegalInBackticks || it.isWhitespace() || it.isISOControl() }
}

/** A character that is not part of a word: it is a word break, and the symbols that tell two values apart. */
internal fun Char.isEnumSymbol(): Boolean = !isLetterOrDigit() && this != '_' && !isWhitespace()

/** What the symbols of an enum value are spelled as; longer symbols first. */
private val SpelledEntrySymbols = listOf(
    "<=" to "LessThanOrEqual",
    ">=" to "GreaterThanOrEqual",
    "!=" to "NotEquals",
    "<" to "LessThan",
    ">" to "GreaterThan",
    "=" to "Equals",
    "!" to "Exclamation",
    "+" to "Plus",
    "-" to "Minus",
    "." to "Dot",
    "*" to "Star",
    "/" to "Slash",
    "\\" to "Backslash",
    ":" to "Colon",
    ";" to "Semicolon",
    "," to "Comma",
    "@" to "At",
    "#" to "Hash",
    "$" to "Dollar",
    "%" to "Percent",
    "&" to "Ampersand",
    "(" to "OpenParen",
    ")" to "CloseParen",
    "[" to "OpenBracket",
    "]" to "CloseBracket",
    "{" to "OpenBrace",
    "}" to "CloseBrace",
    "|" to "Pipe",
    "?" to "Question",
    "'" to "Quote",
    "\"" to "DoubleQuote",
    "~" to "Tilde",
    "^" to "Caret",
    "`" to "Backtick",
)

/**
 * The words of this value in PascalCase: each run of letters and digits is a word, `_`, whitespace and (unless
 * [spellSymbols]) every other character separate the words. A symbol that is not in [SpelledEntrySymbols] is spelled
 * as `U` and its code point in four hex digits (`U20AC`).
 */
private fun String.toEntryWords(spellSymbols: Boolean): String = buildString {
    var index = 0
    while (index < this@toEntryWords.length) {
        val char = this@toEntryWords[index]
        when {
            char.isLetterOrDigit() -> {
                val end = (index until this@toEntryWords.length)
                    .firstOrNull { !this@toEntryWords[it].isLetterOrDigit() } ?: this@toEntryWords.length
                append(this@toEntryWords.substring(index, end).toPascalCase())
                index = end
            }

            char.isEnumSymbol() && spellSymbols -> {
                val symbol = SpelledEntrySymbols.firstOrNull { it.first.let { text -> this@toEntryWords.startsWith(text, index) } }
                if (symbol != null) {
                    append(symbol.second)
                    index += symbol.first.length
                } else {
                    append("U" + char.code.toString(16).uppercase().padStart(4, '0'))
                    index++
                }
            }

            else -> index++
        }
    }
}
