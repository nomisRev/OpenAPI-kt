package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import io.github.nomisrev.openapi.transformers.nestedOrNull
import kotlinx.serialization.Required
import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline

/**
 * The literal of a list default of [inner]. An entry of an enum names the class of the enum through
 * [enumTypeName], which gives the class as it is rendered: its context names it where the document declares it, not
 * where the renderer moved it (the class of an operation, a renamed class).
 */
internal fun List<String?>.toListLiteral(
    inner: Model,
    config: RenderConfig,
    enumTypeName: (ClassName) -> TypeName = { it },
): CodeBlock? =
    when {
        isEmpty() -> CodeBlock.of("emptyList()")
        else -> {
            // An entry `null` is one the typed layer keeps for nullable items only.
            val entries = map { value ->
                if (value == null) CodeBlock.of("null") else inner.collectionEntryLiteral(value, config, enumTypeName)
            }
            if (entries.any { it == null }) {
                null
            } else {
                CodeBlock.builder()
                    .add("listOf(")
                    .apply {
                        entries.filterNotNull().forEachIndexed { index, code ->
                            if (index > 0) add(", ")
                            add("%L", code)
                        }
                    }
                    .add(")")
                    .build()
            }
        }
    }

internal fun Long.kotlinLiteral(): CodeBlock =
    if (this == Long.MIN_VALUE) CodeBlock.of("%T.MIN_VALUE", Long::class) else CodeBlock.of("%LL", this)

internal fun Model.collectionEntryLiteral(
    raw: String,
    config: RenderConfig,
    enumTypeName: (ClassName) -> TypeName,
): CodeBlock? =
    when (this) {
        is Model.Primitive.String -> CodeBlock.of("%S", raw)
        is Model.Primitive.Int -> raw.toIntOrNull()?.let { CodeBlock.of("%L", it) }
        is Model.Primitive.Long -> raw.toLongOrNull()?.kotlinLiteral()
        is Model.Primitive.Float -> raw.toFloatOrNull()?.let { CodeBlock.of("%Lf", it) }
        is Model.Primitive.Double -> raw.toDoubleOrNull()?.let { CodeBlock.of("%L", it) }
        is Model.Primitive.Boolean -> raw.toBooleanStrictOrNull()?.let { CodeBlock.of("%L", it) }
        is Model.Enum -> CodeBlock.of("%T.%L", enumTypeName(context.toClassName(config)), entryNames().nameOf(raw))
        // The typed layer keeps an entry that these read only (`collectionDefault`).
        is Model.Date -> CodeBlock.of("%T.parse(%S)", ClassName("kotlinx.datetime", "LocalDate"), raw)
        is Model.DateTime -> CodeBlock.of("%T.parse(%S)", ClassName("kotlin.time", "Instant"), raw)
        is Model.Uuid -> CodeBlock.of("%T.parse(%S)", ClassName("kotlin.uuid", "Uuid"), raw)

        is Model.ByteArray,
        is Model.RawResponse,
        is Model.Collection,
        is Model.Dictionary,
        is Model.DiscriminatedObject,
        is Model.FreeFormJson,
        is Model.Object,
        is Model.Primitive.Unit,
        is Model.Reference,
        is Model.AnyOf,
        is Model.OneOf -> null
    }
