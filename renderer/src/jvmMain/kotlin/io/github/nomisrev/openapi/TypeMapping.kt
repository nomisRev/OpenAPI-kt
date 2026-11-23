package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.BOOLEAN
import com.squareup.kotlinpoet.BYTE_ARRAY
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.DOUBLE
import com.squareup.kotlinpoet.FLOAT
import com.squareup.kotlinpoet.INT
import com.squareup.kotlinpoet.LONG
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.UNIT

private val HttpResponseType = ClassName("io.ktor.client.statement", "HttpResponse")
private val UuidType = ClassName("kotlin.uuid", "Uuid")
private val LocalDateType = ClassName("kotlinx.datetime", "LocalDate")
private val InstantType = ClassName("kotlin.time", "Instant")
private val JsonElementType = ClassName("kotlinx.serialization.json", "JsonElement")
private val JsonPrimitiveType = ClassName("kotlinx.serialization.json", "JsonPrimitive")
private val JsonArrayType = ClassName("kotlinx.serialization.json", "JsonArray")
private val JsonObjectType = ClassName("kotlinx.serialization.json", "JsonObject")
private val JsonNullType = ClassName("kotlinx.serialization.json", "JsonNull")
private val ListType = ClassName("kotlin.collections", "List")
private val MapType = ClassName("kotlin.collections", "Map")

@Suppress("CyclomaticComplexMethod")
fun Model.toTypeName(config: RenderConfig): TypeName = when (this) {
        is Model.ByteArray -> BYTE_ARRAY
        is Model.RawResponse -> HttpResponseType
        is Model.Collection -> {
            if ((inner as? Model.FreeFormJson)?.let { !it.isPrimitive && !it.isNull } == true) JsonArrayType
            else ListType.parameterizedBy(inner.toTypeName(config))
        }

        // Any JSON object is a `JsonObject`, like an array of any JSON is a `JsonArray`: a `Map` is for values with a
        // schema of their own. `JsonObject` holds a JSON `null` as `JsonNull`, which encodes as the `null` it was.
        is Model.Dictionary ->
            if (isAnyJsonObject) JsonObjectType
            else MapType.parameterizedBy(STRING, inner.toTypeName(config))

        is Model.Date -> LocalDateType
        is Model.DateTime -> InstantType
        is Model.DiscriminatedObject -> context.toClassName(config)
        is Model.Enum -> context.toClassName(config)
        is Model.FreeFormJson -> when {
            isPrimitive -> JsonPrimitiveType
            isObject -> JsonObjectType
            // The null type: `JsonNull` decodes `null` and nothing else, and encodes `null`.
            isNull -> JsonNullType
            else -> JsonElementType
        }
        is Model.Object -> context.toClassName(config)
        is Model.Primitive.Boolean -> BOOLEAN
        is Model.Primitive.Double -> DOUBLE
        is Model.Primitive.Float -> FLOAT
        is Model.Primitive.Int -> INT
        is Model.Primitive.Long -> LONG
        is Model.Primitive.String -> STRING
        is Model.Primitive.Unit -> UNIT
        // A reference into the body of a request or of a response of an operation has the type that operation declares.
        is Model.Reference ->
            config.requestBodyClassNames[context] ?: context.responseBodyClassName(config) ?: context.toClassName(config)
        is Model.Union -> context.toClassName(config)
        is Model.Uuid -> UuidType
    }.copy(nullable = isNullable)

fun NamingContext.toClassName(config: RenderConfig): ClassName =
    when (val root = head) {
        is NamingContext.Reference -> {
            // Unique among the schemas of the rendered tree, see [modelClassNames]; the schema's own name without one.
            val baseName = config.modelClassNames[root.name to root.classNameSuffix(config)]
                ?: (root.name.toPascalCase() + root.classNameSuffix(config))
            val simpleNames = listOf(baseName) + nested.indices.map { simpleNameAt(it, config) }
            className(config.modelPackage.toPackageName(), simpleNames)
        }

        is NamingContext.Path -> {
            // A type of a response body that a reference leads into stands where its operation declares that body.
            if (nested.firstOrNull() is NamingContext.ResponseBody && NamingContext(root, nested.take(1)) in config.responseBodyClassNames) {
                return requireNotNull(responseBodyClassName(config))
            }
            val segmentNames = root.segments.flatMap(PathSegment::toSteps)
                .mapIndexed { index, step -> step.segment.routeSegmentSimpleName(topLevel = index == 0) }
            // The classes that really declare the class of this operation, which are not always its segments: one of
            // them is renamed among its siblings, or is no class at all (a trailing slash, the path `/`).
            val nodeNames = config.pathClassNames[root.segments.pathClassKey() to root.method.value]
            val rootSegmentNames = (nodeNames ?: segmentNames).ifEmpty { listOf("Root") }
            val methodName = root.method.value.lowercase().replaceFirstChar { it.uppercase() }
            val simpleNames = rootSegmentNames.toMutableList()
            nested.forEachIndexed { index, nestedContext ->
                when (nestedContext) {
                    NamingContext.RouteBody -> {
                        simpleNames.add(methodName)
                        simpleNames.add("Body")
                    }

                    is NamingContext.MediaTypeBody -> {
                        simpleNames.add(methodName)
                        simpleNames.add(nestedContext.toSimpleName())
                    }

                    NamingContext.Response,
                    is NamingContext.ResponseBody -> {
                        simpleNames.add(methodName)
                        simpleNames.add("Response")
                    }

                    NamingContext.AdditionalProperties,
                    is NamingContext.Definition,
                    is NamingContext.DiscriminatedObjectCase,
                    is NamingContext.ObjectProperty -> simpleNames.add(simpleNameAt(index, config))
                    is NamingContext.RouteParam,
                    is NamingContext.UnionCase -> simpleNames.add(nestedContext.toSimpleName())
                }
            }
            // The classes of the path are referred to by the names they are declared with ([toPathClassName]).
            val pathClassName = ClassName(config.apiPackage.toPackageName(), rootSegmentNames)
            simpleNames.drop(rootSegmentNames.size).fold(pathClassName) { owner, name -> owner.nestedClass(sanitizeSimpleName(name)) }
        }
    }

/**
 * The simple name of the type at [index] of the nested contexts: [toSimpleName], unless it is the inline type of a
 * property that the properties of its object, or the class of that object, give another name
 * ([RenderConfig.propertyTypeNames]).
 */
internal fun NamingContext.simpleNameAt(index: Int, config: RenderConfig): String {
    val step = nested[index]
    val renamed = config.propertyTypeNames
    if (step is NamingContext.ObjectProperty && !renamed.isNullOrEmpty()) {
        renamed[NamingContext(head, nested.take(index))]?.get(step.name)?.let { return it }
    }
    return step.toSimpleName()
}

internal fun NamingContext.Nested.toSimpleName(): String =
    when (this) {
        is NamingContext.ObjectProperty -> propertyTypeName(name)
        is NamingContext.UnionCase -> value.toPascalCase()
        is NamingContext.DiscriminatedObjectCase -> discriminator.toPascalCase()
        NamingContext.AdditionalProperties -> "AdditionalProperties"
        is NamingContext.Definition -> name.toPascalCase()
        is NamingContext.RouteParam -> name.toPascalCase()
        NamingContext.RouteBody -> "Body"
        is NamingContext.MediaTypeBody -> "${mediaType}Body"
        NamingContext.Response -> "Response"
        is NamingContext.ResponseBody -> "Response"
    }

internal fun String.toPackageName(): String =
    split('.').filter(String::isNotBlank).joinToString(".") { it.sanitize() }

private fun className(packageName: String, names: List<String>): ClassName {
    val sanitizedNames = names.map(::sanitizeSimpleName)
    return ClassName(packageName, sanitizedNames.first(), *sanitizedNames.drop(1).toTypedArray())
}

internal fun sanitizeSimpleName(raw: String): String {
    val stripped = raw.replace(Regex("[^A-Za-z0-9_]"), "").ifBlank { "Unnamed" }
    return if (stripped.first().isDigit()) "_$stripped" else stripped
}
