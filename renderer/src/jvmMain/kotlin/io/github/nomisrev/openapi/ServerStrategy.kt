package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.ClassName
import io.github.nomisrev.openapi.parser.Server
import java.net.MalformedURLException
import java.net.URI
import java.net.URISyntaxException

/**
 * Describes the server configuration strategy derived from the server list:
 * - [NoServers]: no servers declared -> use a `baseUrl: String` parameter.
 * - [SingleFixed]: exactly one server with no variables -> no server type is generated.
 * - [SingleVariable]: exactly one server with variables -> produce a standalone data class (no
 *   sealed interface; the data class exposes a `url` property).
 * - [Multiple]: more than one server -> produce a sealed interface hierarchy.
 */
internal sealed interface ServerStrategy {
    data object NoServers : ServerStrategy
    data class SingleFixed(val url: String) : ServerStrategy {
        val defaultBaseUrl: String? = url.takeIf { it.isAbsoluteHttpUrl() }
    }

    data class SingleVariable(val server: Server, val serverClassName: ClassName) : ServerStrategy {
        val hasDefaultServer: Boolean
            get() {
                val variables = server.variables.orEmpty()
                if (variables.values.any { !it.hasUsableDefault() }) return false
                val url = serverVariablePlaceholder.replace(server.url) { match ->
                    variables[match.groupValues[1]]?.default ?: match.value
                }
                return url.isAbsoluteHttpUrl()
            }
    }

    data class Multiple(val servers: List<Server>, val serverClassName: ClassName) : ServerStrategy {
        /** The type of each of [servers] in the server interface, computed once for the whole list. */
        val names: ServerNames = servers.serverNames()

        /** The class of the server at [index], nested in [serverClassName] (and in its scheme-shared parent). */
        fun className(index: Int): ClassName =
            names.names[index].path.fold(serverClassName) { parent, name -> parent.nestedClass(name) }
    }
}

internal val serverVariablePlaceholder = Regex("\\{([^{}]+)}")

private fun String.isAbsoluteHttpUrl(): Boolean = try {
    val uri = URI(this)
    val http = uri.scheme.equals("https", true) || uri.scheme.equals("http", true)
    // URI.host rejects underscores in registered names such as Docker service hosts.
    http && uri.rawAuthority != null && uri.toURL().host.isNotEmpty()
} catch (_: MalformedURLException) {
    false
} catch (_: URISyntaxException) {
    false
}

/** Determine the [ServerStrategy] for this [ApiTree]. */
internal fun ApiTree.serverStrategy(config: RenderConfig): ServerStrategy {
    val rootName = rootClassName(config).simpleName
    val serverClassName = ClassName(config.apiPackage, "${rootName}Server")

    return when {
        servers.isEmpty() -> ServerStrategy.NoServers
        servers.size == 1 && servers.first().variables.isNullOrEmpty() ->
            ServerStrategy.SingleFixed(servers.first().url)

        servers.size == 1 ->
            ServerStrategy.SingleVariable(
                server = servers.first(),
                serverClassName = serverClassName,
            )

        else ->
            ServerStrategy.Multiple(
                servers = servers,
                serverClassName = serverClassName,
            )
    }
}
