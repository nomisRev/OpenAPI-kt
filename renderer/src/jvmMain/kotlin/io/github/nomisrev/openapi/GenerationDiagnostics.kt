package io.github.nomisrev.openapi

import io.ktor.http.HttpMethod

import com.squareup.kotlinpoet.FileSpec
import io.github.nomisrev.openapi.parser.Parameter
import io.github.nomisrev.openapi.routes.Route
import io.github.nomisrev.openapi.routes.isWildcard
import io.github.nomisrev.openapi.routes.requestMediaTypeNames
import io.ktor.http.ContentType
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

data class GenerationResult(
    val files: List<FileSpec>,
    val diagnostics: List<GenerationDiagnostic>,
)

fun GenerationResult.throwOnErrors() {
    diagnostics.throwOnErrors()
}

data class GenerationDiagnostic(
    val severity: GenerationDiagnosticSeverity,
    val message: String,
    /**
     * What kind of diagnostic this is, for diagnostics that are counted and listed together (the corpus census groups
     * by it), such as [AmbiguousUnionCategory]; `null` for most.
     */
    val category: String? = null,
)

enum class GenerationDiagnosticSeverity {
    Warning,
    Error,
}

fun List<GenerationDiagnostic>.throwOnErrors() {
    val errors = filter { it.severity == GenerationDiagnosticSeverity.Error }
    if (errors.isEmpty()) return
    throw IllegalArgumentException(
        buildString {
            appendLine("OpenAPI generation failed:")
            errors.forEach { diagnostic ->
                append("- ")
                appendLine(diagnostic.message)
            }
        }.trimEnd()
    )
}

/**
 * Every diagnostic of the document, once. The diagnostics of the operations that are not generated
 * ([operationsNotGenerated]) and of the request bodies are of the whole document: they say which operations and body
 * variants are not rendered, and why. The others describe what is rendered, so they are of the [renderableTree]: an
 * operation that is not generated has no arguments to rename or headers to ignore.
 */
internal fun ApiTree.generationDiagnostics(config: RenderConfig): List<GenerationDiagnostic> {
    val rendered = renderableTree()
    val renderedConfig = config.withResolvedNames(rendered)
    return requestBodyDiagnostics() + rendered.renamedModelDiagnostics(config) + rendered.modelFileCollisionDiagnostics(config) +
        rendered.ignoredParameterDiagnostics() + operationsNotGenerated().map(OperationNotGenerated::diagnostic) +
        rendered.renamedArgumentDiagnostics(renderedConfig) +
        rendered.children.renamedPathDiagnostics(parentPath = "", operations = rendered.operations.keys) +
        rendered.renamedPathTypeHolderDiagnostics(renderedConfig) +
        rendered.renamedServerDiagnostics() + rendered.serverVariableDefaultDiagnostics() + rendered.rootClassNameDiagnostics(config) + rendered.propertyOverrideDiagnostics() +
        rendered.operationServerDiagnostics(config) + rendered.typedWarningDiagnostics() +
        rendered.responseMediaTypeMethodDiagnostics() +
        rendered.requestMediaTypeMethodDiagnostics() +
        rendered.renamedEnumEntryDiagnostics(renderedConfig) +
        rendered.renumberedUnionCaseDiagnostics(renderedConfig) +
        rendered.objects().propertyNameCollisionDiagnostics(renderedConfig) +
        rendered.objects().propertyNameWithoutIdentifierDiagnostics(renderedConfig)
}

/** Every object of the models and of the operations of this tree, once: those the classes are generated from. */
internal fun ApiTree.objects(): List<Model.Object> =
    buildList<Model> {
        models.forEach { it.collectModels(this) }
        collectModels(this)
    }.filterIsInstance<Model.Object>().distinct()

/**
 * A warning for each union with two cases of one class name, which are numbered so that the code compiles
 * ([caseSimpleNames]). The typed layer gives the cases of a union different names, so this reports a case it missed.
 */
private fun ApiTree.renumberedUnionCaseDiagnostics(config: RenderConfig): List<GenerationDiagnostic> =
    buildList<Model> {
        models.forEach { it.collectModels(this) }
        collectModels(this)
    }.filterIsInstance<Model.Union>().distinct().flatMap { union ->
        union.uniqueCaseNameRenames(config).map { [name, numbered] ->
            "Union ${union.context.toClassName(config).simpleNames.joinToString(".")}: two cases would be named " +
                "'$name', so one is named '$numbered'. The cases are different on the wire; report this schema."
        }
    }.distinct().map { GenerationDiagnostic(GenerationDiagnosticSeverity.Warning, it) }

/**
 * A warning for each value of an enum whose entry is not named after the value alone, because another value of the
 * enum has that name ([enumEntryNames]): the enum, the wire value and the entry name. The enums of the models, of the
 * operations and the variables of the servers are looked at; an enum used in more places is reported once.
 */
private fun ApiTree.renamedEnumEntryDiagnostics(config: RenderConfig): List<GenerationDiagnostic> {
    val enums = buildList<Model> {
        models.forEach { it.collectModels(this) }
        collectModels(this)
    }.filterIsInstance<Model.Enum>().distinct()
    val schemaEnums = enums.flatMap { enum ->
        val name = enum.context.toClassName(config).simpleNames.joinToString(".")
        enum.entryNames().renames.map { "Enum $name: ${it.message()}" }
    }
    val serverEnums = servers.flatMap { server ->
        server.variables.orEmpty().flatMap { [variable, definition] ->
            definition.enum.orEmpty().let(::enumEntryNames).renames
                .map { "Enum of server variable '$variable' in '${server.url}': ${it.message()}" }
        }
    }
    return (schemaEnums + serverEnums).distinct()
        .map { GenerationDiagnostic(GenerationDiagnosticSeverity.Warning, it) }
}

private fun EnumEntryRename.message(): String =
    "value '$wireValue' is generated as entry '${entryName.unescapeBackticks()}': $explanation"

private fun Model.collectModels(into: MutableList<Model>) {
    when (this) {
        is Model.Enum -> into += this
        is Model.Object -> {
            into += this
            properties.values.forEach { it.model.collectModels(into) }
            (additionalProperties as? Model.Object.AdditionalProperties.Schema)?.value?.collectModels(into)
            definitions.forEach { it.collectModels(into) }
        }

        is Model.Collection -> inner.collectModels(into)
        is Model.Dictionary -> inner.collectModels(into)
        is Model.Union -> {
            into += this
            cases.forEach { it.model.collectModels(into) }
        }
        is Model.DiscriminatedObject -> {
            abstractProperties.values.forEach { it.model.collectModels(into) }
            subtypes.forEach { it.collectModels(into) }
        }

        is Model.Reference,
        is Model.ByteArray,
        is Model.RawResponse,
        is Model.Date,
        is Model.DateTime,
        is Model.FreeFormJson,
        is Model.Uuid,
        is Model.Primitive -> Unit
    }
}

private fun ApiTree.collectModels(into: MutableList<Model>) {
    operations.values.forEach { it.collectModels(into) }
    children.forEach { it.collectModels(into) }
}

private fun PathNode.collectModels(into: MutableList<Model>) {
    operations.values.forEach { it.collectModels(into) }
    children.forEach { it.collectModels(into) }
}

private fun Route.collectModels(into: MutableList<Model>) {
    parameters.forEach { it.type.collectModels(into) }
    body?.types.orEmpty().values.forEach { body ->
        when (body) {
            is Route.Body.SetBody -> body.type.collectModels(into)
            is Route.Body.OverloadedBody -> body.cases.forEach { it.model.collectModels(into) }
            is Route.Body.FormUrlEncoded -> body.parameters.forEach { it.type.collectModels(into) }
            is Route.Body.Multipart.Value -> body.parameters.forEach { it.type.collectModels(into) }
            is Route.Body.Multipart.Ref -> body.value.collectModels(into)
            is Route.Body.CallerSet -> Unit
        }
    }
    (returns.responses.values + returns.responseRanges.values + listOfNotNull(returns.default)).forEach { returnType ->
        returnType.models.forEach { it.collectModels(into) }
    }
}

/** A warning for each server whose name is a last resort: the same name as an earlier server, or `Custom` ([serverNames]). */
private fun ApiTree.renamedServerDiagnostics(): List<GenerationDiagnostic> =
    if (servers.size < 2) emptyList()
    else servers.serverNames().warnings.map { GenerationDiagnostic(GenerationDiagnosticSeverity.Warning, it) }

/**
 * A warning for each server variable whose `default` is not a member of its `enum` ([hasUsableDefault]): the variable
 * is generated without a default, so the caller passes it.
 */
private fun ApiTree.serverVariableDefaultDiagnostics(): List<GenerationDiagnostic> =
    servers.flatMap { server ->
        server.variables.orEmpty().filterNot { it.value.hasUsableDefault() }.map { [variable, definition] ->
            val default = JsonPrimitive(definition.default)
            val members = definition.enum.orEmpty().joinToString(", ", "[", "]") {
                JsonPrimitive(it).toString()
            }
            "Default value $default of server variable '$variable' in '${server.url}' is not a member of the enum " +
                "$members and is ignored: the variable has no default."
        }
    }.distinct().map { GenerationDiagnostic(GenerationDiagnosticSeverity.Warning, it) }

/** The warnings `typed` recorded for schemas it generates differently from how they are declared, with their category. */
private fun ApiTree.typedWarningDiagnostics(): List<GenerationDiagnostic> =
    warnings.map { GenerationDiagnostic(GenerationDiagnosticSeverity.Warning, it, warningCategories[it]) }

/**
 * A warning for each property a discriminated subtype redeclares so that no value satisfies its declaration and the
 * inherited one: `typed` generates the subtype with its own declaration ([Model.DiscriminatedObject.PropertyOverride]),
 * as a subclass overrides a property, where `allOf` taken literally admits no value with the property. A schema that
 * is generated for both the read and the write context is reported once.
 */
private fun ApiTree.propertyOverrideDiagnostics(): List<GenerationDiagnostic> =
    models.filterIsInstance<Model.DiscriminatedObject>()
        .flatMap { it.overriddenProperties }
        .distinct()
        .map { override ->
            GenerationDiagnostic(
                severity = GenerationDiagnosticSeverity.Warning,
                message = "Discriminated subtype ${override.schema} overrides property '${override.property}' it " +
                    "inherits from ${override.parent}: it declares ${override.declared}, which contradicts the " +
                    "inherited ${override.inherited} (${override.reason}). ${override.schema}'s declaration is used.",
            )
        }

private fun ApiTree.renamedArgumentDiagnostics(config: RenderConfig): List<GenerationDiagnostic> =
    operations.values.flatMap { it.renamedArgumentDiagnostics(config) } +
        children.flatMap { it.renamedArgumentDiagnostics(config) }

private fun PathNode.renamedArgumentDiagnostics(config: RenderConfig): List<GenerationDiagnostic> =
    operations.values.flatMap { it.renamedArgumentDiagnostics(config) } +
        children.flatMap { it.renamedArgumentDiagnostics(config) }

/**
 * A warning for each argument of an operation whose Kotlin name is not the one its wire name gives it, because another
 * argument has that name ([operationArguments]): the parameter, property or field keeps its wire name, whatever the
 * argument is called. The operation without a body, which an optional body also gets, is not looked at apart: it has
 * the arguments of the others.
 */
private fun Route.renamedArgumentDiagnostics(config: RenderConfig): List<GenerationDiagnostic> =
    withSupportedRequestBodiesOnly().requestBodyFunctionArguments()
        .flatMap { it.renames }
        .distinct()
        .map { rename ->
            GenerationDiagnostic(
                severity = GenerationDiagnosticSeverity.Warning,
                message = "${method.value} $documentPath: ${rename.subject} is generated as argument " +
                    "'${rename.name.unescapeBackticks()}': ${rename.reason.explanation}",
            )
        } + renamedBodyTypeDiagnostics(config)

/**
 * A warning for each inline type of a property of a flattened body that the class of the operation declares under
 * another name than its own ([flattenedBodyTypeNames]).
 */
private fun Route.renamedBodyTypeDiagnostics(config: RenderConfig): List<GenerationDiagnostic> =
    withSupportedRequestBodiesOnly().flattenedBodyTypeNamesOrNull(config).orEmpty().mapNotNull { hoisted ->
        val reason = hoisted.reason ?: return@mapNotNull null
        val subject = hoisted.property?.let { "request body property '$it'" } ?: "the additional properties of the request body"
        GenerationDiagnostic(
            severity = GenerationDiagnosticSeverity.Warning,
            message = "${method.value} $documentPath: the type of $subject is generated as '${hoisted.name}': ${reason.explanation}",
        )
    }

/**
 * A warning for each node whose Kotlin name is taken by an earlier sibling, and is suffixed ([uniqueNames]), and for
 * the step of the member `""` of an enum path parameter. An error for a node that has no name for its class or its
 * member: no document is known to give one, and the files of such a node cannot be written.
 */
private fun List<PathNode>.renamedPathDiagnostics(
    parentPath: String,
    operations: Set<HttpMethod>,
): List<GenerationDiagnostic> =
    zip(uniqueNames(operations, topLevel = parentPath.isEmpty())).flatMap { [node, name] ->
        val path = "$parentPath${node.joinedBy}${node.segment.templateText()}${node.trailing}"
        val generatedAs = "Path '$path' is generated as '${name.memberName.unescapeBackticks()}' (class ${name.simpleName})"
        val reason = when {
            name.suffix != null && node.segment.hasGeneratedName() ->
                "another path segment has this Kotlin name by what the document writes, which is kept; this name is " +
                    "given by the generator, so it is numbered."
            name.suffix != null -> "an earlier path segment has the same Kotlin name."
            name.typeWord != null ->
                "operations declare this path parameter as different types, so there is a navigation function for " +
                    "each type, and this one leads to the operations that declare it as ${name.typeWord}."
            name.separator != null ->
                "another path segment or an operation of its parent has the same Kotlin name, so this one is named " +
                    "with the text that joins it " +
                    "('${name.separator}')."
            else -> null
        }
        // The member `""` of the enum of a path parameter: a step like the others, which has no name of its own.
        val emptyMember = (node.segment as? PathSegment.FixedValue)?.takeIf { it.wireValue.isEmpty() }?.let {
            "it is the member \"\" of the enum of the path parameter '${it.sourceName}', and requests the path with " +
                "an empty segment there."
        }
        val renamed = listOfNotNull(emptyMember, reason)
            .map { GenerationDiagnostic(GenerationDiagnosticSeverity.Warning, "$generatedAs: $it") }
        // KotlinPoet accepts a class or a member without a name, and throws when the file is written.
        val unnamed = listOfNotNull(
            GenerationDiagnostic(
                GenerationDiagnosticSeverity.Error,
                "Path '$path' has no Kotlin name for its ${if (name.simpleName.isEmpty()) "class" else "navigation member"} " +
                    "(class '${name.simpleName}', member '${name.memberName.unescapeBackticks()}'). Nothing can be " +
                    "generated for it; report this path.",
            ).takeIf { name.simpleName.isEmpty() || name.memberName.unescapeBackticks().isEmpty() }
        )
        unnamed + renamed + node.children.renamedPathDiagnostics(path, node.operations.keys)
    }

/** A warning for each holder of the types of an enum path parameter that is numbered ([pathTypeOwners]). */
private fun ApiTree.renamedPathTypeHolderDiagnostics(config: RenderConfig): List<GenerationDiagnostic> =
    pathTypeOwners(config).holders.filter { it.suffix != null }.map { holder ->
        GenerationDiagnostic(
            GenerationDiagnosticSeverity.Warning,
            "Path '${holder.path}' is generated as a step for each value of '{${holder.parameter}}', and the types of " +
                "their operations are declared in the class ${holder.classNames.last()}: a path segment or an " +
                "operation of its parent has the Kotlin name of the parameter.",
        )
    }

private fun PathSegment.templateText(): String = when (this) {
    is PathSegment.FixedValue -> wireValue
    is PathSegment.Literal -> name
    is PathSegment.Parameter -> "{$name}"
    is PathSegment.OverloadedParameter -> "{$name}"
    is PathSegment.Composite -> name
}

/**
 * A warning for each method of a response media type that is not named after its media type alone
 * ([Route.responseMediaTypeMethodRenames]). The operations of the values of an enum path parameter are one operation
 * of the document, and are reported once.
 */
private fun ApiTree.responseMediaTypeMethodDiagnostics(): List<GenerationDiagnostic> =
    (operations.values.flatMap(Route::responseMediaTypeMethodRenames) + children.flatMap(PathNode::responseMediaTypeMethodRenames))
        .distinct().map { GenerationDiagnostic(GenerationDiagnosticSeverity.Warning, it) }

private fun PathNode.responseMediaTypeMethodRenames(): List<String> =
    operations.values.flatMap(Route::responseMediaTypeMethodRenames) + children.flatMap(PathNode::responseMediaTypeMethodRenames)

/**
 * Why a method of a response media type of this operation is numbered ([responseMediaTypeMethodNames]): another
 * response media type of the operation has its name.
 */
private fun Route.responseMediaTypeMethodRenames(): List<String> {
    val strategy = returns.contentTypeStrategy() as? ContentTypeStrategy.SeparateMethods ?: return emptyList()
    return strategy.methods.mapNotNull { method ->
        val name = responseMediaTypeGroupName(method.accepts)
        if (method.name == name) return@mapNotNull null
        val first = strategy.methods.first { it.name == name }
        "${this.method.value} $documentPath: the response media types ${first.accepts.joinToString(", ")} and " +
            "${method.accepts.joinToString(", ")} would both be the method '$name', so ${method.accepts.joinToString(", ")} is " +
            "'${method.name}'."
    }
}

/**
 * A warning for each method of a request media type that is numbered ([Route.requestMediaTypeMethodRenames]), as for
 * the methods of response media types ([responseMediaTypeMethodDiagnostics]).
 */
private fun ApiTree.requestMediaTypeMethodDiagnostics(): List<GenerationDiagnostic> =
    (operations.values.flatMap(Route::requestMediaTypeMethodRenames) + children.flatMap(PathNode::requestMediaTypeMethodRenames))
        .distinct().map { GenerationDiagnostic(GenerationDiagnosticSeverity.Warning, it) }

private fun PathNode.requestMediaTypeMethodRenames(): List<String> =
    operations.values.flatMap(Route::requestMediaTypeMethodRenames) + children.flatMap(PathNode::requestMediaTypeMethodRenames)

/**
 * Why a method of a request media type of this operation is numbered ([mediaTypeMethods]): another request media
 * type of the operation has its name (`form`, `form2`). An operation with one request media type has no such method.
 */
private fun Route.requestMediaTypeMethodRenames(): List<String> {
    val methods = body?.mediaTypeMethods().orEmpty().takeIf { it.size > 1 } ?: return emptyList()
    return methods.mapNotNull { [variant, method] ->
        val name = requestMediaTypeNames(listOf(variant.contentType)).single()
        if (method == name) return@mapNotNull null
        val first = methods.first { it.second == name }.first
        "${this.method.value} $documentPath: the request media types ${first.contentType} and ${variant.contentType} would both be " +
            "the method '$name', so ${variant.contentType} is '$method'."
    }
}

private fun ApiTree.requestBodyDiagnostics(): List<GenerationDiagnostic> =
    operations.values.flatMapTo(mutableListOf(), Route::requestBodyDiagnostics) +
        children.flatMapTo(mutableListOf(), PathNode::requestBodyDiagnostics)

private fun PathNode.requestBodyDiagnostics(): List<GenerationDiagnostic> =
    operations.values.flatMapTo(mutableListOf(), Route::requestBodyDiagnostics) +
        children.flatMapTo(mutableListOf(), PathNode::requestBodyDiagnostics)

/**
 * The request body variants that are skipped next to a variant the client can send, each a warning, and the limit of
 * the flattened overloads, an error. A body none of whose variants can be sent is a reason the operation is not
 * generated ([requestBodyRefusals]).
 */
private fun Route.requestBodyDiagnostics(): List<GenerationDiagnostic> {
    val bodies = body ?: return emptyList()
    val diagnostics = mutableListOf<GenerationDiagnostic>()
    if (bodies.variants().any { it.isSupportedForGeneration() }) {
        diagnostics += bodies.unsendableVariants().map { unsendable ->
            GenerationDiagnostic(
                severity = GenerationDiagnosticSeverity.Warning,
                message = "Skipping unsupported ${unsendable.kind} for ${method.value} $documentPath " +
                    "(${unsendable.contentType})${unsendable.skipped}.",
            )
        }
    }

    if (bodies.exceedsFlattenedBodyOverloadLimit()) {
        val contentType = bodies.variants().single().contentType
        diagnostics += GenerationDiagnostic(
            severity = GenerationDiagnosticSeverity.Error,
            message =
                "${method.value} $documentPath ($contentType) would generate more than " +
                    "$FlattenedBodyMaxOverloads flattened request-body overloads. " +
                    "Generation stops instead of silently falling back to a nested body parameter.",
        )
    }

    return diagnostics
}

/**
 * Why a request body variant cannot be sent: as the reason the operation is not generated when it is its only body
 * ([refused], after `request body (<media type>) `), and as the end of the warning that the variant is skipped next
 * to one that can be sent ([skipped]).
 */
private class UnsendableVariant(val contentType: ContentType, val kind: String, val refused: String, val skipped: String)

/** Every reason a variant of the body cannot be sent; a variant can have more than one. */
private fun Route.Bodies.unsendableVariants(): List<UnsendableVariant> {
    val unsupportedVariants = variants().filter { !it.isSupportedForGeneration() }
    val fields = unsupportedVariants.mapNotNull { variant ->
        val formBody = variant.body as? Route.Body.FormUrlEncoded ?: return@mapNotNull null
        if (formBody.isSupported) return@mapNotNull null
        val fieldDescription = formBody.unsupportedFields.sorted().joinToString(", ")
        UnsendableVariant(
            contentType = variant.contentType,
            kind = "form body",
            refused = "contains form fields [$fieldDescription] that have no supported form serialization for their " +
                "type and encoding (`style`, `explode`)",
            skipped = " because fields [$fieldDescription] have no supported form serialization for their type and " +
                "encoding (`style`, `explode`)",
        )
    }
    val charsets = unsupportedVariants.mapNotNull { variant ->
        val charset = variant.unsupportedFormCharsetOrNull() ?: return@mapNotNull null
        val reason =
            "declares a form body in charset $charset, but a form body is percent-encoded as UTF-8, and sending " +
                "it labelled $charset would make the server decode every non-ASCII character wrongly"
        UnsendableVariant(variant.contentType, kind = "form body", refused = reason, skipped = ", which $reason")
    }
    val wildcards = unsupportedVariants.mapNotNull { variant ->
        val contentType = variant.body.unsendableWildcardOrNull() ?: return@mapNotNull null
        val reason =
            "declares its request body under a media type range that admits no media type the client produces for " +
                "this body (JSON, text/plain, application/octet-stream; only bytes are sent as a media type the caller " +
                "supplies), and a wildcard is not a valid Content-Type"
        UnsendableVariant(contentType, kind = "request body", refused = reason, skipped = ", which $reason")
    }
    val multipart = unsupportedVariants.mapNotNull { variant ->
        val body = variant.body as? Route.Body.Multipart.Ref ?: return@mapNotNull null
        val shape = when (body.value) {
            is Model.Collection -> "array"
            is Model.Dictionary -> "map"
            is Model.Union -> "union"
            is Model.Primitive.String -> "string"
            else -> "non-object"
        }
        val reason = "has a body without named multipart parts (schema: $shape)"
        UnsendableVariant(variant.contentType, "multipart body", reason, ", which $reason")
    }
    return fields + charsets + wildcards + multipart
}

/**
 * The reasons the operation is not generated for its request body: none of the variants it declares can be sent. A
 * variant that cannot be sent next to one that can is skipped with a warning instead ([requestBodyDiagnostics]).
 */
private fun Route.requestBodyRefusals(): List<String> {
    val bodies = body ?: return emptyList()
    if (bodies.variants().any { it.isSupportedForGeneration() }) return emptyList()
    return bodies.unsendableVariants().map { unsendable ->
        "request body (${unsendable.contentType}) ${unsendable.refused}, and no alternative supported request body " +
            "variant exists"
    }
}

/**
 * A parameter is sent only when the client writes the serialization its type, location, `style` and `explode`
 * define (`isSerializableParameter` in `typed`). Any other parameter is a reason the operation is not generated,
 * rather than sending the `toString()` of its Kotlin value or a layout the server reads as something else.
 */
private fun Route.parameterRefusals(): List<String> =
    parameters.filterNot(Route.Input::isSupported).map { parameter ->
        val serialization =
            if (parameter.contentType != null) "content ${parameter.contentType}"
            else "style ${parameter.style}, explode ${parameter.explode}"
        "parameter ${parameter.name} (in ${parameter.input.value}, $serialization) has no supported serialization " +
            "for its type, location, `style` and `explode`"
    }

/**
 * An operation that is left out of the client because a parameter, a form field or its only request body has no
 * serialization the client writes, with every such reason. It is left out whole: without the parameter or the body it
 * would send another request than the document declares. The other operations of the document are generated, so this
 * is a warning, and the class of the client lists it ([notGeneratedKdoc]).
 */
/** [path] is the path as the document writes it ([Route.documentPath]). */
internal data class OperationNotGenerated(val method: HttpMethod, val path: String, val reasons: List<String>) {
    /** The reasons as one sentence, as the warning and the documentation of the client give them. */
    val reason: String get() = reasons.joinToString("; ") + "."

    val diagnostic: GenerationDiagnostic
        get() = GenerationDiagnostic(
            severity = GenerationDiagnosticSeverity.Warning,
            message = "${method.value} $path is not generated: $reason",
            category = OperationNotGeneratedCategory,
        )
}

/** The [GenerationDiagnostic.category] of the warning for an operation that is left out of the client. */
const val OperationNotGeneratedCategory: String = "operation-not-generated"

private fun Route.notGeneratedOrNull(): OperationNotGenerated? =
    (parameterRefusals() + requestBodyRefusals()).takeIf { it.isNotEmpty() }?.let { OperationNotGenerated(method, documentPath, it) }

/** The operations of the document that are not generated for a shape the client cannot send, in the order of the tree. */
internal fun ApiTree.operationsNotGenerated(): List<OperationNotGenerated> =
    operations.values.mapNotNull { it.notGeneratedOrNull() } + children.flatMap(PathNode::operationsNotGenerated)

private fun PathNode.operationsNotGenerated(): List<OperationNotGenerated> =
    operations.values.mapNotNull { it.notGeneratedOrNull() } + children.flatMap(PathNode::operationsNotGenerated)

/**
 * The tree the client is rendered from. An operation that cannot be generated ([Route.isNotRendered]) is not in it:
 * rendering it without the parameter or body that cannot be sent would send another request than the document declares.
 * A path node left without operations and children is not in it either, so no generated class leads nowhere. The other
 * operations lose only the request body variants that cannot be sent, each reported as a warning next to a variant that can.
 */
internal fun ApiTree.renderableTree(): ApiTree = copy(
    operations = operations.renderable(),
    children = children.mapNotNull(PathNode::renderableOrNull),
)

private fun PathNode.renderableOrNull(): PathNode? {
    val operations = operations.renderable()
    val children = children.mapNotNull(PathNode::renderableOrNull)
    return if (operations.isEmpty() && children.isEmpty()) null else copy(operations = operations, children = children)
}

private fun Map<HttpMethod, Route>.renderable(): Map<HttpMethod, Route> =
    filterValues { !it.isNotRendered() }.mapValues { [_, route] -> route.withSupportedRequestBodiesOnly() }

/**
 * Whether the operation is left out of the client: a parameter or its request body cannot be sent, which is a warning
 * ([OperationNotGenerated]), or it has an `Error` of its own (the limit of the flattened overloads).
 */
private fun Route.isNotRendered(): Boolean =
    notGeneratedOrNull() != null || requestBodyDiagnostics().any { it.severity == GenerationDiagnosticSeverity.Error }

/**
 * The operation with only the request body variants the client can send. An operation that declares a body keeps at
 * least one: when none can be sent, it is not rendered at all ([renderableTree]).
 */
private fun Route.withSupportedRequestBodiesOnly(): Route {
    val bodies = body ?: return this
    val supportedTypes = bodies.types.filter { entry ->
        Route.Bodies.Variant(entry.key, entry.value).isSupportedForGeneration()
    }
    check(supportedTypes.isNotEmpty()) {
        "${method.value} $documentPath has no request body variant the client can send, but no diagnostic reports it"
    }
    return copy(body = bodies.copy(types = supportedTypes))
}

private fun Route.Bodies.Variant.isSupportedForGeneration(): Boolean =
    body.isSupportedForGeneration() && unsupportedFormCharsetOrNull() == null

/**
 * The `charset` a form body is declared in when it is not UTF-8. Ktor's `formUrlEncode` percent-encodes the UTF-8
 * bytes of every name and value on every target, which is how `application/x-www-form-urlencoded` is serialized
 * without a `charset` (the media type defines no parameters, and a form is UTF-8) or with `charset=utf-8`. A form
 * declared in another charset would go out labelled with it but in UTF-8, so it is not generated.
 */
private fun Route.Bodies.Variant.unsupportedFormCharsetOrNull(): String? =
    if (body !is Route.Body.FormUrlEncoded) null
    else contentType.parameter("charset")?.takeUnless { it.equals("UTF-8", ignoreCase = true) }

private fun Route.Body.isSupportedForGeneration(): Boolean =
    when (this) {
        is Route.Body.FormUrlEncoded -> isSupported
        is Route.Body.Multipart.Ref -> value is Model.ByteArray
        is Route.Body.Multipart.Value,
        is Route.Body.CallerSet -> true
        is Route.Body.OverloadedBody,
        is Route.Body.SetBody -> unsendableWildcardOrNull() == null
    }

/**
 * The media type range a body is still declared under after `typed` picked the concrete media type to send it as
 * (`Route.Body.SetBody.contentType`): a range none of whose media types the client produces for the body, such as an
 * object under the range of every `image` subtype. Bytes under such a range are sent as the media type the caller
 * supplies (`Route.Body.SetBody.callerContentTypeRange`).
 */
private fun Route.Body.unsendableWildcardOrNull(): ContentType? {
    val contentType = when (this) {
        is Route.Body.SetBody -> contentType.takeIf { callerContentTypeRange == null }
        is Route.Body.OverloadedBody -> contentType
        is Route.Body.FormUrlEncoded,
        is Route.Body.CallerSet,
        is Route.Body.Multipart -> null
    }
    return contentType?.takeIf { it.isWildcard() }
}

private fun ApiTree.ignoredParameterDiagnostics(): List<GenerationDiagnostic> =
    operations.values.flatMapTo(mutableListOf(), Route::ignoredParameterDiagnostics) +
        children.flatMapTo(mutableListOf(), PathNode::ignoredParameterDiagnostics)

private fun PathNode.ignoredParameterDiagnostics(): List<GenerationDiagnostic> =
    operations.values.flatMapTo(mutableListOf(), Route::ignoredParameterDiagnostics) +
        children.flatMapTo(mutableListOf(), PathNode::ignoredParameterDiagnostics)

/**
 * OpenAPI says a header parameter named `Accept`, `Content-Type` or `Authorization` SHALL be ignored, so it is not an
 * argument of the generated operation. Its definition can still carry information the client does not act on (the
 * media types an upload accepts, that a request must be authorized), so the generator reports each one as a warning
 * rather than dropping it silently.
 */
private fun Route.ignoredParameterDiagnostics(): List<GenerationDiagnostic> =
    ignoredParameters.map { parameter ->
        val allowed = parameter.schema?.valueOrNull()?.enum
            ?.filterNot { it is JsonNull }
            ?.map { (it as? JsonPrimitive)?.content ?: it.toString() }
            ?.takeIf { it.isNotEmpty() }
            ?.let { values -> " (declared values: ${values.joinToString(", ")})" }
            .orEmpty()
        GenerationDiagnostic(
            severity = GenerationDiagnosticSeverity.Warning,
            message =
                "Ignoring header parameter ${parameter.name}$allowed of ${method.value} $documentPath: OpenAPI ignores " +
                    "a header parameter named Accept, Content-Type or Authorization; ${parameter.ignoredBecause()}.",
        )
    }

private fun Parameter.ignoredBecause(): String = when {
    name.equals("Content-Type", ignoreCase = true) -> "the Content-Type header is sent from the request body"
    name.equals("Accept", ignoreCase = true) -> "the client chooses the Accept header from the declared responses"
    else -> "authorization is described by security schemes and configured on the HttpClient"
}
