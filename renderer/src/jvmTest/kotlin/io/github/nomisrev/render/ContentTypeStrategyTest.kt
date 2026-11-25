package io.github.nomisrev.render

import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.MediaTypeCase
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.acceptedContentTypes
import io.github.nomisrev.openapi.classifyErrorStatus
import io.github.nomisrev.openapi.contentTypeToIdentifier
import io.github.nomisrev.openapi.contentTypeStrategy
import io.github.nomisrev.openapi.mediaTypeMethods
import io.github.nomisrev.openapi.preferredContentType
import io.github.nomisrev.openapi.preferredModel
import io.github.nomisrev.openapi.requestBodyMethodName
import io.github.nomisrev.openapi.responseMediaTypeMethodNames
import io.github.nomisrev.openapi.routes.Route
import io.github.nomisrev.openapi.routes.SchemaContext
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ContentTypeStrategyTest {
    private val config = RenderConfig(
        modelPackage = "io.github.nomisrev.render.test.model",
        apiPackage = "io.github.nomisrev.render.test.api",
        targets = setOf(KmpTarget.JVM),
    )

    @Test
    fun `a media type range is not preferred as the JSON response`() {
        val text = Model.Primitive.String(default = null, description = null, constraint = null, isNullable = false, title = null)
        val bytes = Model.ByteArray(description = null, isNullable = false, title = null)
        for (range in listOf(ContentType.Any, ContentType.Application.Any)) {
            val returnType = Route.ReturnType(
                types = linkedMapOf(range to bytes, ContentType.parse("application/json; charset=utf-8") to text),
                extensions = emptyMap(),
            )

            assertEquals(ContentType.parse("application/json; charset=utf-8"), returnType.preferredContentType())
            assertEquals(text, returnType.preferredModel())
        }
    }

    @Test
    fun `content type naming examples`() {
        val cases = listOf(
            ContentType.parse("application/json; charset=utf-8") to "Json",
            ContentType.parse("application/xml") to "Xml",
            ContentType.parse("application/octet-stream") to "OctetStream",
            ContentType.parse("text/plain") to "TextPlain",
            ContentType.parse("image/png") to "ImagePng",
            ContentType.parse("application/sarif+json") to "SarifJson",
            ContentType.parse("application/vnd.github.v3.star+json") to "VndGithubV3StarJson",
            ContentType.parse("application/vnd.github.object") to "VndGithubObject",
            ContentType.parse("text/event-stream") to "TextEventStream",
            ContentType.parse("image/*") to "Image",
            ContentType.parse("video/*") to "Video",
            ContentType.parse("audio/*") to "Audio",
            ContentType.parse("font/*") to "Font",
            ContentType.parse("model/*") to "Model",
            ContentType.parse("message/*") to "Message",
            ContentType.parse("text/*; charset=utf-8") to "Text",
            ContentType.parse("multipart/*") to "Multipart",
            ContentType.Application.Any to "Application",
            ContentType.Any to "Any",
        )

        cases.forEach { [contentType, expected] ->
            assertEquals(expected, contentTypeToIdentifier(contentType))
            assertEquals(listOf(expected.replaceFirstChar { it.lowercase() }), responseMediaTypeMethodNames(listOf(listOf(contentType))))
        }
    }

    @Test
    fun `content type naming collision handling appends numeric suffixes`() {
        assertEquals("Json2", contentTypeToIdentifier(ContentType.Application.Json, setOf("Json")))
        assertEquals(
            listOf("textPlain", "json", "textPlain2", "any", "form", "multipart"),
            responseMediaTypeMethodNames(
                listOf("text/plain", "application/json", "application/text-plain", "*/*", "application/x-www-form-urlencoded", "multipart/form-data")
                    .map { listOf(ContentType.parse(it)) },
            ),
        )
        // A method of several media types is named after all of them; one name is said once, and two methods of one name are numbered.
        assertEquals(
            listOf("videoMp4OrImageWebp", "json", "textPlain", "videoMp4OrImageWebp2"),
            responseMediaTypeMethodNames(
                listOf(
                    listOf("video/mp4", "image/webp"),
                    listOf("application/json"),
                    listOf("text/plain", "application/text-plain"),
                    listOf("application/video-mp4", "application/image-webp"),
                ).map { group -> group.map(ContentType::parse) },
            ),
        )
        assertEquals(
            "VndGithubV3StarJson3",
            contentTypeToIdentifier(
                ContentType.parse("application/vnd.github.v3.star+json"),
                setOf("VndGithubV3StarJson", "VndGithubV3StarJson2"),
            ),
        )
    }

    @Test
    fun `response strategy ignores non-success statuses and deduplicates success content types`() {
        val returns = routeReturns(
            HttpStatusCode.OK to returnType(ContentType.Application.Json to stringModel()),
            HttpStatusCode.Created to returnType(ContentType.Application.Json to stringModel()),
            HttpStatusCode.NotFound to returnType(ContentType.parse("application/xml") to stringModel()),
        )

        assertEquals(io.github.nomisrev.openapi.ContentTypeStrategy.SingleContentType, returns.contentTypeStrategy())
    }

    @Test
    fun `response strategy switches to separate methods when success content types differ`() {
        val returns = routeReturns(
            HttpStatusCode.OK to returnType(ContentType.Application.Json to stringModel()),
            HttpStatusCode.Created to returnType(ContentType.parse("application/xml") to stringModel()),
            HttpStatusCode.NotFound to returnType(ContentType.parse("application/problem+json") to stringModel()),
        )

        assertEquals(
            listOf(ContentType.Application.Json to "json", ContentType.parse("application/xml") to "xml"),
            (returns.contentTypeStrategy() as io.github.nomisrev.openapi.ContentTypeStrategy.SeparateMethods)
                .methods.map { it.contentType to it.name },
        )
    }

    @Test
    fun `error case classification covers no content single and multiple content types`() {
        assertEquals(
            io.github.nomisrev.openapi.ErrorCaseStrategy.NoContent,
            classifyErrorStatus(
                HttpStatusCode.NoContent,
                returnType(ContentType.Application.Json to stringModel()),
            ),
        )
        assertEquals(
            io.github.nomisrev.openapi.ErrorCaseStrategy.NoContent,
            classifyErrorStatus(
                HttpStatusCode.NotModified,
                returnType(ContentType.Application.Json to stringModel()),
            ),
        )
        assertEquals(
            io.github.nomisrev.openapi.ErrorCaseStrategy.SingleContentType(
                contentType = ContentType.Application.Json,
                model = stringModel(),
            ),
            classifyErrorStatus(
                HttpStatusCode.BadRequest,
                returnType(ContentType.Application.Json to stringModel()),
            ),
        )
        assertEquals(
            io.github.nomisrev.openapi.ErrorCaseStrategy.MultipleContentTypes(
                cases = listOf(
                    MediaTypeCase(ContentType.Application.Json, stringModel(), listOf(ContentType.Application.Json)),
                    ContentType.parse("application/scim+json").let { MediaTypeCase(it, referenceModel("ScimError"), listOf(it)) },
                ),
            ),
            classifyErrorStatus(
                HttpStatusCode.BadRequest,
                returnType(
                    ContentType.Application.Json to stringModel(),
                    ContentType.parse("application/scim+json") to referenceModel("ScimError"),
                ),
            ),
        )
        // Media types of one Kotlin type are one case, read as the body of JSON.
        assertEquals(
            io.github.nomisrev.openapi.ErrorCaseStrategy.SingleContentType(
                contentType = ContentType.Application.Json,
                model = referenceModel("ScimError"),
            ),
            classifyErrorStatus(
                HttpStatusCode.BadRequest,
                returnType(
                    ContentType.parse("application/scim+json") to referenceModel("ScimError"),
                    ContentType.Application.Json to referenceModel("ScimError"),
                ),
            ),
        )
    }

    @Test
    fun `request bodies of several media types are named after their media type`() {
        val form = formUrlEncoded(formData("name", stringModel()))
        val charset = ContentType.Application.FormUrlEncoded.withParameter("charset", "utf-8")
        val bodies = bodies(
            ContentType.Application.Json to setBody(ContentType.Application.Json, referenceModel("User")),
            ContentType.Application.Xml to setBody(ContentType.Application.Xml, referenceModel("User")),
            ContentType.Text.Plain to setBody(ContentType.Text.Plain, stringModel()),
            ContentType.parse("text/x-markdown") to setBody(ContentType.parse("text/x-markdown"), stringModel()),
            ContentType.Application.OctetStream to setBody(ContentType.Application.OctetStream, stringModel()),
            ContentType.parse("application/vnd.flux") to setBody(ContentType.parse("application/vnd.flux"), stringModel()),
            ContentType.parse("application/merge-patch+json") to
                setBody(ContentType.parse("application/merge-patch+json"), referenceModel("User")),
            ContentType.Application.FormUrlEncoded to form,
            charset to formUrlEncoded(formData("name", stringModel())),
            ContentType.MultiPart.FormData to multipartValue(formData("name", stringModel())),
            ContentType.parse("multipart/mixed") to multipartValue(formData("name", stringModel())),
            ContentType.parse("application/json; charset=utf-8") to
                setBody(ContentType.parse("application/json; charset=utf-8"), referenceModel("User")),
        )

        val methods = bodies.mediaTypeMethods()
        assertEquals(bodies.variants(), methods.map { it.first })
        assertEquals(
            listOf(
                "json", "xml", "textPlain", "textXMarkdown", "octetStream", "vndFlux", "mergePatchJson", "form",
                "form2", "multipart", "multipartMixed", "json2",
            ),
            methods.map { it.second },
        )
    }

    @Test
    fun `a media type range is a method named after its type, and multipart form data keeps multipart`() {
        val bytes = Model.ByteArray(description = null, isNullable = false, title = null)
        fun names(vararg mediaTypes: String): List<String> =
            bodies(*mediaTypes.map { ContentType.parse(it).let { type -> type to setBody(type, bytes) } }.toTypedArray())
                .mediaTypeMethods().map { it.second }

        assertEquals(listOf("image", "video"), names("image/*", "video/*"))
        assertEquals(listOf("any", "json"), names("*/*", "application/json"))
        assertEquals(listOf("application", "textPlain"), names("application/*", "text/plain"))
        assertEquals(listOf("multipart", "json"), names("multipart/*", "application/json"))
        assertEquals(listOf("multipart2", "multipart"), names("multipart/*", "multipart/form-data"))
        assertEquals(listOf("multipart", "multipart2"), names("multipart/form-data", "multipart/*"))
    }

    /** Every golden of a client, as the specs last wrote it: a name that a media type gives is never `unnamed`. */
    @Test
    fun `no client golden has an identifier named unnamed`() {
        val goldens = Path.of("src/jvmTest/resources/kotlinTestData/client")
        val files = Files.walk(goldens).use { paths -> paths.filter { it.toString().endsWith(".kt") }.toList() }
        assertTrue(files.size > 1000, "Expected the goldens of every client spec under $goldens, found ${files.size}")
        val unnamed = Regex("""\w*unnamed\w*""", RegexOption.IGNORE_CASE)
        val found = files.flatMap { file ->
            Files.readAllLines(file).mapIndexedNotNull { index, line ->
                unnamed.find(line)?.let { "${goldens.relativize(file)}:${index + 1}: ${line.trim()}" }
            }
        }
        assertEquals(emptyList(), found)
    }

    @Test
    fun `the method of a request media type is named after it, and says another response media type it accepts`() {
        assertEquals("form", requestBodyMethodName("form", accepting = null, paired = false))
        assertEquals("json", requestBodyMethodName("json", accepting = "json", paired = true))
        assertEquals("xml", requestBodyMethodName("xml", accepting = "json", paired = true))
        assertEquals("jsonAcceptingPdf", requestBodyMethodName("json", accepting = "pdf", paired = false))
        assertEquals("octetStreamAcceptingTextPlain", requestBodyMethodName("octetStream", accepting = "textPlain", paired = false))
    }

    @Test
    fun `success media types of one type are not split, and those of one type next to another are one method`() {
        val pet = referenceModel("Pet")
        val xml = ContentType.Application.Xml
        val pdf = ContentType.Application.Pdf
        assertEquals(
            io.github.nomisrev.openapi.ContentTypeStrategy.SingleContentType,
            routeReturns(HttpStatusCode.OK to returnType(ContentType.Application.Json to pet, xml to pet)).contentTypeStrategy(),
        )
        assertEquals(
            listOf(ContentType.Application.Json, xml),
            routeReturns(HttpStatusCode.OK to returnType(ContentType.Application.Json to pet, xml to pet)).acceptedContentTypes(null),
        )
        val grouped = routeReturns(
            HttpStatusCode.OK to returnType(ContentType.Application.Json to pet, xml to pet, pdf to stringModel()),
        ).contentTypeStrategy() as io.github.nomisrev.openapi.ContentTypeStrategy.SeparateMethods
        assertEquals(listOf("jsonOrXml" to listOf(ContentType.Application.Json, xml), "pdf" to listOf(pdf)), grouped.methods.map { it.name to it.accepts })
        assertEquals(listOf("Response", "PdfResponse"), grouped.methods.map { it.responseTypeName })
        assertEquals("jsonOrXml", grouped.pairedWith(xml).name)
        assertEquals("pdf", grouped.pairedWith(pdf).name)
        assertEquals("jsonOrXml", grouped.pairedWith(ContentType.Text.Plain).name)
    }

    private fun stringModel(): Model.Primitive.String =
        Model.Primitive.String(default = null, description = null, constraint = null, isNullable = false, title = null)

    private fun intModel(): Model.Primitive.Int =
        Model.Primitive.Int(default = null, description = null, constraint = null, isNullable = false, title = null)

    private fun referenceModel(name: String): Model.Reference =
        Model.Reference(
            context = NamingContext.reference(name, SchemaContext.Null),
            description = null,
            isNullable = false,
            title = null,
        )

    private fun setBody(contentType: ContentType, model: Model): Route.Body.SetBody =
        Route.Body.SetBody(
            contentType = contentType,
            type = model,
            description = null,
            extensions = emptyMap(),
        )

    private fun formData(
        name: String,
        type: Model,
        isRequired: Boolean = true,
    ): Route.Body.Multipart.FormData =
        Route.Body.Multipart.FormData(
            name = name,
            type = type,
            contentType = null,
            isRequired = isRequired,
        )

    private fun formUrlEncoded(vararg parameters: Route.Body.Multipart.FormData): Route.Body.FormUrlEncoded =
        Route.Body.FormUrlEncoded(
            parameters = parameters.toList(),
            description = null,
            extensions = emptyMap(),
        )

    private fun multipartValue(vararg parameters: Route.Body.Multipart.FormData): Route.Body.Multipart.Value =
        Route.Body.Multipart.Value(
            parameters = parameters.toList(),
            description = null,
            extensions = emptyMap(),
        )

    private fun bodies(vararg entries: Pair<ContentType, Route.Body>): Route.Bodies =
        Route.Bodies(
            required = true,
            types = mapOf(*entries),
            extensions = emptyMap(),
        )

    private fun returnType(vararg entries: Pair<ContentType, Model>): Route.ReturnType =
        Route.ReturnType(
            types = mapOf(*entries),
            extensions = emptyMap(),
        )

    private fun routeReturns(vararg entries: Pair<HttpStatusCode, Route.ReturnType>): Route.Returns =
        Route.Returns(
            default = null,
            responses = mapOf(*entries),
            extensions = emptyMap(),
        )
}
