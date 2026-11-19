package io.github.nomisrev.render.test.client.union.recursive

import kotlin.collections.List
import kotlinx.serialization.Serializable

@Serializable
public data class Node(
  public val children: List<NodeOrText>,
)
