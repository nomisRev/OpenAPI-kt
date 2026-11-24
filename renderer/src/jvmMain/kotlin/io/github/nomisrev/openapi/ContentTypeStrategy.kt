@file:Suppress("TooManyFunctions")
package io.github.nomisrev.openapi

import io.github.nomisrev.openapi.parser.StatusCodeOrRange
import io.github.nomisrev.openapi.routes.Route
import io.github.nomisrev.openapi.routes.Route.Bodies
import io.github.nomisrev.openapi.routes.identifierName
import io.github.nomisrev.openapi.routes.isWildcard
import io.github.nomisrev.openapi.routes.requestMediaTypeNames
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode

internal sealed interface ContentTypeStrategy {
    data object SingleContentType : ContentTypeStrategy

    data class SeparateMethods(
        val methods: List<ResponseMediaTypeMethod>,
    ) : ContentTypeStrategy {
        /** The media type each method is named after, in the order of the document. */
        val successContentTypes: List<ContentType> get() = methods.map { it.contentType }

        fun method(contentType: ContentType): ResponseMediaTypeMethod = methods.first { it.contentType == contentType }
    }
}

/**
 * The method of an operation that accepts the response media type [contentType]: its [name], `json`, `pdf`, and the
 * name of the type it returns where the operation declares one for it, [responseTypeName], `JsonResponse`.
 */
internal data class ResponseMediaTypeMethod(
    val contentType: ContentType,
    val name: String,
) {
    val responseTypeName: String get() = "${name.replaceFirstChar { it.uppercase() }}Response"
}

/**
 * The names of the methods of the response media types [contentTypes] of one operation, in the order of the document,
 * by the rules that name the methods of request media types ([requestMediaTypeNames]): `json`, `xml`, `textPlain`,
 * `form`, `multipart`, a range by its type (`image`, `any`), and media types with one name numbered from 2
 * (`textPlain`, `textPlain2`), a media type before a range.
 *
 * A method without arguments that is named like a member of `Any` ([MembersOfAnyWithoutArguments]) would hide it,
 * which does not compile: the name of `application/to-string` is numbered too, with the first free number,
 * `toString2`.
 */
internal fun responseMediaTypeMethodNames(contentTypes: List<ContentType>): List<String> {
    val names = requestMediaTypeNames(contentTypes)
    val taken = names.toMutableSet()
    return names.map { name ->
        if (name !in MembersOfAnyWithoutArguments) name
        else generateSequence(2) { it + 1 }.map { "$name$it" }.first(taken::add)
    }
}

/** The members of `Any` that a method of a response media type, which may take no argument, would hide. */
internal val MembersOfAnyWithoutArguments: Set<String> = setOf("hashCode", "toString")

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

@Suppress("MagicNumber")
private val NO_CONTENT_STATUS_CODE = setOf(204, 304)
@Suppress("MagicNumber")
private val SUCCESS_RANGE = 200..299

internal fun HttpStatusCode.isSuccessStatusCode(): Boolean = value in SUCCESS_RANGE

internal fun HttpStatusCode.isNoContentStatusCode(): Boolean = value in NO_CONTENT_STATUS_CODE

internal fun contentTypeToIdentifier(ct: ContentType, existingNames: Set<String> = emptySet()): String =
    contentTypeIdentifierBase(ct).uniqueName(existingNames)

/**
 * The request bodies of an operation with more than one request media type, each with the name of the method that
 * sends it ([requestBodyMethodName]): the name of its media type, `json`, `xml`, `textPlain`, `octetStream`,
 * `vndFlux`, with `form` for `application/x-www-form-urlencoded` and `multipart` for `multipart/form-data`. A media
 * type range is named after its type, `image`, `application`, and the range of every media type is `any`, as in the
 * name of a response. Media types with one name, such as one media type with and without a `charset` parameter, are
 * numbered from 2 in the order of the document (`form`, `form2`), as the methods of response media types are
 * ([responseMediaTypeMethodNames]), a media type before a range ([requestMediaTypeNames]).
 */
internal fun Bodies.mediaTypeMethods(): List<Pair<Bodies.Variant, String>> =
    variants().let { variants -> variants.zip(requestMediaTypeNames(variants.map { it.contentType })) }

/**
 * The name of the method that sends the request body [mediaTypeMethod] names ([mediaTypeMethods]): that name, `form`,
 * for an operation that is otherwise `invoke` ([operator]), and after the method of a response media type
 * [functionName] its name with a capital, `jsonForm`.
 */
internal fun requestBodyMethodName(functionName: String, operator: Boolean, mediaTypeMethod: String): String =
    if (operator) mediaTypeMethod else functionName + mediaTypeMethod.replaceFirstChar { it.uppercase() }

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
        ContentTypeStrategy.SeparateMethods(
            successContentTypes.zip(responseMediaTypeMethodNames(successContentTypes), ::ResponseMediaTypeMethod)
        )
    }
}

/** The name of the type the method of the response media type [contentType] returns, see [ResponseMediaTypeMethod]. */
internal fun Route.Returns.responseTypeName(contentType: ContentType): String =
    (contentTypeStrategy() as ContentTypeStrategy.SeparateMethods).method(contentType).responseTypeName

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

/**
 * The model this response declares for [contentType], one of the media types the operation accepts: the model of that
 * media type ([modelForMediaType]), or else of the first media type range the response declares that admits it (a
 * response that declares the range of every media type answers a request that accepts JSON). A media type the
 * response declares is never the answer for a range that is accepted: `application/json` is not what the response
 * declares for the range of every media type, wherever the two stand in the document.
 */
internal fun Route.ReturnType.modelForContentType(contentType: ContentType): Model? {
    modelForMediaType(contentType)?.let { return it }
    val mediaType = contentType.withoutParameters()
    return types.entries.firstOrNull { [key, _] -> key.isWildcard() && mediaType.match(key.withoutParameters()) }?.value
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

private fun contentTypeIdentifierBase(ct: ContentType): String = ct.identifierName()

private fun ContentType.normalizedForComparison(): ContentType =
    ContentType.parse(toString().substringBefore(';').trim())

internal fun String.uniqueName(existingNames: Set<String>): String {
    if (this !in existingNames) return this
    var index = 2
    while (true) {
        val candidate = "$this$index"
        if (candidate !in existingNames) return candidate
        index++
    }
}
