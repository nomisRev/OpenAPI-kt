# The model package is rewritten and the api package is not

**Status:** open. Found 2026-11-19 through a test golden whose directory name gave a package segment `null`.
**Confirmed:** 2026-11-19, by reading the code and by generating with `modelPackage = "com.Acme.null.model"` and
`apiPackage = "com.Acme.null.api"`. Whether the generated client compiles was not checked.
**Stage:** generation (packages differ from what was configured), possibly compile
**Impact:** no corpus document (the census uses fixed packages). Any user whose configured package has a segment that
is a Kotlin keyword or has an uppercase letter.
**Source spec valid:** not about the spec.

## Symptom

With the configuration above:

```kotlin
// model files
package com.acme.null_.model
// api files
package com.Acme.`null`.api
import com.acme.null_.model.Thing
```

The model package is lowercased and its keyword segment gets a `_`; the api package is used as configured, and
KotlinPoet escapes the keyword with backticks. With `modelPackage == apiPackage` the models and the api land in two
different packages, and the api does not see the models (`Unresolved reference`); that is how the test harness, which
derives one package from the golden directory name, showed it.

## Root cause

- Model files and every reference to a model class use `config.modelPackage.toPackageName()` (`Generate.kt:95`,
  `TypeMapping.kt:70`, `TypeMapping.kt:100`, `OptionalRenderer.kt:49`, `StatusCodeNames.kt:84`). `toPackageName()`
  (`TypeMapping.kt:115`) calls `String.sanitize()` (`NamingUtils.kt:136-143`), which lowercases, replaces invalid
  characters with `_` and appends `_` to a keyword.
- Api files use `config.apiPackage` as it is (`ClientRenderer.kt:34`, `39`, `42`, `50`, `119`, `ServerStrategy.kt:31`,
  `SerializationUtilsRenderer.kt:45`).
- The Gradle plugin passes both through unchanged (`OpenApiPlugin.kt:24`, `GenerateOpenApiDefinition.kt:45`).

## Correct final API

To be proposed. A package the user configured is either used exactly as configured for both (KotlinPoet escapes a
keyword segment with backticks, which is valid Kotlin), or rewritten by one rule for both, with a warning that says
what it became.
