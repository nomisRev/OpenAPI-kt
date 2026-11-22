package io.github.nomisrev.openapi

import io.github.nomisrev.openapi.UnionDecision.ByKind
import io.github.nomisrev.openapi.UnionDecision.ByTag
import io.github.nomisrev.openapi.UnionDecision.Case
import io.github.nomisrev.openapi.UnionDecision.MostSpecific

/**
 * Whether the checks of the decision are exact: the case a value selects is the only case that can admit the value.
 * The kind of the value and a tag are such checks, and so is the choice among cases that read a whole value alike.
 * Any other check is made on a part of the value (a key, one property, the first element), or selects a case among
 * several that may admit the value (a member of an enum next to any string, a format, a fallback, cases nothing tells
 * apart): the selected case may then not admit the whole value while another case does. Such a union asks its cases
 * whether they admit the value, with the checks of [checkedModels] (`issues/design-union-admits-predicates.md`).
 */
val UnionDecision.isExact: Boolean
    get() = nodes().all { it is ByKind || it is ByTag || it is Case || it is MostSpecific }

/**
 * The models that need a check of their values, "is this JSON value one of this model?", by their context: the cases
 * of every union of the tree whose decision is not exact ([isExact]), and every model the values of such a case
 * contain (the properties of an object, the items of an array, the values of a map, the cases of a union, the
 * subtypes of a discriminated base), so that the check of a model can ask the checks of its parts. A reference is the
 * model it resolves to.
 */
fun ApiTree.checkedModels(): Set<NamingContext> {
    val named = namedModels(models)
    val checked = linkedSetOf<NamingContext>()
    // By model and not by context: two models can have one context (the cases named `One` of two inline unions of the
    // responses of one operation), and what the second contains is collected too.
    val visited = hashSetOf<Model>()
    fun Model.collect() {
        when (this) {
            is Model.Reference -> named.resolve(this)?.collect()
            is Model.Object -> if (visited.add(this)) {
                checked += context
                properties.values.forEach { it.model.collect() }
                (additionalProperties as? Model.Object.AdditionalProperties.Schema)?.value?.collect()
                definitions.forEach { it.collect() }
            }
            is Model.Enum -> checked += context
            is Model.Union -> if (visited.add(this)) {
                checked += context
                cases.forEach { it.model.collect() }
            }
            is Model.DiscriminatedObject -> if (visited.add(this)) {
                checked += context
                subtypes.forEach { it.collect() }
            }
            is Model.Collection -> inner.collect()
            is Model.Dictionary -> inner.collect()
            else -> Unit
        }
    }
    unions().filter { it.decision?.isExact == false }.forEach { union -> union.cases.forEach { it.model.collect() } }
    return checked
}
