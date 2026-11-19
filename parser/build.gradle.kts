plugins {
    id(libs.plugins.multiplatform.get().pluginId)
    alias(libs.plugins.serialization)
    id(libs.plugins.publish.get().pluginId)
    alias(libs.plugins.dokka)
    alias(libs.plugins.kotlinxresources)
    id("test-conventions")
}

kotlin {
    compilerOptions{
        freeCompilerArgs.addAll(listOfNotNull(
            "-Xcontext-sensitive-resolution",
            "-Xreturn-value-checker=full",
            "-Xname-based-destructuring=complete",
            "-Xcollection-literals",
            "-Xdebug".takeIf { System.getProperty("idea.active") == "true" }
        ))
        allWarningsAsErrors = true
        extraWarnings = true
        progressiveMode = true
    }
    explicitApi()

    jvm()
    macosArm64()
    js {
        browser {
            testTask {
                useKarma {
                    useChromeHeadless()
                }
            }
        }
    }

    sourceSets {
        commonMain {
            dependencies {
                api(libs.json)
                api(libs.kaml)
                implementation(libs.snakeyaml.engine.kmp)
            }
        }
        commonTest {
            dependencies {
                implementation(libs.test)
                implementation(libs.kotlinxresources)
            }
        }
    }
}

dokka {
    moduleName = "OpenAPI Kotlin Parser"
    dokkaSourceSets.named("commonMain") {
        includes.from("README.md")
        sourceLink {
            localDirectory.set(file("src/commonMain/kotlin"))
            remoteUrl("https://github.com/nomisRev/OpenAPI-kt/tree/main/parser/src/commonMain")
            remoteLineSuffix = "#L"
        }
    }
}
