package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.ApiTree
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.UnionDispatch
import io.github.nomisrev.openapi.renderWithDiagnostics
import io.github.nomisrev.openapi.routes.Route
import io.github.nomisrev.openapi.routes.SchemaContext
import io.github.nomisrev.openapi.toFileSpec
import io.ktor.http.HttpMethod
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

/**
 * A union that `toApiTree` did not build has no decision ([Model.Union.decision]). The renderer computes it from the
 * models it renders, as `toApiTree` does, and warns where it cannot know what a case admits.
 */
val unionDecisionComputedSpec by testSuite {
    fun string() = Model.Primitive.String(null, null, null, false, null)
    fun int() = Model.Primitive.Int(null, null, null, false, null)

    fun union(name: String, vararg cases: Model): Model.OneOf = Model.OneOf(
        context = NamingContext.reference(name, SchemaContext.Null),
        cases = cases.map { Model.Union.Case(it, emptySet()) },
        default = null,
        description = null,
        title = null,
        dispatch = UnionDispatch.Structural,
        isNullable = false,
    )

    fun tree(vararg models: Model): ApiTree =
        ApiTree(name = "Api", operations = emptyMap<HttpMethod, Route>(), children = emptyList(), models = models.toList())

    test("a union without a decision is rendered from the decision the renderer computes") {
        val result = tree(union("Id", string(), int())).renderWithDiagnostics(config)

        val code = result.files.joinToString("\n") { it.toString() }
        assertTrue("value is JsonPrimitive && value.isString -> CaseString(" in code, code)
        assertTrue("attemptDeserialize(" !in code.substringAfter("override fun deserialize").substringBefore("override fun serialize"), code)
        assertEquals(emptyList(), result.diagnostics.map { it.message })
    }

    test("cases that admit the same values are reported, as they are for a union of a document") {
        val result = tree(union("Id", string(), string(), int())).renderWithDiagnostics(config)

        val messages = result.diagnostics.map { it.message }
        assertEquals(1, messages.count { "admit the same values" in it }, messages.toString())
    }

    test("a case that refers to a model that is not rendered is reported: nothing is known about its values") {
        val missing = Model.Reference(NamingContext.reference("Missing", SchemaContext.Null), null, false, null)
        val result = tree(union("Id", string(), missing)).renderWithDiagnostics(config)

        val messages = result.diagnostics.map { it.message }
        assertEquals(
            listOf(
                "Union 'Id': 'Missing' is not among the models that are generated, so nothing is known about the " +
                    "values it admits. Its case is read as one that admits any value, and may be selected for a " +
                    "value that another case reads."
            ),
            messages.filter { "Missing" in it },
        )
    }

    test("a union rendered on its own is rendered from the decision of the models of the config") {
        val code = union("Id", string(), int()).toFileSpec(config).toString()

        assertTrue("value is JsonPrimitive && value.isString -> CaseString(" in code, code)
    }
}
