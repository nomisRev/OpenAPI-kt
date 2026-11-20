# The Gradle task keeps files it no longer generates, and the build cache brings them back

**Status:** open
**Confirmed:** 2026-11-20 (branch openapi-3.2-streaming), in the committed integration clients
**Stage:** Gradle plugin (`generateOpenApi`)
**Impact:** every project that regenerates into the same directory after the generator or the document changed
**Source spec valid:** not a spec question

## Symptom

`generateOpenApi` writes each generated file into `outputDirectory` and removes nothing. A file that an
earlier run wrote and that the generator no longer produces stays there, compiles with the rest, and
is committed with it.

Five such files were in `integration-tests/`: `openai/.../model/RealtimeCallCreateRequest.kt`
(a multipart body that is no longer a model class; last written on 16 November) and
`youtrack/.../model/{TextFieldValueRead,TextFieldValueWrite,PeriodValueRead,PeriodValueWrite}.kt`
(last written on 1 November). Nothing refers to them. The OpenAI one still held union deserializers of
a renderer that no longer exists, and counted as 7 of 10 "try each case" calls of that client.

With `org.gradle.caching=true` (as in `integration-tests/gradle.properties`) deleting the file by hand
does not help: the task's cache entry was stored from a directory that held the stale file, and
`FROM-CACHE` puts it back.

```
rm integration-tests/openai/src/main/kotlin/io/openai/model/RealtimeCallCreateRequest.kt
cd integration-tests && ./gradlew :openai:test                       # the file is back
rm ...; ./gradlew :openai:generateOpenApi --no-build-cache            # the file stays away
```

## Root cause

Traced. `gradle-plugin/src/main/kotlin/io/github/nomisrev/openapi/gradle/GenerateOpenApiDefinition.kt`
ends with `result.files.forEach { file -> file.writeTo(outputDirectory) }`. The directory is the task's
only output (`GOutputDirectory`), so Gradle snapshots and caches everything in it, stale files included.

The same snapshot holds every other file in that directory. The integration tests generate into
`src/main/kotlin`, next to the hand-written `Smoke.kt` of the GitHub and YouTrack projects: a cache hit
restores the `Smoke.kt` of the run that stored the entry.

## Correct behaviour

A run leaves exactly the files it generated. That needs one decision first, because the directory may
hold files the task did not write:

1. The output directory belongs to the task: it is emptied before generating. Simple, and what Gradle
   assumes of an output directory. Hand-written files (`Smoke.kt`) must move out, and the integration
   tests generate into their own directory.
2. The task remembers what it wrote (a list under `build/`) and deletes the files of the previous run
   that this run did not write. Hand-written files may stay, but the task can then not be cached
   safely, since the cache stores the whole directory.

## What was done

The five files are deleted. The plugin is unchanged.
