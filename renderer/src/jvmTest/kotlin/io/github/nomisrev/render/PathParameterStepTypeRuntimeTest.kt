package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.path.parameter.step.type.Api
import io.github.nomisrev.render.test.client.path.parameter.step.type.B
import io.github.nomisrev.render.test.client.path.parameter.step.type.Last
import io.github.nomisrev.render.test.client.path.parameter.step.type.Lit
import io.github.nomisrev.render.test.client.path.parameter.step.type.Renamed
import io.github.nomisrev.render.test.client.path.parameter.step.type.Two
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/path-parameter-step-type` golden: an operation below a path parameter that is a list of
 * an inline enum is called with the enum of the parameter's step, and sends the values in the path. The generated code
 * named the enum in a class that does not declare it and did not compile.
 */
class PathParameterStepTypeRuntimeTest {
    private val requests = mutableListOf<HttpRequestData>()

    private val api = Api(
        HttpClient(
            MockEngine { request ->
                requests += request
                respond("", HttpStatusCode.NoContent)
            }
        ) {
            defaultRequest { url("https://example.com") }
        }
    )

    private val request: String
        get() = requests.last().let { "${it.method.value} ${it.url.encodedPath}" }

    @Test
    fun aParameterFollowsTheParameter() = runBlocking {
        api.b.pkg(listOf(B.PkgPath.Pkg.X, B.PkgPath.Pkg.Y)).file("f").put()
        assertEquals("PUT /b/x,y/f", request)
        assertEquals(HttpMethod.Put, requests.last().method)
    }

    @Test
    fun aLiteralFollowsTheParameter() = runBlocking {
        api.lit.pkg(listOf(Lit.PkgPath.Pkg.Y)).f.get()
        assertEquals("GET /lit/y/f", request)
    }

    @Test
    fun theParameterIsTheLastSegment() = runBlocking {
        api.last.pkg(listOf(Last.PkgPath.Pkg.X, Last.PkgPath.Pkg.Y)).get()
        assertEquals("GET /last/x,y", request)
    }

    @Test
    fun eachOfTwoParametersHasTheTypeOfItsOwnStep() = runBlocking {
        api.two.first(listOf(Two.FirstPath.First.A, Two.FirstPath.First.B))
            .second(listOf(Two.FirstPath.SecondPath.Second.D))
            .x.get()
        assertEquals("GET /two/a,b/d/x", request)
    }

    @Test
    fun aStepWithARenamedClassDeclaresTheTypeOfItsParameter() = runBlocking {
        api.renamed.pkg("s").get()
        assertEquals("GET /renamed/s", request)

        api.renamed.pkg2(listOf(Renamed.PkgPath2.Pkg.X, Renamed.PkgPath2.Pkg.Y)).file("f").put()
        assertEquals("PUT /renamed/x,y/f", request)
    }
}
