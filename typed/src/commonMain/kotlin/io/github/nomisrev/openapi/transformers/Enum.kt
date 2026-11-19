package io.github.nomisrev.openapi.transformers

import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.enumLikeValues
import io.github.nomisrev.openapi.parser.DocumentFormat
import io.github.nomisrev.openapi.parser.Schema
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.routes.SchemaContext
import io.github.nomisrev.openapi.registry.ResolvedSchema
import io.github.nomisrev.openapi.registry.description
import io.github.nomisrev.openapi.withoutEnumLikeValues
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * The Kotlin enum for the [enum] members of this schema, decided from the JSON type of each member (`1` is not `"1"`,
 * and the JSON `null` is not the string `"null"`).
 *
 * A JSON `null` member is no constant: it means the value may be `null`, so the enum is the enum of the other members
 * and is nullable, exactly as the same enum declared `nullable: true` without the `null` member.
 *
 * A schema without a `type` whose members are JSON primitives of different JSON types (`["a", 1]`) is an enum of the
 * JSON values themselves ([jsonPrimitiveEnum]), in a document read from JSON ([Registry.format]). In a document read
 * from YAML, or of an unknown format, it is free-form JSON with a warning: the YAML reading drops quoting, so `'1'`
 * would be the number 1.
 *
 * A schema whose members cannot all be constants of one Kotlin enum is generated as its underlying type, without the
 * `enum` restriction, and the registry records a warning naming the schema:
 * - `null` is its only member: it is the nullable underlying type,
 * - a member is an array or an object,
 * - the schema declares no `type` and its primitive members are of different JSON types, in a document not read from
 *   JSON.
 *
 * A member or `default` of another JSON type than the declared `type` is not valid, and fails with the schema and the
 * value.
 */
context(ctx: Registry.Scope)
suspend fun ResolvedSchema.toClosedEnum(context: SchemaContext, enum: List<JsonElement>): Model {
    require(enum.isNotEmpty()) { "Enum requires at least 1 possible value. $schema" }
    val hasNullMember = enum.any { it is JsonNull }
    val nestedNull = hasNullMember || schema.nullable == true
    val declared = schema.type
    val members = enum.filter { it !is JsonNull }

    // Until the YAML reading keeps quoting, `'1'` arrives as the number 1: an enum of the JSON values would refuse the
    // string `"1"` the server sends, so it is one only in a document read from JSON.
    val mixedPrimitives = declared == null && members.isNotEmpty() && members.none { it is JsonArray || it is JsonObject } &&
        members.mixedPrimitiveKinds()
    val format = ctx.registry().format
    val unrepresentable = when {
        members.isEmpty() -> "has `null` as its only member, which is no Kotlin enum constant"

        members.any { it is JsonArray || it is JsonObject } ->
            "has members that are arrays or objects, which a Kotlin enum cannot hold"

        mixedPrimitives && format != DocumentFormat.Json ->
            "has no `type` and members of different JSON types (${members.kinds()})"

        else -> null
    }
    if (unrepresentable != null) {
        val notJson = when {
            !mixedPrimitives -> ""
            format == DocumentFormat.Yaml -> " In a YAML document"
            else -> " The document is not known to be read from JSON, and in a YAML document"
        }.let { if (it.isEmpty()) it else "$it a quoted member such as '1' cannot be told from the number 1, so the " +
            "members are not generated as an enum; declare a `type`, or use a JSON document." }
        ctx.registry().warn(
            "Enum of ${name.describe()} $unrepresentable: it is not generated as a Kotlin enum" +
                (declared?.let { "; the declared type is used" } ?: "; its values are kept as JSON") +
                ". Members: ${enum.joinToString(", ")}." + notJson
        )
        val underlying = schema.withoutEnumLikeValues().copy(nullable = if (nestedNull) true else schema.nullable)
        // A component keeps its identity: it is declared as a component of the type its `enum` is dropped to is (a
        // value class), so every `$ref` to it refers to a declared class. An enum whose only member is `null` is the
        // exception: a `$ref` to it is resolved where it is used (see [SchemaTransformerEngine.transform]), so it
        // declares nothing.
        val resolved = if (this is ResolvedSchema.Reference && members.isNotEmpty()) {
            ResolvedSchema.Reference(reference, underlying)
        } else {
            ResolvedSchema.Value(name, underlying)
        }
        return ctx.registry().engine.transform(
            ctx, ctx.registry(), resolved, context, resolveReference = resolved is ResolvedSchema.Reference
        )
    }

    if (mixedPrimitives) {
        return jsonPrimitiveEnum(members, nestedNull, isNullable || hasNullMember)
    }

    val innerSchema = schema.withoutEnumLikeValues().copy(description = null, default = null, nullable = false)
    val inner = ResolvedSchema.Value(
        name,
        if (declared == null) innerSchema.copy(type = members.inferredType()) else innerSchema
    ).let { ctx.registry().engine.transform(ctx, ctx.registry(), it, context, false) }
    val enumValues = members.map { inner.toEnumValue(it, this) }
    val enumDefault = enumDefault(inner, nestedNull)
    return Model.Enum(name, inner, enumValues, enumDefault, description(), schema.title, isNullable || hasNullMember)
}

private fun List<JsonElement>.kinds(): String = map { it.kind() }.distinct().joinToString(", ")

/** Integers are numbers, so `[1, 1.5]` is one kind of member. */
private fun List<JsonElement>.mixedPrimitiveKinds(): Boolean =
    map { if (it.kind() == "integer") "number" else it.kind() }.distinct().size > 1

/**
 * The enum of an untyped schema whose [members] are JSON primitives of more than one JSON type (`["a", 1]`): no Kotlin
 * string or number enum can send them as what they are, so each value is the member as the JSON type it is (`"1"` is
 * a string, `1` an integer, `true` a boolean) and the inner model is a free-form JSON primitive
 * ([Model.Enum.isJsonPrimitiveEnum]). One number spelled twice (`1`, `1.0`) is one member, the first; the `default` is
 * the member of its JSON type and value, and a default that is no member is ignored with a warning.
 */
context(ctx: Registry.Scope)
private suspend fun ResolvedSchema.jsonPrimitiveEnum(members: List<JsonElement>, permitsNull: Boolean, isNullable: Boolean): Model {
    val values = members.map { (it as JsonPrimitive).toJsonEnumValue() }.distinctBy { it.memberKey() }
    val default = when (val defaultValue = schema.default) {
        null -> null
        JsonNull -> nullDefault(permitsNull)
        is JsonPrimitive -> {
            val key = defaultValue.toJsonEnumValue().memberKey()
            val member = values.firstOrNull { it.memberKey() == key }
            if (member == null) {
                ctx.registry().warn(
                    "Default value $defaultValue at ${name.describe()} is not a member of the enum " +
                        "${members.joinToString(", ", "[", "]")} and is ignored."
                )
            }
            member?.let { Model.Default.Value(it) }
        }
        is JsonArray if defaultValue.isEmpty() -> null
        else -> throw IllegalArgumentException(
            "Default value $defaultValue at ${name.describe()} is not supported for an enum: it must be one of the members."
        )
    }
    val inner = Model.FreeFormJson(description = null, constraint = null, isNullable = false, title = null, isPrimitive = true)
    return Model.Enum(name, inner, values, default, description(), schema.title, isNullable)
}

/** This JSON primitive as an enum value of its own JSON type: an integer that fits no `Long` is a `Double`. */
private fun JsonPrimitive.toJsonEnumValue(): Model.EnumValue = when (kind()) {
    "string" -> Model.EnumValue.String(content)
    "boolean" -> Model.EnumValue.Boolean(content == "true", content)
    "integer" -> Model.EnumValue.Long(content.toLong(), content)
    else -> Model.EnumValue.Double(content.toDouble(), content)
}

/** What tells two members apart: their JSON type and, for a number, its value whatever its spelling (`1` is `1.0`). */
private fun Model.EnumValue.memberKey(): String = when (this) {
    is Model.EnumValue.String -> "string:$value"
    is Model.EnumValue.Boolean -> "boolean:$value"
    is Model.EnumValue.Long -> "number:$value"
    is Model.EnumValue.Int -> "number:$value"
    is Model.EnumValue.Double ->
        if (value % 1.0 == 0.0 && value >= Long.MIN_VALUE.toDouble() && value < Long.MAX_VALUE.toDouble()) "number:${value.toLong()}"
        else "number:$value"
    is Model.EnumValue.Float -> "number:${value.toDouble()}"
    is Model.EnumValue.Null -> "null"
}

private fun JsonElement.kind(): String = when {
    this is JsonPrimitive && isString -> "string"
    this is JsonPrimitive && (content == "true" || content == "false") -> "boolean"
    this is JsonPrimitive && content.toLongOrNull() != null -> "integer"
    this is JsonPrimitive -> "number"
    else -> "structured"
}

/** The type of the members of an enum that declares none: they are all of one JSON type here. */
private fun List<JsonElement>.inferredType(): Schema.Type? = when {
    isEmpty() -> null
    all { it.kind() == "boolean" } -> Schema.Type.Basic.Boolean
    all { it.kind() == "integer" } -> Schema.Type.Basic.Integer
    all { it.kind() == "integer" || it.kind() == "number" } -> Schema.Type.Basic.Number
    else -> null
}

context(ctx: Registry.Scope)
private fun Model.toEnumValue(member: JsonElement, schema: ResolvedSchema): Model.EnumValue {
    if (member is JsonNull) return Model.EnumValue.Null(null)
    val primitive = member as JsonPrimitive
    val raw = primitive.content
    fun mismatch(label: String): Nothing =
        throw IllegalArgumentException("Enum value $member at ${schema.name.describe()} is not a $label.")

    // A string member that parses as the declared number or boolean is read as it, with a warning (`"7"` for 7).
    val literal = raw
    fun <A> coerced(label: String, parsed: A?): A {
        val value = parsed ?: mismatch(label)
        if (primitive.isString) {
            ctx.registry().warn(
                "Enum value $member at ${schema.name.describe()} is a string; read as the ${label.lowercase()} " +
                    "$value because the schema declares type ${label.lowercase()}."
            )
        }
        return value
    }
    return when (this) {
        is Model.Primitive.Boolean ->
            Model.EnumValue.Boolean(coerced("Boolean", literal.lowercase().toBooleanStrictOrNull()), raw)

        is Model.Primitive.Int -> Model.EnumValue.Int(coerced("Integer", literal.toIntOrNull()), raw)
        is Model.Primitive.Long -> Model.EnumValue.Long(coerced("Integer", literal.toLongOrNull()), raw)
        is Model.Primitive.Float -> Model.EnumValue.Float(coerced("Number", literal.toFloatOrNull()), raw)
        is Model.Primitive.Double -> Model.EnumValue.Double(coerced("Number", literal.toDoubleOrNull()), raw)
        // A schema that declares `type: string` takes the text of a number or a boolean member as it is: a YAML
        // document cannot tell `'1'` from `1`, and the member can only be sent as a string.
        else -> Model.EnumValue.String(raw)
    }
}

context(ctx: Registry.Scope)
private fun ResolvedSchema.enumDefault(inner: Model, permitsNull: Boolean): Model.Default<Model.EnumValue>? =
    when (val defaultValue = schema.default) {
        null -> null
        JsonNull -> nullDefault(permitsNull)
        is JsonPrimitive -> Model.Default.Value(inner.toEnumValue(defaultValue, this))
        // OpenAI sometimes has empty list for default where inapplicable sometimes
        is JsonArray if defaultValue.isEmpty() -> null
        else -> throw IllegalArgumentException(
            "Default value $defaultValue at ${name.describe()} is not supported for an enum: it must be one of the members."
        )
    }

/** The default of a schema generated as text, such as a union, where the JSON `null` is no default text. */
context(ctx: Registry.Scope)
fun ResolvedSchema.default(permitsNull: Boolean): Model.Default<String>? = when (val defaultValue = schema.default) {
    null -> null
    JsonNull -> nullDefault(permitsNull)
    is JsonPrimitive -> Model.Default.Value(defaultValue.content)
    is JsonArray if defaultValue.isEmpty() -> null
    is JsonArray if defaultValue.all { it is JsonPrimitive } ->
        throw IllegalArgumentException("Multiple default values not supported for ${name.describe()}.")
    else -> Model.Default.Value(defaultValue.toString())
}

/**
 * An explicit `default: null` is [Model.Default.Null] where the schema permits `null`. Where it does not, it is no
 * default (what the schema generates without the keyword), and the registry records a warning naming the location.
 */
context(ctx: Registry.Scope)
fun ResolvedSchema.nullDefault(permitsNull: Boolean): Model.Default.Null? {
    if (permitsNull) return Model.Default.Null
    ctx.registry().warn(
        "Default `null` at ${name.describe()} is ignored: the schema is not nullable, so it has no default."
    )
    return null
}
