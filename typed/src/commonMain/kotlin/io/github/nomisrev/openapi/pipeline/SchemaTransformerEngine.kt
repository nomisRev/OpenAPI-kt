package io.github.nomisrev.openapi.pipeline

import io.github.nomisrev.openapi.transformers.describe
import io.github.nomisrev.openapi.parser.ReferenceOr
import io.github.nomisrev.openapi.Model
import io.github.nomisrev.openapi.scalarDefaultCase
import io.github.nomisrev.openapi.hasNullEnumMember
import io.github.nomisrev.openapi.isOnlyNullEnum
import io.github.nomisrev.openapi.parser.Schema
import io.github.nomisrev.openapi.pipeline.plugins.boolean.BooleanSchemaPlugin
import io.github.nomisrev.openapi.pipeline.plugins.composite.AllOfNullableFlattenPlugin
import io.github.nomisrev.openapi.pipeline.plugins.composite.AllOfPlugin
import io.github.nomisrev.openapi.pipeline.plugins.composite.AnyOfNullableFlattenPlugin
import io.github.nomisrev.openapi.pipeline.plugins.composite.AnyOfPlugin
import io.github.nomisrev.openapi.pipeline.plugins.composite.AnyOfSinglePlugin
import io.github.nomisrev.openapi.pipeline.plugins.composite.OneOfNullableFlattenPlugin
import io.github.nomisrev.openapi.pipeline.plugins.composite.OneOfPlugin
import io.github.nomisrev.openapi.pipeline.plugins.composite.OneOfSinglePlugin
import io.github.nomisrev.openapi.pipeline.plugins.fallback.FallbackPlugin
import io.github.nomisrev.openapi.pipeline.plugins.implicit.ImplicitCollectionPlugin
import io.github.nomisrev.openapi.pipeline.plugins.implicit.ImplicitEnumPlugin
import io.github.nomisrev.openapi.pipeline.plugins.implicit.ImplicitObjectPlugin
import io.github.nomisrev.openapi.pipeline.plugins.reference.DiscriminatedObjectPlugin
import io.github.nomisrev.openapi.pipeline.plugins.reference.DiscriminatedSubtypePlugin
import io.github.nomisrev.openapi.pipeline.plugins.typed.CollectionPlugin
import io.github.nomisrev.openapi.pipeline.plugins.typed.EnumPlugin
import io.github.nomisrev.openapi.pipeline.plugins.typed.ObjectPlugin
import io.github.nomisrev.openapi.pipeline.plugins.typed.PrimitivePlugin
import io.github.nomisrev.openapi.pipeline.plugins.typed.TypeArrayPlugin
import io.github.nomisrev.openapi.pipeline.plugins.typed.flattenSingleTypeArray
import io.github.nomisrev.openapi.registry.Registry
import io.github.nomisrev.openapi.registry.ResolvedSchema
import io.github.nomisrev.openapi.registry.description
import io.github.nomisrev.openapi.registry.isNullableModel
import io.github.nomisrev.openapi.registry.usedThroughPointer
import io.github.nomisrev.openapi.registry.withDefinitions
import io.github.nomisrev.openapi.routes.SchemaContext
import io.github.nomisrev.openapi.transformers.discriminatedSubtypeOrNull
import io.github.nomisrev.openapi.transformers.nullType
import kotlinx.serialization.json.JsonNull

class SchemaTransformerEngine internal constructor(
    private val plugins: List<SchemaTransformerPlugin>,
    private val interceptors: List<ModelInterceptor>
) {

    suspend fun transform(
        ctx: Registry.Scope,
        registry: Registry,
        schema: ResolvedSchema,
        context: SchemaContext,
        resolveReference: Boolean = true
    ): Model {
        // `type: [X, "null"]` is `type: X, nullable: true`: normalise it before any pre-check or plugin reads `type`.
        val useContext = if (context.isJson && schema is ResolvedSchema.Reference && !schema.reference.context.isJson)
            context.direction else context
        val model = with(ctx) {
            // The definitions of the schema that a `$ref` refers to are types of the object it generates.
            transformNormalized(ctx, registry, schema.flattenSingleTypeArray(), useContext, resolveReference)
                .withDefinitions(schema, useContext)
        }
        // The target of a `$ref` that is a JSON Pointer: the use refers to the types the target declares.
        return if ((schema as? ResolvedSchema.Value)?.pointer == null) model else model.usedThroughPointer()
    }

    /**
     * `not` excludes values, which no generated type does: reported, for the schema itself and for a member of its
     * `allOf`, which is merged without it. Not for a use of a component, which is reported where it is declared.
     */
    private suspend fun Registry.Scope.warnNotGenerated(schema: ResolvedSchema) {
        if (schema is ResolvedSchema.Recursive) return
        val declares = schema.schema.not != null ||
            schema.schema.allOf.orEmpty().any { it is ReferenceOr.Value<Schema> && it.value.not != null }
        if (!declares) return
        registry().warn("Schema ${schema.name.describe()}: `not` is not generated, so the type also admits the values it excludes.")
    }

    /**
     * The `default` of a schema whose [model] no default is generated for (an object, a map, a binary value, a value
     * of any type, a union without a representable default, a reference to another schema): reported, so that no default is left out without a
     * word. The default of the other models is read, or reported, where the model is built (a primitive, an enum, a
     * list, a date, a date-time, a UUID). `null` is what such a value is without the keyword and is not reported.
     */
    private fun Registry.Scope.warnDefaultNotGenerated(schema: ResolvedSchema, model: Model) {
        val default = schema.schema.default ?: return
        if (default is JsonNull) return
        val kind = model.kindWithoutDefault() ?: return
        registry().warn("Default value $default at ${schema.name.describe()} is ignored: no default is generated for $kind.")
    }

    /** What a warning calls this model when no default is generated for it, `null` when its default is read. */
    private fun Model.kindWithoutDefault(): String? = when (this) {
        // The class of a component that is a scalar, a list or a map: the default is the one of the value it holds.
        is Model.Object if isScalarWrapper || isTransparentWrapper ->
            properties.values.singleOrNull()?.model?.kindWithoutDefault()
        is Model.Object, is Model.DiscriminatedObject -> "an object"
        is Model.Dictionary -> "a map"
        is Model.ByteArray, is Model.RawResponse -> "a binary value"
        is Model.FreeFormJson, is Model.Primitive.Unit -> "a value of any type"
        is Model.Union -> if (scalarDefaultCase() == null) "a union" else null
        is Model.Reference -> "a reference to another schema"
        is Model.Primitive, is Model.Enum, is Model.Collection, is Model.Date, is Model.DateTime, is Model.Uuid -> null
    }

    /** Keywords that say something no generated type does, or nothing a value can satisfy: reported. */
    private fun Registry.Scope.warnConditionsAndEmptyUnions(schema: ResolvedSchema) {
        if (schema is ResolvedSchema.Recursive) return
        val s = schema.schema
        if (s.`if` != null || s.then != null || s.`else` != null) {
            registry().warn(
                "Schema ${schema.name.describe()}: `if` / `then` / `else` are not generated, so the type does not " +
                    "enforce what they require under their condition."
            )
        }
        listOfNotNull("oneOf".takeIf { s.oneOf?.isEmpty() == true }, "anyOf".takeIf { s.anyOf?.isEmpty() == true })
            .forEach { keyword ->
                registry().warn(
                    "Schema ${schema.name.describe()}: its `$keyword` is empty, which no value validates against. " +
                        "It is read as any JSON value."
                )
            }
    }

    private suspend fun transformNormalized(
        ctx: Registry.Scope,
        registry: Registry,
        schema: ResolvedSchema,
        context: SchemaContext,
        resolveReference: Boolean
    ): Model = with(ctx) {
        warnNotGenerated(schema)
        warnConditionsAndEmptyUnions(schema)
        // Pre-checks
        // An enum whose only member is `null` has no Kotlin enum ([toClosedEnum] generates its nullable underlying type,
        // which declares no class), so a `$ref` to it is that type, not a reference to a class no file declares.
        // The null type declares no class either: a `$ref` to it is the null model.
        val isNullType = schema.schema.type == Schema.Type.Basic.Null
        if (schema is ResolvedSchema.Reference && !resolveReference && !schema.schema.isOnlyNullEnum() && !isNullType) {
            if (schema.ownDefault) useWithOwnDefault(ctx, registry, schema, context)?.let { return it }
            val name = with(ctx) {
                schema.schema.discriminatedSubtypeOrNull(context, schema.reference.name)
            } ?: schema.name
            return Model.Reference(name, with(ctx) { schema.description() }, schema.isNullableModel(), schema.schema.title)
        }
        if (schema is ResolvedSchema.Recursive) {
            return Model.Reference(
                schema.name,
                with(ctx) { schema.description() },
                schema.isNullableModel(),
                schema.schema.title
            )
        }
        if (isNullType) return schema.nullType()

        // Plugin chain
        // A schema that permits `null` itself, `nullable: true` next to `allOf`/`anyOf`/`oneOf` included, models as a
        // nullable model wherever it is resolved. Plugins that model it through another schema (a single `$ref` branch,
        // merged `allOf` members) only see that schema's own nullability. An `enum` with a `null` member permits `null`
        // as `nullable: true` does.
        val permitsNull = schema.isNullable || schema.schema.hasNullEnumMember()
        val model = runChain(ctx, registry, schema, context, plugins)
            .let { if (permitsNull && !it.isNullable) it.with(isNullable = true) else it }
        warnDefaultNotGenerated(schema, model)

        // Interceptor chain
        return interceptors.fold(model) { acc, interceptor ->
            with(interceptor) {
                with(registry) {
                    intercept(acc, context)
                }
            }
        }
    }

    /**
     * A use of a component that gives it a default of its own, next to its `$ref`: the model of the component with
     * that default, which names the component's type as a reference does. `null` for a component no default is
     * generated for (an object, a map, a class that wraps a value), which stays a reference; the default is reported.
     */
    private suspend fun useWithOwnDefault(
        ctx: Registry.Scope,
        registry: Registry,
        schema: ResolvedSchema.Reference,
        context: SchemaContext,
    ): Model? = when (val model = transformNormalized(ctx, registry, schema, context, resolveReference = true)) {
        is Model.Primitive, is Model.Enum, is Model.Collection, is Model.Date, is Model.DateTime, is Model.Uuid -> model
        else -> {
            // A model with a kind that has no default was reported where it was built.
            if (model.kindWithoutDefault() == null) ctx.registry().warn(
                "Default value ${schema.schema.default} next to a reference to ${schema.name.describe()} is ignored: " +
                    "no default is generated for a reference to another schema."
            )
            null
        }
    }

    private suspend fun runChain(
        ctx: Registry.Scope,
        registry: Registry,
        schema: ResolvedSchema,
        context: SchemaContext,
        remainingPlugins: List<SchemaTransformerPlugin>
    ): Model {
        if (remainingPlugins.isEmpty()) {
            throw NoTransformerFoundException("No transformer found for schema: $schema")
        }

        val plugin = remainingPlugins.first()
        val nextPlugins = remainingPlugins.drop(1)

        val next: suspend (ResolvedSchema, SchemaContext) -> Model = { s, c ->
            runChain(ctx, registry, s, c, nextPlugins)
        }

        return plugin.transform(ctx, this, schema, context, next) ?: next(schema, context)
    }

    companion object {
        fun default(): SchemaTransformerEngine = build {
            defaults()
        }

        fun build(block: SchemaTransformerEngineBuilder.() -> Unit): SchemaTransformerEngine {
            val builder = SchemaTransformerEngineBuilder()
            builder.block()
            return builder.build()
        }
    }
}

class SchemaTransformerEngineBuilder {
    private val plugins = mutableListOf<SchemaTransformerPlugin>()
    private val interceptors = mutableListOf<ModelInterceptor>()

    fun defaults() {
        addFirst(Phase.REFERENCE, BooleanSchemaPlugin)
        addFirst(Phase.REFERENCE, DiscriminatedSubtypePlugin)
        addFirst(Phase.REFERENCE, DiscriminatedObjectPlugin)
        addFirst(Phase.COMPOSITE, AllOfNullableFlattenPlugin)
        addFirst(Phase.COMPOSITE, AllOfPlugin)
        addFirst(Phase.COMPOSITE, OneOfNullableFlattenPlugin)
        addFirst(Phase.COMPOSITE, OneOfSinglePlugin)
        addFirst(Phase.COMPOSITE, OneOfPlugin)
        addFirst(Phase.COMPOSITE, AnyOfNullableFlattenPlugin)
        addFirst(Phase.COMPOSITE, AnyOfSinglePlugin)
        addFirst(Phase.COMPOSITE, AnyOfPlugin)
        addFirst(Phase.TYPED, EnumPlugin)
        addFirst(Phase.TYPED, CollectionPlugin)
        addFirst(Phase.TYPED, TypeArrayPlugin)
        addFirst(Phase.TYPED, ObjectPlugin)
        addFirst(Phase.TYPED, PrimitivePlugin)
        addFirst(Phase.IMPLICIT, ImplicitEnumPlugin)
        addFirst(Phase.IMPLICIT, ImplicitCollectionPlugin)
        addFirst(Phase.IMPLICIT, ImplicitObjectPlugin)
        addFirst(Phase.FALLBACK, FallbackPlugin)
    }

    fun addFirst(phase: Phase, plugin: SchemaTransformerPlugin) {
        checkDuplicateKey(plugin.key)
        val index = plugins.indexOfLast { it.phase.ordinal <= phase.ordinal }
        if (index == -1) {
            plugins.add(0, plugin)
        } else {
            plugins.add(index + 1, plugin)
        }
    }

    fun addAfter(key: PluginKey, plugin: SchemaTransformerPlugin) {
        checkDuplicateKey(plugin.key)
        val index = plugins.indexOfFirst { it.key == key }
        if (index == -1) throw IllegalArgumentException("Key $key not found")
        plugins.add(index + 1, plugin)
    }

    fun addBefore(key: PluginKey, plugin: SchemaTransformerPlugin) {
        checkDuplicateKey(plugin.key)
        val index = plugins.indexOfFirst { it.key == key }
        if (index == -1) throw IllegalArgumentException("Key $key not found")
        plugins.add(index, plugin)
    }

    fun replace(key: PluginKey, plugin: SchemaTransformerPlugin) {
        if (plugin.key != key) checkDuplicateKey(plugin.key)
        val index = plugins.indexOfFirst { it.key == key }
        if (index == -1) throw IllegalArgumentException("Key $key not found")
        plugins[index] = plugin
    }

    fun interceptor(interceptor: ModelInterceptor) {
        interceptors.add(interceptor)
    }

    private fun checkDuplicateKey(key: PluginKey) {
        if (plugins.any { it.key == key }) {
            throw IllegalArgumentException("Duplicate PluginKey: ${key.name}")
        }
    }

    internal fun build(): SchemaTransformerEngine {
        val sortedPlugins = plugins.sortedWith(
            compareBy<SchemaTransformerPlugin> { it.phase.ordinal }
                .thenBy { plugins.indexOf(it) }
        )
        return SchemaTransformerEngine(sortedPlugins, interceptors)
    }
}

class NoTransformerFoundException(message: String) : Exception(message)
