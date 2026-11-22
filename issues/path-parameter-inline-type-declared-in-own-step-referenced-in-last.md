# The inline enum of a path parameter is declared in the class of its own step and referred to in the class of the last step

Found 2026-11-23 (census `exploration/build/census-2026-11-22-fixes`, at `065d42f1`; re-run at `8383c7f1`).

**Status:** fixed in `adeb0571`: declaration and reference take the name from one function (`pathParameterTypeName`, `InlineParameterScope.kt`). Proved by `PathParameterStepTypeSpec` (golden `client/path-parameter-step-type`) and `PathParameterStepTypeRuntimeTest` (`PUT /b/x,y/f`); opensuse.org:obs compiles. The open decision below did not have to be taken: two operations that reach one step with different inline types already get two steps (`pkg` and `pkg2`, with the rename warning), each with its own enum. Not tried: a literal child whose class has the parameter's name (`/b/{pkg}/pkg`).

Stage: compile. 1 of 1,547 documents (opensuse.org:obs; it stopped in typed until `be5b5967`). A path parameter that is a list of an inline enum, followed by at least one more path segment: the enum is declared in the class of the parameter's own step (`PkgPath.Pkg`), and every reference names it under the class of the last segment of the operation's path (`PkgPath.FilePath.Pkg`). The two are one class only when the parameter is the last segment. The document is valid.

This is the family of `issues/route-inline-type-owner-class-mismatch.md` (a type declared under one class and referred to under another), with a cause of its own: there the classes of the path are named differently by the tree and by the naming context; here the names agree and the owner differs. In opensuse.org:obs the step class is also renamed (`PackageNamePath2`); the rename is not needed to reproduce it.

## Reproducer

`<scratchpad>/repro/exposed/path-parameter-inline-enum-list-not-last-segment.json`

```json
{"openapi":"3.0.0","info":{"title":"t","version":"1"},
 "paths":{"/b/{pkg}/{file}":{"put":{
   "parameters":[
     {"in":"path","name":"pkg","required":true,"schema":{"type":"array","items":{"type":"string","enum":["x","y"]}}},
     {"in":"path","name":"file","required":true,"schema":{"type":"string"}}],
   "responses":{"204":{"description":"ok"}}}}}}
```

Observed (run 2026-11-23): all phases pass, `diagnostics: []`, `compile exit 1`. The whole class:

```kotlin
public class B internal constructor(private val __client: HttpClient) {
  public fun pkg(pkg: List<PkgPath.FilePath.Pkg>): PkgPath = PkgPath(__client, pkg)

  public class PkgPath internal constructor(
    private val __client: HttpClient,
    private val _pkg: List<FilePath.Pkg>,
  ) {
    public fun `file`(`file`: String): FilePath = FilePath(__client, _pkg, `file`)

    @Serializable
    public enum class Pkg(public val `value`: String) { @SerialName("x") X("x"), @SerialName("y") Y("y"), ; }

    public class FilePath internal constructor(
      private val __client: HttpClient,
      private val _pkg: List<FilePath.Pkg>,
      private val _file: String,
    ) {
      public val put: Put = Put(__client, _pkg, _file)

      public class Put internal constructor(
        private val __client: HttpClient,
        private val _pkg: List<FilePath.Pkg>,
        private val _file: String,
      ) {
        public suspend operator fun invoke() {
          val response = __client.put("b/${this._pkg.joinToString(",") { it.value.encodeURLParameter() }}/${this._file.encodeURLParameter()}")
          if (response.status.value != 204) throw ResponseException(response, "")
        }
      }
    }
  }
}
```

```
api/B.kt:15:45: error: unresolved reference 'Pkg'.
api/B.kt:19:37: error: unresolved reference 'Pkg'.
api/B.kt:36:39: error: unresolved reference 'Pkg'.
api/B.kt:43:41: error: unresolved reference 'Pkg'.
api/B.kt:47:54: error: cannot infer type for type parameter 'T'. Specify it explicitly.
api/B.kt:47:77: error: unresolved reference 'value'.
```

(and two more cascades on line 47).

Variants, run on 2026-11-23:

- `<scratchpad>/repro/exposed/v-path-enum-list-then-literal.json`: `/b/{pkg}/f`, a literal after the parameter. The same errors (`PkgPath.F.Pkg`).
- `<scratchpad>/repro/exposed/v-path-enum-list-last.json`: `/b/{pkg}`, the parameter is the last segment. Compiles: the context name and the step class are the same class.

A path parameter that is an enum itself, not a list of one, is expanded into fixed-value steps and declares no type; an inline object in a path is refused. So a list of an inline enum is the shape that reaches this. A union with an enum case in a path was not tried.

## What the spec says

A path parameter may be an array: `style: simple` is the default for `in: path` and applies to `primitive`, `array` and `object` (OAS 3.0.0 Parameter Object, Style Values). `items` with an `enum` is a plain Schema Object. `["x","y"]` is sent as `x,y`.

## Root cause

Traced by reading; the variants match it.

1. `typed/src/commonMain/kotlin/io/github/nomisrev/openapi/routes/SchemaContext.kt:78`: the model of a parameter has the naming context `NamingContext.path(segments, method).nest(RouteParam(name))`, with the segments of the whole path of the operation.
2. `renderer/src/jvmMain/kotlin/io/github/nomisrev/openapi/TypeMapping.kt:78-112`: for a `NamingContext.Path` the class name is every segment's class, then per nested step; `is NamingContext.RouteParam` adds only its own name (`:107-108`), without the method class. For `pkg` of `PUT /b/{pkg}/{file}` that is `B.PkgPath.FilePath` + `Pkg`.
3. The declaration: `ClientRenderer.kt:170-177`, in `PathNode.toTypeSpec`, puts the inline type of a `PathSegment.Parameter` in the class of that node: `toInlineParameterTypeSpec(config, className, param.name.toPascalCase())`, with `className` = `B.PkgPath`. The comment there states the intent: "a type nested in the class of its own step".
4. The references: `ImplRenderer.kt:112-113`, `addClientConstructorAndState`, types the stored path parameters of every class below with `param.type.publicInputTypeName(config)`: the context name of step 2, unchanged. The navigation function `pkg(...)` in the parent is typed the same way (`ImplRenderer.kt:172`, `model.publicInputTypeName(config)`). Query and header parameters go through a remap to the class that declares them (`inlineParameterTypeName`, `InlineParameterScope.kt:76-97`); `inlineParameterModels()` (`:25-32`) leaves path parameters out, and nothing remaps them.

The decision that produces the wrong output is step 4: the reference is the raw context name, and the declaration of step 3 is somewhere else unless the parameter is the last segment.

## Correct final API

The enum stays where it is declared, in the class of its step, and every reference names it there.

```kotlin
public class B internal constructor(private val __client: HttpClient) {
  public fun pkg(pkg: List<PkgPath.Pkg>): PkgPath = PkgPath(__client, pkg)

  public class PkgPath internal constructor(private val __client: HttpClient, private val _pkg: List<Pkg>) {
    public enum class Pkg(public val `value`: String) { X("x"), Y("y") }
    public fun `file`(`file`: String): FilePath = FilePath(__client, _pkg, `file`)
    public class FilePath internal constructor(..., private val _pkg: List<Pkg>, private val _file: String) { ... }
  }
}
```

Wire: `api.b.pkg(listOf(PkgPath.Pkg.X, PkgPath.Pkg.Y)).file("f").put()` requests `PUT b/x,y/f`.

Open decision: two operations that reach one step with different inline types for the parameter (`PUT /b/{pkg}/{file}` with `enum [x, y]` and `GET /b/{pkg}/other` with `enum [x, z]`). The tree has one node per parameter and type today (opensuse.org:obs has `PackageNamePath` for the string and `PackageNamePath2` for the list); whether two enum lists are two nodes or one was not tried.

## Fix slice

- Renderer: the type of a path parameter is asked from one function that knows the class of the parameter's node (the declaration of `ClientRenderer.kt:170-177`), used by the navigation function, by `addClientConstructorAndState` and by the request code; `AccumulatedParam` can carry the class name of its node.
- One slice with the fixed-value and digit variants of `issues/route-inline-type-owner-class-mismatch.md` only if that report is solved by resolving names from the rendered tree; otherwise on its own.

## Proof

- Failing test first: golden `ClientSpec` cases for the reproducer and the literal variant.
- Runtime: MockEngine on the generated API: the request path of the wire example above.
- Integration tests: not checked for `github.json`, `openai.yaml`, `youtrack.json`; they compile, so no path parameter there is a list of an inline enum before another segment.

## Affected documents

- opensuse.org:obs [2b172818deef551c832c]: `PUT /build/{project_name}/{repository_name}/{architecture_name}/{package_name}/{file_name}`, `package_name` = `{type: array, items: {type: string, enum: ["_repository"]}}` (the other operations declare `package_name` as a string, hence `PackageNamePath2`). `api/Build.kt:457` `packageName2(packageName: List<PackageNamePath2.FileNamePath.PackageName>)`, `:1293`, `:1311`, `:1322` `List<FileNamePath.PackageName>`, `:1326` the cascades; the enum is declared at `:1298` in `PackageNamePath2`. Its only 8 errors (full run on 2026-11-23).

Total 1. A script scan of the census specs (a path parameter of type array whose `items` has an `enum`, not in the last segment of its path) finds no other document. Verified by running: the reproducer, the two variants and the full document.
