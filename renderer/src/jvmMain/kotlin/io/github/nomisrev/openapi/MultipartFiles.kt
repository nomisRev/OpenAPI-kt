package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.BYTE_ARRAY
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.LIST
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.joinToCode
import io.github.nomisrev.openapi.routes.Route
import io.ktor.http.ContentType

internal val RenderConfig.filePartType get() = ClassName(apiPackage.toPackageName() + ".multipart", "FilePart")

internal enum class MultipartFileShape {
    Single, Repeated, RepeatedNullableItems;

    fun type(config: RenderConfig) = when (this) {
        Single -> config.filePartType
        else -> LIST.parameterizedBy(config.filePartType.copy(nullable = this == RepeatedNullableItems))
    }
}

private fun Model.fileShape(config: RenderConfig): MultipartFileShape? = when (val model = formModel(config)) {
    is Model.ByteArray -> MultipartFileShape.Single
    is Model.Collection if model.inner.formModel(config) is Model.ByteArray ->
        if (model.inner.isNullable) MultipartFileShape.RepeatedNullableItems else MultipartFileShape.Repeated
    else -> null
}

internal fun Route.Body.Multipart.FormData.fileShape(config: RenderConfig): MultipartFileShape? {
    val model = type.formModel(config)
    if (model !is Model.Union) return model.fileShape(config)
    val shapes = model.cases.map { it.model.fileShape(config) }.toSet()
    return when (shapes) {
        setOf(MultipartFileShape.Single, MultipartFileShape.Repeated) -> MultipartFileShape.Repeated
        else -> null
    }
}

internal fun Route.Body.Multipart.hasFileParts(config: RenderConfig) = when (this) {
    is Route.Body.Multipart.Ref -> value is Model.ByteArray
    is Route.Body.Multipart.Value -> parameters.any { it.fileShape(config) != null }
}

internal fun CodeBlock.Builder.addFilePart(field: String, expr: String, shape: MultipartFileShape, accepted: List<ContentType>) {
    val args = listOf(CodeBlock.of("this"), CodeBlock.of("%S", field)) + accepted.map { it.toContentTypeCodeBlock() }
    val params = args.joinToCode(", ")
    when (shape) {
        MultipartFileShape.Single -> addStatement("%L.appendTo(%L)", expr, params)
        MultipartFileShape.Repeated -> addStatement("%L.forEach { it.appendTo(%L) }", expr, params)
        MultipartFileShape.RepeatedNullableItems -> addStatement("%L.forEach { it?.appendTo(%L) }", expr, params)
    }
}

internal fun RenderConfig.filePartFile(): FileSpec {
    val type = filePartType
    val mime = ClassName("io.ktor.http", "ContentType")
    val metadata = listOf(
        ParameterSpec.builder("bytes", BYTE_ARRAY).build(),
        ParameterSpec.builder("filename", STRING.copy(nullable = true)).defaultValue("null").build(),
        ParameterSpec.builder("contentType", mime.copy(nullable = true)).defaultValue("null").build(),
    )
    val write = FunSpec.builder("appendTo").addModifiers(KModifier.INTERNAL)
        .addParameter("form", ClassName("io.ktor.client.request.forms", "FormBuilder"))
        .addParameter("name", STRING)
        .addParameter("accepted", mime, KModifier.VARARG)
        .addStatement("val mediaType = contentType ?: accepted.firstOrNull { '*' !in it.contentType && '*' !in it.contentSubtype } ?: %T.Application.OctetStream", mime)
        .addStatement("require('*' !in mediaType.contentType && '*' !in mediaType.contentSubtype) { %S }", "A file part needs a concrete content type")
        .addCode(
            """require(accepted.isEmpty() || accepted.any { range ->
                |  if (range.contentSubtype.startsWith(%S)) {
                |    mediaType.match(%T(range.contentType, %S, range.parameters)) &&
                |      mediaType.contentSubtype.endsWith(range.contentSubtype.drop(1), ignoreCase = true)
                |  } else mediaType.match(range)
                |}) { %P }
                |""".trimMargin(),
            "*+", mime, "*", "Content type \$mediaType is not accepted for multipart field \$name",
        )
        .addStatement("val partFilename = filename ?: name")
        .addStatement("require(partFilename.none { it.isISOControl() }) { %S }", "A multipart filename cannot contain control characters")
        .addStatement("form.%M(name, partFilename, mediaType, bytes.size.toLong()) { write(bytes) }", MemberName("io.ktor.client.request.forms", "append"))
        .build()
    val part = TypeSpec.classBuilder(type)
        .addKdoc("One binary multipart field, with optional per-file HTTP metadata.")
        .primaryConstructor(FunSpec.constructorBuilder().addParameters(metadata).build())
        .addProperties(metadata.map { PropertySpec.builder(it.name, it.type).initializer("%N", it).build() })
        .addFunction(write).build()
    return FileSpec.builder(type.packageName, type.simpleName).addType(part).build()
}
