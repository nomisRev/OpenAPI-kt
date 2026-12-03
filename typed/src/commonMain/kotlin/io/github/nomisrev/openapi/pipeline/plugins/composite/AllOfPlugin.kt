package io.github.nomisrev.openapi.pipeline.plugins.composite

import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.pipeline.Phase
import io.github.nomisrev.openapi.pipeline.PluginKey
import io.github.nomisrev.openapi.pipeline.PluginKeys
import io.github.nomisrev.openapi.pipeline.SchemaTransformerEngine
import io.github.nomisrev.openapi.pipeline.SchemaTransformerPlugin
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.ResolvedSchema
import io.github.nomisrev.openapi.registry.isAllOfNullableType
import io.github.nomisrev.openapi.routes.SchemaContext
import io.github.nomisrev.openapi.transformers.allOf
import io.github.nomisrev.openapi.transformers.describe
import io.github.nomisrev.openapi.transformers.isUnionNextToAllOf

object AllOfPlugin : SchemaTransformerPlugin {
    override val key: PluginKey = PluginKeys.AllOf
    override val phase: Phase = Phase.COMPOSITE

    override suspend fun transform(
        ctx: Registry.Scope,
        engine: SchemaTransformerEngine,
        schema: ResolvedSchema,
        context: SchemaContext,
        next: suspend (ResolvedSchema, SchemaContext) -> Model
    ): Model? = with(ctx) {
        val s = schema.schema
        // `allOf: []` has no member: the schema is what its other keywords say.
        if (s.allOf.isNullOrEmpty()) return null
        // A `oneOf` / `anyOf` next to it that is the union of the schema's own type is modelled as that union. The
        // members of an `allOf` always apply, also those that only constrain or require next to a `type`.
        if (s.hasUnionBranches() && !s.compositeTakesPrecedence()) return null
        if (schema.isAllOfNullableType()) return null
        if (s.hasUnionBranches()) {
            // The `allOf` members are properties of each case of the union next to it.
            if (schema.isUnionNextToAllOf()) return null
            if (!s.unionBranchesOnlyConstrain()) {
                val keyword = if (s.oneOf.isNullOrEmpty()) "anyOf" else "oneOf"
                registry().warn(
                    "Schema ${schema.name.describe()}: the `$keyword` next to its `allOf` is not generated, since " +
                        "the `allOf` declares no properties for its branches to add to. The schema is its `allOf`."
                )
            }
        }

        schema.allOf(context, s.allOf!!)
    }
}
