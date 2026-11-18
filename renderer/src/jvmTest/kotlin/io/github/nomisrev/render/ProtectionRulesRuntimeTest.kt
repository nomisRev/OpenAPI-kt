package io.github.nomisrev.render

import io.github.nomisrev.render.test.union.protection.rules.ProtectionRules
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `union/protection-rules` golden, github's `environment.protection_rules`: an `anyOf` of three
 * objects where `wait_timer` and `prevent_self_review`/`reviewers` are each one case's optional keys. An object with
 * none of them is the case that declares none, as the unique-key dispatch read it before the decision tree.
 */
class ProtectionRulesRuntimeTest {
    @Test
    fun eachCaseIsSelectedByTheKeysOnlyItDeclares() {
        assertEquals(
            ProtectionRules.IdAndNodeIdAndTypeAndWaitTimer(id = 1, nodeId = "n", type = "wait_timer", waitTimer = 30),
            Json.decodeFromString<ProtectionRules>("""{"id":1,"node_id":"n","type":"wait_timer","wait_timer":30}"""),
        )
        assertEquals(
            ProtectionRules.IdAndNodeIdAndTypeAndPreventSelfReviewAndReviewers(id = 1, nodeId = "n", type = "required_reviewers", reviewers = listOf("a")),
            Json.decodeFromString<ProtectionRules>("""{"id":1,"node_id":"n","type":"required_reviewers","reviewers":["a"]}"""),
        )
    }

    @Test
    fun anObjectWithoutAnyOfThoseKeysIsTheCaseThatDeclaresNone() {
        assertEquals(
            ProtectionRules.IdAndNodeIdAndType(id = 1, nodeId = "n", type = "branch_policy"),
            Json.decodeFromString<ProtectionRules>("""{"id":1,"node_id":"n","type":"branch_policy"}"""),
        )
    }
}
