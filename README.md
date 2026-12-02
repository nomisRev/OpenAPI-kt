# Module OpenAPI-kt

[![Maven Central](https://img.shields.io/maven-central/v/io.github.nomisrev/openapi-kt-parser?color=4caf50&label=latest%20release)](https://central.sonatype.com/search?q=g:io.github.nomisrev/openapi-kt-parser)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](https://www.apache.org/licenses/LICENSE-2.0)

**WORK IN PROGRESS**

OpenAPI-kt is a toolset for working with OpenAPI in Kotlin. This project exists out of several pieces, and they can be
combined in different ways to achieve different goals.

- parser: A OpenAPI parser, and typed ADT based on KotlinX Serialization
- typed: A version of the `Core` ADT, structures the data in a convenient way to retrieve.
- renderer: A code generator that generates code from the `OpenAPI Typed` ADT
- gradle-plugin: Gradle plugin to conveniently generate clients

## Code Generation

Add the following to your `build.gradle.kts` file.

```kotlin
plugin {
    id("io.github.nomisrev:openapi-kt-gradle-plugin") version "0.0.9"
}

configure<OpenApiExtension> {
    specFile.set(rootProject.file("youtrack.json"))
}
```

Then run the following command to generate the code, but it will also automatically run when you build your project.

```shell
./gradlew generateOpenApi
```

This will generate a `io.github.nomisrev.youtrack` package with the generated code, in your `/build/generated` directory.

## Configuring the generated client

Generated clients require Ktor's `expectSuccess = false` for operations to return declared HTTP
errors as typed responses. This is Ktor's default. Keep it when supplying a custom configuration.

```kotlin
val api = Api("https://example.com") {
    expectSuccess = false
    install(ContentNegotiation) { json() }
}
```

For example, an operation that declares a `404` can return `Response.NotFound`. With
`expectSuccess = true`, Ktor throws `ClientRequestException` before the operation can return that case.
