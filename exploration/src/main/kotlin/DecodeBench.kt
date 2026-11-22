package exploration

import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.UnionDispatch
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.toApiTree
import io.github.nomisrev.openapi.toClassName
import java.io.File
import java.net.URLClassLoader
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.serializer

/**
 * How long the generated models of a document take to decode, for comparing two generators on the same payloads.
 *
 * `sample <spec.json> <classes> <model package> <payloads.json>` writes one JSON value per component schema of the
 * document that the compiled models in `<classes>` decode: a value with every property the schema declares, three
 * levels deep, and one case of each union in turn. `time <classes> <payloads.json> [rounds]` decodes those payloads
 * with the models in `<classes>` and prints how many decode and the time of one pass over all of them (the minimum
 * and the median of the rounds, after a warm-up). Sample with the models of the generator before a change, and time
 * both: the payloads are the same.
 */
fun main(args: Array<String>) = when (args.getOrNull(0)) {
    "sample" -> sample(File(args[1]), File(args[2]), args[3], File(args[4]))
    "time" -> time(File(args[1]), File(args[2]), args.getOrNull(3)?.toInt() ?: 30)
    else -> error("Usage: sample <spec.json> <classes> <model package> <payloads.json> | time <classes> <payloads.json> [rounds]")
}

private fun loader(classes: File): ClassLoader =
    URLClassLoader(arrayOf(classes.toURI().toURL()), Samples::class.java.classLoader)

@Suppress("UNCHECKED_CAST")
private fun serializerOrNull(loader: ClassLoader, className: String): KSerializer<Any?>? =
    try {
        serializer(Class.forName(className, true, loader)) as KSerializer<Any?>
    } catch (e: Exception) {
        null
    } catch (e: LinkageError) {
        null
    }

private fun decodes(serializer: KSerializer<Any?>, text: String): Boolean =
    try {
        Json.decodeFromString(serializer, text)
        true
    } catch (e: Exception) {
        false
    }

private fun sample(spec: File, classes: File, modelPackage: String, output: File) = runBlocking {
    val tree = OpenAPI.fromJson(spec.readText()).toApiTree()
    val config = RenderConfig(modelPackage = modelPackage, apiPackage = modelPackage)
    val named = buildMap {
        tree.models.forEach { model ->
            if (model is Model.ContextHolder && model !is Model.Reference) put(model.context, model)
            if (model is Model.DiscriminatedObject) model.subtypes.forEach { put(it.context, it) }
        }
    }
    val samples = Samples(named)
    val loader = loader(classes)
    var schemas = 0
    var noClass = 0
    var noSample = 0
    val payloads = tree.models.mapNotNull { model ->
        if (model !is Model.ContextHolder || model is Model.Reference || model.context.nested.isNotEmpty()) return@mapNotNull null
        schemas++
        val className = model.context.toClassName(config).reflectionName()
        val serializer = serializerOrNull(loader, className) ?: return@mapNotNull null.also { noClass++ }
        val value = samples.sample(model, 0, emptySet()) ?: return@mapNotNull null.also { noSample++ }
        val text = value.toString()
        if (!decodes(serializer, text)) return@mapNotNull null
        buildJsonObject { put("class", className); put("json", text) }
    }
    output.writeText(JsonArray(payloads).toString())
    println(
        "schemas $schemas, payloads that decode ${payloads.size}, without a class $noClass, without a sample $noSample, " +
            "bytes ${payloads.sumOf { it.getValue("json").toString().length }}"
    )
}

private fun time(classes: File, input: File, rounds: Int) {
    val loader = loader(classes)
    val payloads = Json.parseToJsonElement(input.readText()).jsonArray.map { it.jsonObject }
    val failures = mutableListOf<String>()
    val decodable = payloads.mapNotNull { payload ->
        val className = (payload.getValue("class") as JsonPrimitive).content
        val text = (payload.getValue("json") as JsonPrimitive).content
        val serializer = serializerOrNull(loader, className)
        if (serializer == null || !decodes(serializer, text)) null.also { failures += className } else serializer to text
    }
    fun pass() = decodable.forEach { (serializer, text) -> Json.decodeFromString(serializer, text) }
    repeat(rounds) { pass() }
    val millis = List(rounds) {
        val start = System.nanoTime()
        pass()
        (System.nanoTime() - start) / 1_000_000.0
    }.sorted()
    println(
        "payloads ${payloads.size}, decode ${decodable.size}, fail ${failures.size}" +
            (if (failures.isEmpty()) "" else " (${failures.take(10).joinToString()})") +
            ", one pass: min ${"%.2f".format(millis.first())} ms, median ${"%.2f".format(millis[millis.size / 2])} ms"
    )
}

/** A JSON value for a model: every property it declares down to [MaxDepth], then only the required ones. */
private class Samples(private val named: Map<NamingContext, Model>) {
    private var turn = 0

    private fun resolve(reference: Model.Reference): Model? =
        named[reference.context] ?: (reference.context.head as? NamingContext.Reference)?.name?.let { name ->
            named.entries.firstOrNull { (context, _) ->
                (context.head as? NamingContext.Reference)?.name == name && context.nested == reference.context.nested
            }?.value
        }

    @Suppress("CyclomaticComplexMethod")
    fun sample(model: Model, depth: Int, path: Set<NamingContext>): JsonElement? = when (model) {
        is Model.Reference -> if (model.context in path) null else resolve(model)?.let { sample(it, depth, path + model.context) }
        is Model.Object -> objectSample(model, depth, path)
        is Model.DiscriminatedObject -> model.subtypes.firstNotNullOfOrNull { subtype ->
            (objectSample(subtype, depth, path) as? JsonObject)?.let { sample ->
                val case = (subtype.context.nested.lastOrNull() as? NamingContext.DiscriminatedObjectCase)?.discriminator
                val tag = model.caseTags[case]?.firstOrNull() ?: case
                if (tag == null || model.discriminator in sample) sample
                else JsonObject(mapOf(model.discriminator to JsonPrimitive(tag)) + sample)
            }
        }
        is Model.Union -> {
            val start = turn++
            model.cases.indices.firstNotNullOfOrNull { offset ->
                val case = model.cases[(start + offset) % model.cases.size]
                val sample = sample(case.model, depth, path)
                val property = when (val dispatch = model.dispatch) {
                    is UnionDispatch.NativeDiscriminator -> dispatch.propertyName
                    is UnionDispatch.TaggedCustom -> dispatch.propertyName
                    UnionDispatch.Structural -> null
                }
                val tag = case.discriminatorValues.firstOrNull()
                if (sample is JsonObject && property != null && tag != null && property !in sample) {
                    JsonObject(mapOf(property to JsonPrimitive(tag)) + sample)
                } else sample
            }
        }
        is Model.Collection -> sample(model.inner, depth + 1, path)?.let { JsonArray(listOf(it, it)) }
        is Model.Dictionary -> sample(model.inner, depth + 1, path)?.let { JsonObject(mapOf("a" to it, "b" to it)) }
        is Model.Enum -> model.values.firstNotNullOfOrNull { value ->
            when (value) {
                is Model.EnumValue.String -> JsonPrimitive(value.value)
                is Model.EnumValue.Int -> JsonPrimitive(value.value)
                is Model.EnumValue.Long -> JsonPrimitive(value.value)
                is Model.EnumValue.Float -> JsonPrimitive(value.value)
                is Model.EnumValue.Double -> JsonPrimitive(value.value)
                is Model.EnumValue.Boolean -> JsonPrimitive(value.value)
                is Model.EnumValue.Null -> null
            }
        }
        is Model.Primitive.String -> JsonPrimitive("text")
        is Model.Primitive.Int -> JsonPrimitive(1)
        is Model.Primitive.Long -> JsonPrimitive(2L)
        is Model.Primitive.Float -> JsonPrimitive(1.5)
        is Model.Primitive.Double -> JsonPrimitive(2.5)
        is Model.Primitive.Boolean -> JsonPrimitive(true)
        is Model.Primitive.Unit -> JsonObject(emptyMap())
        is Model.Uuid -> JsonPrimitive("123e4567-e89b-12d3-a456-426614174000")
        is Model.Date -> JsonPrimitive("2024-01-02")
        is Model.DateTime -> JsonPrimitive("2024-01-02T03:04:05Z")
        is Model.ByteArray, is Model.RawResponse -> JsonArray(listOf(JsonPrimitive(1), JsonPrimitive(2)))
        is Model.FreeFormJson -> when {
            model.isObject -> JsonObject(mapOf("k" to JsonPrimitive("v")))
            model.isNull -> JsonNull
            model.isPrimitive -> JsonPrimitive("p")
            else -> JsonObject(mapOf("any" to JsonArray(listOf(JsonPrimitive(1), JsonPrimitive("x")))))
        }
    }

    private fun objectSample(model: Model.Object, depth: Int, path: Set<NamingContext>): JsonElement? {
        if (model.isTransparentWrapper && model.properties.size == 1) {
            return sample(model.properties.values.single().model, depth, path)
        }
        val properties = linkedMapOf<String, JsonElement>()
        model.properties.forEach { (name, property) ->
            if (property.isRequired) properties[name] = sample(property.model, depth + 1, path) ?: return null
            else if (depth < MaxDepth) sample(property.model, depth + 1, path)?.let { properties[name] = it }
        }
        return JsonObject(properties)
    }

    private companion object {
        const val MaxDepth = 3
    }
}
