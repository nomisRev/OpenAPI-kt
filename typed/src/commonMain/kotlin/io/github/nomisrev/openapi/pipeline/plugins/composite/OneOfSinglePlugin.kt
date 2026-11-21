package io.github.nomisrev.openapi.pipeline.plugins.composite

import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.pipeline.Phase
import io.github.nomisrev.openapi.pipeline.PluginKey
import io.github.nomisrev.openapi.pipeline.PluginKeys
import io.github.nomisrev.openapi.pipeline.SchemaTransformerEngine
import io.github.nomisrev.openapi.pipeline.SchemaTransformerPlugin
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.ResolvedSchema
import io.github.nomisrev.openapi.routes.SchemaContext

object OneOfSinglePlugin : SchemaTransformerPlugin {
    override val key: PluginKey = PluginKeys.OneOfSingle
    override val phase: Phase = Phase.COMPOSITE

    override suspend fun transform(
        ctx: Registry.Scope,
        engine: SchemaTransformerEngine,
        schema: ResolvedSchema,
        context: SchemaContext,
        next: suspend (ResolvedSchema, SchemaContext) -> Model
    ): Model? = with(ctx) {
        if (!schema.schema.compositeTakesPrecedence()) return null
        val oneOf = schema.schema.oneOf ?: return null
        if (oneOf.size != 1) return null
        // A default case (OpenAPI 3.2 `defaultMapping`) is a second case: the union, not an alias of the branch.
        if (schema.schema.discriminator?.defaultMapping != null) return null

        schema.singleBranch(oneOf.single(), context)
    }
}
