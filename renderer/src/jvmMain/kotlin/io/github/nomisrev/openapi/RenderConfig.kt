package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ClassName
import io.github.nomisrev.openapi.registry.DefaultDiscriminatorValueExtensions
import io.github.nomisrev.openapi.registry.declaredAt
import io.ktor.http.HttpMethod

data class RenderConfig(
    val modelPackage: String = "io.github.nomisrev.openapi.generated.model",
    val apiPackage: String = "io.github.nomisrev.openapi.generated.api",
    val targets: Set<KmpTarget> = setOf(KmpTarget.JVM, KmpTarget.JS),
    /**
     * The simple name of the client's root class, as it is. `null` names it from the document's `info.title`
     * ([ApiTree.rootClassName]); a name that is not a Kotlin class name, or that a first path segment's class has, is
     * an error.
     */
    val clientName: String? = null,
    /**
     * The names of the extensions that hold a subtype's discriminator tag, in order of preference: in a base without a
     * mapping, the first one a subtype carries confirms its tag (AutoRest's `x-ms-discriminator-value: Group` on
     * windows.net:graphrbac's `ADGroup`). The default, [DefaultDiscriminatorValueExtensions], reads AutoRest's; empty,
     * none is read. A base with a mapping is never affected.
     */
    val discriminatorValueExtensions: List<String> = DefaultDiscriminatorValueExtensions,
    val contextSpecificNames: Set<String> = emptySet(),
    /**
     * The named models of the rendered [ApiTree], by the [NamingContext] a [Model.Reference] to them carries.
     * [generateModels] and [generateClient] fill it from [ApiTree.models] when it is empty.
     */
    val namedModels: Map<NamingContext, Model> = emptyMap(),
    /**
     * The simple name of the generated tri-state type of optional and nullable properties, `Optional` unless a
     * top-level class of the rendered tree has that name. [generateModels] and [generateClient] choose it when it is
     * `null`.
     */
    val optionalTypeName: String? = null,
    /**
     * The classes down to the one that declares the class of each operation of the rendered [ApiTree], by the path
     * template of the operation as the document writes it and its method. They are not always the segments of the
     * path: [uniqueNames] renames a sibling with a name already taken, a trailing slash is a class only next to the
     * same path without it, the operations of `/` are those of the client, and the types of an operation that is
     * generated per value of an enum path parameter are declared in the holder of that parameter ([pathTypeOwners]).
     * A type declared inline in an operation is nested in these classes.
     * [generateModels] and [generateClient] fill it when it is empty.
     */
    val pathClassNames: Map<Pair<String, String>, List<String>> = emptyMap(),
    /**
     * The simple class name of each schema, by the schema's name and the suffix of its context (`""`, `"Read"` or
     * `"Write"`). Several schemas can have one Kotlin name (`_metadata` and `metadata`, `HTTPHealthCheck` and
     * `HttpHealthCheck`), so a name is not always the schema's own, see [modelClassNames]. [generateModels] and
     * [generateClient] fill it when it is empty; a schema without an entry has its own name.
     */
    val modelClassNames: Map<Pair<String, String>, String> = emptyMap(),
    /**
     * The models of the rendered [ApiTree] that need a check of their values (`admitsX`), by their context: the cases
     * of the unions whose decision is not exact, and what their values contain ([checkedModels]). [generateModels] and
     * [generateClient] fill it when it is empty.
     */
    val checkedModels: Set<NamingContext> = emptySet(),
    /**
     * The classes of [checkedModels], by their canonical name: the variants of one schema (read, write) that are
     * equal are one class, which has the check when any of them is checked. Filled with [checkedModels].
     */
    val checkedClassNames: Set<String> = emptySet(),
    /**
     * The class of each response body of the rendered [ApiTree] that a `$ref` that is a JSON Pointer leads into, by the
     * context of that body (a path, a method and a [NamingContext.ResponseBody]): where its operation declares it,
     * which depends on the responses of the operation. A reference to the body, or to a type inside it, is that class;
     * a body its operation declares no class for has no entry, and nothing refers to it ([sharingRequestBodyTypes]).
     * [generateModels] and [generateClient] fill it when it is empty ([withResponseBodyClassNames]).
     */
    val responseBodyClassNames: Map<NamingContext, ClassName> = emptyMap(),
    /**
     * The public class an operation of the rendered [ApiTree] declares for a schema of its request body, or of one of
     * its parameters, that a `$ref` that is a JSON Pointer refers to, by the context of that schema: a
     * [Model.Reference] to it is that class. Only the targets that have such a class: any other reference into a
     * request body or a parameter is the type its own place declares.
     * [generateModels] and [generateClient] fill it ([sharingRequestBodyTypes]).
     */
    val requestBodyClassNames: Map<NamingContext, ClassName> = emptyMap(),
    /** The model each class of [requestBodyClassNames] is declared for, by the same context. Filled with it. */
    val requestBodyModels: Map<NamingContext, Model> = emptyMap(),
    /**
     * The simple names of the inline types of properties that are not named after the JSON name of their property,
     * by the context of the object and that JSON name: two properties of one object with one Kotlin name (`caller-type`
     * and `caller_type`) would declare two types of one name, and the type of a property that starts with a digit
     * would have the name of the property ([nestedTypeNames]). [generateModels] and [generateClient] fill it when it
     * is `null`; it is empty for almost every document.
     */
    val propertyTypeNames: Map<NamingContext, Map<String, String>>? = null,
    /** Inclusive slot budget for a data class. Unset uses 255 for JVM targets and no limit elsewhere. */
    val maxDataClassJvmSlots: Int? = null,
    /** Inclusive slot budget for an operation method, including its default-argument helper. */
    val maxOperationJvmSlots: Int? = null,
) {
    init {
        require(maxDataClassJvmSlots == null || maxDataClassJvmSlots in 1..255) {
            "maxDataClassJvmSlots must be between 1 and 255 (was $maxDataClassJvmSlots)"
        }
        require(maxOperationJvmSlots == null || maxOperationJvmSlots in 1..255) {
            "maxOperationJvmSlots must be between 1 and 255 (was $maxOperationJvmSlots)"
        }
    }
}

enum class KmpTarget {
    JVM,
    JS,
}

/**
 * The config the rendering of [tree] uses: the class names of its schemas, the tri-state type's name (which avoids
 * them), its named models and its path classes. Each is filled once.
 */
internal fun RenderConfig.withResolvedNames(tree: ApiTree): RenderConfig =
    withModelClassNames(tree.models).withPropertyTypeNames(tree).withOptionalTypeName(tree).withNamedModels(tree.models)
        .withRequestBodyModels().withPathClassNames(tree)
        .withResponseBodyClassNames(tree).withCheckedModels(tree)

internal fun RenderConfig.withPropertyTypeNames(tree: ApiTree): RenderConfig =
    if (propertyTypeNames != null) this else copy(propertyTypeNames = tree.objects().propertyTypeNames(this))

internal fun RenderConfig.withCheckedModels(tree: ApiTree): RenderConfig =
    if (checkedModels.isNotEmpty()) this
    else tree.checkedModels().let { checked ->
        copy(checkedModels = checked, checkedClassNames = checked.mapTo(mutableSetOf()) { it.toClassName(this).canonicalName })
    }

internal fun RenderConfig.withNamedModels(models: List<Model>): RenderConfig =
    if (namedModels.isNotEmpty()) this
    else copy(
        namedModels = buildMap {
            models.forEach { model ->
                if (model is Model.ContextHolder && model !is Model.Reference) put(model.context, model)
                if (model is Model.DiscriminatedObject) model.subtypes.forEach { put(it.context, it) }
            }
        }
    )

/**
 * The named model [reference] points at, or `null` when it is not part of the rendered tree. A reference to a type a
 * schema declares inside (`User.Address`, the target of a `$ref` that is a JSON Pointer into `User`) is that type, as
 * the model of its schema holds it; one to a type inside the body of a response of an operation is that type, as the
 * model of that body holds it.
 */
internal fun RenderConfig.resolve(reference: Model.Reference): Model? =
    namedModels[reference.context]
        ?: (reference.context.head as? NamingContext.Reference)?.name?.let { name ->
            namedModels.entries.firstOrNull { [context, _] ->
                (context.head as? NamingContext.Reference)?.name == name && context.nested == reference.context.nested
            }?.value
        }
        ?: reference.context.takeIf { it.nested.isNotEmpty() }?.let { context ->
            // The types of a schema are named under the schema, those of a response body under that body.
            val root = if (context.head is NamingContext.Path) context.nested.take(1) else emptyList()
            namedModels[NamingContext(context.head, root)]?.declaredAt(context)
        }

internal fun RenderConfig.withPathClassNames(tree: ApiTree): RenderConfig =
    if (pathClassNames.isNotEmpty()) this
    else copy(
        pathClassNames = buildMap {
            // The path `/` has no class of its own: its operations are those of the client.
            val rootName = tree.rootClassName(this@withPathClassNames).simpleName
            tree.operations.forEach { [method, route] -> put(route.segments.pathClassKey() to method.value, listOf(rootName)) }
            putAll(tree.pathTypeOwners(this@withPathClassNames).classNames)
        }
    )

/** The path template of these segments, as the key of [RenderConfig.pathClassNames]. */
internal fun List<PathSegment>.pathClassKey(): String = joinToString("/") { segment ->
    when (segment) {
        is PathSegment.FixedValue -> segment.wireValue
        is PathSegment.Literal -> segment.name
        is PathSegment.Parameter -> "{${segment.name}}"
        is PathSegment.OverloadedParameter -> "{${segment.name}}"
        is PathSegment.Composite -> segment.name
    }
}
