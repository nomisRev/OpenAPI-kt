package io.github.nomisrev.openapi

import io.github.nomisrev.openapi.transformers.reads
import kotlinx.serialization.json.JsonPrimitive

/** The sole scalar case that can represent the declared JSON default, or null when it cannot be proven. */
fun Model.Union.scalarDefaultCase(): Model.Union.Case? {
    val value = (default as? Model.Default.Value)?.value as? JsonPrimitive ?: return null
    if (dispatch != UnionDispatch.Structural) return null
    return cases.filter { case ->
        when (val model = case.model) {
            is Model.Primitive.String -> value.isString
            is Model.Date, is Model.DateTime, is Model.Uuid -> value.isString && model.reads(value)
            is Model.Primitive.Boolean -> !value.isString && model.reads(value)
            is Model.Primitive.Int, is Model.Primitive.Long -> !value.isString && model.reads(value)
            is Model.Primitive.Float -> !value.isString && value.content.toFloatOrNull()?.isFinite() == true
            is Model.Primitive.Double -> !value.isString && value.content.toDoubleOrNull()?.isFinite() == true
            is Model.Object -> if (model.isTransparentWrapper || model.isScalarWrapper) return null else false
            is Model.Dictionary, is Model.Collection, is Model.DiscriminatedObject -> false
            else -> return null
        }
    }.singleOrNull()?.takeIf { case ->
        when (val model = case.model) {
            is Model.Primitive.String -> model.constraint == null
            is Model.Primitive.Int -> model.constraint == null
            is Model.Primitive.Long -> model.constraint == null
            is Model.Primitive.Float -> model.constraint == null
            is Model.Primitive.Double -> model.constraint == null
            else -> true
        }
    }
}
