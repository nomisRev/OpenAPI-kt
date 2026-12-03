package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.STRING
import io.github.nomisrev.openapi.parser.Server
import io.github.nomisrev.openapi.routes.Route
import java.net.URI

private val AttributeKey = ClassName("io.ktor.util", "AttributeKey")
private val EncodedPath = MemberName("io.ktor.http", "encodedPath")
private val Variable = Regex("\\{([^{}]+)}")

/** Preserve the alternative list as a group. Its first URL supplies the default, using server variable defaults. */
internal data class OperationServer(val urls: List<String>) {
    val defaultUrl: String? = urls.first().takeIf { it.startsWith("https://", true) || it.startsWith("http://", true) }
    private val keyName = urls.joinToString(" | ", prefix = "OpenAPI servers: ")
    val key: CodeBlock get() = CodeBlock.of("%T<%T>(%S)", AttributeKey, String::class, keyName)

    fun parameterName(): String {
        val host = defaultUrl?.let { runCatching { URI(it).host }.getOrNull() }
        val label = host?.substringBefore('.')?.toPathParameterName().orEmpty()
        return (label.takeIf { it.firstOrNull()?.isLetter() == true } ?: "server") + "Url"
    }

    /** Takes an already encoded operation path. Writing encodedPath retains the server's query and port. */
    fun urlFunction(): FunSpec = FunSpec.builder("__operationUrl")
        .addModifiers(KModifier.PRIVATE)
        .addParameter("path", String::class)
        .returns(ClassName("io.ktor.http", "Url"))
        .apply {
            val fallback = defaultUrl?.let { CodeBlock.of("%S", it) } ?: CodeBlock.of(
                "error(%S)", "Supply an absolute URL for the operation server '${urls.first()}' in the client constructor."
            )
            addStatement("val base = %N.attributes.getOrNull(%L) ?: %L", ClientStateName, key, fallback)
            addStatement("require(base.startsWith(%S, true) || base.startsWith(%S, true)) { %S }",
                "https://", "http://", "The operation server requires an absolute HTTP(S) URL.")
            addStatement("val url = %M(base)", MemberName("io.ktor.http", "URLBuilder"))
            addStatement("url.%M = url.%M.removeSuffix(%S) + %S + path", EncodedPath, EncodedPath, "/", "/")
            addStatement("return url.build()")
        }.build()
}

internal fun Route.operationServer(): OperationServer? =
    servers.takeIf { it.isNotEmpty() }?.let { OperationServer(it.map(Server::defaultOperationUrl)) }

private fun Server.defaultOperationUrl(): String = Variable.replace(url) { match ->
    variables?.get(match.groupValues[1])?.default ?: match.value
}

/** Additional overloads keep existing constructor signatures (including positional configuration lambdas) callable. */
internal fun ApiTree.operationServerConstructors(config: RenderConfig, constructors: List<FunSpec>): List<FunSpec> {
    val servers = linkedSetOf<OperationServer>()
    forEachOperation(config) { _, route, _ -> route.operationServer()?.let(servers::add) }
    if (servers.isEmpty()) return constructors
    val taken = mutableSetOf("baseUrl")
    val parameters = servers.associateWith { server ->
        val base = server.parameterName()
        val name = if (taken.add(base)) base else generateSequence(2) { it + 1 }.map { "$base$it" }.first(taken::add)
        ParameterSpec.builder(name, STRING.copy(nullable = server.defaultUrl == null)).apply {
            if (server.defaultUrl == null) defaultValue("null") else defaultValue("%S", server.defaultUrl)
        }.build()
    }
    return constructors + constructors.map { original ->
        FunSpec.constructorBuilder()
            .addParameter(original.parameters.first())
            .addParameters(parameters.values)
            .addParameters(original.parameters.drop(1))
            .callThisConstructor(original.parameters.map { CodeBlock.of("%N", it) })
            .apply {
                for ([server, parameter] in parameters) {
                    if (server.defaultUrl == null) beginControlFlow("if (%N != null)", parameter)
                    addStatement("%N.attributes.put(%L, %N)", ClientStateName, server.key, parameter)
                    if (server.defaultUrl == null) endControlFlow()
                }
            }.build()
    }
}

internal fun ApiTree.operationServerDiagnostics(config: RenderConfig): List<GenerationDiagnostic> = buildList {
    forEachOperation(config) { method, route, _ ->
        val server = route.operationServer()
        if (server != null && server.defaultUrl == null) {
            add(GenerationDiagnostic(GenerationDiagnosticSeverity.Warning,
                "${method.value} ${route.documentPath} declares server '${server.urls.first()}'. " +
                    "Supply its absolute HTTP(S) URL in the client constructor to call this operation."))
        }
    }
}
