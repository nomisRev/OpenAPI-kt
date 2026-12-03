package io.github.nomisrev.openapi.registry

import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.PathSegment
import io.github.nomisrev.openapi.parsePathSegments
import io.github.nomisrev.openapi.routes.SchemaContext
import io.github.nomisrev.openapi.routes.operationSegments
import io.github.nomisrev.openapi.parser.AdditionalProperties
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.parser.Parameter
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.parser.Schema
import io.github.nomisrev.openapi.pipeline.SchemaTransformerEngine
import io.github.nomisrev.openapi.transformers.describe
import io.github.nomisrev.openapi.transformers.isTopLevel
import io.github.nomisrev.openapi.transformers.merge
import io.ktor.client.HttpClient
import io.ktor.http.HttpMethod
import kotlinx.coroutines.yield

inline fun <A> registry(
    openAPI: OpenAPI,
    engine: SchemaTransformerEngine = SchemaTransformerEngine.default(),
    block: context(Registry) () -> A
): A = Registry(openAPI, engine).use { block(it) }

/**
 * The extensions that name a subtype's discriminator tag by default ([Registry.discriminatorValueExtensions]): AutoRest's
 * `x-ms-discriminator-value`. The one place of the default: it is meant to become empty, with the documents that use
 * the extension (the corpus census) passing it explicitly.
 */
val DefaultDiscriminatorValueExtensions: List<String> = listOf("x-ms-discriminator-value")

class Registry(
    val openAPI: OpenAPI,
    val engine: SchemaTransformerEngine = SchemaTransformerEngine.default(),
    /**
     * The names of the extensions that hold a subtype's discriminator tag, in order of preference: the first one the
     * subtype carries confirms its tag in a base without a mapping (windows.net:graphrbac's `ADGroup` has
     * `x-ms-discriminator-value: Group`). Empty, no extension is read.
     */
    val discriminatorValueExtensions: List<String> = DefaultDiscriminatorValueExtensions,
) : AutoCloseable {
    private val client: HttpClient = HttpClient()
    private val cache: MutableSet<NamingContext.Reference> = mutableSetOf()

    fun names(): Set<NamingContext.Reference> = cache.toSet()

    /** The warnings in the order they are recorded, each with its category, or `null` for one without. */
    private val warnings: MutableMap<String, String?> = linkedMapOf()

    /**
     * Records a warning about a schema that is generated differently from how it is declared. Repeats are kept once,
     * with the category of the first. [category] groups warnings of one kind (the census counts them by it), such as
     * [io.github.nomisrev.openapi.AmbiguousUnionCategory]; most warnings have none.
     */
    fun warn(message: String, category: String? = null) {
        if (message !in warnings) warnings[message] = category
    }

    fun warnings(): List<String> = warnings.keys.toList()

    /**
     * For each path whose parameters without a letter or digit are generated under a name of their own
     * (`/files/{path0}` for `/files/{...}`), the name the document gives each such parameter, by the generated one:
     * a segment of the path knows it ([io.github.nomisrev.openapi.PathSegment.declared]), for the messages.
     */
    val declaredPathParameterNames: MutableMap<String, Map<String, String>> = mutableMapOf()

    /** The category of each warning that has one, by its message. */
    fun warningCategories(): Map<String, String> =
        warnings.entries.mapNotNull { [message, category] -> category?.let { message to it } }.toMap()

    /** The pairs of `$ref`s being intersected, so the intersection of two recursive schemas fails instead of looping. */
    internal val intersecting: MutableSet<Set<String>> = mutableSetOf()

    /** Whether a component extends the component `$ref` through `allOf`, by `$ref`: asked for every `allOf` walk. */
    internal val hasSubtypes: MutableMap<String, Boolean> = mutableMapOf()

    @Suppress("RedundantSuspendModifier")
    private suspend fun remoteSchema(url: String): Schema =
        TODO("Remote schemas $url not supported yet.")

    override fun close() = client.close()
    
    fun scope(): Scope = ScopeImpl(null, emptySet())

    /**
     * The names of the component schemas that are context-specific: they, or anything they contain, are `readOnly` or
     * `writeOnly`, following `$ref`s, so they have a request and a response shape. Computed once, from the components
     * alone: the answer for a schema depends on that schema only, never on where it is used, so that a
     * use and the definition of one schema agree on its name. Cycles need no special care.
     *
     * A discriminated base is generated with its cases, so it contains them: the schemas its mapping selects, and those
     * that extend it through `allOf` (the implicit mapping), also through an intermediate parent. A plain `allOf`
     * parent does not contain its children. Finding the schemas under a discriminated base takes a pass per level of
     * inheritance.
     */
    private val contextSpecificComponents: Set<String> by lazy {
        val prefix = "#/components/schemas/"
        val schemas = openAPI.components.schemas
        val direct = mutableSetOf<String>()
        val usedBy = mutableMapOf<String, MutableList<String>>()
        fun use(used: String, by: String) {
            usedBy.getOrPut(used) { mutableListOf() } += by
        }
        val parents = schemas.mapValues { [_, declared] ->
            (declared as? ReferenceOr.Value<Schema>)?.value?.allOf.orEmpty()
                .filterIsInstance<ReferenceOr.Reference>().map { it.ref }
                .filter { it.startsWith(prefix) }.map { it.schemaName() }
        }
        val discriminated = schemas.filterValues { (it as? ReferenceOr.Value<Schema>)?.value?.discriminator != null }
            .keys.toMutableSet()
        do {
            val extending = parents.filter { [name, of] -> name !in discriminated && of.any { it in discriminated } }.keys
            discriminated += extending
        } while (extending.isNotEmpty())
        schemas.forEach { [name, declared] ->
            val scan = ContextScan().apply { scan(declared) }
            if (scan.direct) direct += name
            // A pointer into a component (`#/components/schemas/User/properties/address`) uses a type of that component.
            scan.refs.forEach { ref -> (componentSchemaNameOrNull(ref) ?: pointerRootOrNull(ref))?.let { use(it, name) } }
            (declared as? ReferenceOr.Value<Schema>)?.value?.discriminator?.mapping?.values
                ?.filter { it.startsWith(prefix) }?.forEach { use(it.schemaName(), name) }
            parents.getValue(name).filter { it in discriminated }.forEach { parent -> use(name, parent) }
        }
        val result = direct.toMutableSet()
        val pending = ArrayDeque(direct)
        while (pending.isNotEmpty()) {
            usedBy[pending.removeLast()]?.forEach { if (result.add(it)) pending.addLast(it) }
        }
        result
    }

    /** What a schema says about its context without following `$ref`s: its own flags, and the components it refers to. */
    private class ContextScan {
        var direct = false
        val refs = mutableSetOf<String>()

        fun scan(refOrSchema: ReferenceOr<Schema>?) {
            when (refOrSchema) {
                null -> Unit
                // Only an annotation on the reference itself counts here; what it refers to is followed through [refs].
                is ReferenceOr.Reference -> {
                    if (refOrSchema.readOnly == true || refOrSchema.writeOnly == true) direct = true
                    if (refOrSchema.ref != "#") refs += refOrSchema.ref
                    refOrSchema.siblings?.let(::scan)
                }
                is ReferenceOr.Value<Schema> -> scan(refOrSchema.value)
            }
        }

        fun scan(schema: Schema) {
            if (schema.readOnly == true || schema.writeOnly == true) direct = true
            schema.allOf?.forEach(::scan)
            schema.oneOf?.forEach(::scan)
            schema.anyOf?.forEach(::scan)
            schema.properties?.values?.forEach(::scan)
            scan(schema.items)
            (schema.additionalProperties as? AdditionalProperties.PSchema)?.let { scan(it.value) }
        }
    }

    /** The name of the component schema [name] as used in [context]: that context when it has two shapes, else none. */
    fun componentReference(name: String, context: SchemaContext): NamingContext.Reference =
        NamingContext.Reference(name, if (name in contextSpecificComponents) context else SchemaContext.Null)

    private fun isContextSpecific(ref: String, peeked: Schema): Boolean =
        if (ref.startsWith("#/components/schemas/")) ref.schemaName() in contextSpecificComponents
        else peeked.isContextSpecific()

    private fun Schema.isContextSpecific(): Boolean {
        val scan = ContextScan().apply { scan(this@isContextSpecific) }
        return scan.direct || scan.refs.any { it.startsWith("#/components/schemas/") && it.schemaName() in contextSpecificComponents }
    }

    /**
     * The name of the component schema that [ref] is a plain reference to (`#/components/schemas/<name>`), or `null`
     * when it is any other reference: a JSON Pointer to something else in the document, which has no name
     * (`#/components/schemas/User/properties/id`, `#/paths/~1users/get/parameters/0/schema`). A name that is no
     * component is still a plain reference, to a component that is missing.
     */
    internal fun componentSchemaNameOrNull(ref: String): String? {
        if (!ref.startsWith(SchemasPrefix)) return null
        val name = ref.schemaName()
        val schemas = openAPI.components.schemas
        return name.takeIf { it in schemas || ('/' !in it && it.decodePointerToken() !in schemas) }
    }

    /** The component schema a pointer leads into: `User` for `#/components/schemas/User/properties/id`. */
    internal fun pointerRootOrNull(ref: String): String? {
        val written = ref.localPointerTokens() ?: return null
        // Where the document defines the target: a `$ref` on the way of the pointer leads into another component.
        val tokens = (openAPI.at(written) as? PointerTarget.Found)?.tokens ?: written
        return tokens.getOrNull(2)?.takeIf { tokens[0] == "components" && tokens[1] == "schemas" }
    }

    /** The schema, or the `$ref`, that a local reference points to: a component, or anything a JSON Pointer reaches. */
    private fun schemaAt(ref: String): ReferenceOr<Schema> {
        val name = componentSchemaNameOrNull(ref)
            ?: return openAPI.pointerTarget(ref, "Schema", "a schema", ::IllegalStateException) { it as? Schema }
        return openAPI.components.schemas[name] ?: error("Schema $name not found in ${openAPI.components.schemas.keys}.")
    }

    /**
     * The names the inline schemas of a component schema are modelled under, by the component as it is named in a
     * context: found by modelling the component once and recording every inline schema it resolves
     * ([ScopeImpl.recorder]). The target of a pointer into the component is looked up in it by identity, so a use of
     * it has the name, and with it the type, the component declares for it.
     */
    private val declaredNames: MutableMap<NamingContext.Reference, List<Pair<Schema, NamingContext>>> = mutableMapOf()

    private suspend fun declaredNames(component: String, context: SchemaContext): List<Pair<Schema, NamingContext>> {
        val reference = componentReference(component, context)
        declaredNames[reference]?.let { return it }
        val recorded = mutableListOf<Pair<Schema, NamingContext>>()
        val scope = ScopeImpl(null, emptySet(), recorder = recorded, discovering = true)
        @Suppress("RETURN_VALUE_NOT_USED")
        with(scope) {
            ReferenceOr.schema(component).resolve(NamingContext(reference, emptyList()), reference.context) { inner, resolved ->
                engine.transform(inner, this@Registry, resolved, reference.context, true)
            }
        }
        declaredNames[reference] = recorded
        return recorded
    }

    private val referencedDefinitions: List<ReferencedDefinition> by lazy { openAPI.referencedDefinitions() }

    /**
     * The schemas under `definitions` and `$defs` of [holder], a schema of the document, that a `$ref` leads to or
     * into, by their key: the definitions the type of [holder] declares ([withDefinitions]). A definition without a
     * reference generates nothing.
     */
    internal fun referencedDefinitions(holder: Schema): List<Pair<String, ReferenceOr<Schema>>> =
        referencedDefinitions.filter { it.holder === holder }.map { it.key to it.schema }

    /**
     * The schemas of the responses of the operations of `paths` that a `$ref` leads into, by the reference tokens of
     * the schema ([isInResponseBody]), and whether a reference points to that schema itself rather than to a schema
     * inside it. Read from every `$ref` of the document once: an operation names such a body after its status
     * ([responseBodyName]) before the references to it are resolved, and a use and the body agree on that name.
     */
    private val pointedResponseBodies: Map<List<String>, Boolean> by lazy {
        val bodies = mutableMapOf<List<String>, Boolean>()
        openAPI.forEachReference { ref, _ ->
            val tokens = openAPI.finalPointerTokens(ref)?.takeIf { it.isInResponseBody() } ?: return@forEachReference
            val body = tokens.take(ResponseBodyPointerSize)
            bodies[body] = bodies[body] == true || tokens.size == ResponseBodyPointerSize
        }
        bodies
    }

    /**
     * What the body of the response [status] (`200`, `4XX`, `default`) with the media type [mediaType] of the
     * operation [method] of [path] is named in that operation: [NamingContext.Response], as every body is, unless a
     * `$ref` that is a JSON Pointer leads into it. Then it is a [NamingContext.ResponseBody], which says which body it
     * is, so that a use of it, or of a type it declares, names one type ([responseBodyUses]).
     *
     * A body whose [schema] is itself such a `$ref` into the body of a response is a use of that body, and is named
     * by a [NamingContext.ResponseBody] too: the responses of one operation that each refer to another body are then
     * each the use of one.
     */
    fun responseBodyName(
        path: String,
        method: HttpMethod,
        status: String,
        mediaType: String,
        schema: ReferenceOr<Schema>? = null,
    ): NamingContext.Nested {
        val body = listOf("paths", path, method.value.lowercase(), "responses", status, "content", mediaType, "schema")
        val isTarget = pointedResponseBodies[body]
        if (isTarget != null) return NamingContext.ResponseBody(status, mediaType, isTarget)
        val refersToBody = schema is ReferenceOr.Reference && openAPI.finalPointerTokens(schema.ref)?.isInResponseBody() == true
        return if (refersToBody) NamingContext.ResponseBody(status, mediaType, isTarget = false) else NamingContext.Response
    }

    private val requestBodyUses: MutableMap<NamingContext, NamingContext> = linkedMapOf()

    /**
     * The schemas that are modelled where a `$ref` stands and are the schema of a request body of an operation of
     * `paths`, or a schema inside one: the name each is modelled under, with the name its target has in the operation
     * that declares the body. Such a reference declares its types again, under its own name: the operation takes a
     * body that is one JSON object as arguments, and declares no type for it that a reference can have. What is read
     * from here is that the two are one schema of the document, so that a renderer whose operation does declare a
     * type for the target can use that type and leave the second one out.
     */
    fun requestBodyUses(): Map<NamingContext, NamingContext> = requestBodyUses.mapValues { [use, target] ->
        requestBodyRenames[requestBodyUseBodies[use]]?.invoke(target) ?: target
    }

    /** The body each use of [requestBodyUses] points into, by its reference tokens ([isInRequestBody]). */
    private val requestBodyUseBodies: MutableMap<NamingContext, List<String>> = mutableMapOf()

    /** How the names of the types of a request body are renamed after it is modelled, by its reference tokens. */
    private val requestBodyRenames: MutableMap<List<String>, (NamingContext) -> NamingContext> = mutableMapOf()

    /** The names of the uses recorded so far ([requestBodyUses]). */
    internal fun requestBodyUseNames(): Set<NamingContext> = requestBodyUses.keys.toSet()

    /**
     * Records that the types of the request body of [mediaType], a key of `content` as it is written, of the
     * operation [method] of [path] are named by [rename]: an operation with several request media types names the
     * body of each only once it has modelled them all ([NamingContext.MediaTypeBody]). A use of that body, or of a
     * type inside it, is then a use of the renamed type ([requestBodyUses]), and the [uses] that were recorded while
     * the body was modelled, of schemas inside it that point into another body, are renamed with it.
     */
    internal fun renameRequestBody(
        path: String,
        method: HttpMethod,
        mediaType: String,
        uses: Set<NamingContext>,
        rename: (NamingContext) -> NamingContext,
    ) {
        requestBodyRenames[listOf("paths", path, method.value.lowercase(), "requestBody", "content", mediaType, "schema")] = rename
        uses.forEach { use ->
            val renamed = rename(use)
            if (renamed == use) return@forEach
            requestBodyUses.remove(use)?.let { requestBodyUses[renamed] = it }
            requestBodyUseBodies.remove(use)?.let { requestBodyUseBodies[renamed] = it }
        }
    }

    private val parameterUses: MutableMap<NamingContext, NamingContext> = linkedMapOf()

    /**
     * As [requestBodyUses], for the schema of a parameter of an operation of `paths`, or a schema inside it: the name
     * each use is modelled under, with the name its target has in the operation that declares the parameter. The
     * operation may declare a type for it (an enum of a query parameter), or none (a path parameter that is an enum
     * is a step per value).
     */
    fun parameterUses(): Map<NamingContext, NamingContext> = parameterUses.toMap()

    private val responseBodyUses: MutableMap<NamingContext, NamingContext> = linkedMapOf()

    /**
     * As [requestBodyUses], for the schema of a response of an operation of `paths`, or a schema inside it: the name
     * each use is modelled under, with the name its target has in the operation that declares the response
     * ([responseBodyName]). The operation may declare a public class for it, or none (the body of a media type it
     * does not read), and a renderer may leave the operation out: the use is the schema written where it stands,
     * and a renderer whose operation declares one class for the target uses that class.
     */
    fun responseBodyUses(): Map<NamingContext, NamingContext> = responseBodyUses.toMap()

    /** The segments the operations that are pointed into are named by, by their path and method. */
    private val segmentsByOperation: MutableMap<Pair<String, HttpMethod>, List<PathSegment>?> = mutableMapOf()

    /** As [declaredNames], for the schema of a response of an operation, by its reference tokens. */
    private val responseBodyNames: MutableMap<List<String>, List<Pair<Schema, NamingContext>>> = mutableMapOf()

    /**
     * The names the inline schemas of the body of a response are modelled under in its operation, by the reference
     * tokens of the body ([isInResponseBody]): found like [declaredNames], by modelling the body once as its
     * operation does. `null` when the pointer does not lead to a body of an operation of this document.
     */
    @Suppress("MagicNumber")
    private suspend fun responseBodyNames(body: List<String>): List<Pair<Schema, NamingContext>>? {
        responseBodyNames[body]?.let { return it }
        val method = HttpMethod.parse(body[2].uppercase())
        val names = bodyNames(body, SchemaContext.Read) { responseBodyName(body[1], method, body[4], body[6]) } ?: return null
        responseBodyNames[body] = names
        return names
    }

    /** As [responseBodyNames], for the schema of the request body of an operation ([isInRequestBody]). */
    private val requestBodyNames: MutableMap<List<String>, List<Pair<Schema, NamingContext>>> = mutableMapOf()

    private suspend fun requestBodyNames(body: List<String>): List<Pair<Schema, NamingContext>>? {
        requestBodyNames[body]?.let { return it }
        val names = bodyNames(body, SchemaContext.Write) { NamingContext.RouteBody } ?: return null
        requestBodyNames[body] = names
        return names
    }

    /**
     * The names the inline schemas of the schema of a body of an operation are modelled under: [body] are its
     * reference tokens, of which the path and the method are the first, and [name] is what the operation names it.
     */
    private suspend fun bodyNames(
        body: List<String>,
        context: SchemaContext,
        name: () -> NamingContext.Nested,
    ): List<Pair<Schema, NamingContext>>? {
        val schema = (openAPI.at(body) as? PointerTarget.Found)?.node as? ReferenceOr.Value<*> ?: return null
        val method = HttpMethod.parse(body[2].uppercase())
        val operation = Pair(body[1], method)
        val segments = if (operation in segmentsByOperation) segmentsByOperation[operation] else {
            // Until they are known: a parameter of the operation that points into its own body has no name.
            segmentsByOperation[operation] = null
            with(this) { openAPI.operationSegments(body[1], method) }.also { segmentsByOperation[operation] = it }
        } ?: return null
        @Suppress("UNCHECKED_CAST")
        return namesIn(schema as ReferenceOr<Schema>, NamingContext.path(segments, method).nest(name()), context)
    }

    /** The names the inline schemas of [schema] are modelled under when it is modelled as [name]. */
    private suspend fun namesIn(
        schema: ReferenceOr<Schema>,
        name: NamingContext,
        context: SchemaContext,
    ): List<Pair<Schema, NamingContext>> {
        val recorded = mutableListOf<Pair<Schema, NamingContext>>()
        val scope = ScopeImpl(null, emptySet(), recorder = recorded, discovering = true)
        @Suppress("RETURN_VALUE_NOT_USED")
        with(scope) {
            schema.resolve(name, context) { inner, resolved -> engine.transform(inner, this@Registry, resolved, context, true) }
        }
        return recorded
    }

    /** As [responseBodyNames], for the schema of a parameter of an operation ([isInParameter]), by its reference tokens. */
    private val parameterNames: MutableMap<List<String>, List<Pair<Schema, NamingContext>>> = mutableMapOf()

    /**
     * The names the inline schemas of the schema of a parameter are modelled under in its operation
     * ([io.github.nomisrev.openapi.routes.resolveParameters]). `null` when the pointer does not lead to one.
     */
    private suspend fun parameterNames(schema: List<String>): List<Pair<Schema, NamingContext>>? {
        parameterNames[schema]?.let { return it }
        val found = (openAPI.at(schema.dropLast(1)) as? PointerTarget.Found)?.node
        val parameter = (found as? ReferenceOr.Value<*>)?.value as? Parameter ?: return null
        val declared = parameter.schema ?: return null
        val operation = NamingContext.path(parsePathSegments(schema[1], emptyMap()), HttpMethod.parse(schema[2].uppercase()))
        val names = namesIn(declared, operation.nest(NamingContext.RouteParam(parameter.name)), SchemaContext.Write)
        parameterNames[schema] = names
        return names
    }

    /**
     * The name the schema [target], at the end of the pointer [tokens], is modelled under where it is declared: the
     * name of a type of its own that a use of it refers to. `null` when the place of the target declares no such type:
     * - a member of an `allOf` is merged into the type of the schema that holds it;
     * - the item of a component that is a list is renamed after it is modelled ([collection]);
     * - a definition of a schema that is no object has no type to be declared in ([withDefinitions]);
     * - a schema inside a component that is no schema (a response, a parameter, a request body) is declared by every
     *   operation that uses the component;
     * - a schema inside `paths` is declared by its operation, as arguments, as a type of a request or of a response, or
     *   not at all: an operation declares no class for every body, and may not be generated ([requestBodyUses],
     *   [parameterUses], [responseBodyUses]).
     * A use of such a target is the schema written where the `$ref` stands.
     */
    private suspend fun declaredName(tokens: List<String>, target: Schema, context: SchemaContext): NamingContext? = when {
        tokens.take(2) != listOf("components", "schemas") || tokens.getOrNull(SchemaPointerSize) == "items" -> null
        else -> declaredNames(tokens[2], context).firstOrNull { it.first === target }?.second?.takeUnless { it.isTopLevel() }
    }

    suspend fun NamingContext.Reference.toModel(): Model =
        ReferenceOr.schema(name).toModel(NamingContext(this, emptyList()), context)

    suspend fun ReferenceOr<Schema>.toModel(name: NamingContext, context: SchemaContext): Model =
        with(scope()) {
            resolve(name, context) { scope, resolved ->
                engine.transform(scope, this@Registry, resolved, context, true)
            }
        }

    interface Scope {
        /**
         * Resolves a `ReferenceOr<Schema>` taking into account [context] whether it appears as [SchemaContext.Write],
         * or [SchemaContext.Read].
         */
        suspend fun <A> ReferenceOr<Schema>.resolve(
            name: NamingContext,
            context: SchemaContext,
            block: suspend (Scope, ResolvedSchema) -> A
        ): A

        /**
         * Peek a referenced schema. NOT RECURSIVE SAFE!
         * Check readOrWriteOnly inside Registry as an example on how to make stack-safe.
         */
        suspend fun ReferenceOr<Schema>.peek(): Schema
        suspend fun peek(ref: String): Schema

        fun registry(): Registry

        /**
         * A scope in which [source], an inline `allOf` schema that is modelled as an object named [name] by merging
         * its members, resolves to a reference to that object: a member that leads back to it is the same type.
         */
        fun expandingMerge(source: Schema, name: NamingContext): Scope
    }

    /** A use of a referenced schema: [schema] as it is used there, and whether keywords next to the `$ref` [shaped] it. */
    private class Use(val schema: Schema, val shaped: Boolean, val ownDefault: Boolean = false)

    // Layer of indirection to keep `Registry.Scope` construction private
    private inner class ScopeImpl(
        private val currentAnchor: Pair<NamingContext, Schema>?,
        private val expanding: Set<NamingContext>,
        private val merging: Map<Schema, NamingContext> = emptyMap(),
        /** The targets of the pointers that are being expanded, by their pointer, with the name they are modelled under. */
        private val expandingPointers: Map<String, NamingContext> = emptyMap(),
        /** Records every inline schema that is resolved, with its name ([declaredNames]); `null` beneath a pointer. */
        private val recorder: MutableList<Pair<Schema, NamingContext>>? = null,
        /** Whether this is the pass that finds the names a component declares: a pointer is not looked up in it. */
        private val discovering: Boolean = false,
    ) : Scope {
        override fun registry(): Registry = this@Registry
        override fun expandingMerge(source: Schema, name: NamingContext): Scope =
            next(currentAnchor, expanding, merging + (source to name))

        /** A scope beneath this one: what is not passed is kept. */
        private fun next(
            anchor: Pair<NamingContext, Schema>?,
            expanding: Set<NamingContext>,
            merging: Map<Schema, NamingContext>,
        ): ScopeImpl = ScopeImpl(anchor, expanding, merging, expandingPointers, recorder, discovering)
        override suspend fun ReferenceOr<Schema>.peek(): Schema = when (this) {
            is ReferenceOr.Value<Schema> -> value
            is ReferenceOr.Reference if ref == "#" -> currentAnchor?.second
                ?: error("Cannot resolve top-level schema without anchor.")

            // Only what changes the shape is reported here: a peek has no use to name, and the use is resolved too.
            is ReferenceOr.Reference -> useOf(peek(ref), "`\$ref: $ref`", reportUse = false).schema
        }

        /**
         * [target], the schema this reference points to, as this use of it: with the keywords next to the `$ref`
         * applied ([ReferenceSiblings]). Warnings name the use as [use]; [reportUse] reports the ones about that use
         * only (a `type` that is ignored, `nullable`) too.
         */
        private suspend fun ReferenceOr.Reference.useOf(target: Schema, use: String, reportUse: Boolean = true): Use {
            val siblings = siblings?.let(::ReferenceSiblings) ?: return Use(target, shaped = false)
            val ignoredIn30 = " (OpenAPI 3.0 says to ignore keywords next to a `\$ref`)"
                .takeIf { openAPI.openapi.startsWith("3.0") }.orEmpty()
            if (reportUse && siblings.contradictsTypeOf(target)) {
                warn("$use: `type` next to `\$ref: $ref` is ignored: no value is of that type and of the referenced schema's type.")
            }
            val keywords = siblings.shapeKeywords.joinToString { "`$it`" }
            val shaped = siblings.shape?.let { shape ->
                try {
                    target.merge(shape).also {
                        if (ignoredIn30.isNotEmpty()) warn("$use: $keywords next to `\$ref: $ref` is applied to the referenced schema$ignoredIn30.")
                    }
                } catch (e: IllegalArgumentException) {
                    warn("$use: $keywords next to `\$ref: $ref` is ignored: ${e.message}")
                    null
                }
            }
            val schema = (shaped ?: target).let { if (siblings.default != null) it.copy(default = siblings.default) else it }
            return Use(
                if (siblings.nullable && schema.nullable != true) {
                    if (reportUse) warn("$use: `nullable` next to `\$ref: $ref` is read as making this use of it nullable$ignoredIn30.")
                    schema.copy(nullable = true)
                } else schema,
                shaped = shaped != null,
                ownDefault = siblings.default != null,
            )
        }

        override suspend fun peek(ref: String): Schema = peek(ref, emptySet())

        private tailrec suspend fun peek(ref: String, visited: Set<String>): Schema {
            check(ref !in visited) {
                "Cyclic schema aliases: ${visited.joinToString(" -> ")} -> $ref"
            }
            if (ref == "#") return currentAnchor?.second
                ?: error("Cannot resolve top-level schema without anchor.")
            if (!ref.startsWith("#")) return remoteSchema(ref)
            return when (val nested = schemaAt(ref)) {
                is ReferenceOr.Reference -> peek(nested.ref, visited + ref)
                is ReferenceOr.Value<Schema> -> nested.value
            }
        }

        /**
         * Resolves a `$ref` that is a JSON Pointer to a schema that is no component: the reference is transparent.
         * A target that is a `$ref` itself is followed, so a pointer to a property that is a component is that
         * component. Otherwise [peeked], this use of the target, is modelled under the name the target has where it
         * is declared ([declaredName]), marked as a use ([PointerUse]): the types it generates are the ones its
         * component declares. A target without such a name is modelled where it is used, as the schema written
         * there: under the name of the use, with the types it generates declared again. A pointer to a schema that
         * is being expanded through it is recursive.
         *
         * A target in the body of a request or of a response, or in the schema of a parameter, of an operation is
         * modelled where it is used too, and recorded as a use of that target ([requestBodyUses], [parameterUses],
         * [responseBodyUses]). Only a schema of the body of a response that points to a schema that holds it (a
         * node whose children are nodes) is a reference to that type: it is used where it is declared.
         */
        private suspend fun <A> ReferenceOr.Reference.resolvePointer(
            peeked: Schema,
            name: NamingContext,
            context: SchemaContext,
            block: suspend (Scope, ResolvedSchema) -> A,
        ): A {
            var targetRef = ref
            var target = schemaAt(targetRef)
            // Cycles of aliases failed in [peek] already.
            while (target is ReferenceOr.Reference) {
                targetRef = target.ref
                if (targetRef == "#" || !targetRef.startsWith("#") || componentSchemaNameOrNull(targetRef) != null) {
                    return copy(ref = targetRef).resolve(name, context, block)
                }
                target = schemaAt(targetRef)
            }
            val written = targetRef.localPointerTokens() ?: error("Schema reference $targetRef is not a JSON Pointer.")
            // The target where the document defines it: a `$ref` on the way of the pointer was followed
            // ([PointerTarget.Found.tokens]), and what the target generates is found by the place it is defined at.
            val tokens = (openAPI.at(written) as? PointerTarget.Found)?.tokens ?: written
            // `#/components/schemas/a~1b` is the component `a/b`.
            if (tokens.size == SchemaPointerSize && tokens.take(2) == listOf("components", "schemas")) {
                return copy(ref = SchemasPrefix + tokens.last()).resolve(name, context, block)
            }
            val pointer = tokens.toLocalPointer()
            expandingPointers[pointer]?.let { return block(this@ScopeImpl, ResolvedSchema.Recursive(it, peeked)) }
            // While the names are found, the use is a reference too, to no declared type: what holds it is modelled as
            // it is when the names are known, with no inline type for this use.
            val schema = (target as ReferenceOr.Value<Schema>).value
            val resolved = when {
                discovering -> ResolvedSchema.Value(name, peeked, PointerUse(ref))
                tokens.isInRequestBody() -> {
                    requestBodyNames(tokens.take(RequestBodyPointerSize))?.firstOrNull { it.first === schema }?.second
                        ?.let { declared ->
                            requestBodyUses[name] = declared
                            requestBodyUseBodies[name] = tokens.take(RequestBodyPointerSize)
                        }
                    ResolvedSchema.Value(name, peeked)
                }

                tokens.isInResponseBody() -> {
                    val declared =
                        responseBodyNames(tokens.take(ResponseBodyPointerSize))?.firstOrNull { it.first === schema }?.second
                    // A schema of the body that points to what holds it is that type, which is declared where it stands.
                    if (declared != null && declared.holds(name)) ResolvedSchema.Value(declared, peeked, PointerUse(ref))
                    else {
                        declared?.let { responseBodyUses[name] = it }
                        ResolvedSchema.Value(name, peeked)
                    }
                }

                tokens.isInParameter() -> {
                    parameterNames(tokens.take(ParameterSchemaPointerSize))?.firstOrNull { it.first === schema }?.second
                        ?.let { declared -> parameterUses[name] = declared }
                    ResolvedSchema.Value(name, peeked)
                }

                else -> declaredName(tokens, schema, context)?.let { ResolvedSchema.Value(it, peeked, PointerUse(ref)) }
                    ?: ResolvedSchema.Value(name, peeked)
            }
            val nextAnchor = if (peeked.recursiveAnchor == true) Pair(resolved.name, peeked) else currentAnchor
            val scope = ScopeImpl(nextAnchor, expanding, merging, expandingPointers + (pointer to resolved.name), null, discovering)
            return block(scope, resolved)
        }

        /**
         * Resolves a `ReferenceOr<Schema>` taking into account [context] whether it appears as [SchemaContext.Write],
         * or [SchemaContext.Read].
         */
        override suspend fun <A> ReferenceOr<Schema>.resolve(
            name: NamingContext,
            context: SchemaContext,
            block: suspend (Scope, ResolvedSchema) -> A
        ): A = when (this) {
            is ReferenceOr.Reference if ref == "#" -> {
                @Suppress("RETURN_VALUE_NOT_USED")
                requireNotNull(currentAnchor) { "Cannot resolve top-level schema without anchor." }
                block(this@ScopeImpl, ResolvedSchema.Recursive(currentAnchor.first, currentAnchor.second))
            }
            is ReferenceOr.Reference -> {
                val use = useOf(peek(ref), name.describe())
                // Keywords next to the `$ref` that shape the value make this use an inline schema: the referenced one
                // merged with them, named where it is used.
                if (use.shaped) {
                    val nextAnchor = if (use.schema.recursiveAnchor == true) Pair(name, use.schema) else currentAnchor
                    merging[use.schema]?.let { return block(this@ScopeImpl, ResolvedSchema.Recursive(it, use.schema)) }
                    val nextMerging = if (use.schema.properties != null) merging + (use.schema to name) else merging
                    return block(next(nextAnchor, expanding, nextMerging), ResolvedSchema.Value(name, use.schema))
                }
                val peeked = use.schema
                val component = componentSchemaNameOrNull(ref) ?: return resolvePointer(peeked, name, context, block)
                // `readOnly` or `writeOnly` next to this `$ref` is about the property that holds it: it is left out of
                // one shape of its parent. Whether the schema referred to has two shapes depends on its own content
                // (and what it refers to) only, so that a use and the definition of one schema agree on its name.
                // The context of the use flows on to what is beneath, which has one shape when this has.
                val contextSpecific = isContextSpecific(ref, peeked)
                val resolvedRef = if (contextSpecific) context else SchemaContext.Null
                val reference = NamingContext.Reference(component, resolvedRef)
                val namingContext = NamingContext(reference, emptyList())
                val resolved = if (expanding.contains(namingContext)) {
                    ResolvedSchema.Recursive(namingContext, peeked)
                } else {
                    ResolvedSchema.Reference(reference, peeked, use.ownDefault)
                }
                val nextAnchor = if (peeked.recursiveAnchor == true) Pair(namingContext, peeked) else currentAnchor
                block(next(nextAnchor, expanding + namingContext, merging), resolved)
            }
            is ReferenceOr.Value<Schema> -> {
                // An inline schema is part of the schema that holds it: the context flows through it.
                val nextAnchor = if (value.recursiveAnchor == true) Pair(name, value) else currentAnchor
                val merged = merging[value]
                if (merged != null) return block(this@ScopeImpl, ResolvedSchema.Recursive(merged, value))
                recorder?.let { it += value to name }
                block(next(nextAnchor, expanding, merging), ResolvedSchema.Value(name, value))
            }
        }

        /**
         * When resolving top-level schemas, we need to:
         *   1. Track all top-level schemas we resolved in [cache] so we can generate only the schema's used.
         *   2. Check the schema has only readOnly & writeOnly properties (or nested properties)
         *      - If there are we need to generate a read _or_ write variant of the schema
         *      - If it doesn't, we can use it as a regular schema; this means schemas are [context] dependent
         */
        private suspend fun <A> ReferenceOr.Reference.resolve(
            context: SchemaContext,
            block: suspend (Scope, ResolvedSchema) -> A
        ): A = if (ref == "#") {
            @Suppress("RETURN_VALUE_NOT_USED")
            requireNotNull(currentAnchor) { "Cannot resolve top-level schema without anchor." }
            block(this@ScopeImpl, ResolvedSchema.Recursive(currentAnchor.first, currentAnchor.second))
        } else {
            val name = ref.drop("#/components/schemas/".length)
            val schema = peek(ref)
            // As in the other `resolve`: an annotation next to the `$ref` does not give its target two shapes.
            val contextSpecific = isContextSpecific(ref, schema)
            val schemaContext = if (contextSpecific) context else SchemaContext.Null
            val reference = NamingContext.Reference(name, schemaContext)
            val namingContext = NamingContext(reference, emptyList())
            val resolved = if (expanding.contains(namingContext)) ResolvedSchema.Recursive(namingContext, schema)
            else ResolvedSchema.Reference(reference, schema)

            // if schema isDiscriminatedObjectSubtype

//            cache.add(reference)

            val currentAnchor = if (schema.recursiveAnchor == true) Pair(namingContext, schema) else null
            block(ScopeImpl(currentAnchor, expanding + namingContext, merging), resolved)
        }
    }
}

/** Whether [name] is this name, or the name of a schema inside the schema this names. */
private fun NamingContext.holds(name: NamingContext): Boolean =
    head == name.head && nested.size <= name.nested.size && nested == name.nested.take(nested.size)

private const val SchemasPrefix = "#/components/schemas/"

/** The number of tokens of a pointer to a component schema: `components`, `schemas` and its name. */
private const val SchemaPointerSize = 3

/**
 * The name of the component schema of a reference `#/components/schemas/<name>`. Any other reference has no name: it
 * is returned as it is, so a message never shows a reference with its first characters cut off.
 */
fun String.schemaName() = if (startsWith(SchemasPrefix)) drop(SchemasPrefix.length) else this

/**
 * Resolve a `ReferenceOr<Schema>` **this will register** the `Schema` according to the `context` as a consumed schema.
 * Only use this method if you're going to _consume_ the resolved schema.
 * Otherwise, use the predicates available on `ReferenceOr<Schema>` below first to determine if you need this schema.
 */
context(ctx: Registry.Scope)
suspend fun <A> ReferenceOr<Schema>.resolve(
    name: NamingContext,
    context: SchemaContext,
    block: suspend (Registry.Scope, ResolvedSchema) -> A
): A = with(ctx) { resolve(name, context, block) }

context(ctx: Registry.Scope)
suspend fun ReferenceOr<Schema>.peek(): Schema = with(ctx) { peek() }

context(ctx: Registry.Scope)
suspend fun ReferenceOr<Schema>.toModel(name: NamingContext, context: SchemaContext): Model =
    resolve(name, context) { scope, resolved ->
        scope.registry().engine.transform(scope, scope.registry(), resolved, context, true)
    }

context(ctx: Registry)
suspend fun ReferenceOr<Schema>.toModel(name: NamingContext.Head, context: SchemaContext): Model =
    with(ctx) { toModel(NamingContext(name, emptyList()), context) }


context(ctx: Registry)
suspend fun ReferenceOr<Schema>.toModel(name: NamingContext, context: SchemaContext): Model =
    with(ctx) { toModel(name, context) }
