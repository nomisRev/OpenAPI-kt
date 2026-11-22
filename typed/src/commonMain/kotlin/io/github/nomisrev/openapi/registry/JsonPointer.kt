package io.github.nomisrev.openapi.registry

import io.github.nomisrev.openapi.parser.AdditionalProperties
import io.github.nomisrev.openapi.parser.Callback
import io.github.nomisrev.openapi.parser.Components
import io.github.nomisrev.openapi.parser.Encoding
import io.github.nomisrev.openapi.parser.Header
import io.github.nomisrev.openapi.parser.MediaType
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.parser.Operation
import io.github.nomisrev.openapi.parser.Parameter
import io.github.nomisrev.openapi.parser.PathItem
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.parser.RequestBody
import io.github.nomisrev.openapi.parser.Response
import io.github.nomisrev.openapi.parser.Responses
import io.github.nomisrev.openapi.parser.Schema
import io.github.nomisrev.openapi.parser.StatusCodeOrRange
import io.ktor.http.URLDecodeException
import io.ktor.http.decodeURLPart

/**
 * The reference tokens of a local reference `#/a/b`: a JSON Pointer in its URI fragment representation (RFC 6901,
 * section 6), so each token is percent-decoded (`%7Bid%7D` is `{id}`) before `~1` is read as `/` and `~0` as `~`.
 * `null` for anything else: a reference into another document, or a fragment that is no pointer (`#name`).
 */
internal fun String.localPointerTokens(): List<String>? = when {
    this == "#" -> emptyList()
    !startsWith("#/") -> null
    else -> substring(2).split('/').map(String::decodePointerToken)
}

internal fun String.decodePointerToken(): String {
    val decoded = try {
        decodeURLPart()
    } catch (_: URLDecodeException) {
        this
    }
    return decoded.replace("~1", "/").replace("~0", "~")
}

/** These reference tokens as a local reference, for messages: `#/paths/~1users/get`. Not percent-encoded. */
internal fun List<String>.toLocalPointer(): String =
    joinToString(separator = "", prefix = "#") { "/" + it.replace("~", "~0").replace("/", "~1") }

/** What a pointer evaluates to in the document: [node] at its end, or the [token] that [found] at [at] does not have. */
internal sealed interface PointerTarget {
    class Found(val node: Any) : PointerTarget
    class Missing(val at: List<String>, val token: String, val found: Any) : PointerTarget
}

/**
 * Evaluates a pointer against the document as the parser read it: the model is walked, a step per keyword it keeps.
 * A `$ref` on the way is not followed: an object that is a reference has no other members.
 */
internal fun OpenAPI.at(tokens: List<String>): PointerTarget {
    var node: Any = this
    tokens.forEachIndexed { index, token ->
        node = node.member(token) ?: return PointerTarget.Missing(tokens.take(index), token, node)
    }
    return PointerTarget.Found(node)
}

/**
 * The value of a local reference that is expected to be [noun] (`a schema`): the object it points to, as [cast]
 * reads it, or the `$ref` that stands there. A pointer that does not resolve, or that points to another kind of
 * object, fails with [failure], naming the reference, every place it stands and what is there.
 */
internal fun <A : Any> OpenAPI.pointerTarget(
    ref: String,
    label: String,
    noun: String,
    failure: (String) -> Throwable,
    cast: (Any) -> A?,
): ReferenceOr<A> {
    fun fail(what: String): Nothing = throw failure(referenceFailure(ref, label, what))
    val tokens = ref.localPointerTokens() ?: fail("is not a JSON Pointer into this document.")
    return when (val target = at(tokens)) {
        is PointerTarget.Missing -> {
            val notRead = " (`definitions` and `\$defs` are not read yet)"
                .takeIf { target.found.unwrapped() is Schema && target.token in setOf("definitions", "\$defs") }.orEmpty()
            fail("does not resolve: ${target.at.toLocalPointer()} is ${target.found.pointerKind()} without '${target.token}'$notRead.")
        }

        is PointerTarget.Found -> when (val node = target.node) {
            is ReferenceOr.Reference -> node
            else -> cast(node.unwrapped())?.let { ReferenceOr.Value(it) }
                ?: fail("points to ${node.pointerKind()}, not $noun.")
        }
    }
}

/** `<label> reference <ref> at <where the $ref stands> <what>`, the message of every failure of a pointer. */
internal fun OpenAPI.referenceFailure(ref: String, label: String, what: String): String {
    val locations = locationsOf(ref)
    val at = when {
        locations.isEmpty() -> ""
        locations.size <= MaxLocations -> " at ${locations.joinToString()}"
        else -> " at ${locations.take(MaxLocations).joinToString()} and ${locations.size - MaxLocations} more"
    }
    return "$label reference $ref$at $what"
}

private const val MaxLocations = 3

/** Where a `$ref` with this value stands in the document, as local references. Only asked to report a failure. */
internal fun OpenAPI.locationsOf(ref: String): List<String> {
    val found = mutableListOf<String>()
    fun visit(node: Any?, path: List<String>) {
        when (node) {
            null -> Unit
            is ReferenceOr.Reference -> {
                if (node.ref == ref) found += path.toLocalPointer()
                visit(node.siblings, path)
            }

            is ReferenceOr.Value<*> -> visit(node.value, path)
            is Map<*, *> -> node.forEach { [key, value] -> visit(value, path + key.toString()) }
            is List<*> -> node.forEachIndexed { index, value -> visit(value, path + index.toString()) }
            else -> {
                if (node is PathItem && node.ref == ref) found += path.toLocalPointer()
                node.members().forEach { [key, value] -> visit(value, path + key) }
            }
        }
    }
    visit(this, emptyList())
    return found
}

private fun Any.unwrapped(): Any = if (this is ReferenceOr.Value<*>) (value ?: this) else this

private fun Any.member(token: String): Any? = when (val node = unwrapped()) {
    is ReferenceOr.Reference -> null
    is Map<*, *> -> node[token]
    is List<*> -> token.toIntOrNull()?.takeIf { it.toString() == token }?.let(node::getOrNull)
    else -> node.members()[token]
}

/** The members of an object of the document that hold something a reference can point to, by their keyword. */
private fun Any.members(): Map<String, Any?> = when (this) {
    is OpenAPI -> mapOf("paths" to paths.paths, "webhooks" to webhooks, "components" to components)
    is Components -> mapOf(
        "schemas" to schemas,
        "responses" to responses,
        "parameters" to parameters,
        "requestBodies" to requestBodies,
        "headers" to headers,
        "pathItems" to pathItems,
    )

    is PathItem -> mapOf(
        "get" to get, "put" to put, "post" to post, "delete" to delete, "options" to options, "head" to head,
        "patch" to patch, "trace" to trace, "parameters" to parameters,
    )

    is Operation -> mapOf(
        "parameters" to parameters,
        "requestBody" to requestBody,
        "responses" to responses,
        "callbacks" to callbacks,
    )

    is Responses -> responses.entries.associate { [status, response] -> status.token() to response } + ("default" to default)
    is Response -> mapOf("headers" to headers, "content" to content)
    is RequestBody -> mapOf("content" to content)
    is MediaType -> mapOf("schema" to schema, "itemSchema" to itemSchema, "encoding" to encoding)
    is Encoding -> mapOf("headers" to headers)
    is Parameter -> mapOf("schema" to schema, "content" to content)
    is Header -> mapOf("schema" to schema)
    is Callback -> value
    is Schema -> mapOf(
        "properties" to properties,
        "items" to items,
        "additionalProperties" to (additionalProperties as? AdditionalProperties.PSchema)?.value,
        "allOf" to allOf,
        "oneOf" to oneOf,
        "anyOf" to anyOf,
        "not" to not,
        "if" to `if`,
        "then" to then,
        "else" to `else`,
        "contentSchema" to contentSchema,
    )

    else -> emptyMap()
}

private fun StatusCodeOrRange.token(): String = when (this) {
    is StatusCodeOrRange.Code -> value.toString()
    is StatusCodeOrRange.Range -> value
}

/** What stands at the end of a pointer, for messages. */
private fun Any.pointerKind(): String = when (val node = unwrapped()) {
    is ReferenceOr.Reference -> "a reference to ${node.ref}"
    is Schema -> "a Schema Object"
    is Response -> "a Response Object"
    is Parameter -> "a Parameter Object"
    is RequestBody -> "a Request Body Object"
    is Header -> "a Header Object"
    is PathItem -> "a Path Item Object"
    is Operation -> "an Operation Object"
    is MediaType -> "a Media Type Object"
    is Responses -> "a Responses Object"
    is Encoding -> "an Encoding Object"
    is Callback -> "a Callback Object"
    is Components -> "the Components Object"
    is OpenAPI -> "the document"
    is Map<*, *> -> "a map"
    is List<*> -> "a list"
    else -> "a value"
}
