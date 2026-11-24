package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.factory.server.variable.default.no.member.Api
import io.github.nomisrev.render.test.client.factory.server.variable.default.no.member.ApiServer
import io.github.nomisrev.render.test.client.factory.server.variable.default.no.member.first.Api as FirstApi
import io.github.nomisrev.render.test.client.factory.server.variable.default.no.member.first.ApiServer as FirstApiServer
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/factory-server-variable-default-no-member` goldens: a server variable whose default is
 * no member of its enum is passed by the caller, the other variables keep their defaults, and the requests go to the
 * server that results. The generated public constructors build their own client, whose engine is the
 * [RecordingEngineContainer] on the test classpath.
 */
class ServerVariableDefaultNotInEnumRuntimeTest {
    private val requests = RecordingEngineContainer.requests

    @Test
    fun theVariableWithoutADefaultIsPassedAndTheOthersKeepTheirs() {
        assertEquals(
            "https://acme.beta.eu.example.com",
            ApiServer.Account(environment = ApiServer.Account.Environment.Beta).url,
        )
        assertEquals(
            "https://other.stable.us.example.com",
            ApiServer.Account("other", ApiServer.Account.Environment.Stable, ApiServer.Account.Region.Us).url,
        )
    }

    @Test
    fun theFirstServerWithoutVariablesStaysTheDefaultServer() = runBlocking {
        Api().use { api ->
            api.ping.get()
            assertEquals("https://api.example.com/ping", requests.last())
        }
        Api(ApiServer.Account(environment = ApiServer.Account.Environment.Stable)).use { api ->
            api.ping.get()
            assertEquals("https://acme.stable.eu.example.com/ping", requests.last())
        }
    }

    @Test
    fun aFirstServerWithSuchAVariableIsChosenByTheCaller() = runBlocking {
        // There is no `FirstApi()`: its first server needs `environment`.
        FirstApi(FirstApiServer.Account(environment = FirstApiServer.Account.Environment.Beta)).use { api ->
            api.ping.get()
            assertEquals("https://acme.beta.eu.example.com/ping", requests.last())
        }
        FirstApi(FirstApiServer.ApiExample).use { api ->
            api.ping.get()
            assertEquals("https://api.example.com/ping", requests.last())
        }
    }
}
