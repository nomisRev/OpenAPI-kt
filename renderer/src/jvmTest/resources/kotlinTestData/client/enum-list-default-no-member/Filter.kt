package io.github.nomisrev.render.test.client.`enum`.list.default.no.member

import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Filter(
  public val states: List<States>,
  @Required
  public val kinds: List<Kinds> = listOf(Kinds.Task, Kinds.Bug),
) {
  @Serializable
  public enum class Kinds(
    public val `value`: String,
  ) {
    @SerialName("bug")
    Bug("bug"),
    @SerialName("task")
    Task("task"),
    ;
  }

  @Serializable
  public enum class States(
    public val `value`: String,
  ) {
    @SerialName("open")
    Open("open"),
    @SerialName("closed")
    Closed("closed"),
    ;
  }
}
