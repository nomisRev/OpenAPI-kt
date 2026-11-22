package io.github.nomisrev.openapi.registry

import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.parser.ReferenceOr

/**
 * Resolves a `ReferenceOr` of a [section] of `components` (`requestBodies`, `responses`, `parameters`, ...).
 * A local reference `#/components/<section>/<name>` resolves to that component, following components that are
 * themselves a `$ref` to another component of the same section (`Alias: {$ref: '#/components/<section>/X'}`).
 * Any other local reference is a JSON Pointer into [document] (`#/paths/~1users/get/parameters/0`,
 * [pointerTarget]): the object it points to is used as if it was written in place, when [cast] reads it as the kind
 * of object the section holds.
 * Cyclic aliases fail with a diagnostic naming the cycle, and references into other documents are not supported yet.
 */
internal fun <A : Any> ReferenceOr<A>.resolveComponent(
    section: String,
    components: Map<String, ReferenceOr<A>>,
    document: OpenAPI,
    cast: (Any) -> A?,
): A =
    when (this) {
        is ReferenceOr.Value -> value
        is ReferenceOr.Reference -> resolveComponent(ref, section, components, emptyList(), document, cast)
    }

@Suppress("LongParameterList")
private tailrec fun <A : Any> resolveComponent(
    ref: String,
    section: String,
    components: Map<String, ReferenceOr<A>>,
    visited: List<String>,
    document: OpenAPI,
    cast: (Any) -> A?,
): A {
    check(ref !in visited) { "Cyclic $section aliases: ${(visited + ref).joinToString(" -> ")}" }
    if (!ref.startsWith("#")) TODO("Remote $section reference $ref not supported yet.")
    val prefix = "#/components/$section/"
    val name = ref.removePrefix(prefix)
    val component = if (ref.startsWith(prefix)) components[name] else null
    val target = when {
        component != null -> component
        // A name that is no component, as before: only a pointer has further tokens, or a name that needs decoding.
        ref.startsWith(prefix) && '/' !in name && name.decodePointerToken() !in components ->
            error("Component $ref could not be found in ${components.keys}.")

        else -> {
            val [label, noun] = sectionKinds[section] ?: Pair("Component", "an object of `components.$section`")
            document.pointerTarget(ref, label, noun, ::IllegalArgumentException, cast)
        }
    }
    return when (target) {
        is ReferenceOr.Reference -> resolveComponent(target.ref, section, components, visited + ref, document, cast)
        is ReferenceOr.Value -> target.value
    }
}

/** What a reference of each section is called in a message, and what it has to point to. */
private val sectionKinds: Map<String, Pair<String, String>> = mapOf(
    "responses" to Pair("Response", "a response"),
    "parameters" to Pair("Parameter", "a parameter"),
    "requestBodies" to Pair("Request body", "a request body"),
    "pathItems" to Pair("Path item", "a path item"),
    "headers" to Pair("Header", "a header"),
)
