@file:Suppress("TooManyFunctions")
package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import io.github.nomisrev.openapi.routes.Route

internal fun ApiTree.hasInlineNonDiscriminatedParameterUnion(): Boolean =
    operations.values.hasInlineNonDiscriminatedParameterUnion() ||
            children.any(PathNode::hasInlineNonDiscriminatedParameterUnion)

internal fun PathNode.hasInlineNonDiscriminatedParameterUnion(): Boolean =
    operations.values.hasInlineNonDiscriminatedParameterUnion() ||
            children.any(PathNode::hasInlineNonDiscriminatedParameterUnion)

internal fun Iterable<Route>.hasInlineNonDiscriminatedParameterUnion(): Boolean =
    flatMap(Route::inlineParameterModels)
        .any { inline -> inline.model is Model.Union && inline.model.dispatch !is UnionDispatch.NativeDiscriminator }

internal fun ApiTree.hasInlineNonDiscriminatedBodyUnion(): Boolean =
    operations.values.hasInlineNonDiscriminatedBodyUnion() ||
            children.any(PathNode::hasInlineNonDiscriminatedBodyUnion)

internal fun PathNode.hasInlineNonDiscriminatedBodyUnion(): Boolean =
    operations.values.hasInlineNonDiscriminatedBodyUnion() ||
            children.any(PathNode::hasInlineNonDiscriminatedBodyUnion)

internal fun Iterable<Route>.hasInlineNonDiscriminatedBodyUnion(): Boolean =
    any { route ->
        route.body?.types.orEmpty().values.any(Route.Body::containsInlineNonDiscriminatedUnion)
    }

internal fun ApiTree.hasInlineNonDiscriminatedResponseUnion(): Boolean =
    operations.values.hasInlineNonDiscriminatedResponseUnion() ||
            children.any(PathNode::hasInlineNonDiscriminatedResponseUnion)

internal fun PathNode.hasInlineNonDiscriminatedResponseUnion(): Boolean =
    operations.values.hasInlineNonDiscriminatedResponseUnion() ||
            children.any(PathNode::hasInlineNonDiscriminatedResponseUnion)

internal fun Iterable<Route>.hasInlineNonDiscriminatedResponseUnion(): Boolean =
    any { route ->
        (route.returns.responses.values + route.returns.responseRanges.values).any { returnType ->
            returnType.types.values.any(Model::containsInlineNonDiscriminatedUnion)
        } || route.returns.default?.types.orEmpty().values.any(Model::containsInlineNonDiscriminatedUnion)
    }

private fun Route.Body.containsInlineNonDiscriminatedUnion(): Boolean =
    when (this) {
        is Route.Body.SetBody -> type.containsInlineNonDiscriminatedUnion()
        is Route.Body.OverloadedBody -> cases.any { it.model.containsInlineNonDiscriminatedUnion() }
        is Route.Body.FormUrlEncoded -> parameters.any { it.type.containsInlineNonDiscriminatedUnion() }
        is Route.Body.Multipart.Value -> parameters.any { it.type.containsInlineNonDiscriminatedUnion() }
        is Route.Body.Multipart.Ref -> value.containsInlineNonDiscriminatedUnion()
        is Route.Body.CallerSet -> false
    }

private fun Model.containsInlineNonDiscriminatedUnion(): Boolean =
    when (this) {
        is Model.Union ->
            (context.head is NamingContext.Path && dispatch !is UnionDispatch.NativeDiscriminator) ||
                    cases.any { it.model.containsInlineNonDiscriminatedUnion() }

        is Model.Object ->
            properties.values.any { it.model.containsInlineNonDiscriminatedUnion() } ||
                    ((additionalProperties as? Model.Object.AdditionalProperties.Schema)
                        ?.value
                        ?.containsInlineNonDiscriminatedUnion() == true)

        is Model.Collection -> inner.containsInlineNonDiscriminatedUnion()
        is Model.Dictionary -> inner.containsInlineNonDiscriminatedUnion()
        is Model.DiscriminatedObject ->
            abstractProperties.values.any { it.model.containsInlineNonDiscriminatedUnion() } ||
                    subtypes.any { subtype ->
                        subtype.properties.values.any { it.model.containsInlineNonDiscriminatedUnion() } ||
                                ((subtype.additionalProperties as? Model.Object.AdditionalProperties.Schema)
                                    ?.value
                                    ?.containsInlineNonDiscriminatedUnion() == true)
                    }

        is Model.ByteArray,
        is Model.RawResponse,
        is Model.Date,
        is Model.DateTime,
        is Model.Enum,
        is Model.FreeFormJson,
        is Model.Primitive,
        is Model.Reference,
        is Model.Uuid -> false
    }

/**
 * Whether the model is a type an operation declares. A [Model.Reference] to such a type, the target of a `$ref` that
 * is a JSON Pointer into the response of an operation, is declared by that operation only.
 */
internal fun Model.isRouteInlineModel(): Boolean =
    this is Model.ContextHolder && this !is Model.Reference && context.head is NamingContext.Path

/**
 * Whether the case of a response with this body is the body itself (`data class Ok(val name: String) : Response`),
 * and not a case that holds it (`Ok(value: OkBody)`). A body that is the target of a `$ref` that is a JSON Pointer
 * ([NamingContext.ResponseBody.isTarget]) is a class of its own, so that a reference to it never has the type of a
 * case of the result of another operation.
 */
internal fun Model.isInlineResponseCase(): Boolean =
    isRouteInlineModel() &&
        ((this as Model.ContextHolder).context.nested.singleOrNull() as? NamingContext.ResponseBody)?.isTarget != true

internal fun Model.toInlineOperationTypeSpecOrNull(
    config: RenderConfig,
    ownerClassName: ClassName,
    nameOverride: String,
    externalTypeNames: Map<ClassName, TypeName> = emptyMap(),
): TypeSpec? =
    when (this) {
        is Model.Object -> toTypeSpec(
            config,
            classNameOverride = ownerClassName.nestedClass(nameOverride),
            externalTypeNames = externalTypeNames,
        )

        is Model.Enum -> toTypeSpec(config, nameOverride = nameOverride)
        is Model.Union -> toTypeSpec(
            config,
            classNameOverride = ownerClassName.nestedClass(nameOverride),
            externalTypeNames = externalTypeNames,
        )

        is Model.DiscriminatedObject,
        is Model.ByteArray,
        is Model.RawResponse,
        is Model.Collection,
        is Model.Dictionary,
        is Model.Date,
        is Model.DateTime,
        is Model.FreeFormJson,
        is Model.Uuid,
        is Model.Reference,
        is Model.Primitive -> null
    }

internal fun Model.toInlineParameterTypeSpec(
    config: RenderConfig,
    ownerClassName: ClassName,
    nameOverride: String,
): TypeSpec? =
    toInlineOperationTypeSpecOrNull(
        config = config,
        ownerClassName = ownerClassName,
        nameOverride = nameOverride,
    )
