package io.github.nomisrev.render.test.client.`inline`.`enum`.list.default

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.http.encodeURLParameter
import kotlin.collections.List
import kotlinx.serialization.Serializable

public class _2 internal constructor(
  private val __client: HttpClient,
) {
  public val events: Events = Events(__client)

  public class Events internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(eventTypes: List<EventTypes>? = listOf(EventTypes.MessageCreate, EventTypes.ParticipantsLeave)) {
        val response = __client.get("2/events") {
          eventTypes?.forEach { this.url.encodedParameters.append("event_types", it.toString().encodeURLParameter()) }
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      @Serializable
      public enum class EventTypes {
        MessageCreate,
        ParticipantsJoin,
        ParticipantsLeave,
      }
    }
  }
}
