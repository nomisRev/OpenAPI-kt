@file:Suppress("TooManyFunctions")
package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.LambdaTypeName
import com.squareup.kotlinpoet.ParameterizedTypeName
import com.squareup.kotlinpoet.TypeName
import io.github.nomisrev.openapi.parser.StatusCodeOrRange
import io.github.nomisrev.openapi.routes.Route
import io.github.nomisrev.openapi.routes.Route.Bodies
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode

internal sealed interface ContentTypeStrategy {
    data object SingleContentType : ContentTypeStrategy

    data class SeparateMethods(
        val successContentTypes: List<ContentType>,
    ) : ContentTypeStrategy
}

internal sealed interface ResponseStatus {
    val returnType: Route.ReturnType
    val caseName: String
    val isSuccessStatusCode: Boolean
    val statusCode: HttpStatusCode?
    val matchingRange: IntRange?

    data class Exact(
        override val statusCode: HttpStatusCode,
        override val returnType: Route.ReturnType,
    ) : ResponseStatus {
        override val caseName: String get() = statusCode.toCaseName()
        override val isSuccessStatusCode: Boolean get() = statusCode.isSuccessStatusCode()
        override val matchingRange: IntRange? get() = null
    }

    data class Range(
        val responseRange: StatusCodeOrRange.Range,
        override val returnType: Route.ReturnType,
    ) : ResponseStatus {
        private val hundredRange: IntRange
            get() {
                val start = responseRange.value.first().digitToInt() * 100
                return start..(start + 99)
            }

        override val caseName: String get() = "Status${responseRange.value}"
        override val isSuccessStatusCode: Boolean get() = responseRange.value.startsWith('2')
        override val statusCode: HttpStatusCode? get() = null
        override val matchingRange: IntRange get() = hundredRange
    }
}

internal sealed interface ErrorCaseStrategy {
    data object NoContent : ErrorCaseStrategy

    data class SingleContentType(
        val contentType: ContentType,
        val model: Model,
    ) : ErrorCaseStrategy

    data class MultipleContentTypes(
        val variants: List<Pair<ContentType, Model>>,
    ) : ErrorCaseStrategy
}

internal sealed interface RequestBodyStrategy {
    data class Single(
        val variant: Route.Bodies.Variant,
    ) : RequestBodyStrategy

    /**
     * A function for each of [variants]. Those in [namedAfterMediaType] have the Kotlin signature of another body that
     * is sent differently: each is a method named after its media type.
     */
    data class SeparateOverloads(
        val variants: List<Route.Bodies.Variant>,
        val namedAfterMediaType: List<Route.Bodies.Variant> = emptyList(),
    ) : RequestBodyStrategy

    /**
     * [clashing] have one Kotlin signature and are sent the same way: one overload that chooses among them with
     * `requestType`. [unique] have a signature of their own. [namedAfterMediaType] have the signature of another body
     * and are not sent as it is, or are a second group that would need a `requestType` of its own: each is a method
     * named after its media type.
     */
    data class ClashingWithEnum(
        val clashing: List<Route.Bodies.Variant>,
        val unique: List<Route.Bodies.Variant>,
        val namedAfterMediaType: List<Route.Bodies.Variant> = emptyList(),
    ) : RequestBodyStrategy
}

private const val APPLICATION = "application"
@Suppress("MagicNumber")
private val NO_CONTENT_STATUS_CODE = setOf(204, 304)
@Suppress("MagicNumber")
private val SUCCESS_RANGE = 200..299

internal fun HttpStatusCode.isSuccessStatusCode(): Boolean = value in SUCCESS_RANGE

internal fun HttpStatusCode.isNoContentStatusCode(): Boolean = value in NO_CONTENT_STATUS_CODE

internal fun contentTypeToIdentifier(ct: ContentType, existingNames: Set<String> = emptySet()): String =
    contentTypeIdentifierBase(ct).uniqueName(existingNames)

internal fun contentTypeToMethodName(ct: ContentType, existingNames: Set<String> = emptySet()): String =
    contentTypeMethodNameBase(ct).uniqueName(existingNames)

/**
 * The name of the method that sends a request body of the media type [ct], for a body whose overload would have the
 * JVM signature of another ([jvmParameterSignature]): `octetStream` in place of `invoke`, and `jsonOctetStream` in
 * place of `json`, the method of a response media type ([operator] is `false`).
 */
internal fun requestBodyMethodName(
    functionName: String,
    operator: Boolean,
    ct: ContentType,
    existingNames: Set<String>,
): String =
    (if (operator) contentTypeMethodNameBase(ct) else functionName + contentTypeIdentifierBase(ct))
        .uniqueName(existingNames)

internal fun contentTypeResponseTypeName(ct: ContentType, existingNames: Set<String> = emptySet()): String =
    "${contentTypeToIdentifier(ct, existingNames)}Response"

internal fun bodyTypeName(
    statusCode: HttpStatusCode,
    contentType: ContentType?,
    hasMultipleStatuses: Boolean,
    hasMultipleContentTypes: Boolean,
): String {
    val statusPrefix = if (hasMultipleStatuses) statusCode.toCaseName() else ""
    val contentTypeSuffix = if (hasMultipleContentTypes && contentType != null) {
        contentTypeToIdentifier(contentType)
    } else {
        ""
    }
    return "${statusPrefix}${contentTypeSuffix}Body"
}

internal fun defaultBodyTypeName(
    contentType: ContentType?,
    hasMultipleContentTypes: Boolean,
): String =
    buildString {
        append("Default")
        if (hasMultipleContentTypes && contentType != null) {
            append(contentTypeToIdentifier(contentType))
        }
        append("Body")
    }

internal fun Route.Returns.contentTypeStrategy(): ContentTypeStrategy {
    val successContentTypes = responseStatuses()
        .asSequence()
        .filter { it.isSuccessStatusCode }
        .flatMap { status ->
            status.returnType.types.keys.asSequence()
        }
        .distinctBy(ContentType::normalizedForComparison)
        .toList()
    return if (successContentTypes.size <= 1) {
        ContentTypeStrategy.SingleContentType
    } else {
        ContentTypeStrategy.SeparateMethods(successContentTypes)
    }
}

internal fun Route.Returns.responseStatuses(): List<ResponseStatus> =
    responses.map { [statusCode, returnType] -> ResponseStatus.Exact(statusCode, returnType) } +
        responseRanges.map { [range, returnType] -> ResponseStatus.Range(range, returnType) }

internal fun Route.ReturnType.preferredModel(): Model? {
    if (types.isEmpty()) return null
    val jsonEntry = types.entries.firstOrNull { it.key.match(ContentType.Application.Json) }
    return jsonEntry?.value ?: types.values.first()
}

/** The media type of [preferredModel]. */
internal fun Route.ReturnType.preferredContentType(): ContentType? {
    if (types.isEmpty()) return null
    return types.keys.firstOrNull { it.match(ContentType.Application.Json) } ?: types.keys.first()
}

internal fun Route.ReturnType.modelForContentType(contentType: ContentType): Model? {
    val mediaType = contentType.withoutParameters()
    return types.entries.firstOrNull { [key, _] ->
        val declared = key.withoutParameters()
        declared.match(mediaType) || mediaType.match(declared)
    }?.value
}

/**
 * The model this response declares under [contentType]'s media type, parameters such as `charset` aside: one status
 * may declare `application/json; charset=utf-8` and another `application/json`, both answering the same `Accept`.
 */
internal fun Route.ReturnType.modelForMediaType(contentType: ContentType): Model? {
    val mediaType = contentType.normalizedForComparison()
    return types.entries.firstOrNull { it.key.normalizedForComparison() == mediaType }?.value
}

internal fun classifyErrorStatus(
    statusCode: HttpStatusCode,
    returnType: Route.ReturnType,
): ErrorCaseStrategy {
    if (statusCode.value in NO_CONTENT_STATUS_CODE || returnType.types.isEmpty()) {
        return ErrorCaseStrategy.NoContent
    }

    val variants = returnType.types.entries
        .asSequence()
        .map { [contentType, model] -> contentType.normalizedForComparison() to model }
        .distinctBy { it.first }
        .toList()
    return when (variants.size) {
        0 -> ErrorCaseStrategy.NoContent
        1 -> ErrorCaseStrategy.SingleContentType(
            contentType = variants.single().first,
            model = variants.single().second,
        )

        else -> ErrorCaseStrategy.MultipleContentTypes(variants)
    }
}

/**
 * How the request bodies of an operation become `invoke` overloads. Bodies with the same Kotlin signature clash.
 * Those that are also sent the same way ([Route.Body.sentAs]) are chosen through a `RequestType` argument, which
 * sets their `Content-Type`. Those that are sent differently, such as a form and a multipart form of the same fields
 * or a string and a form of one string field, are never one overload: each is a method named after its media type.
 * One operation has one `RequestType`: the first such group gets it, the bodies of any other are named methods too.
 *
 * Bodies whose media type the caller supplies ([Route.Body.SetBody.callerContentTypeRange]) and have the same
 * signature are one overload, whose `contentType` argument may be in any of their ranges
 * ([callerContentTypeArgumentOrNull]).
 *
 * The Kotlin signature ([toKotlinSignature]) tells bodies apart that the JVM does not, such as bytes and a form of one
 * optional binary field: the overloads of such bodies are named after their media type when they are rendered
 * ([jvmParameterSignature], [requestBodyMethodName]).
 */
internal fun Bodies.detectSignatureClashes(config: RenderConfig): RequestBodyStrategy {
    val variants = variants().distinctBy { variant ->
        if (variant.body.isSuppliedByCaller()) variant.body.toKotlinSignature(config)
        else variant
    }
    return when (variants.size) {
        0 -> RequestBodyStrategy.SeparateOverloads(emptyList())
        1 -> RequestBodyStrategy.Single(variants.single())
        else -> {
            val signatures = variants.associateWith { variant -> variant.body.toKotlinSignature(config) }
            val signatureCounts = signatures.values.groupingBy { it }.eachCount()
            val clashing = variants.filter { variant -> signatureCounts.getValue(signatures.getValue(variant)) > 1 }
            val merged = clashing
                .groupBy { variant -> signatures.getValue(variant) to variant.body.sentAs() }
                .values
                .firstOrNull { group -> group.size > 1 }
                .orEmpty()
            val named = clashing - merged.toSet()
            if (merged.isEmpty()) {
                RequestBodyStrategy.SeparateOverloads(variants, namedAfterMediaType = named)
            } else {
                val unique = variants.filter { variant -> signatureCounts.getValue(signatures.getValue(variant)) == 1 }
                RequestBodyStrategy.ClashingWithEnum(clashing = merged, unique = unique, namedAfterMediaType = named)
            }
        }
    }
}

/**
 * How a body is sent, by its kind in the typed model: `setBody` with a value, a form of pairs, a multipart form of
 * parts, the caller's block. Two bodies of one Kotlin signature can only be one overload when this is equal: the
 * overload then sends its arguments one way, and `requestType` chooses the `Content-Type`.
 */
private fun Route.Body.sentAs(): String = when (this) {
    is Route.Body.SetBody -> "SetBody"
    is Route.Body.OverloadedBody -> "OverloadedBody"
    is Route.Body.CallerSet -> "CallerSet"
    is Route.Body.FormUrlEncoded -> "FormUrlEncoded"
    is Route.Body.Multipart.Value -> "Multipart.Value"
    is Route.Body.Multipart.Ref -> "Multipart.Ref"
}

/**
 * What the JVM compares of the parameters of two overloads: their types by position, erased. The names of the
 * parameters, their defaults and their type arguments are not part of it, and neither is nullability where the
 * nullable type is the same JVM type: `ByteArray` and `ByteArray?` are both `[B`. Nullability is kept where it is
 * another JVM type or keeps the overloads apart:
 * - `Int` is `I` and `Int?` is `Ljava/lang/Integer;`, and so for the other [JVM_PRIMITIVES];
 * - a function that takes a value class has a JVM name derived from its Kotlin parameter types, so `V` and `V?` do
 *   not clash. Whether a generated type is a value class is not known here, so its nullability is kept as well: only
 *   the types of Kotlin, kotlinx and Ktor that are no value class lose it.
 *
 * Two overloads with one signature here do not compile (`platform declaration clash`, or `conflicting overloads`).
 */
internal fun List<TypeName>.jvmParameterSignature(): List<String> = map { it.jvmErasure() }

private fun TypeName.jvmErasure(): String = when (this) {
    is ClassName -> jvmErasure(isNullable)
    is ParameterizedTypeName ->
        // An array is the one type whose element type is part of its JVM type.
        if (rawType.canonicalName == "kotlin.Array") copy(nullable = false).toString()
        else rawType.jvmErasure(isNullable)

    is LambdaTypeName -> {
        val arity = parameters.size + (if (receiver != null) 1 else 0) + (if (isSuspending) 1 else 0)
        "kotlin.Function$arity"
    }

    else -> toString()
}

private fun ClassName.jvmErasure(nullable: Boolean): String {
    val losesNullability = JVM_REFERENCE_PACKAGES.any { packageName == it || packageName.startsWith("$it.") } &&
        canonicalName !in JVM_PRIMITIVES &&
        canonicalName !in VALUE_CLASSES
    return if (nullable && !losesNullability) "$canonicalName?" else canonicalName
}

private val JVM_REFERENCE_PACKAGES = listOf("kotlin", "kotlinx", "io.ktor")

/** The types that are a JVM primitive, and boxed when nullable. */
private val JVM_PRIMITIVES = setOf(
    "kotlin.Boolean", "kotlin.Byte", "kotlin.Short", "kotlin.Int", "kotlin.Long", "kotlin.Char", "kotlin.Float",
    "kotlin.Double",
)

/** The value classes of the standard library. */
private val VALUE_CLASSES = setOf(
    "kotlin.UByte", "kotlin.UShort", "kotlin.UInt", "kotlin.ULong", "kotlin.Result", "kotlin.time.Duration",
)

/**
 * Whether the caller supplies the media type of this body, or builds the whole body: bytes under a media type range
 * ([Route.Body.SetBody.callerContentTypeRange]), and a [Route.Body.CallerSet] body. Such bodies with the same Kotlin
 * signature are one overload.
 */
internal fun Route.Body.isSuppliedByCaller(): Boolean =
    (this as? Route.Body.SetBody)?.callerContentTypeRange != null || this is Route.Body.CallerSet

internal fun Route.Body.toKotlinSignature(config: RenderConfig): String =
    when (this) {
        is Route.Body.CallerSet -> "HttpRequestBuilder.() -> Unit"

        is Route.Body.SetBody ->
            if (callerContentTypeRange == null) type.toTypeName(config).toString()
            else "${type.toTypeName(config)}|${ContentType::class.qualifiedName}"

        is Route.Body.OverloadedBody -> type.toTypeName(config).toString()

        is Route.Body.FormUrlEncoded ->
            parameters
                .asSequence()
                .map { parameter -> parameter.toKotlinSignaturePart(config) }
                .sorted()
                .joinToString(separator = "|")

        is Route.Body.Multipart.Value ->
            parameters
                .asSequence()
                .map { parameter -> parameter.toKotlinSignaturePart(config) }
                .sorted()
                .joinToString(separator = "|")

        is Route.Body.Multipart.Ref -> value.toTypeName(config).toString()
    }

private fun contentTypeIdentifierBase(ct: ContentType): String {
    val normalized = ct.toString().substringBefore(';').trim().lowercase()
    val slashIndex = normalized.indexOf('/')
    if (slashIndex < 0) return normalized.toPascalContentTypePart()

    val type = normalized.substring(0, slashIndex)
    val subtype = normalized.substring(slashIndex + 1)
    return if (type == APPLICATION) {
        subtype.toPascalContentTypePart()
    } else {
        type.toPascalContentTypePart() + subtype.toPascalContentTypePart()
    }
}

private fun contentTypeMethodNameBase(ct: ContentType): String =
    contentTypeIdentifierBase(ct).replaceFirstChar { it.lowercase() }

private fun ContentType.normalizedForComparison(): ContentType =
    ContentType.parse(toString().substringBefore(';').trim())

private fun String.toPascalContentTypePart(): String =
    replace('+', ' ')
        .splitToWords()
        .filter(String::isNotBlank)
        .joinToString(separator = "") { word ->
            word.lowercase().replaceFirstChar { char -> char.uppercase() }
        }
        .ifBlank { "Unnamed" }
        .ensureValidLeadingCharacter()

private fun String.ensureValidLeadingCharacter(): String =
    when {
        isBlank() -> "Unnamed"
        first().isDigit() -> "_$this"
        else -> this
    }

internal fun String.uniqueName(existingNames: Set<String>): String {
    if (this !in existingNames) return this
    var index = 2
    while (true) {
        val candidate = "$this$index"
        if (candidate !in existingNames) return candidate
        index++
    }
}

private fun Route.Body.Multipart.FormData.toKotlinSignaturePart(config: RenderConfig): String {
    val typeName = type.toTypeName(config).copy(nullable = false)
    val hasDefault = !isRequired || type.defaultLiteral(config) != null
    return buildString {
        append(typeName)
        if (type.isNullable) append('?')
        if (!isRequired) append('~')
        if (hasDefault) append('=')
    }
}
