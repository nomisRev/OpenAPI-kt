package io.github.nomisrev.openapi

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * How a union's deserializer selects its case for a JSON value, decided from the finished models at generation time
 * ([Model.Union.decision], filled by [withUnionDecisions]): a tree of checks on the decoded JSON value whose leaves
 * are [Case]s, so that one value always selects one case, without decoding a case speculatively and without depending
 * on the order of the cases.
 *
 * Where a check looks at a part of the value only, or cases may admit one value, the generated code asks the cases
 * whether they admit the whole value (their `admitsX` checks, `issues/design-union-admits-predicates.md`), in the order
 * the decision gives, and decodes the first that does.
 *
 * A node selects nothing for a value it has no branch for (a `null` `otherwise`, a kind without a branch): no case
 * admits the value, unless an enclosing [Fallback] does. A [Case] always selects its case. A decision below a check
 * of one JSON kind (the decision of a [ByKind] branch, of a [ByProperty] value, of a [ByFirstElement] element) is only
 * asked about values of that kind; a root decision that is not a [ByKind] means that every case admits one JSON kind
 * (and `null`, for a nullable union, which is the union's own `null`).
 *
 * Case indices are positions in [Model.Union.cases].
 */
@Serializable
sealed interface UnionDecision {
    /**
     * Selects case [case] of the union. [nested] is the path to the case inside a case that is itself a union, whose
     * cases are part of this decision (see [UnionDecisionRules.flattenNestedUnions]): `Case(0, listOf(1))` is the
     * second case of the union that is case 0. Empty for a case that is not a union.
     */
    @Serializable
    @SerialName("Case")
    data class Case(val case: Int, val nested: List<Int> = emptyList()) : UnionDecision

    /** By the JSON kind of the value: the decision for each kind some case admits. */
    @Serializable
    @SerialName("ByKind")
    data class ByKind(val kinds: Map<JsonKind, UnionDecision>) : UnionDecision

    /**
     * By the string value of the object property [property], the tag: the decision for each tag. Either a declared
     * or inferred discriminator ([UnionDispatch.NativeDiscriminator], [UnionDispatch.TaggedCustom], where a tag that
     * several cases have is decided among them) or a required property that every case declares as an enum with
     * values no other case has.
     */
    @Serializable
    @SerialName("ByTag")
    data class ByTag(val property: String, val tags: Map<String, UnionDecision>) : UnionDecision

    /**
     * By the presence of a key in the object, in the order of [keys]: the first key the object has selects its
     * decision, and an object with none of them selects [otherwise]. Either each key is declared by one case only (or
     * required by some cases and declared by no other), and selects those; or [keys] is one key that every case
     * declares and only some require, when nothing else tells the cases apart: an object with it is decided among
     * all the cases, and [otherwise] among the cases that do not require it.
     */
    @Serializable
    @SerialName("ByKey")
    data class ByKey(val keys: Map<String, UnionDecision>, val otherwise: UnionDecision?) : UnionDecision

    /**
     * By membership of the value in an enum: its text (the string, or the number or boolean as written in the
     * schema) selects the decision of [values], any other value [otherwise].
     */
    @Serializable
    @SerialName("ByEnum")
    data class ByEnum(val values: Map<String, UnionDecision>, val otherwise: UnionDecision?) : UnionDecision

    /**
     * By the shape of a number: an integral value within [range] selects [integer], any other number [otherwise].
     */
    @Serializable
    @SerialName("ByNumberShape")
    data class ByNumberShape(
        val integer: UnionDecision,
        val range: IntegerRange,
        val otherwise: UnionDecision?,
    ) : UnionDecision

    /**
     * By the format of a string, decided by parsing it with the parser of the case's serializer: the first format of
     * [formats] that parses the string selects its decision, a string none parses [otherwise].
     */
    @Serializable
    @SerialName("ByFormat")
    data class ByFormat(val formats: Map<StringFormat, UnionDecision>, val otherwise: UnionDecision?) : UnionDecision

    /**
     * By the first element of an array, which [element] decides among the item models of the cases; an empty array
     * selects [empty].
     *
     * With [ofMap], by the first value of an object that is a map, where nothing but the values of the maps tells the
     * cases apart: [element] decides among the value models of the map cases, and an object without values selects
     * [empty], which may be a case that is no map (an object whose properties are all optional).
     */
    @Serializable
    @SerialName("ByFirstElement")
    data class ByFirstElement(
        val element: UnionDecision,
        val empty: UnionDecision,
        val ofMap: Boolean = false,
    ) : UnionDecision

    /**
     * By the value of the object property [property], which every case declares: [value] decides among the cases'
     * declarations of it. An object without the property selects [absent] (`null` when every case requires it).
     */
    @Serializable
    @SerialName("ByProperty")
    data class ByProperty(val property: String, val value: UnionDecision, val absent: UnionDecision?) : UnionDecision

    /**
     * By whether the object property [property] is `null`, when some cases admit `null` there and others do not, and
     * nothing else tells the cases apart: `null` selects [isNull], decided among the cases that admit it (a nullable
     * property, or one that is not required, which reads `null` as absent); any other value, and an object without
     * the property, selects [otherwise], decided among all the cases, the ones that do not admit `null` first.
     */
    @Serializable
    @SerialName("ByNullProperty")
    data class ByNullProperty(val property: String, val isNull: UnionDecision, val otherwise: UnionDecision) : UnionDecision

    /**
     * The values that every case of [among] admits, and that nothing tells apart, select [case] without a warning:
     * the cases read such a value alike, so the choice loses nothing (an empty array, `null`, an object without the
     * one optional property that distinguishes them). [reason] says which values these are.
     */
    @Serializable
    @SerialName("MostSpecific")
    data class MostSpecific(val case: Case, val among: List<Int>, val reason: String) : UnionDecision

    /**
     * [decision], and [fallback] for every value [decision] selects nothing for: a free-form case (any JSON value,
     * or any object), which is selected only when no more specific case is (see [UnionDecisionRules.freeFormFallback]);
     * or the cases without a tag of a union with a discriminator, for a value that no tag selects.
     */
    @Serializable
    @SerialName("Fallback")
    data class Fallback(val decision: UnionDecision, val fallback: UnionDecision) : UnionDecision

    /**
     * The [cases] admit the same values and nothing tells them apart ([reason]): such a value selects [selected], the
     * first declared of them, or the one that is the others without their optional properties, or that does not admit
     * `null` where the others do. The generated code asks [selected] first whether it admits the value, then the
     * others in the order of [cases]: the analysis may also have stopped before it could tell them apart (below
     * [UnionDecisionMaxDepth] levels, at a model that refers to itself, at the values of a map that also declares
     * properties), so that they do not admit the same values. Cases that read such a value [alike] are not asked.
     * Each is reported as a warning of category [AmbiguousUnionCategory].
     */
    @Serializable
    @SerialName("Ambiguous")
    data class Ambiguous(
        val cases: List<Int>,
        val reason: String,
        val selected: Int = cases.first(),
        /**
         * Whether the [cases] read every value they share alike: identical shapes, or shapes that differ only in
         * optional properties such a value does not have. Then no other element of an array, or value of a map,
         * tells them apart either, and the [selected] case reads the whole collection.
         */
        val alike: Boolean = false,
    ) : UnionDecision

    @Serializable
    enum class JsonKind { Object, Array, String, Number, Boolean, Null }

    /** The range of an integer case: its Kotlin type, `Int` or `Long`. */
    @Serializable
    enum class IntegerRange { Int32, Int64 }

    /** The string formats that are typed models: `date-time`, `date` and `uuid`. */
    @Serializable
    enum class StringFormat { DateTime, Date, Uuid }
}

/** The category of the warnings for the [UnionDecision.Ambiguous] nodes of a union's decision. */
const val AmbiguousUnionCategory: String = "ambiguous-union"
