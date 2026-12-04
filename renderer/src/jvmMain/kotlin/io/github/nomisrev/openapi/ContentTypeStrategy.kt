@file:Suppress("TooManyFunctions")
package io.github.nomisrev.openapi

import io.github.nomisrev.openapi.parser.StatusCodeOrRange
import io.github.nomisrev.openapi.routes.Route
import io.github.nomisrev.openapi.routes.Route.Bodies
import io.github.nomisrev.openapi.routes.identifierName
import io.github.nomisrev.openapi.routes.isSuffixRange
import io.github.nomisrev.openapi.routes.isWildcard
import io.github.nomisrev.openapi.routes.requestMediaTypeNames
import io.github.nomisrev.openapi.routes.withoutDocumentation
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode

/**
 * How the response media types of the success responses of an operation show in its methods
 * ([Route.Returns.contentTypeStrategy]).
 */
internal sealed interface ContentTypeStrategy {
    /**
     * The operation is not split by its response: it has one success media type or none, or every success media type
     * gives the same Kotlin type. Its method accepts every one of them ([Route.Returns.acceptedContentTypes]) and
     * reads the response by its `Content-Type`.
     */
    data object SingleContentType : ContentTypeStrategy

    /** The success media types give different Kotlin types: a method for each type, see [ResponseMediaTypeMethod]. */
    data class SeparateMethods(
        val methods: List<ResponseMediaTypeMethod>,
    ) : ContentTypeStrategy {
        /** The media type each method is named after, in the order of the document. */
        val successContentTypes: List<ContentType> get() = methods.map { it.contentType }

        fun method(contentType: ContentType): ResponseMediaTypeMethod = methods.first { it.contentType == contentType }

        /**
         * The method that the method named after the request media type [requestContentType] is: the one that accepts
         * that media type as a response, or else the first.
         */
        fun pairedWith(requestContentType: ContentType): ResponseMediaTypeMethod {
            val mediaType = requestContentType.normalizedForComparison()
            return methods.firstOrNull { method -> method.accepts.any { it.normalizedForComparison() == mediaType } }
                ?: methods.first()
        }
    }
}

/**
 * A method of an operation whose success media types give different Kotlin types: the media types that give one
 * type, [accepts], in the order of the document, of which [contentType] is the first. It is named after all of them
 * ([responseMediaTypeMethodNames]): [name] is `json`, `pdf`, `videoMp4OrImageWebp`. [responseTypeName] is the name of the type it returns, where the operation declares one for it:
 * - `JsonResponse` for the type of one media type;
 * - `Response` for the type several media types share, next to the types of single media types, as the request body
 *   several media types share is `Body` next to `YamlBody`;
 * - the names of its media types in alphabetical order, `JsonXmlResponse`, when there are two such types, as
 *   `JsonXmlBody` next to `CborYamlBody`.
 */
internal data class ResponseMediaTypeMethod(
    val contentType: ContentType,
    val name: String,
    val responseTypeName: String,
    val accepts: List<ContentType>,
)

/**
 * The names of the methods of the response media types of one operation, in the order of the document. Each of
 * [groups] is the media types of one method, those that give one Kotlin type. A method is named after all its media
 * types, joined with `Or` in the order of the document ([responseMediaTypeGroupName]): `json`, `pdf`,
 * `videoMp4OrImageWebp`. Methods with one name are numbered from 2 (`textPlain`, `textPlain2`), a method of media
 * types before the method of a range, as the methods of request media types are ([requestMediaTypeNames]).
 */
internal fun responseMediaTypeMethodNames(groups: List<List<ContentType>>): List<String> {
    val taken = mutableSetOf<String>()
    val names = arrayOfNulls<String>(groups.size)
    for (ranges in listOf(false, true)) {
        groups.forEachIndexed { position, group ->
            if (group.all { it.isWildcard() } != ranges) return@forEachIndexed
            val base = responseMediaTypeGroupName(group)
            var name = base
            var index = 2
            while (!taken.add(name)) name = "$base${index++}"
            names[position] = name
        }
    }
    return names.map(::requireNotNull)
}

/**
 * The name of the media types of one method of a response, before it is numbered: the name of each by the rules of
 * the request side ([requestMediaTypeNames]: `json`, `xml`, `textPlain`, `form`, `multipart`, a range by its type),
 * joined with `Or` in the order of the document, `jsonOrXml`. Media types of one name are named once.
 */
internal fun responseMediaTypeGroupName(group: List<ContentType>): String =
    group.map { requestMediaTypeNames(listOf(it)).single() }.distinct()
        .reduce { name, next -> "${name}Or${next.replaceFirstChar { it.uppercase() }}" }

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

/**
 * How the media types of a status that is no success status show in the result of an operation
 * ([classifyErrorStatus]), in every method of the operation alike.
 */
internal sealed interface ErrorCaseStrategy {
    data object NoContent : ErrorCaseStrategy

    /** One case: the status declares one media type, or media types that all give one Kotlin type. */
    data class SingleContentType(
        val contentType: ContentType,
        val model: Model,
    ) : ErrorCaseStrategy

    /** The media types give different Kotlin types: a case for each type, read by the `Content-Type` of the response. */
    data class MultipleContentTypes(
        val cases: List<MediaTypeCase>,
    ) : ErrorCaseStrategy
}

/**
 * The case of a response that is no success response for the media types that give one Kotlin type, [mediaTypes], in
 * the order of the document: it is named after the first of them, [contentType] (`JsonNotFound`,
 * `ScimJsonNotFound`), and holds its [model]. A response is the case whose media types its `Content-Type` is among.
 */
internal data class MediaTypeCase(
    val contentType: ContentType,
    val model: Model,
    val mediaTypes: List<ContentType>,
) {
    /** The name of this case of the status or `default` that is named [statusCaseName]: `JsonNotFound`. */
    fun caseName(statusCaseName: String): String = "${contentTypeToIdentifier(contentType)}$statusCaseName"
}

/**
 * The cases of this response by its media types, parameters aside: the media types that give one Kotlin type
 * ([kotlinTypeKey]) are one case. More than one case means that the response is read by its `Content-Type`.
 */
internal fun Route.ReturnType.mediaTypeCases(): List<MediaTypeCase> =
    types.entries
        .map { [contentType, model] -> contentType.normalizedForComparison() to model }
        .distinctBy { it.first }
        .groupBy { it.second.kotlinTypeKey() }
        .values
        .map { group -> MediaTypeCase(group.first().first, group.first().second, group.map { it.first }) }

/** Whether this response, which is no success response, is a case per Kotlin type of its media types. */
internal fun Route.ReturnType.hasCasePerMediaType(): Boolean = mediaTypeCases().size > 1

/**
 * The case a response of a `Content-Type` that none of [this] names is read as: the one of `application/json`, or
 * else the first.
 */
internal fun List<MediaTypeCase>.preferred(): MediaTypeCase =
    firstOrNull { case -> case.mediaTypes.any { it.match(ContentType.Application.Json) } } ?: first()

/**
 * The media types that say which of these cases a response is, each with its case: a media type before a range,
 * which admits the media types of the other cases too.
 */
internal fun List<MediaTypeCase>.byMediaType(): List<Pair<ContentType, MediaTypeCase>> =
    flatMap { case -> case.mediaTypes.map { it to case } }.sortedBy { it.first.isWildcard() }

/**
 * Whether a status of this operation that is no success status, a range of them, or `default` is a case per Kotlin
 * type of its media types: the result of the operation is then a sealed type also with one response.
 */
internal fun Route.Returns.hasCasePerMediaType(): Boolean =
    responseStatuses().any { !it.isSuccessStatusCode && it.returnType.hasCasePerMediaType() } ||
        default?.hasCasePerMediaType() == true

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
 * The name of the method that sends the request body [mediaTypeMethod] names ([mediaTypeMethods]) and accepts what
 * the method [accepting] of a response media type does: the name of the request media type, `json`, when the
 * operation has no method per response media type ([accepting] is `null`) or when that method is the one [paired]
 * with the request media type ([ContentTypeStrategy.SeparateMethods.pairedWith]), and `jsonAcceptingPdf` for every
 * other response.
 */
internal fun requestBodyMethodName(mediaTypeMethod: String, accepting: String?, paired: Boolean): String =
    if (accepting == null || paired) mediaTypeMethod else "${mediaTypeMethod}Accepting${accepting.replaceFirstChar { it.uppercase() }}"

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

/**
 * Whether this operation has a method per response media type, decided by its success responses (`2XX` statuses and
 * ranges; the media types of other statuses and of `default` are read by their `Content-Type` in every method):
 * - Every success media type gives the same Kotlin type: no. The whole result counts: the type each success status
 *   declares for the media type ([returnTypeKey]).
 * - Otherwise the media types that give one type are one method ([ResponseMediaTypeMethod]), in the order of the
 *   document, named after all of them (`videoMp4OrImageWebp`). Methods with one name are numbered ([responseMediaTypeMethodNames]).
 */
internal fun Route.Returns.contentTypeStrategy(): ContentTypeStrategy {
    val successContentTypes = successContentTypes()
    if (successContentTypes.size <= 1) return ContentTypeStrategy.SingleContentType
    val groups = successContentTypes.groupBy { returnTypeKey(it) }.values.toList()
    if (groups.size == 1) return ContentTypeStrategy.SingleContentType
    val names = responseMediaTypeMethodNames(groups)
    val shared = groups.count { it.size > 1 }
    val methods = groups.zip(names) { group, name ->
        val typeName = when {
            group.size == 1 -> name.replaceFirstChar { it.uppercase() }
            shared == 1 -> ""
            else -> group.map { mediaType -> requestMediaTypeNames(listOf(mediaType)).single().replaceFirstChar { it.uppercase() } }
                .sorted().joinToString("")
        }
        ResponseMediaTypeMethod(contentType = group.first(), name = name, responseTypeName = "${typeName}Response", accepts = group)
    }
    val direct = responses.values.singleOrNull()?.takeUnless { needsSealedInterface() }
        ?: return ContentTypeStrategy.SeparateMethods(methods)
    // Pointer targets have their own naming context. Keep the negotiated methods, but declare equal payloads once.
    if (direct.types.values.none { it.responseBodyContext() != null }) return ContentTypeStrategy.SeparateMethods(methods)
    val inlineGroups = methods.mapNotNull { method ->
        val model = direct.modelForMediaType(method.contentType)?.takeIf { it.isRouteInlineModel() }
        model?.normalizedForSharingKey()?.let { it to method }
    }.groupBy({ it.first }, { it.second })
    val sharedNames = buildMap {
        for (group in inlineGroups.values.filter { it.size > 1 }) {
            val name = if (group.size == methods.size) "Response" else group.first().responseTypeName
            group.forEach { put(it.contentType, name) }
        }
    }
    return ContentTypeStrategy.SeparateMethods(methods.map { method ->
        sharedNames[method.contentType]?.let { method.copy(responseTypeName = it) } ?: method
    })
}

/** The media types of the success responses of this operation, parameters aside, in the order of the document. */
internal fun Route.Returns.successContentTypes(): List<ContentType> =
    responseStatuses()
        .asSequence()
        .filter { it.isSuccessStatusCode }
        .flatMap { status -> status.returnType.types.keys.asSequence() }
        .distinctBy(ContentType::normalizedForComparison)
        .toList()

/** The success representations handled by this particular generated method. */
internal fun Route.Returns.methodSuccessContentTypes(contentType: ContentType?): List<ContentType> =
    when (val strategy = contentTypeStrategy()) {
        is ContentTypeStrategy.SeparateMethods -> contentType?.let { strategy.method(it).accepts }.orEmpty()
        ContentTypeStrategy.SingleContentType -> successContentTypes()
    }

private fun List<ContentType>.forAcceptHeader(): List<ContentType> =
    if (none { it.isSuffixRange() }) this else mapNotNull { type ->
        when {
            !type.isSuffixRange() -> type
            any { !it.isWildcard() } -> null
            else -> ContentType(type.contentType, "*")
        }
    }.sortedBy { it.isWildcard() }.distinct()

/** Prefer the selected success representations over media types used only for errors or the default response. */
internal fun Route.Returns.acceptedContentTypes(contentType: ContentType?): List<ContentType> {
    val success = methodSuccessContentTypes(contentType).forAcceptHeader()
    val otherResponses = responseStatuses().filterNot { it.isSuccessStatusCode }.map { it.returnType } + listOfNotNull(default)
    val additional = otherResponses.flatMap { it.types.keys }.forAcceptHeader()
        .distinctBy(ContentType::normalizedForComparison)
        .filterNot { mediaType -> success.any { it.normalizedForComparison() == mediaType.normalizedForComparison() } }
    return if (success.isEmpty()) additional else success + additional.map { it.withParameter("q", "0.9") }
}

/**
 * What decides the type of the result of the method that accepts the success media type [contentType]: the type each
 * success status declares for it ([kotlinTypeKey]), that the status has no content, or that it does not declare the
 * media type, in which case the result has no case for the status.
 */
private fun Route.Returns.returnTypeKey(contentType: ContentType): List<Any> =
    responseStatuses().filter { it.isSuccessStatusCode }.map { status ->
        val model = when (status) {
            is ResponseStatus.Exact -> status.returnType.modelForMediaType(contentType)
            is ResponseStatus.Range -> status.returnType.modelForContentType(contentType)
        }
        when {
            status.returnType.types.isEmpty() -> "no content"
            model == null -> "not declared"
            else -> model.kotlinTypeKey()
        }
    }

/**
 * Equal for two models that are one Kotlin type in the result of an operation: the same primitive, the same
 * component, a list or a map of one type, or inline types that are equal, their descriptions and titles aside, which
 * the operation then declares once (they have one name, `Response`). A constraint or a default of a primitive does
 * not make another type.
 */
private fun Model.kotlinTypeKey(): Any = when (this) {
    is Model.Collection -> listOf("List", inner.kotlinTypeKey(), isNullable)
    is Model.Dictionary -> listOf("Map", inner.kotlinTypeKey(), isNullable)
    is Model.Reference -> listOf("Reference", context, isNullable)
    is Model.ContextHolder -> withoutDocumentation()
    else -> listOf(this::class, isNullable)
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

    val cases = returnType.mediaTypeCases()
    return when (cases.size) {
        0 -> ErrorCaseStrategy.NoContent
        1 -> ErrorCaseStrategy.SingleContentType(
            contentType = requireNotNull(returnType.preferredContentType()).normalizedForComparison(),
            model = requireNotNull(returnType.preferredModel()),
        )

        else -> ErrorCaseStrategy.MultipleContentTypes(cases)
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
