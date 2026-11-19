package io.github.nomisrev.transformers

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.api
import io.github.nomisrev.assertEq
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.NamingContext
import io.github.nomisrev.openapi.parser.AdditionalProperties
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.parser.Schema
import io.github.nomisrev.openapi.parser.Schema.Type
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.registry
import io.github.nomisrev.openapi.registry.toModel
import io.github.nomisrev.openapi.routes.SchemaContext
import io.github.nomisrev.reference
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

context(registry: Registry)
private fun warningsOfThisRegistry(): List<String> = registry.warnings()

/**
 * A JSON `null` member of an `enum` means the value may be `null`: the enum is the enum of its other members, and it
 * is nullable, exactly as the same enum declared `nullable: true` (or `type: [X, "null"]`) without the `null` member.
 * It is no enum constant: a constant named `Null` would be sent as the string `"null"`, and its typed members would
 * have to be strings too.
 */
val enumNullMemberSpec by testSuite {
    val name = NamingContext.path("test")

    suspend fun modelWithWarnings(schema: Schema, openAPI: OpenAPI = api): Pair<Model, List<String>> =
        registry(openAPI) {
            val model = ReferenceOr.value(schema).toModel(name, SchemaContext.Write)
            model to warningsOfThisRegistry()
        }

    suspend fun modelOf(schema: Schema, openAPI: OpenAPI = api): Model = modelWithWarnings(schema, openAPI).first

    data class Kind(val label: String, val type: Type.Basic, val members: List<JsonElement>)

    val kinds = listOf(
        Kind("integer", Type.Basic.Integer, listOf(JsonPrimitive(300), JsonPrimitive(600))),
        Kind("string", Type.Basic.String, listOf(JsonPrimitive("a"), JsonPrimitive("b"))),
        Kind("boolean", Type.Basic.Boolean, listOf(JsonPrimitive(true))),
    )

    // How the enum with a `null` member is spelled: only the member, 3.0 `nullable: true`, a 3.1 type array.
    fun Kind.spellings(): List<Pair<String, Schema>> = listOf(
        "[.., null]" to Schema(type = type, enum = members + JsonNull),
        "[.., null], nullable: true" to Schema(type = type, nullable = true, enum = members + JsonNull),
        "type: [$label, null], [.., null]" to Schema(type = Type.Array(listOf(type, Type.Basic.Null)), enum = members + JsonNull),
    )

    fun Kind.declaredNullable(): Schema = Schema(type = type, nullable = true, enum = members)

    kinds.forEach { kind ->
        kind.spellings().forEach { [label, schema] ->
            test("${kind.label} enum $label has no null member and is nullable") {
                val [model, warnings] = modelWithWarnings(schema)
                val enum = assertIs<Model.Enum>(model)
                assertTrue(enum.values.none { it is Model.EnumValue.Null }, enum.values.toString())
                assertEquals(kind.members.size, enum.values.size, enum.values.toString())
                assertTrue(enum.isNullable, "should be nullable: $enum")
                assertEquals(emptyList(), warnings)
            }

            test("${kind.label} enum $label models as the same enum declared nullable without the null member") {
                assertEq(modelOf(kind.declaredNullable()), modelOf(schema))
            }

            test("${kind.label} component $label is a nullable reference, as the component declared nullable") {
                val holder = Schema(
                    type = Type.Basic.Object,
                    properties = mapOf("code" to ReferenceOr.schema("MaybeCode")),
                    required = listOf("code"),
                )
                suspend fun property(component: Schema): Model =
                    (modelOf(holder, api.reference("MaybeCode", component)) as Model.Object)
                        .properties.getValue("code").model
                val property = modelOf(holder, api.reference("MaybeCode", schema))
                    .let { (it as Model.Object).properties.getValue("code").model }
                assertTrue(property is Model.Reference && property.isNullable, "should be a nullable reference: $property")
                assertEq(property(kind.declaredNullable()), property)
            }
        }

        test("${kind.label} inline enum property with a null member is nullable, as one declared nullable") {
            fun holder(code: Schema) = Schema(
                type = Type.Basic.Object,
                properties = mapOf("code" to ReferenceOr.value(code)),
                required = listOf("code"),
            )
            val property = (modelOf(holder(Schema(type = kind.type, enum = kind.members + JsonNull))) as Model.Object)
                .properties.getValue("code")
            val declared = (modelOf(holder(kind.declaredNullable())) as Model.Object).properties.getValue("code")
            assertTrue(property.model.isNullable, "should be nullable: $property")
            assertEquals(declared.isRequired, property.isRequired)
            assertEq(declared.model, property.model)
        }

        test("${kind.label} enum with a null member and default null has the null default") {
            val enum = assertIs<Model.Enum>(modelOf(Schema(type = kind.type, enum = kind.members + JsonNull, default = JsonNull)))
            assertEquals(Model.Default.Null, enum.default)
            assertTrue(enum.isNullable && enum.values.none { it is Model.EnumValue.Null }, enum.toString())
        }

        test("array items and map values referencing a ${kind.label} component with a null member are nullable") {
            val openAPI = api.reference("MaybeCode", Schema(type = kind.type, enum = kind.members + JsonNull))
            val items = (modelOf(Schema(type = Type.Basic.Array, items = ReferenceOr.schema("MaybeCode")), openAPI) as Model.Collection).inner
            val values = (modelOf(
                Schema(type = Type.Basic.Object, additionalProperties = AdditionalProperties.PSchema(ReferenceOr.schema("MaybeCode"))),
                openAPI,
            ) as Model.Dictionary).inner
            assertTrue(items.isNullable, "items should be nullable: $items")
            assertTrue(values.isNullable, "map values should be nullable: $values")
        }
    }

    test("the null member is not the string null, which stays a member") {
        val enum = assertIs<Model.Enum>(
            modelOf(Schema(type = Type.Basic.String, enum = listOf(JsonPrimitive("a"), JsonNull, JsonPrimitive("null"))))
        )
        assertEquals(listOf(Model.EnumValue.String("a"), Model.EnumValue.String("null")), enum.values)
        assertTrue(enum.isNullable, enum.toString())
    }

    test("an untyped enum with a null member is the nullable enum of its other members") {
        val enum = assertIs<Model.Enum>(modelOf(Schema(enum = listOf(JsonPrimitive(1), JsonPrimitive(2), JsonNull))))
        assertEquals(listOf(Model.EnumValue.Long(1, "1"), Model.EnumValue.Long(2, "2")), enum.values)
        assertTrue(enum.isNullable, enum.toString())
    }

    test("a union with a case that is an enum with a null member is nullable, as with the enum declared nullable") {
        fun union(openAPI: OpenAPI): suspend () -> Model = {
            modelOf(
                Schema(oneOf = listOf(ReferenceOr.schema("MaybeCode"), ReferenceOr.value(Schema(type = Type.Basic.Integer)))),
                openAPI,
            )
        }
        val withMember = union(api.reference("MaybeCode", Schema(type = Type.Basic.Integer, enum = listOf(JsonPrimitive(300), JsonNull))))()
        val declared = union(api.reference("MaybeCode", Schema(type = Type.Basic.Integer, nullable = true, enum = listOf(JsonPrimitive(300)))))()
        assertTrue(withMember is Model.Union && withMember.isNullable, "should be a nullable union: $withMember")
        assertEq(declared, withMember)
    }

    test("an enum whose only member is null is the nullable declared type, with a warning") {
        val [model, warnings] = modelWithWarnings(Schema(type = Type.Basic.String, enum = listOf(JsonNull)))
        assertEquals(Model.Primitive.String(null, null, null, true, null), model)
        assertEquals(1, warnings.size, warnings.toString())
        assertTrue("GET /test" in warnings.single() && "null" in warnings.single(), warnings.single())
    }

    test("an untyped enum whose only member is null is nullable free-form JSON, with a warning") {
        val [model, warnings] = modelWithWarnings(Schema(enum = listOf(JsonNull)))
        assertTrue(model !is Model.Enum && model.isNullable, model.toString())
        assertEquals(1, warnings.size, warnings.toString())
    }
}
