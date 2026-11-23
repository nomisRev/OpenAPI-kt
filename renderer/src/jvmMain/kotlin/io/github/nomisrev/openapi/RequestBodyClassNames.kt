package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ClassName
import io.github.nomisrev.openapi.parser.Parameter
import io.github.nomisrev.openapi.registry.declaredAt
import io.github.nomisrev.openapi.routes.Route
import io.github.nomisrev.openapi.transformers.nestedOrNull

/*
 * A `$ref` that is a JSON Pointer into the request body of an operation is modelled where it stands, as if the
 * schema was written there ([ApiTree.requestBodyUses]): an operation takes a body that is one JSON object as arguments
 * and declares no public class for it, so there is no type the reference can have. Where the operation does declare a
 * public class for the target (a body it takes as `body: Body`, the `Item` of a body that is a list, the class of an
 * argument of a body it takes as arguments), the reference has that class and declares nothing: decided here, once
 * for the rendered tree, from what the operation declares.
 *
 * The same holds for a `$ref` into the schema of a parameter of an operation ([ApiTree.parameterUses]): the operation,
 * the class of its path or the class of the step of a path parameter declares a public class for an enum, an object
 * or a union of a parameter, and the reference has that class. A path parameter that is an enum is a step per value
 * and has no class: the reference is the type its own place declares.
 */

/** A public class the operation of a request body or of a parameter declares: for the [model] that is named [context]. */
internal class DeclaredRequestBodyType(val context: NamingContext, val model: Model, val className: ClassName)

/**
 * This tree with every use of a schema of a request body ([ApiTree.requestBodyUses]) or of a parameter
 * ([ApiTree.parameterUses]) for whose target an operation declares a public class replaced by a [Model.Reference] to
 * that target, and the config with those classes ([RenderConfig.requestBodyClassNames]). Every other use stays the
 * type it is where it stands. The uses are decided once: the tree that is returned lists none.
 *
 * A use is only replaced when it is the model the class is declared for, under another name: a response that points
 * to a body with a `readOnly` property is another type than that body.
 */
internal fun ApiTree.sharingRequestBodyTypes(config: RenderConfig): Pair<ApiTree, RenderConfig> {
    if (requestBodyUses.isEmpty() && parameterUses.isEmpty()) return Pair(this, config)
    val rendered = renderableTree()
    val resolved = config.withResolvedNames(rendered)
    val bodyOwners = requestBodyUses.values.mapTo(mutableSetOf()) { it.head }
    val parameterOwners = parameterUses.values.mapTo(mutableSetOf()) { it.head }
    // An operation that is rendered once per value of a path parameter declares its types once per value: `null`.
    val bodies = mutableMapOf<NamingContext.Head, List<DeclaredRequestBodyType>?>()
    val parameters = mutableMapOf<NamingContext.Head, List<DeclaredRequestBodyType>?>()
    rendered.forEachPath(resolved) { operations, steps, pathClassName ->
        // By the class that declares the types of an operation: the class of the path, or the holder of a parameter.
        val sharedInlineParameterModels by lazy { operations.sharedInlineParameterModelsByOwner(resolved, pathClassName()) }
        operations.forEach { [method, route] ->
            val owner = NamingContext.path(route.segments, route.method).head
            val typeOwner by lazy { route.typeOwnerClassName(method, resolved, pathClassName()) }
            val methodClassName by lazy { typeOwner.nestedClass(methodTypeName(method)) }
            if (owner in bodyOwners) {
                bodies[owner] =
                    if (owner in bodies) null
                    else route.declaredRequestBodyTypes(resolved, methodClassName)
            }
            if (parameterOwners.isEmpty()) return@forEach
            route.parameters.groupBy { it.type.inlineParameterContextOrNull()?.head }.forEach { [head, inputs] ->
                if (head == null || head !in parameterOwners) return@forEach
                val sharedInlineParameterKeys =
                    sharedInlineParameterModels.getValue(typeOwner).mapTo(mutableSetOf(), InlineParameterModel::sharingKey)
                parameters[head] =
                    if (head in parameters) null
                    else inputs.mapNotNull { it.declaredType(typeOwner, methodClassName, sharedInlineParameterKeys, steps) }
            }
        }
    }
    val shared = linkedMapOf<NamingContext, DeclaredRequestBodyType>()
    val tree = mapModels { model ->
        model.replacing { use ->
            val name = (use as? Model.ContextHolder)?.takeUnless { it is Model.Reference }?.context ?: return@replacing null
            val body = requestBodyUses[name]
            val target = body ?: parameterUses[name] ?: return@replacing null
            val declared = if (body != null) bodies[target.head] else parameters[target.head]
            val type = declared.orEmpty().typeAt(target, resolved) ?: return@replacing null
            if (use.renamed(name, target) != type.model.with(use.description, use.isNullable, use.title)) return@replacing null
            shared[target] = type
            Model.Reference(target, use.description, use.isNullable, use.title)
        }
    }
    return Pair(
        tree.copy(requestBodyUses = emptyMap(), parameterUses = emptyMap()),
        config.copy(
            requestBodyClassNames = config.requestBodyClassNames + shared.mapValues { it.value.className },
            requestBodyModels = config.requestBodyModels + shared.mapValues { it.value.model },
        ),
    )
}

/** The inline type of a parameter of this type that a class is declared for: an object, an enum or a union. */
private fun Model.inlineParameterTypeOrNull(): Model? =
    nestedOrNull()?.takeIf { it.contextOrNull()?.head is NamingContext.Path && (it is Model.Object || it is Model.Enum || it is Model.Union) }

private fun Model.inlineParameterContextOrNull(): NamingContext? = inlineParameterTypeOrNull()?.contextOrNull()

private fun Model.contextOrNull(): NamingContext? = (this as? Model.ContextHolder)?.context

/**
 * The public class that is declared for the inline type of this parameter of an operation:
 * - of a path parameter, by the class of its step ([pathParameterTypeName]), which declares the type of the segment:
 *   only when that is the type of this parameter, for an operation of another method can declare another;
 * - of any other parameter, by the class of the path when its operations share the type, or by [methodClassName].
 */
private fun Route.Input.declaredType(
    pathClassName: ClassName,
    methodClassName: ClassName,
    sharedInlineParameterKeys: Set<String>,
    steps: List<Pair<PathSegment, ClassName>>,
): DeclaredRequestBodyType? {
    val inline = type.inlineParameterTypeOrNull() ?: return null
    val context = inline.contextOrNull() ?: return null
    if (input != Parameter.Input.Path) {
        val className = inlineParameterClassName(pathClassName, methodClassName, sharedInlineParameterKeys) ?: return null
        return DeclaredRequestBodyType(context, inline, className)
    }
    val [segment, stepClassName] = steps.lastOrNull { [segment, _] -> segment is PathSegment.Parameter && segment.name == name }
        ?: return null
    val declared = (segment as PathSegment.Parameter).model.inlinePathParameterTypeOrNull() ?: return null
    val declaredContext = declared.contextOrNull() ?: return null
    if (declared.renamed(declaredContext, context) != inline) return null
    return DeclaredRequestBodyType(context, inline, stepClassName.inlinePathParameterClassName(name))
}

/** The config whose named models include the types of request bodies that references refer to ([resolve]). */
internal fun RenderConfig.withRequestBodyModels(): RenderConfig =
    if (requestBodyModels.isEmpty()) this else copy(namedModels = namedModels + requestBodyModels)

/**
 * The public classes this operation declares for its request body, as [toOperationTypeSpec] declares them:
 * - the classes of the arguments of a body that is taken as arguments ([flattenedBodyRendering]), whose `Body` is
 *   internal and so is none of them;
 * - `Body`, of a body that is taken as one argument;
 * - the element of each body that is a list or a map (`Item`, `Value`).
 * The cases of a body that is taken as an overload per case, and the fields of a form, are none of them.
 */
private fun Route.declaredRequestBodyTypes(config: RenderConfig, methodClassName: ClassName): List<DeclaredRequestBodyType> {
    val bodies = body ?: return emptyList()
    val flattened = flattenedBodyRendering(config, methodClassName)
    if (flattened != null) {
        val model = (bodies.defaultOrNull() as? Route.Body.SetBody)?.type as? Model.Object ?: return emptyList()
        return model.properties.values.mapNotNull { property ->
            val type = property.model.nestedOrNull() ?: return@mapNotNull null
            val context = (type as? Model.ContextHolder)?.context ?: return@mapNotNull null
            val className = flattened.externalTypeNames[context.toClassName(config)] as? ClassName ?: return@mapNotNull null
            DeclaredRequestBodyType(context, type, className)
        }
    }
    val default = (bodies.defaultOrNull() as? Route.Body.SetBody)?.type
    val body = default?.takeIf { it.isRouteInlineModel() && bodies.inlineBodyTypeSpec(config, methodClassName) != null }
        ?.let { DeclaredRequestBodyType((it as Model.ContextHolder).context, it, methodClassName.nestedClass("Body")) }
    val scope = inlineModelScope(config, methodClassName)
    val elements = bodies.types.values.filterIsInstance<Route.Body.SetBody>().mapNotNull { variant ->
        val [element, className] = scope.requestElement(variant.type) ?: return@mapNotNull null
        DeclaredRequestBodyType((element as Model.ContextHolder).context, element, className)
    }
    return listOfNotNull(body) + elements
}

/**
 * The class of the type that is named [target] among these, the types of one operation: one of them, or a class
 * that one of them declares inside. `null` when no class is declared for it, or when two of them have its name (the
 * elements of the bodies of two media types): the name does not say which.
 */
private fun List<DeclaredRequestBodyType>.typeAt(target: NamingContext, config: RenderConfig): DeclaredRequestBodyType? {
    filter { it.context == target }.distinctBy { it.className }.let { exact ->
        if (exact.isNotEmpty()) return exact.singleOrNull()
    }
    val size = target.nested.size
    val outer = filter { it.context.nested.size < size && it.context.nested == target.nested.take(it.context.nested.size) }
        .distinctBy { it.className }.singleOrNull() ?: return null
    val model = outer.model.declaredAt(target)?.takeIf { it is Model.Object || it is Model.Enum || it is Model.Union } ?: return null
    val className = (outer.context.nested.size until size).fold(outer.className) { owner, index ->
        owner.nestedClass(sanitizeSimpleName(target.simpleNameAt(index, config)))
    }
    return DeclaredRequestBodyType(target, model, className)
}

/** This model with every model in it, itself first, replaced by what [replace] gives for it; a replacement is final. */
private fun Model.replacing(replace: (Model) -> Model?): Model =
    replace(this) ?: when (this) {
        is Model.Collection -> copy(inner = inner.replacing(replace))
        is Model.Dictionary -> copy(inner = inner.replacing(replace))
        is Model.Object -> mapModels { it.replacing(replace) }
        is Model.OneOf -> copy(cases = cases.map { it.copy(model = it.model.replacing(replace)) })
        is Model.AnyOf -> copy(cases = cases.map { it.copy(model = it.model.replacing(replace)) })
        is Model.DiscriminatedObject -> copy(
            abstractProperties = abstractProperties.mapValues { [_, it] -> it.copy(model = it.model.replacing(replace)) },
            subtypes = subtypes.map { subtype -> subtype.mapModels { it.replacing(replace) } },
        )

        else -> this
    }

/** This model as it is named when [from], the name of it or of what holds it, is [to]: what it declares is renamed too. */
private fun Model.renamed(from: NamingContext, to: NamingContext): Model {
    fun NamingContext.renamed(): NamingContext =
        if (head == from.head && nested.take(from.nested.size) == from.nested) NamingContext(to.head, to.nested + nested.drop(from.nested.size))
        else this
    fun Model.rename(): Model = when (this) {
        is Model.Collection -> copy(inner = inner.rename())
        is Model.Dictionary -> copy(inner = inner.rename())
        is Model.Object -> mapModels { it.rename() }.copy(context = context.renamed())
        is Model.OneOf -> copy(context = context.renamed(), cases = cases.map { it.copy(model = it.model.rename()) })
        is Model.AnyOf -> copy(context = context.renamed(), cases = cases.map { it.copy(model = it.model.rename()) })
        is Model.DiscriminatedObject -> copy(
            context = context.renamed(),
            abstractProperties = abstractProperties.mapValues { [_, it] -> it.copy(model = it.model.rename()) },
            subtypes = subtypes.map { subtype -> subtype.mapModels { it.rename() }.copy(context = subtype.context.renamed()) },
        )

        is Model.Enum -> copy(context = context.renamed())
        is Model.Reference -> copy(context = context.renamed())
        else -> this
    }
    return rename()
}

private fun Model.Object.mapModels(transform: (Model) -> Model): Model.Object = copy(
    properties = properties.mapValues { [_, property] -> property.copy(model = transform(property.model)) },
    additionalProperties = when (val additional = additionalProperties) {
        is Model.Object.AdditionalProperties.Allowed -> additional
        is Model.Object.AdditionalProperties.Schema -> Model.Object.AdditionalProperties.Schema(transform(additional.value))
    },
    definitions = definitions.map(transform),
)
