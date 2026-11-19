package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.union.recursive.AnyTree
import io.github.nomisrev.render.test.client.union.recursive.Api
import io.github.nomisrev.render.test.client.union.recursive.Dict
import io.github.nomisrev.render.test.client.union.recursive.Expr
import io.github.nomisrev.render.test.client.union.recursive.Holder
import io.github.nomisrev.render.test.client.union.recursive.Inner
import io.github.nomisrev.render.test.client.union.recursive.MaybeTree
import io.github.nomisrev.render.test.client.union.recursive.Nested
import io.github.nomisrev.render.test.client.union.recursive.Node
import io.github.nomisrev.render.test.client.union.recursive.NodeOrText
import io.github.nomisrev.render.test.client.union.recursive.Outer
import io.github.nomisrev.render.test.client.union.recursive.Ping
import io.github.nomisrev.render.test.client.union.recursive.Pong
import io.github.nomisrev.render.test.client.union.recursive.Tree
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Runtime check for the `client/union-recursive` golden, with the default `Json` and Ktor's `json()`: a union that
 * reaches itself through arrays, maps, nullable items or other unions, without an object in between, initializes its
 * serializer, decodes and encodes nested values, and has a descriptor whose elements can be read, printed and hashed
 * (`issues/recursive-union-descriptor-crash.md`). Each test touches its union first in a different way (decoding,
 * encoding, the descriptor), since the class of a serializer is initialized once per JVM.
 */
class UnionRecursiveRuntimeTest {
    private fun api(body: String) =
        Api(HttpClient(MockEngine {
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    /** [json] decodes as [expected], and [expected] encodes back to [json]. */
    private inline fun <reified T> assertDecodes(json: String, expected: T) {
        val serializer: KSerializer<T> = serializer()
        assertEquals(expected, Json.decodeFromString(serializer, json))
        assertEquals(Json.parseToJsonElement(json), Json.parseToJsonElement(Json.encodeToString(serializer, expected)))
    }

    /**
     * The descriptor of a union has an element per case, named [names], and every element descriptor, and its own
     * elements, can be read; the descriptor prints and hashes without recursing forever.
     */
    private fun assertUnionDescriptor(descriptor: SerialDescriptor, vararg names: String) {
        assertEquals(PolymorphicKind.SEALED, descriptor.kind)
        assertEquals(names.toList(), (0 until descriptor.elementsCount).map(descriptor::getElementName))
        (0 until descriptor.elementsCount).forEach { index ->
            val element = descriptor.getElementDescriptor(index)
            element.serialName
            element.kind
            element.isNullable
            element.toString()
            element.hashCode()
            (0 until element.elementsCount).forEach { nested ->
                val inner = element.getElementDescriptor(nested)
                inner.serialName
                inner.kind
                inner.toString()
                inner.hashCode()
            }
        }
        assertTrue(descriptor.serialName in descriptor.toString(), descriptor.toString())
        assertEquals(descriptor.hashCode(), descriptor.hashCode())
        assertEquals(descriptor, descriptor)
    }

    @Test
    fun anArrayOfItself(): Unit = runBlocking {
        assertEquals(Tree.CaseString("a"), Json.decodeFromString(Tree.serializer(), "\"a\""))
        assertDecodes<Tree>("[]", Tree.CaseTreeList(emptyList()))
        assertDecodes<Tree>(
            "[\"a\",[\"b\",[]],[[\"c\"]]]",
            Tree.CaseTreeList(
                listOf(
                    Tree.CaseString("a"),
                    Tree.CaseTreeList(listOf(Tree.CaseString("b"), Tree.CaseTreeList(emptyList()))),
                    Tree.CaseTreeList(listOf(Tree.CaseTreeList(listOf(Tree.CaseString("c"))))),
                )
            ),
        )
        assertEquals(Tree.CaseTreeList(listOf(Tree.CaseString("x"))), api("[\"x\"]").trees.get())

        val descriptor = Tree.serializer().descriptor
        assertUnionDescriptor(descriptor, "CaseString", "CaseTreeList")
        val list = descriptor.getElementDescriptor(1)
        assertEquals(StructureKind.LIST, list.kind)
        assertEquals(descriptor.serialName, list.getElementDescriptor(0).serialName)
    }

    @Test
    fun anArrayOfItselfOrNull(): Unit = runBlocking {
        val descriptor = MaybeTree.serializer().descriptor
        assertUnionDescriptor(descriptor, "CaseString", "CaseMaybeTreeList")
        assertTrue(descriptor.getElementDescriptor(1).getElementDescriptor(0).isNullable)
        assertDecodes<MaybeTree>(
            "[null,\"a\",[null,[\"b\"]]]",
            MaybeTree.CaseMaybeTreeList(
                listOf(
                    null,
                    MaybeTree.CaseString("a"),
                    MaybeTree.CaseMaybeTreeList(listOf(null, MaybeTree.CaseMaybeTreeList(listOf(MaybeTree.CaseString("b"))))),
                )
            ),
        )
    }

    @Test
    fun anAnyOfWithAnArrayOfItself(): Unit = runBlocking {
        assertEquals("[\"a\",[]]", Json.encodeToString(AnyTree.serializer(), AnyTree.CaseAnyTreeList(listOf(AnyTree.CaseString("a"), AnyTree.CaseAnyTreeList(emptyList())))))
        assertDecodes<AnyTree>(
            "[[\"a\"],\"b\"]",
            AnyTree.CaseAnyTreeList(listOf(AnyTree.CaseAnyTreeList(listOf(AnyTree.CaseString("a"))), AnyTree.CaseString("b"))),
        )
        assertUnionDescriptor(AnyTree.serializer().descriptor, "CaseString", "CaseAnyTreeList")
    }

    @Test
    fun aMapOfItself(): Unit = runBlocking {
        assertDecodes<Dict>(
            "{\"a\":\"x\",\"b\":{\"c\":{},\"d\":\"y\"}}",
            Dict.CaseDictListMap(
                mapOf(
                    "a" to Dict.CaseString("x"),
                    "b" to Dict.CaseDictListMap(mapOf("c" to Dict.CaseDictListMap(emptyMap()), "d" to Dict.CaseString("y"))),
                )
            ),
        )
        val descriptor = Dict.serializer().descriptor
        assertUnionDescriptor(descriptor, "CaseString", "CaseDictListMap")
        assertEquals(StructureKind.MAP, descriptor.getElementDescriptor(1).kind)
    }

    @Test
    fun twoUnionsThatAreArraysOfEachOther(): Unit = runBlocking {
        // Pong first: each initializes the other while it is being initialized.
        assertUnionDescriptor(Pong.serializer().descriptor, "CaseLong", "CasePingList")
        assertDecodes<Ping>(
            "[1,[\"a\",[2]]]",
            Ping.CasePongList(
                listOf(
                    Pong.CaseLong(1),
                    Pong.CasePingList(listOf(Ping.CaseString("a"), Ping.CasePongList(listOf(Pong.CaseLong(2))))),
                )
            ),
        )
        assertDecodes<Pong>("[\"a\"]", Pong.CasePingList(listOf(Ping.CaseString("a"))))
        assertUnionDescriptor(Ping.serializer().descriptor, "CaseString", "CasePongList")
    }

    @Test
    fun aUnionCaseThatIsAUnionOfArraysOfIt(): Unit = runBlocking {
        assertDecodes<Outer>(
            "[true,[\"a\",false]]",
            Outer.CaseInner(
                Inner.CaseOuterList(
                    listOf(
                        Outer.CaseBoolean(true),
                        Outer.CaseInner(Inner.CaseOuterList(listOf(Outer.CaseInner(Inner.CaseString("a")), Outer.CaseBoolean(false)))),
                    )
                )
            ),
        )
        assertDecodes<Inner>("[\"a\"]", Inner.CaseOuterList(listOf(Outer.CaseInner(Inner.CaseString("a")))))
        assertUnionDescriptor(Outer.serializer().descriptor, "CaseBoolean", "CaseInner")
        assertUnionDescriptor(Inner.serializer().descriptor, "CaseString", "CaseOuterList")
    }

    @Test
    fun anInlineUnionCaseThatIsAnArrayOfItsParent(): Unit = runBlocking {
        assertUnionDescriptor(Nested.StringOrArray.serializer().descriptor, "CaseString", "CaseNestedList")
        assertDecodes<Nested>(
            "[true,[\"a\"]]",
            Nested.StringOrArray.CaseNestedList(
                listOf(
                    Nested.CaseBoolean(true),
                    Nested.StringOrArray.CaseNestedList(listOf(Nested.StringOrArray.CaseString("a"))),
                )
            ),
        )
        assertUnionDescriptor(Nested.serializer().descriptor, "CaseBoolean", "StringOrArray")
    }

    /** A union with a discriminator, whose untagged case is an array of itself. */
    @Test
    fun aTaggedUnionWithAnArrayOfItself(): Unit = runBlocking {
        assertDecodes<Expr>(
            "[{\"kind\":\"lit\",\"value\":\"a\"},[]]",
            Expr.CaseExprList(listOf(Expr.Lit("lit", "a"), Expr.CaseExprList(emptyList()))),
        )
        assertUnionDescriptor(Expr.serializer().descriptor, "Lit", "CaseExprList")
    }

    @Test
    fun aUnionOfARecursiveUnion(): Unit = runBlocking {
        assertDecodes<Holder>("[\"a\",[\"b\"]]", Holder.CaseTreeList(listOf(Tree.CaseString("a"), Tree.CaseTreeList(listOf(Tree.CaseString("b"))))))
        assertDecodes<Holder>("1", Holder.CaseLong(1))
        assertUnionDescriptor(Holder.serializer().descriptor, "CaseLong", "CaseTreeList")
    }

    /** The cycle goes through a property of an object, whose serializer reads its element descriptors lazily. */
    @Test
    fun aUnionThatReachesItselfThroughAnObject(): Unit = runBlocking {
        assertUnionDescriptor(NodeOrText.serializer().descriptor, "CaseString", "CaseNode")
        assertDecodes<NodeOrText>(
            "{\"children\":[\"a\",{\"children\":[]}]}",
            NodeOrText.CaseNode(Node(listOf(NodeOrText.CaseString("a"), NodeOrText.CaseNode(Node(emptyList()))))),
        )
    }
}
