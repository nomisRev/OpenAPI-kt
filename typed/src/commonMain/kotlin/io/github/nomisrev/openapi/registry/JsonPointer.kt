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

/**
 * What a pointer evaluates to in the document: [Found.node] at its end, the [Missing.token] that [Missing.found] at
 * [Missing.at] does not have, or the reference [Cycle.ref] at [Cycle.at] that leads back to itself when it is
 * followed to find [Cycle.token].
 */
internal sealed interface PointerTarget {
    /**
     * [tokens] are the reference tokens of [node] where the document defines it: those of the pointer, in which the
     * way up to a `$ref` that was followed is replaced by the way to the target of that `$ref`. What is generated
     * for the node is found by them, so a type lives where the document defines it.
     */
    class Found(val node: Any, val tokens: List<String>) : PointerTarget
    class Missing(val at: List<String>, val token: String, val found: Any) : PointerTarget
    class Cycle(val at: List<String>, val token: String, val ref: String) : PointerTarget
}

/**
 * Evaluates a pointer against the document as the parser read it: the model is walked, a step per keyword it keeps.
 *
 * A JSON Pointer is evaluated against the document (RFC 6901), and a Reference Object stands for its target
 * (OAS 3.0.3, 4.7.23): when a step lands on a `$ref` and the pointer goes on, the walk continues in the target of
 * that `$ref`, also when that target is reached by a pointer with a `$ref` on its own way, or is a `$ref` again. The
 * object at the end of the pointer is not followed: a pointer to a `$ref` is that `$ref`. A `$ref` into another
 * document is not followed, and has no members.
 */
internal fun OpenAPI.at(tokens: List<String>): PointerTarget = at(tokens, emptySet())

/** [at], while the references [following] are being followed: one of them on the way again is a [PointerTarget.Cycle]. */
private fun OpenAPI.at(tokens: List<String>, following: Set<String>): PointerTarget {
    var node: Any = this
    var defined = emptyList<String>()
    tokens.forEachIndexed { index, token ->
        var followed = following
        while (true) {
            val reference = node.unwrapped() as? ReferenceOr.Reference ?: break
            val target = reference.ref.localPointerTokens() ?: break
            if (reference.ref in followed) return PointerTarget.Cycle(tokens.take(index), token, reference.ref)
            followed = followed + reference.ref
            when (val found = at(target, followed)) {
                is PointerTarget.Found -> {
                    node = found.node
                    defined = found.tokens
                }
                // The target of a reference of the document that does not resolve: reported where the pointer stands.
                is PointerTarget.Missing -> return PointerTarget.Missing(tokens.take(index), token, node)
                is PointerTarget.Cycle -> return found
            }
        }
        node = node.member(token) ?: return PointerTarget.Missing(tokens.take(index), token, node)
        defined = defined + token
    }
    return PointerTarget.Found(node, defined)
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
        is PointerTarget.Missing ->
            fail("does not resolve: ${target.at.toLocalPointer()} is ${target.found.pointerKind()} without '${target.token}'.")

        is PointerTarget.Cycle -> fail(
            "does not resolve: ${target.at.toLocalPointer()} is a reference to ${target.ref}, which is followed to " +
                "find '${target.token}' and leads back to itself."
        )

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
    forEachReference { value, path -> if (value == ref) found += path.toLocalPointer() }
    return found
}

/** Every `$ref` of the document that a pointer can lead to, with the reference tokens of where it stands. */
internal fun OpenAPI.forEachReference(block: (ref: String, path: List<String>) -> Unit) {
    fun visit(node: Any?, path: List<String>) {
        when (node) {
            null -> Unit
            is ReferenceOr.Reference -> {
                block(node.ref, path)
                visit(node.siblings, path)
            }

            is ReferenceOr.Value<*> -> visit(node.value, path)
            is Map<*, *> -> node.forEach { [key, value] -> visit(value, path + key.toString()) }
            is List<*> -> node.forEachIndexed { index, value -> visit(value, path + index.toString()) }
            else -> {
                if (node is PathItem) node.ref?.let { block(it, path) }
                node.members().forEach { [key, value] -> visit(value, path + key) }
            }
        }
    }
    visit(this, emptyList())
}

/**
 * The reference tokens of what a local reference leads to in the end, where the document defines it: a target that is
 * a `$ref` itself is followed, and so is a `$ref` on the way ([PointerTarget.Found.tokens]). `null` for a reference
 * that is no pointer into this document, that does not resolve, or that leads back to itself.
 */
internal fun OpenAPI.finalPointerTokens(ref: String): List<String>? {
    val visited = mutableSetOf<String>()
    var current = ref
    while (visited.add(current)) {
        val tokens = current.localPointerTokens() ?: return null
        val found = at(tokens) as? PointerTarget.Found ?: return null
        current = (found.node as? ReferenceOr.Reference)?.ref ?: return found.tokens
    }
    return null
}

private const val DefsKeyword = "\$defs"

/** Whether these reference tokens lead to a schema under `definitions` or `$defs`, or into one. */
internal fun List<String>.isInDefinition(): Boolean = "definitions" in this || DefsKeyword in this

/**
 * A schema under `definitions` or `$defs` that a `$ref` leads to or into: the schema that [holder]s it, its [key] and
 * the definition itself.
 */
internal class ReferencedDefinition(val holder: Schema, val key: String, val schema: ReferenceOr<Schema>)

/**
 * The definitions of the document that a `$ref` leads to or into, each once: in the order of `definitions` before
 * `$defs`, and of their keys as they are written. A definition no reference leads to is not one of them.
 */
internal fun OpenAPI.referencedDefinitions(): List<ReferencedDefinition> {
    val found = mutableListOf<ReferencedDefinition>()
    forEachReference { ref, _ ->
        val tokens = finalPointerTokens(ref)?.takeIf { it.isInDefinition() } ?: return@forEachReference
        tokens.forEachIndexed { index, token ->
            if ((token != "definitions" && token != DefsKeyword) || index + 1 >= tokens.size) return@forEachIndexed
            // `properties/definitions` is a property with that name: what holds it is a map, not a schema.
            val holder = (at(tokens.take(index)) as? PointerTarget.Found)?.node?.unwrapped() as? Schema ?: return@forEachIndexed
            val definitions = if (token == DefsKeyword) holder.defs else holder.definitions
            val definition = definitions?.get(tokens[index + 1]) ?: return@forEachIndexed
            if (found.none { it.schema === definition }) found += ReferencedDefinition(holder, tokens[index + 1], definition)
        }
    }
    fun Schema.order(definition: ReferencedDefinition): Int {
        val all = definitions.orEmpty().values + defs.orEmpty().values
        return all.indexOfFirst { it === definition.schema }
    }
    return found.sortedBy { it.holder.order(it) }
}

/** The number of tokens of a pointer to the schema of a response: [isInResponseBody]. */
internal const val ResponseBodyPointerSize = 8

/**
 * Whether these reference tokens lead to the schema of a response of an operation of `paths`, or into it:
 * `paths`, the path, the method, `responses`, the status, `content`, the media type, `schema`.
 */
@Suppress("MagicNumber")
internal fun List<String>.isInResponseBody(): Boolean =
    size >= ResponseBodyPointerSize && this[0] == "paths" && this[2] in OperationKeys && this[3] == "responses" &&
        this[5] == "content" && this[7] == "schema"

/** The number of tokens of a pointer to the schema of a request body: [isInRequestBody]. */
internal const val RequestBodyPointerSize = 7

/**
 * Whether these reference tokens lead to the schema of the request body of an operation of `paths`, or into it:
 * `paths`, the path, the method, `requestBody`, `content`, the media type, `schema`.
 */
@Suppress("MagicNumber")
internal fun List<String>.isInRequestBody(): Boolean =
    size >= RequestBodyPointerSize && this[0] == "paths" && this[2] in OperationKeys && this[3] == "requestBody" &&
        this[4] == "content" && this[6] == "schema"

/** The number of tokens of a pointer to the schema of a parameter of an operation: [isInParameter]. */
internal const val ParameterSchemaPointerSize = 6

/**
 * Whether these reference tokens lead to the schema of a parameter of an operation of `paths`, or into it: `paths`,
 * the path, the method, `parameters`, the index, `schema`. A parameter of a path item is none: every operation of the
 * path item declares it.
 */
@Suppress("MagicNumber")
internal fun List<String>.isInParameter(): Boolean =
    size >= ParameterSchemaPointerSize && this[0] == "paths" && this[2] in OperationKeys && this[3] == "parameters" &&
        this[5] == "schema"

private val OperationKeys = setOf("get", "put", "post", "delete", "options", "head", "patch", "trace")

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
        "definitions" to definitions,
        DefsKeyword to defs,
    )

    else -> emptyMap()
}

/** The key of a response in the Responses Object, as a reference token: `200`, `4XX`. */
internal fun StatusCodeOrRange.token(): String = when (this) {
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
