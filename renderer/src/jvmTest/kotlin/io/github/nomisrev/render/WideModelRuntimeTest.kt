package io.github.nomisrev.render

import io.github.nomisrev.render.test.object_.wide.Optional
import io.github.nomisrev.render.test.object_.wide.Sample
import kotlinx.serialization.MissingFieldException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
class WideModelRuntimeTest {
    @Test
    fun requiredNullableFieldsAndBuilderSnapshots() {
        val missing = assertFailsWith<IllegalArgumentException> { Sample {} }
        assertTrue("display_name" in missing.message.orEmpty())
        lateinit var retained: Sample.Builder
        val sample = Sample {
            retained = this
            displayName = null
        }
        retained.displayName = "later"
        val child = sample.copy { displayName = "child" }
        val parent = sample.copy { this.child = child }
        assertEquals(null, sample.displayName)
        assertEquals(42L, sample.count)
        assertEquals(child, parent.child)
        assertEquals(sample, sample.copy())
        assertEquals(sample.hashCode(), sample.copy().hashCode())
    }

    @Test
    fun flatWireFormatAndRecursiveDescriptor() {
        val json = Json { encodeDefaults = true }
        val absent = Sample { displayName = null }
        val explicit = absent.copy { note = Optional.Null }
        assertEquals("""{"display_name":null,"count":42}""", json.encodeToString(absent))
        assertEquals("""{"display_name":null,"note":null,"count":42}""", json.encodeToString(explicit))
        val nested = explicit.copy { child = absent }
        assertEquals(nested, json.decodeFromString<Sample>(json.encodeToString(nested)))
        assertFailsWith<MissingFieldException> { json.decodeFromString<Sample>("""{"display_name":null}""") }
        val descriptor = Sample.serializer().descriptor
        assertEquals("display_name", descriptor.getElementDescriptor(descriptor.getElementIndex("child")).getElementName(0))
    }
}
