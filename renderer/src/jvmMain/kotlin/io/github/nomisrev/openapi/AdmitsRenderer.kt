@file:Suppress("TooManyFunctions")

package io.github.nomisrev.openapi

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.BOOLEAN
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.LambdaTypeName
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.joinToCode
import io.github.nomisrev.openapi.transformers.isTopLevel

/*
 * The checks of `issues/design-union-admits-predicates.md`: for each model of [RenderConfig.checkedModels], a function
 * `admitsX(value: JsonElement, json: Json): Boolean` next to the class `X`, that answers "does the serializer of `X`
 * read this JSON value with this `Json`?" without decoding and without throwing. A union whose decision is not exact
 * asks them which case a value is.
 *
 * A check accepts exactly what the serializer reads, so each mirrors how its class is rendered:
 * - an object: every property as the class declares it (required, nullable, optional), and no other key unless the
 *   `Json` ignores unknown keys, or the object keeps them ([objectAdmits]);
 * - an enum: its members, as its serializer compares them ([enumAdmits]);
 * - a union: any of its cases; a discriminated base: the case of the tag;
 * - an array or a map: every element; a primitive or a format: the helper of `Admits.kt` ([generateAdmitsSupport]),
 *   which reads the value as kotlinx.serialization's decoder of a JSON tree does.
 * The checks call each other by name, so recursion follows the value.
 */

private val JsonType = ClassName("kotlinx.serialization.json", "Json")
private val JsonElementType = ClassName("kotlinx.serialization.json", "JsonElement")
private val JsonObjectType = ClassName("kotlinx.serialization.json", "JsonObject")
private val JsonArrayType = ClassName("kotlinx.serialization.json", "JsonArray")
private val JsonPrimitiveType = ClassName("kotlinx.serialization.json", "JsonPrimitive")
private val JsonNullType = ClassName("kotlinx.serialization.json", "JsonNull")
private val OptInType = ClassName("kotlin", "OptIn")

/** The file of the helpers the checks use, in the model package. */
internal const val AdmitsFileName = "Admits"

/**
 * On the [TypeSpec] of a checked model: the body of its check, given the class it is rendered as. The function is
 * added to the file the class ends up in ([withAdmitsFunctions]), named after the class as it is nested there.
 */
internal class AdmitsCheck(val body: (ClassName) -> CodeBlock)

/** Whether the model of [context] needs a check ([RenderConfig.checkedModels]). */
internal fun RenderConfig.isChecked(context: NamingContext): Boolean =
    context in checkedModels || context.toClassName(this).canonicalName in checkedClassNames

/** The check of the class, when its model is checked: the value of [expression]. */
internal fun TypeSpec.Builder.admits(config: RenderConfig, context: NamingContext, expression: (ClassName) -> CodeBlock): TypeSpec.Builder =
    admitsBody(config, context) { className -> CodeBlock.of("return %L\n", expression(className)) }

/** The check of the class, when its model is checked: the statements of [body]. */
internal fun TypeSpec.Builder.admitsBody(config: RenderConfig, context: NamingContext, body: (ClassName) -> CodeBlock): TypeSpec.Builder =
    apply { if (config.isChecked(context)) tag(AdmitsCheck::class, AdmitsCheck(body)) }

/** `admitsPet` for `Pet`, `admitsPet_Status` for the nested `Pet.Status`, in the package of the class. */
internal fun admitsMember(className: ClassName): MemberName =
    MemberName(className.packageName, "admits" + className.simpleNames.joinToString("_"))

private fun RenderConfig.helper(name: String): MemberName = MemberName(modelPackage.toPackageName(), name)

/** The file with the check of every checked class it declares, at the top level. */
internal fun FileSpec.withAdmitsFunctions(): FileSpec {
    val functions = mutableListOf<FunSpec>()
    fun visit(type: TypeSpec, className: ClassName) {
        type.tag(AdmitsCheck::class)?.let { check ->
            functions += FunSpec.builder(admitsMember(className).simpleName)
                .addModifiers(KModifier.INTERNAL)
                .addParameter("value", JsonElementType)
                .addParameter("json", JsonType)
                .addParameter("exact", BOOLEAN)
                .returns(BOOLEAN)
                .addCode(check.body(className))
                .build()
        }
        type.typeSpecs.forEach { nested -> nested.name?.let { visit(nested, className.nestedClass(it)) } }
    }
    members.filterIsInstance<TypeSpec>().forEach { type -> type.name?.let { visit(type, ClassName(packageName, it)) } }
    if (functions.isEmpty()) return this
    return toBuilder().apply { functions.forEach(::addFunction) }.build()
}

/**
 * Where a check is written: [typeOf] is the Kotlin type of a model there, as the class refers to it. With
 * [bySerializer] the model is read by the serializer `serializerCode` names (a case of a union, the values of an
 * object's additional properties); otherwise by the serializer of its Kotlin type (a property). [exact] is the
 * expression of whether the value has to be written as its type, without a conversion the `Json` or the decoder
 * allows: the parameter of the check, or `true` or `false` where a `deserialize` asks.
 */
internal class AdmitsScope(
    val config: RenderConfig,
    val bySerializer: Boolean = false,
    val exact: String = "exact",
    val typeOf: (Model) -> TypeName,
)

/** The condition that [subject], a `JsonElement`, is read as this model; `null` for one it reads always. */
internal fun Model.admitsOrNull(subject: String, scope: AdmitsScope, depth: Int = 0, nullable: Boolean = isNullable): CodeBlock? {
    val inner = nonNullAdmitsOrNull(subject, scope, depth) ?: return null
    return if (nullable) CodeBlock.of("(%L is %T || %L)", subject, JsonNullType, inner) else inner
}

internal fun Model.admits(subject: String, scope: AdmitsScope, depth: Int = 0, nullable: Boolean = isNullable): CodeBlock =
    admitsOrNull(subject, scope, depth, nullable) ?: CodeBlock.of("true")

@Suppress("CyclomaticComplexMethod")
private fun Model.nonNullAdmitsOrNull(subject: String, scope: AdmitsScope, depth: Int): CodeBlock? {
    val config = scope.config
    fun helper(name: String, json: Boolean = true, exact: Boolean = true): CodeBlock =
        CodeBlock.of("%M(%L)", config.helper(name), listOfNotNull(subject, "json".takeIf { json }, scope.exact.takeIf { exact }).joinToString(", "))
    fun named(): CodeBlock =
        CodeBlock.of("%M(%L, json, %L)", admitsMember((scope.typeOf(this) as ClassName).copy(nullable = false) as ClassName), subject, scope.exact)
    val item = "item" + if (depth == 0) "" else depth.toString()
    return when (this) {
        is Model.Primitive.String -> helper("admitsString")
        is Model.Primitive.Int -> helper("admitsInt", json = false)
        is Model.Primitive.Long -> helper("admitsLong", json = false)
        is Model.Primitive.Float -> helper("admitsFloat")
        is Model.Primitive.Double -> helper("admitsDouble")
        is Model.Primitive.Boolean -> helper("admitsBoolean", json = false)
        is Model.Primitive.Unit -> helper("admitsUnit", exact = false)
        is Model.ByteArray, is Model.RawResponse -> helper("admitsByteArray", json = false, exact = false)
        is Model.Uuid -> helper("admitsUuid")
        is Model.Date -> helper("admitsLocalDate")
        is Model.DateTime -> helper("admitsInstant")
        is Model.FreeFormJson -> when {
            isObject -> CodeBlock.of("%L is %T", subject, JsonObjectType)
            scope.bySerializer -> null
            isPrimitive -> CodeBlock.of("%L is %T", subject, JsonPrimitiveType)
            isNull -> CodeBlock.of("%L is %T", subject, JsonNullType)
            else -> null
        }
        is Model.Collection -> {
            val free = inner as? Model.FreeFormJson
            val anyArray = if (scope.bySerializer) free != null else free != null && !free.isPrimitive && !free.isNull
            val element = if (anyArray) null else inner.admitsOrNull(item, scope, depth + 1)
            // Not by a smart cast: in the check of a union the value may already be known to be of another kind.
            if (element == null) CodeBlock.of("%L is %T", subject, JsonArrayType)
            else CodeBlock.of("(%L as? %T)?.all { %L -> %L } == true", subject, JsonArrayType, item, element)
        }
        is Model.Dictionary -> {
            val element = if (isAnyJsonObject) null else inner.admitsOrNull(item, scope, depth + 1)
            if (element == null) CodeBlock.of("%L is %T", subject, JsonObjectType)
            else CodeBlock.of("(%L as? %T)?.values?.all { %L -> %L } == true", subject, JsonObjectType, item, element)
        }
        // A reference to no model of the tree is read as any value.
        is Model.Reference -> if (config.resolve(this) == null) null else named()
        is Model.Object, is Model.Enum, is Model.Union, is Model.DiscriminatedObject -> named()
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// Objects.

/** Whether a property of this model has a descriptor of kind `ENUM`, whose unknown values `coerceInputValues` drops. */
private fun Model.isEnumKind(config: RenderConfig): Boolean = when (this) {
    is Model.Enum -> typedKind() == null && !isJsonPrimitiveEnum
    is Model.Reference -> config.resolve(this)?.takeIf { it !is Model.Reference }?.isEnumKind(config) == true
    // `JsonNull.serializer()` has the kind `ENUM` too.
    is Model.FreeFormJson -> isNull
    else -> false
}

/**
 * The property [name] as the class declares it ([renderProperty]): required and not nullable (`T`, a missing key and
 * `null` are refused), required and nullable (`T?`: a missing key is `null` only without explicit nulls), or not
 * required (`T? = null` or `Optional<T>`: missing, `null` or a value).
 */
private fun propertyAdmits(name: String, property: Model.Object.Property, scope: AdmitsScope): CodeBlock? {
    val config = scope.config
    val model = property.model
    val enum = model.isEnumKind(config)
    val check = model.admitsOrNull("property", scope, nullable = false)
    val lambda = CodeBlock.of("{ property -> %L }", check ?: CodeBlock.of("true"))
    return when {
        !property.isRequired ->
            if (check == null) null
            else if (enum) CodeBlock.of("%M(value[%S], json, %L) %L", config.helper("admitsOptionalEnum"), name, scope.exact, lambda)
            else CodeBlock.of("%M(value[%S]) %L", config.helper("admitsOptional"), name, lambda)
        model.isNullable ->
            if (enum) CodeBlock.of("%M(value[%S], json, %L) %L", config.helper("admitsNullableEnum"), name, scope.exact, lambda)
            else CodeBlock.of("%M(value[%S], json, %L) %L", config.helper("admitsNullable"), name, scope.exact, lambda)
        else -> CodeBlock.of("%M(value[%S]) %L", config.helper("admitsRequired"), name, lambda)
    }
}

/** `key == "a"`, or `when (key) { "a", "b" -> true; else -> false }`. */
private fun knownKey(subject: String, names: List<String>): CodeBlock = when (names.size) {
    0 -> CodeBlock.of("false")
    1 -> CodeBlock.of("%L == %S", subject, names.single())
    else -> CodeBlock.of("when (%L) { %L -> true; else -> false }", subject, names.joinToCode { CodeBlock.of("%S", it) })
}

/**
 * The check of an object. [wrapped]: the single property of a value class, which is its bare value. [additional]: the
 * model of the values of the keys that are no property, when the class keeps them (`null`: any JSON); without
 * [keepsAdditional] another key is refused unless the `Json` ignores unknown keys. [tag]: the tag its serializer
 * requires (`TaggedCaseSerializer`), in a property of the class or in a key of its own.
 */
@Suppress("LongParameterList")
internal fun Model.Object.objectAdmits(
    scope: AdmitsScope,
    wrapped: Boolean,
    keepsAdditional: Boolean,
    additional: Model?,
    tag: DiscriminatorTag?,
): CodeBlock {
    val config = scope.config
    if (wrapped) {
        val property = properties.values.single()
        return property.model.admits("value", scope, nullable = property.model.isNullable || !property.isRequired)
    }
    val clauses = mutableListOf(CodeBlock.of("value is %T", JsonObjectType))
    if (tag != null) {
        clauses += CodeBlock.of(
            "%M(value, %S).let { tag -> %L }",
            config.helper("admitsTag"),
            tag.discriminator,
            tag.tags.joinToCode(" || ") { CodeBlock.of("tag == %S", it) },
        )
    }
    properties.forEach { [name, property] -> propertyAdmits(name, property, scope)?.let(clauses::add) }
    // A tag that is no property is taken out before the class is read.
    val known = properties.keys.toList() + listOfNotNull(tag?.discriminator?.takeIf { it !in properties })
    when {
        !keepsAdditional -> clauses += CodeBlock.of("%M(value, json) { key -> %L }", config.helper("admitsKeys"), knownKey("key", known))
        additional != null -> {
            // The type of the values is named as the class names it, which may be rendered under another name.
            val values = AdmitsScope(config, bySerializer = true, exact = scope.exact, typeOf = scope.typeOf)
            additional.admitsOrNull("entry.value", values)?.let { check ->
                clauses += CodeBlock.of("value.all { entry -> %L || %L }", knownKey("entry.key", known), check)
            }
        }
    }
    return clauses.joinToCode("\n  && ")
}

// ---------------------------------------------------------------------------------------------------------------------
// Enums.

/** The check of an enum rendered as [className]: of JSON values, of numbers or booleans, or of strings. */
internal fun Model.Enum.enumAdmits(config: RenderConfig, className: ClassName, plainString: Boolean = false): CodeBlock {
    val typed = typedKind().takeIf { !plainString }
    return when {
        isJsonPrimitiveEnum ->
            CodeBlock.of(
                "value is %T && %T.entries.any { %M(it.value, value) }",
                JsonPrimitiveType, className, config.helper("admitsJsonMember"),
            )
        typed != null -> {
            val [check, read] = when (typed) {
                TypedEnumKind.Int -> CodeBlock.of("%M(value, exact)", config.helper("admitsInt")) to "int"
                TypedEnumKind.Long -> CodeBlock.of("%M(value, exact)", config.helper("admitsLong")) to "long"
                TypedEnumKind.Float -> CodeBlock.of("%M(value, json, exact)", config.helper("admitsFloat")) to "float"
                TypedEnumKind.Double -> CodeBlock.of("%M(value, json, exact)", config.helper("admitsDouble")) to "double"
                TypedEnumKind.Boolean -> CodeBlock.of("%M(value, exact)", config.helper("admitsBoolean")) to "boolean"
            }
            CodeBlock.of(
                "%L && (value as %T).%M.let { member -> %T.entries.any { it.value == member } }",
                check, JsonPrimitiveType, MemberName("kotlinx.serialization.json", read), className,
            )
        }
        else -> CodeBlock.of("%M(value, json, exact, %T.serializer().descriptor)", config.helper("admitsEnum"), className)
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// Unions.

/** The check of an open enum, an enum next to a string: its serializer reads any string. */
internal fun openEnumAdmits(config: RenderConfig): CodeBlock = CodeBlock.of("%M(value, json, exact)", config.helper("admitsString"))

/**
 * Whether a case of a union with its own serializer admits `value`, as the serializer the union decodes the case
 * with reads it (`caseSerializerCode`): the class of an inline case, or the serializer of the case's model. [exact]:
 * see [AdmitsScope.exact].
 */
@Suppress("LongParameterList")
internal fun unionCaseAdmits(
    case: Model.Union.Case,
    rendered: RenderedUnionCase,
    config: RenderConfig,
    originalClassName: ClassName,
    className: ClassName,
    externalTypeNames: Map<ClassName, TypeName>,
    exact: String = "exact",
): CodeBlock {
    val scope = AdmitsScope(config, bySerializer = true, exact = exact) { model ->
        model.toTypeName(config).remapNestedClassName(originalClassName, className).remapTypeNames(externalTypeNames)
    }
    return when {
        rendered.isInlined && case.model is Model.Primitive.Unit -> CodeBlock.of("%M(value, json)", config.helper("admitsUnit"))
        rendered.isInlined -> CodeBlock.of("%M(value, json, %L)", admitsMember(className.nestedClass(rendered.caseSimpleName)), exact)
        else -> case.model.admits("value", scope)
    }
}

/**
 * The check of a union that kotlinx.serialization reads by its class discriminator: an object whose [discriminator]
 * is the serial name of a case, which that case admits. The key of the discriminator is no unknown key of a case that
 * does not declare it.
 */
internal fun Model.Union.nativeUnionAdmits(
    config: RenderConfig,
    discriminator: String,
    originalClassName: ClassName,
    className: ClassName,
    cases: List<Pair<Model.Union.Case, RenderedUnionCase>>,
    externalTypeNames: Map<ClassName, TypeName>,
): CodeBlock {
    val scope = AdmitsScope(config) { model ->
        model.toTypeName(config).remapNestedClassName(originalClassName, className).remapTypeNames(externalTypeNames)
    }
    val branches = cases.map { [case, rendered] ->
        val caseClassName = className.nestedClass(rendered.caseSimpleName)
        val serialName = case.serialNameOrNull(discriminator) ?: caseClassName.canonicalName
        val model = case.model
        val declared = when (model) {
            is Model.Object -> model
            is Model.Reference -> config.resolve(model) as? Model.Object
            else -> null
        }
        val subject = if (declared != null && discriminator in declared.properties) "value" else "body"
        val check = when {
            model is Model.Primitive.Unit -> CodeBlock.of("%M(%L, json)", config.helper("admitsUnit"), subject)
            model is Model.ContextHolder && model !is Model.Reference && !model.context.isTopLevel() ->
                CodeBlock.of("%M(%L, json, exact)", admitsMember(caseClassName), subject)
            else -> model.admits(subject, scope)
        }
        CodeBlock.of("%S -> %L", serialName, check)
    }
    return CodeBlock.builder()
        .add("value is %T && %T(value - %S).let { body ->\n", JsonObjectType, JsonObjectType, discriminator)
        .indent()
        .beginControlFlow("when (%M(value, %S))", config.helper("admitsTag"), discriminator)
        .apply { branches.forEach { add("%L\n", it) } }
        .add("else -> false\n")
        .endControlFlow()
        .unindent()
        .add("}")
        .build()
}

/**
 * The check of a discriminated base: an object whose tag selects a case ([branches], as its serializer selects), or
 * the [default] case for any other tag or none, which that case admits.
 */
internal fun discriminatedAdmits(
    config: RenderConfig,
    discriminator: String,
    branches: List<Pair<ClassName, List<String>>>,
    default: ClassName?,
): CodeBlock =
    CodeBlock.builder()
        .add("value is %T && ", JsonObjectType)
        .beginControlFlow("when (%M(value, %S))", config.helper("admitsTag"), discriminator)
        .apply {
            branches.forEach { [className, tags] ->
                add("%L -> %M(value, json, exact)\n", tags.joinToCode { CodeBlock.of("%S", it) }, admitsMember(className))
            }
            if (default != null) add("else -> %M(value, json, exact)\n", admitsMember(default)) else add("else -> false\n")
        }
        .endControlFlow()
        .build()

// ---------------------------------------------------------------------------------------------------------------------
// The helpers.

private val ExperimentalSerializationApiType = ClassName("kotlinx.serialization", "ExperimentalSerializationApi")
private val ExperimentalUuidApiType = ClassName("kotlin.uuid", "ExperimentalUuidApi")
private val ExperimentalTimeType = ClassName("kotlin.time", "ExperimentalTime")
private val SerialDescriptorType = ClassName("kotlinx.serialization.descriptors", "SerialDescriptor")
private val CompositeDecoderType = ClassName("kotlinx.serialization.encoding", "CompositeDecoder")
private val UuidType = ClassName("kotlin.uuid", "Uuid")
private val InstantType = ClassName("kotlin.time", "Instant")
private val LocalDateType = ClassName("kotlinx.datetime", "LocalDate")
private fun jsonMember(name: String): MemberName = MemberName("kotlinx.serialization.json", name)

/** Which formats the models of a tree have: their helpers need the format's type, which the client then depends on. */
internal data class AdmitsFormats(val uuid: Boolean, val date: Boolean, val dateTime: Boolean)

private fun helper(name: String, json: Boolean, kdoc: String, vararg extra: ParameterSpec, exact: Boolean = false): FunSpec.Builder =
    FunSpec.builder(name)
        .addModifiers(KModifier.INTERNAL)
        .addKdoc("%L\n", kdoc)
        .addParameter("value", JsonElementType)
        .apply { if (json) addParameter("json", JsonType) }
        .apply { if (exact) addParameter("exact", BOOLEAN) }
        .apply { extra.forEach(::addParameter) }
        .returns(BOOLEAN)

private val CheckType = LambdaTypeName.get(parameters = arrayOf(JsonElementType), returnType = BOOLEAN)

private fun propertyHelper(name: String, json: Boolean, kdoc: String): FunSpec.Builder =
    FunSpec.builder(name)
        .addModifiers(KModifier.INTERNAL, KModifier.INLINE)
        .addKdoc("%L\n", kdoc)
        .addParameter("value", JsonElementType.copy(nullable = true))
        .apply { if (json) addParameter("json", JsonType).addParameter("exact", BOOLEAN) }
        .addParameter("check", CheckType)
        .returns(BOOLEAN)

/**
 * `Admits.kt`: what the generated checks share. Each helper reads a JSON value as kotlinx.serialization's decoder of
 * a JSON tree reads it for the `Json` in use, so that a check and the serializer agree:
 * - a string is a JSON string, and with `isLenient` any other primitive but `null`;
 * - a number or a boolean is read from the content of the primitive, quoted or not (`"1"` is `1`);
 * - a number that is not finite needs `allowSpecialFloatingPointValues`;
 * - an enum is one of its names, with `decodeEnumsCaseInsensitive` whatever its case;
 * - a missing key that is required and nullable is `null` unless `explicitNulls`;
 * - with `coerceInputValues`, an unknown value of an enum property that has a default is dropped;
 * - a key that is no property is refused unless `ignoreUnknownKeys`.
 *
 * With `exact` a helper admits only a value that is written as its type: a string in quotes, a number or a boolean
 * without them, a name of an enum in its own case, a required key that is there, and no value that is coerced. What
 * it admits exactly it also admits otherwise. A union asks its cases for that first, so that a value two cases read
 * is the case it is written as (`5` is the integer, also where a lenient string reads it).
 */
@Suppress("LongMethod")
internal fun generateAdmitsSupport(config: RenderConfig, formats: AdmitsFormats): FileSpec {
    val packageName = config.modelPackage.toPackageName()
    val optIns = listOfNotNull(
        ExperimentalSerializationApiType,
        ExperimentalUuidApiType.takeIf { formats.uuid },
        ExperimentalTimeType.takeIf { formats.dateTime },
    )
    val string = helper("admitsString", json = true, "A string, as `String.serializer()` reads it.", exact = true)
        .addStatement(
            "return value is %T && value !is %T && (value.isString || !exact && json.configuration.isLenient)",
            JsonPrimitiveType, JsonNullType,
        )
        .build()
    return FileSpec.builder(packageName, AdmitsFileName)
        .addAnnotation(
            AnnotationSpec.builder(OptInType)
                .useSiteTarget(AnnotationSpec.UseSiteTarget.FILE)
                .apply { optIns.forEach { addMember("%T::class", it) } }
                .build()
        )
        .addFileComment(
            "Whether a JSON value is read by a serializer, without decoding it: the helpers of the generated `admits` checks.",
        )
        .addFunction(string)
        .addFunction(
            helper("admitsInt", json = false, "An integer of 32 bits, as `Int.serializer()` reads it.", exact = true)
                .addStatement("return value is %T && !(exact && value.isString) && value.%M != null", JsonPrimitiveType, jsonMember("intOrNull"))
                .build()
        )
        .addFunction(
            helper("admitsLong", json = false, "An integer of 64 bits, as `Long.serializer()` reads it.", exact = true)
                .addStatement("return value is %T && !(exact && value.isString) && value.%M != null", JsonPrimitiveType, jsonMember("longOrNull"))
                .build()
        )
        .addFunction(
            helper("admitsFloat", json = true, "A number, as `Float.serializer()` reads it.", exact = true)
                .addStatement("val number = (value as? %T)?.takeUnless { exact && it.isString }?.%M ?: return false", JsonPrimitiveType, jsonMember("floatOrNull"))
                .addStatement("return json.configuration.allowSpecialFloatingPointValues || number.isFinite()")
                .build()
        )
        .addFunction(
            helper("admitsDouble", json = true, "A number, as `Double.serializer()` reads it.", exact = true)
                .addStatement("val number = (value as? %T)?.takeUnless { exact && it.isString }?.%M ?: return false", JsonPrimitiveType, jsonMember("doubleOrNull"))
                .addStatement("return json.configuration.allowSpecialFloatingPointValues || number.isFinite()")
                .build()
        )
        .addFunction(
            helper("admitsBoolean", json = false, "A boolean, as `Boolean.serializer()` reads it.", exact = true)
                .addStatement("return value is %T && !(exact && value.isString) && value.%M != null", JsonPrimitiveType, jsonMember("booleanOrNull"))
                .build()
        )
        .addFunction(
            helper("admitsUnit", json = true, "An object without keys, as the serializer of an `object` reads it.")
                .addStatement(
                    "return value is %T && (json.configuration.ignoreUnknownKeys || value.isEmpty())",
                    JsonObjectType,
                )
                .build()
        )
        .addFunction(
            helper("admitsByteArray", json = false, "An array of bytes, as `ByteArraySerializer()` reads it.")
                .addStatement(
                    "return value is %T && value.all { it is %T && it.%M?.let { byte -> byte in Byte.MIN_VALUE..Byte.MAX_VALUE } == true }",
                    JsonArrayType, JsonPrimitiveType, jsonMember("longOrNull"),
                )
                .build()
        )
        .apply {
            if (formats.uuid) addFunction(
                helper("admitsUuid", json = true, "A string that `Uuid.serializer()` parses.", exact = true)
                    .addStatement("return admitsString(value, json, exact) && %T.parseOrNull((value as %T).content) != null", UuidType, JsonPrimitiveType)
                    .build()
            )
            if (formats.dateTime) addFunction(
                helper("admitsInstant", json = true, "A string that `Instant.serializer()` parses.", exact = true)
                    .addStatement("return admitsString(value, json, exact) && %T.parseOrNull((value as %T).content) != null", InstantType, JsonPrimitiveType)
                    .build()
            )
            if (formats.date) addFunction(
                helper("admitsLocalDate", json = true, "A string that `LocalDate.serializer()` parses.", exact = true)
                    // The format `LocalDate.parse` reads, whose `parseOrNull` kotlinx-datetime has had longer than its own.
                    .addStatement(
                        "return admitsString(value, json, exact) && %T.Formats.ISO.parseOrNull((value as %T).content) != null",
                        LocalDateType, JsonPrimitiveType,
                    )
                    .build()
            )
        }
        .addFunction(
            helper(
                "admitsEnum", json = true,
                "A name of the enum of [descriptor], as the serializer of an `enum class` reads it: the content of any primitive.",
                ParameterSpec.builder("descriptor", SerialDescriptorType).build(),
                exact = true,
            )
                .addStatement("if (value !is %T) return false", JsonPrimitiveType)
                .beginControlFlow("if (exact || !json.configuration.decodeEnumsCaseInsensitive)")
                .addStatement("return descriptor.getElementIndex(value.content) != %T.UNKNOWN_NAME", CompositeDecoderType)
                .endControlFlow()
                .addStatement("val name = value.content.lowercase()")
                .addStatement("return (0 until descriptor.elementsCount).any { descriptor.getElementName(it).lowercase() == name }")
                .build()
        )
        .addFunction(
            FunSpec.builder("admitsJsonMember")
                .addModifiers(KModifier.INTERNAL)
                .addKdoc(
                    "Whether [value] is the [member] of an enum of JSON values, as its serializer compares them: a string is " +
                        "only that string, a number any spelling of its number, a boolean only the boolean.\n",
                )
                .addParameter("member", JsonPrimitiveType)
                .addParameter("value", JsonPrimitiveType)
                .returns(BOOLEAN)
                .addCode(
                    CodeBlock.builder()
                        .beginControlFlow("return when")
                        .addStatement("member.isString || value.isString -> member.isString == value.isString && member.content == value.content")
                        .addStatement("value is %T -> false", JsonNullType)
                        .addStatement("member.content == value.content -> true")
                        .beginControlFlow("else ->")
                        .addStatement("val memberLong = member.%M", jsonMember("longOrNull"))
                        .addStatement("val valueLong = value.%M", jsonMember("longOrNull"))
                        .addStatement("if (memberLong != null && valueLong != null) memberLong == valueLong")
                        .addStatement("else member.%M?.let { it == value.%M } == true", jsonMember("doubleOrNull"), jsonMember("doubleOrNull"))
                        .endControlFlow()
                        .endControlFlow()
                        .build()
                )
                .build()
        )
        .addFunction(
            FunSpec.builder("admitsTag")
                .addModifiers(KModifier.INTERNAL)
                .addKdoc("The tag of an object: the content of the primitive in its key [discriminator], `null` without one.\n")
                .addParameter("value", JsonObjectType)
                .addParameter("discriminator", STRING)
                .returns(STRING.copy(nullable = true))
                .addStatement("return (value[discriminator] as? %T)?.takeUnless { it is %T }?.content", JsonPrimitiveType, JsonNullType)
                .build()
        )
        .addFunction(
            FunSpec.builder("admitsKeys")
                .addModifiers(KModifier.INTERNAL, KModifier.INLINE)
                .addKdoc("Whether every key of [value] is [known], or the `Json` ignores the keys that are not.\n")
                .addParameter("value", JsonObjectType)
                .addParameter("json", JsonType)
                .addParameter("known", LambdaTypeName.get(parameters = arrayOf(STRING), returnType = BOOLEAN))
                .returns(BOOLEAN)
                .addStatement("return json.configuration.ignoreUnknownKeys || value.keys.all(known)")
                .build()
        )
        .addFunction(
            propertyHelper("admitsRequired", json = false, "A property that is required and not nullable: a value that passes [check].")
                .addStatement("return value != null && check(value)")
                .build()
        )
        .addFunction(
            propertyHelper(
                "admitsNullable", json = true,
                "A property that is required and nullable: `null` or a value that passes [check]; a missing key is `null` " +
                    "unless the `Json` has explicit nulls.",
            )
                .addStatement("return if (value == null) !exact && !json.configuration.explicitNulls else value is %T || check(value)", JsonNullType)
                .build()
        )
        .addFunction(
            propertyHelper("admitsOptional", json = false, "A property that is not required: missing, `null` or a value that passes [check].")
                .addStatement("return value == null || value is %T || check(value)", JsonNullType)
                .build()
        )
        .addFunction(
            propertyHelper(
                "admitsNullableEnum", json = true,
                "[admitsNullable] for an enum: with `coerceInputValues` and without explicit nulls, a primitive that is no " +
                    "name of the enum is read as `null`.",
            )
                .addStatement("if (value == null) return !exact && !json.configuration.explicitNulls")
                .addStatement(
                    "return value is %T || check(value) || " +
                        "(!exact && json.configuration.coerceInputValues && !json.configuration.explicitNulls && value is %T)",
                    JsonNullType, JsonPrimitiveType,
                )
                .build()
        )
        .addFunction(
            propertyHelper(
                "admitsOptionalEnum", json = true,
                "[admitsOptional] for an enum: with `coerceInputValues`, a primitive that is no name of the enum is dropped.",
            )
                .addStatement(
                    "return value == null || value is %T || check(value) || (!exact && json.configuration.coerceInputValues && value is %T)",
                    JsonNullType, JsonPrimitiveType,
                )
                .build()
        )
        .build()
}

/** The formats the models of this tree have, anywhere. */
internal fun ApiTree.admitsFormats(): AdmitsFormats {
    var uuid = false
    var date = false
    var dateTime = false
    val seen = mutableSetOf<Model>()
    fun Model.visit() {
        when (this) {
            is Model.Uuid -> uuid = true
            is Model.Date -> date = true
            is Model.DateTime -> dateTime = true
            is Model.Collection -> inner.visit()
            is Model.Dictionary -> inner.visit()
            is Model.Object -> if (seen.add(this)) {
                properties.values.forEach { it.model.visit() }
                (additionalProperties as? Model.Object.AdditionalProperties.Schema)?.value?.visit()
                definitions.forEach { it.visit() }
            }
            is Model.Union -> if (seen.add(this)) cases.forEach { it.model.visit() }
            is Model.DiscriminatedObject -> if (seen.add(this)) subtypes.forEach { it.visit() }
            else -> Unit
        }
    }
    forEachModel { it.visit() }
    return AdmitsFormats(uuid, date, dateTime)
}
