package io.github.nomisrev.render.test.client.discriminator.default.mapping

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonContentPolymorphicSerializer
import kotlinx.serialization.json.JsonElement

@Serializable(with = Vehicle.Serializer::class)
public sealed interface Vehicle {
  public val wheels: Long?

  @SerialName("car")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Car.Serializer::class)
  public data class Car(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val wheels: Long? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val doors: Long? = null,
  ) : Vehicle {
    public object Serializer : TaggedCaseSerializer<Car>(Car.generatedSerializer(), "kind", "car")
  }

  @SerialName("OtherVehicle")
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class OtherVehicle(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val kind: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val wheels: Long? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val label: String? = null,
  ) : Vehicle

  public object Serializer : JsonContentPolymorphicSerializer<Vehicle>(Vehicle::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<Vehicle> = when (element.discriminatorValue("kind")) {
      "car" -> Car.serializer()
      else -> OtherVehicle.serializer()
    }
  }
}
