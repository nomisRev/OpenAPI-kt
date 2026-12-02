package io.github.nomisrev.openapi

import io.github.nomisrev.openapi.parser.Schema
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToLong
import kotlinx.serialization.Serializable

@Serializable
sealed interface Constraints {
    @Serializable
    data class Number(
        val minimum: Bound?,
        val maximum: Bound?,
        val multipleOf: Double?,
    ) : Constraints {
        @Serializable
        data class Bound(
            val value: Double,
            val exclusive: Boolean,
        )

        companion object {
            operator fun invoke(schema: Schema): Number? {
                val minimum = schema.effectiveMinimum()
                val maximum = schema.effectiveMaximum()
                val hasValidation = minimum != null || maximum != null || schema.multipleOf != null

                return if (hasValidation)
                    Number(
                        minimum,
                        maximum,
                        schema.multipleOf,
                    )
                else null
            }
        }
    }

    @Serializable
    data class Text(val minLength: Int?, val maxLength: Int?, val pattern: String?) : Constraints {
        companion object {
            operator fun invoke(schema: Schema): Text? =
                if (schema.maxLength != null || schema.minLength != null || schema.pattern != null)
                    Text(schema.minLength ?: 0, schema.maxLength, schema.pattern)
                else null
        }

        override fun toString(): String = buildString {
            if (minLength != null) append("minLength: $minLength, ")
            if (maxLength != null) append("maxLength: $maxLength, ")
            if (pattern != null) append("pattern: $pattern, ")
        }
    }

    @Serializable
    data class Collection(val minItems: Int?, val maxItems: Int?, val uniqueItems: Boolean?) :
        Constraints {
        companion object {
            operator fun invoke(schema: Schema): Collection? =
                if (schema.minItems != null || schema.maxItems != null || schema.uniqueItems == true)
                    Collection(
                        minItems = schema.minItems,
                        maxItems = schema.maxItems,
                        uniqueItems = schema.uniqueItems,
                    )
                else null
        }
    }

    // TODO `not` is not supported yet
    // TODO `anyOf` is not supported yet
    // TODO `oneOf` is not supported yet
    // TODO additionalProperties.PSchema is not supported yet
    /**
     * minProperties and maxProperties let you restrict the number of properties allowed in an object.
     * This can be useful when using additionalProperties, or free-form objects.
     */
    @Serializable
    data class Object(
        val minProperties: Int?,
        val maxProperties: Int?
    ) : Constraints {
        companion object {
            operator fun invoke(schema: Schema): Object? =
                if (schema.minProperties != null || schema.maxProperties != null)
                    Object(schema.minProperties, schema.maxProperties)
                else null
        }
    }
}

internal fun Schema.effectiveMinimum(): Constraints.Number.Bound? {
    val inclusive = minimum?.let { Constraints.Number.Bound(it, exclusive = false) }
    val exclusive = when (val exclusive = exclusiveMinimum) {
        is Schema.ExclusiveLimit.BooleanValue ->
            if (exclusive.value) minimum?.let { Constraints.Number.Bound(it, exclusive = true) } else null

        is Schema.ExclusiveLimit.NumberValue -> Constraints.Number.Bound(exclusive.value, exclusive = true)
        null -> null
    }
    return mergeMinimumBound(inclusive, exclusive)
}

internal fun Schema.effectiveMaximum(): Constraints.Number.Bound? {
    val inclusive = maximum?.let { Constraints.Number.Bound(it, exclusive = false) }
    val exclusive = when (val exclusive = exclusiveMaximum) {
        is Schema.ExclusiveLimit.BooleanValue ->
            if (exclusive.value) maximum?.let { Constraints.Number.Bound(it, exclusive = true) } else null

        is Schema.ExclusiveLimit.NumberValue -> Constraints.Number.Bound(exclusive.value, exclusive = true)
        null -> null
    }
    return mergeMaximumBound(inclusive, exclusive)
}

internal fun mergeMinimumBound(
    a: Constraints.Number.Bound?,
    b: Constraints.Number.Bound?,
): Constraints.Number.Bound? = when {
    a == null -> b
    b == null -> a
    a.value > b.value -> a
    b.value > a.value -> b
    else -> Constraints.Number.Bound(a.value, exclusive = a.exclusive || b.exclusive)
}

internal fun mergeMaximumBound(
    a: Constraints.Number.Bound?,
    b: Constraints.Number.Bound?,
): Constraints.Number.Bound? = when {
    a == null -> b
    b == null -> a
    a.value < b.value -> a
    b.value < a.value -> b
    else -> Constraints.Number.Bound(a.value, exclusive = a.exclusive || b.exclusive)
}

/**
 * The `multipleOf` of a number that is a multiple of both [a] and [b]: their least common multiple, `6` for `2` and
 * `3`, `1.5` for `0.5` and `0.75`. A `multipleOf` that is not above zero is not valid and constrains nothing next to
 * a valid one.
 */
internal fun mergeMultipleOf(a: Double?, b: Double?): Double? {
    val first = a?.takeIf { it > 0 }
    val second = b?.takeIf { it > 0 }
    if (first == null || second == null) return first ?: second ?: a ?: b
    // Decimals are scaled to whole numbers by a power of ten, which has the least common multiple the integers have.
    var scale = 1.0
    repeat(MULTIPLE_OF_DECIMALS + 1) {
        val x = first * scale
        val y = second * scale
        if (x.isWhole() && y.isWhole()) {
            val whole = leastCommonMultiple(x.roundToLong(), y.roundToLong())
            if (whole != null) return whole / scale
        }
        scale *= 10
    }
    // No common multiple that a Double holds: the larger one is at least a multiple of itself.
    return maxOf(first, second)
}

private const val MULTIPLE_OF_DECIMALS = 9
private const val WHOLE_LIMIT = 1e15

private fun Double.isWhole(): Boolean = this < WHOLE_LIMIT && abs(this - round(this)) <= 1e-9 * maxOf(1.0, this)

private fun leastCommonMultiple(a: Long, b: Long): Long? {
    var x = a
    var y = b
    while (y != 0L) x = y.also { y = x % y }
    val multiple = (a / x).toDouble() * b
    return if (multiple < WHOLE_LIMIT) a / x * b else null
}

/**
 * The `pattern` of a string that matches both [a] and [b]. A `pattern` is found anywhere in the string, so the merged
 * one looks ahead from the start for each of them: `^(?=[\s\S]*?(?:foo))(?=[\s\S]*?(?:bar))` finds `foo` and
 * `bar` in any order. A pattern that refers back to its groups by number goes first, where they keep their numbers;
 * two such patterns cannot both keep them.
 */
internal fun mergePattern(a: String?, b: String?): String? = when {
    a == null || a == b -> b
    b == null -> a
    else -> {
        val [first, second] = if (b.hasBackreference() && !a.hasBackreference()) b to a else a to b
        val conjunction =
            if (first.startsWith("^$PATTERN_LOOKAHEAD") && first.endsWith("))")) first else "^${first.lookahead()}"
        conjunction + second.lookahead()
    }
}

private const val PATTERN_LOOKAHEAD = "(?=[\\s\\S]*?(?:"

private fun String.lookahead(): String = "$PATTERN_LOOKAHEAD$this))"

private fun String.hasBackreference(): Boolean = Regex("""\\[1-9]|\\k<""").containsMatchIn(this)

