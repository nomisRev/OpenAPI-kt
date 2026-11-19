package io.github.nomisrev.openapi

fun Model.EnumValue.wireValue(): String = rawValue ?: "null"

/**
 * Whether this is an enum without a `type` whose members are JSON primitives of more than one JSON type
 * (`["a", 1]`, `[1, true]`): its [Model.Enum.inner] is a free-form JSON primitive and each of its values is of the JSON
 * type of its member, so `"1"` is a [Model.EnumValue.String] and `1` a [Model.EnumValue.Long].
 */
val Model.Enum.isJsonPrimitiveEnum: Boolean
    get() = (inner as? Model.FreeFormJson)?.isPrimitive == true
