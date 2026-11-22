package io.github.nomisrev.render.test.client.`property`.name.collisions

import kotlin.Int
import kotlin.OptIn
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonContentPolymorphicSerializer
import kotlinx.serialization.json.JsonElement

@Serializable(with = Shape.Serializer::class)
public sealed interface Shape {
  public val xAxis2: Int?

  public val xAxis: Int?

  @SerialName("circle")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Circle.Serializer::class)
  public data class Circle(
    @SerialName("x-axis")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val xAxis2: Int? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val xAxis: Int? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val radius: Int? = null,
  ) : Shape {
    public object Serializer : TaggedCaseSerializer<Circle>(Circle.generatedSerializer(), "kind", "circle")
  }

  @SerialName("square")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Square.Serializer::class)
  public data class Square(
    @SerialName("x-axis")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val xAxis2: Int? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val xAxis: Int? = null,
    @SerialName("side-length")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val sideLength: Int? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val side_length: Int? = null,
  ) : Shape {
    public object Serializer : TaggedCaseSerializer<Square>(Square.generatedSerializer(), "kind", "square")
  }

  public object Serializer : JsonContentPolymorphicSerializer<Shape>(Shape::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<Shape> = when (val tag = element.discriminatorValue("kind")) {
      "circle" -> Circle.serializer()
      "square" -> Square.serializer()
      else -> throw SerializationException("'kind' of Shape selects none of circle, square: " + tag)
    }
  }
}
