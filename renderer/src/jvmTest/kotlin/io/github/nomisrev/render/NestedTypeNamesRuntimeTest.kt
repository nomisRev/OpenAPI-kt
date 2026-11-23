package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.nested.type.names.BothContexts
import io.github.nomisrev.render.test.client.nested.type.names.Capital
import io.github.nomisrev.render.test.client.nested.type.names.Classification
import io.github.nomisrev.render.test.client.nested.type.names.Collection
import io.github.nomisrev.render.test.client.nested.type.names.Control
import io.github.nomisrev.render.test.client.nested.type.names.DollarId
import io.github.nomisrev.render.test.client.nested.type.names.Hours
import io.github.nomisrev.render.test.client.nested.type.names.Linked
import io.github.nomisrev.render.test.client.nested.type.names.OpeningHours
import io.github.nomisrev.render.test.client.nested.type.names.Slot
import io.github.nomisrev.render.test.client.nested.type.names.Vrrp
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/nested-type-names` golden: a JSON object with every key of a class is decoded into the
 * properties and the types the class declares for them, and encoded as it was.
 */
class NestedTypeNamesRuntimeTest {
    private inline fun <reified T> roundTrip(json: String, check: (T) -> Unit) {
        val value = Json.decodeFromString<T>(json)
        check(value)
        assertEquals(json, Json.encodeToString(value))
    }

    @Test
    fun keysThatStartWithADigitDeclareObjects() {
        roundTrip<Hours>("""{"0":{"open":"8"},"1":{"close":"17","2":{"note":"n"}},"14":{"open":"9"}}""") {
            assertEquals(Hours.Hours0(open = "8"), it._0)
            assertEquals(Hours.Hours1(close = "17", _2 = Hours.Hours1.Hours12(note = "n")), it._1)
            assertEquals(Hours.Hours14(open = "9"), it._14)
        }
    }

    @Test
    fun keysThatStartWithADigitDeclareArraysOfObjects() {
        roundTrip<OpeningHours>("""{"0":[{"open":"8","close":"12"},{"open":"13","close":"17"}],"6":[{"open":"10"}]}""") {
            assertEquals(
                listOf(
                    OpeningHours.OpeningHours0(open = "8", close = "12"),
                    OpeningHours.OpeningHours0(open = "13", close = "17"),
                ),
                it._0,
            )
            assertEquals(listOf(OpeningHours.OpeningHours6(open = "10")), it._6)
        }
    }

    @Test
    fun aKeyThatIsAUuidDeclaresAnObject() {
        roundTrip<Collection>("""{"2a9b8fa8-88b7-4f6e-a2d1-0f0a5b3c9d1e":{"name":"a"}}""") {
            assertEquals(
                Collection.Collection2a9b8fa888b74f6eA2d10f0a5b3c9d1e(name = "a"),
                it._2a9b8fa888b74f6eA2d10f0a5b3c9d1e,
            )
        }
    }

    @Test
    fun keysThatStartWithASymbolDeclareTypes() {
        roundTrip<Linked>("""{"@context":{"vocab":"v"},"name":"n"}""") {
            assertEquals(Linked.Context(vocab = "v"), it.context)
            assertEquals("n", it.name)
        }
        roundTrip<Classification>("""{"${'$'}template":"securityClassification"}""") {
            assertEquals(Classification.Template.SecurityClassification, it.template)
        }
        roundTrip<Vrrp>("""{"{vrrp_group}":{"priority":3}}""") {
            assertEquals(Vrrp.VrrpGroup(priority = 3), it.vrrpGroup)
        }
    }

    @Test
    fun aKeyWithASymbolNextToTheKeyWithoutItDeclaresItsOwnType() {
        roundTrip<BothContexts>("""{"@context":{"vocab":"v"},"context":{"plain":"p"}}""") {
            assertEquals(BothContexts.AtContext(vocab = "v"), it.atContext)
            assertEquals(BothContexts.Context(plain = "p"), it.context)
        }
        roundTrip<DollarId>("""{"${'$'}id":"a","id":"b"}""") {
            assertEquals("a", it.dollarId)
            assertEquals("b", it.id)
        }
    }

    @Test
    fun aKeyThatStartsWithADigitDeclaresAUnion() {
        roundTrip<Slot>("""{"0":"a"}""") { assertEquals(Slot.Slot0.CaseString("a"), it._0) }
        roundTrip<Slot>("""{"0":7}""") { assertEquals(Slot.Slot0.CaseInt(7), it._0) }
    }

    @Test
    fun aTypeWithTheNameOfAPropertyIsNumbered() {
        roundTrip<Capital>("""{"Foo":{"a":"x"},"FOO":"y"}""") {
            assertEquals(Capital.Foo2(a = "x"), it.Foo)
            assertEquals("y", it.FOO)
        }
    }

    @Test
    fun aClassWithoutSuchAKeyIsAsItWas() {
        roundTrip<Control>(
            """{"first-name":"a","address":{"street":"s"},"kind":"b","tags":[{"label":"l"}],"choice":3}"""
        ) {
            assertEquals("a", it.firstName)
            assertEquals(Control.Address(street = "s"), it.address)
            assertEquals(Control.Kind.B, it.kind)
            assertEquals(listOf(Control.Tags(label = "l")), it.tags)
            assertEquals(Control.Choice.CaseInt(3), it.choice)
        }
    }
}
