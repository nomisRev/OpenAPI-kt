package io.github.nomisrev.render

import io.github.nomisrev.render.test.object_.additional.boolean.AdditionalBoolean
import io.github.nomisrev.render.test.object_.additional.schema.AdditionalSchema
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AdditionalPropertyCollisionTest {
    @Test
    fun typedMapCannotOverwriteAProperty() {
        val value = AdditionalSchema("a", mapOf("name" to "b"))
        for (json in listOf(Json, Json { isLenient = true })) {
            val error = assertFailsWith<IllegalArgumentException> { json.encodeToString(value) }
            assertEquals("AdditionalSchema.additional contains declared JSON property 'name'", error.message)

            val valid = value.copy(additional = mapOf("extra" to "b"))
            assertEquals(valid, json.decodeFromString<AdditionalSchema>(json.encodeToString(valid)))
        }
    }

    @Test
    fun jsonObjectCannotSupplyAnOmittedProperty() {
        val value = AdditionalBoolean("a", additional = buildJsonObject { put("age", 42) })
        val error = assertFailsWith<IllegalArgumentException> { Json.encodeToString(value) }
        assertEquals("AdditionalBoolean.additional contains declared JSON property 'age'", error.message)
    }
}
