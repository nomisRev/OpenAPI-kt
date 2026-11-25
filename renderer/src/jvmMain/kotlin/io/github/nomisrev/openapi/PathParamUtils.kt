package io.github.nomisrev.openapi

import io.ktor.http.HttpMethod

/**
 * Simple name for the child interface/class for this [PathNode].
 * Parameter nodes get a "Path" postfix; literal nodes use the raw PascalCase name ([routeSegmentWords]), as the name
 * of a class of the client package when the node is the first step of a path ([topLevel], [toPathClassName]).
 */
internal fun PathSegment.routeSegmentSimpleName(topLevel: Boolean): String = routeSegmentWords().toPathClassName(topLevel)

/**
 * This name as the name of the class of a path node. The declaration of the class ([uniqueNames]) and every reference
 * to a type under it (`NamingContext.toClassName`) have the name from here, so that they are one name.
 *
 * The words of the segment `2010-04-01` start with a digit. As the first step of a path ([topLevel]) its class is a
 * class of the client package, `_20100401`: the name its member in the client always had (`api._20100401`), and no
 * name that needs back-ticks. Below another step the class is nested in the class of its parent, which has that
 * member, and a class cannot have a member and a nested class of one name: there the class keeps the words,
 * `` `20100401` ``, as it always did. Any other name is as it is.
 */
internal fun String.toPathClassName(topLevel: Boolean): String =
    if (topLevel && firstOrNull()?.isDigit() == true) "_$this" else this

/** The words of this segment in PascalCase, which start with a digit when the segment does: [routeSegmentSimpleName]. */
private fun PathSegment.routeSegmentWords(): String = when (this) {
    is PathSegment.Parameter -> name.toPathParamClassWords() + "Path"
    is PathSegment.OverloadedParameter -> name.toPathParamClassWords() + "Path"
    is PathSegment.FixedValue -> navigationName.pathNameSource().toPascalCase()
    is PathSegment.Literal -> navigationName.pathNameSource().toPascalCase()
    is PathSegment.Composite -> composite()
}

/** A [PathSegment.Composite] is expanded into one step per part ([toSteps]) before a node or a class is named. */
private fun PathSegment.Composite.composite(): Nothing =
    error("The composite segment '$name' is navigated one step per part, and is named by those")

/**
 * The name of a literal segment's navigation property, and of its class: `slash` for the empty segment of a trailing
 * slash (`/owners/`) or a double slash (`/a//b`), which is a node of its own only next to the same path without it
 * (`/owners`), as `api.owners.slash`.
 */
internal val PathSegment.Literal.navigationName: String
    get() = name.ifEmpty { "slash" }

/**
 * The name of the step of a value of an enum path parameter, and of its class: `empty` for the member `""`, as the
 * entry of `""` in an enum is `Empty`. The step requests the path with the empty segment (`c/`), as the document says.
 */
internal val PathSegment.FixedValue.navigationName: String
    get() = wireValue.ifEmpty { "empty" }

/** The name of the navigation property, or function, from a node's class to this segment's child class. */
private fun PathSegment.navigationMemberName(): String = when (this) {
    is PathSegment.Parameter -> name.toPathParamName()
    is PathSegment.OverloadedParameter -> name.toPathParamName()
    is PathSegment.FixedValue -> navigationName.pathNameSource().toParamName()
    is PathSegment.Literal -> navigationName.pathNameSource().toParamName()
    is PathSegment.Composite -> composite()
}

/**
 * The class of a child [PathNode] and its navigation member in the parent's class. [suffix] is set when it is renamed
 * with a number, [separator] when it is renamed with the text that joins it to its parent.
 */
internal data class PathNodeName(
    val simpleName: String,
    val memberName: String,
    val suffix: Int?,
    val separator: String? = null,
    /** Set when the node is one of several declarations of a parameter as different types, named by its type. */
    val typeWord: String? = null,
)

/**
 * The word a parameter node is named with next to a sibling that declares the same parameter as another type:
 * `String`, `Long`, `Uuid`, `IntList`. `null` for a type without a word of its own.
 */
private fun Model.pathTypeWord(): String? = when (this) {
    is Model.Primitive.String -> "String"
    is Model.Primitive.Int -> "Int"
    is Model.Primitive.Long -> "Long"
    is Model.Primitive.Float -> "Float"
    is Model.Primitive.Double -> "Double"
    is Model.Primitive.Boolean -> "Boolean"
    is Model.Uuid -> "Uuid"
    is Model.Date -> "Date"
    is Model.DateTime -> "DateTime"
    is Model.Collection -> inner.pathTypeWord()?.let { it + "List" }
    is Model.Reference -> (context.head as? NamingContext.Reference)?.name?.toPascalCase()
    else -> null
}

/**
 * The type words of the parameter nodes that are declarations of one parameter as different types, by index. Such
 * siblings keep one member name, as overloads of one navigation function, and their classes are named with the type.
 * A group is left out, and numbered like any other collision, when a type has no word, two have the same, or more
 * than one is a list (lists of different elements are one signature on the JVM).
 */
private fun List<PathNode>.typeWords(memberNames: List<String>): Map<Int, String> =
    indices.filter { this[it].segment is PathSegment.Parameter }
        .groupBy { memberNames[it].unescapeBackticks() to this[it].joinedBy }
        .values
        .filter { it.size > 1 }
        .flatMap { group ->
            val models = group.map { (this[it].segment as PathSegment.Parameter).model }
            val words = models.map { it.pathTypeWord() }
            val named = words.none { it == null } && words.distinct().size == words.size &&
                models.count { it is Model.Collection } <= 1
            if (named) group.zip(words.filterNotNull()) else emptyList()
        }
        .toMap()

private val SeparatorWords = mapOf(
    '.' to "dot", ':' to "colon", '-' to "dash", '_' to "underscore", ',' to "comma", ';' to "semicolon",
    '=' to "equals", '~' to "tilde", '@' to "at", '+' to "plus", '*' to "star", '#' to "hash", '!' to "bang",
    '$' to "dollar", '&' to "and", '|' to "pipe",
    // The rest of what a path segment can hold without a letter or digit, so that it can be spelled ([pathNameSource]).
    '\'' to "apostrophe", '(' to "openParen", ')' to "closeParen", '%' to "percent", '[' to "openBracket",
    ']' to "closeBracket", '{' to "openBrace", '}' to "closeBrace", '?' to "question", '<' to "less",
    '>' to "greater", '^' to "caret", '"' to "quote", '\\' to "backslash", '`' to "backtick",
    ' ' to "space",
)

/**
 * The text a literal segment is named from, for its class and its member, never for the request. A character that is
 * not a letter or a digit is a word break (`secret-scanning`, `a@b` is `a b`), so the name has no character that
 * needs back-ticks. A segment without any letter or digit (`-`, `*`, `...`) is spelled with the [SeparatorWords] of
 * its characters (`dash`, `star`, `dotDotDot`), and a character without a word by its code (`u20ac`).
 */
internal fun String.pathNameSource(): String {
    if (any(Char::isLetterOrDigit)) return map { if (it.isLetterOrDigit()) it else ' ' }.joinToString("")
    return map { SeparatorWords[it] ?: "u${it.code.toString(16)}" }
        .joinToString("") { it.replaceFirstChar(Char::uppercase) }
        .replaceFirstChar(Char::lowercase)
}

/**
 * `dot` for a step joined to the one before it by `.` (`{id}.json`), `colon` for `:`; the words of every character of
 * a longer text. `null` for a step after a slash, a step joined by nothing (`{a}{b}`), and text without a word.
 */
private fun PathNode.separatorWord(): String? {
    val text = joinedBy.removePrefix("/")
    if (joinedBy == "/" || text.isEmpty()) return null
    val words = text.map { SeparatorWords[it] ?: return null }
    return words.first() + words.drop(1).joinToString("") { it.replaceFirstChar(Char::uppercase) }
}

/**
 * The names of these sibling nodes, unique among them. Distinct segments can have one Kotlin name: `secret-scanning`
 * and `secret_scanning` (two nodes when they have an operation in common), `Users` and `users`, `a.b` and `a-b`,
 * `{accountId}` and `{account_id}`, or `slash` and the empty segment of a trailing slash. Class names are compared
 * ignoring case, since `Users.kt` and `USERS.kt` (and their `.class` files) are one file on a case-insensitive file
 * system.
 *
 * A step joined to its parent without a slash (`.json` of `{id}.json`) that has the name of a sibling, or of one of
 * the [operations] of its parent (`{index}.patch` next to `PATCH /pulls/{index}`, which is `patch`), is named with
 * its separator, whatever the order of the spec: next to `/hackathons/{id}/json`, which stays `json: Json`,
 * `/hackathons/{id}.json` is `dotJson: DotJson`, and `{name}:cancel` next to `{name}/cancel` is `colonCancel`.
 *
 * Parameter nodes that declare one parameter as different types (`{id}` a string for one operation and an integer for
 * another) keep one member name, as overloads of one navigation function, and each class is named with its type,
 * whatever the order of the spec: `id(id: String): IdStringPath` and `id(id: Long): IdLongPath`.
 *
 * Of what still collides, a node whose name the document writes keeps it before one whose name the generator gives
 * (`empty` for the member `""`, `slash` for an empty segment, [hasGeneratedName]): with `enum ["", "empty"]` the
 * member `empty` is `empty` and the member `""` is `empty2`. Among the others the node declared first keeps the
 * name, and a later one with a name already taken is
 * suffixed with the first number from 2 that is free, on both its class and member: `/secret-scanning` is
 * `secretScanning: SecretScanning` and `/secret_scanning` is `secretScanning2: SecretScanning2`. Every node that does
 * not collide keeps its name, so adding a colliding path to a spec renames only that path.
 *
 * [topLevel] is whether these nodes are the first steps of their paths, whose classes are not nested in another
 * ([toPathClassName]).
 */
internal fun List<PathNode>.uniqueNames(operations: Set<HttpMethod>, topLevel: Boolean): List<PathNodeName> {
    // The words of each segment: a name is made the name of a class ([toPathClassName]) when it is complete.
    val plain = map { node -> node.segment.routeSegmentWords() to node.segment.navigationMemberName() }
    // The operations of the parent are members of its class too: `patch` for `PATCH`, with the class `Patch`.
    val operationMembers = operations.mapTo(mutableSetOf()) { it.value.lowercase() }
    fun collides(index: Int): Boolean = plain[index].second.unescapeBackticks().lowercase() in operationMembers ||
        plain.indices.any { other ->
            other != index && (
                plain[other].first.equals(plain[index].first, ignoreCase = true) ||
                    plain[other].second.unescapeBackticks() == plain[index].second.unescapeBackticks()
                )
        }
    val separators = mapIndexed { index, node -> node.separatorWord()?.takeIf { collides(index) } }
    val separated = plain.mapIndexed { index, [simpleName, memberName] ->
        val word = separators[index] ?: return@mapIndexed simpleName to memberName
        val member = word + memberName.unescapeBackticks().replaceFirstChar(Char::uppercase)
        val escaped = if (memberName.startsWith("`") && !member.isValidParamName()) "`$member`" else member
        (word.replaceFirstChar(Char::uppercase) + simpleName) to escaped
    }
    val typeWords = typeWords(plain.map { it.second })
    val bases = separated.mapIndexed { index, [simpleName, memberName] ->
        val word = typeWords[index] ?: return@mapIndexed simpleName to memberName
        (simpleName.removeSuffix("Path") + word + "Path") to memberName
    }
    val takenClasses = bases.mapTo(mutableSetOf()) { it.first.lowercase() }
    val takenMembers = bases.mapTo(mutableSetOf()) { it.second.unescapeBackticks() }
    val seenClasses = mutableSetOf<String>()
    val seenMembers = mutableSetOf<String>()
    // A name the document wrote is never renamed by a name the generator gives: those are named after the others.
    val order = indices.sortedBy { this[it].segment.hasGeneratedName() }
    val names = arrayOfNulls<PathNodeName>(size)
    for (index in order) names[index] = bases[index].let { [simpleName, memberName] ->
        val separator = this[index].joinedBy.removePrefix("/").takeIf { separators[index] != null }
        val member = memberName.unescapeBackticks()
        val typeWord = typeWords[index]
        // Declarations of one parameter as different types are overloads of one member, so only their classes can collide.
        val memberTaken = !seenMembers.add(member) && typeWord == null
        val collides = !seenClasses.add(simpleName.lowercase()) or memberTaken
        if (!collides) {
            return@let PathNodeName(simpleName.toPathClassName(topLevel), memberName, suffix = null, separator = separator, typeWord = typeWord)
        }
        val suffix = generateSequence(2) { it + 1 }.first { n ->
            "$simpleName$n".lowercase() !in takenClasses && "$member$n" !in takenMembers
        }
        takenClasses += "$simpleName$suffix".lowercase()
        takenMembers += "$member$suffix"
        val suffixed = "$member$suffix"
        // A literal's property is escaped as [toParamName] escapes it, a parameter's function name is left to KotlinPoet.
        val escaped = if (memberName.startsWith("`") && !suffixed.isValidParamName()) "`$suffixed`" else suffixed
        PathNodeName("$simpleName$suffix".toPathClassName(topLevel), escaped, suffix, separator, typeWord)
    }
    return names.map(::requireNotNull)
}

/**
 * Whether the name of this segment is one the generator gives, because the document writes none: `empty` for the
 * member `""` of an enum path parameter, `slash` for the empty segment of a trailing slash ([navigationName]).
 */
internal fun PathSegment.hasGeneratedName(): Boolean = when (this) {
    is PathSegment.FixedValue -> wireValue.isEmpty()
    is PathSegment.Literal -> name.isEmpty()
    else -> false
}
