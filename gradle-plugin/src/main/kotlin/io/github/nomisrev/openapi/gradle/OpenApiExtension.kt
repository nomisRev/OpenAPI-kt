package io.github.nomisrev.openapi.gradle

import org.gradle.api.file.DirectoryProperty
import javax.inject.Inject
import org.gradle.api.model.ObjectFactory
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty

abstract class OpenApiExtension @Inject constructor(objects: ObjectFactory) {
    val specFile: RegularFileProperty = objects.fileProperty()
    val modelPackage: Property<String> = objects.property(String::class.java)
    val apiPackage: Property<String> = objects.property(String::class.java)

    /**
     * The name of the generated client class, as it is. Unset, the class is named from the document's `info.title`;
     * a name that is not a Kotlin class name fails the generation.
     */
    val clientName: Property<String> = objects.property(String::class.java)

    /**
     * The names of the extensions that hold a subtype's discriminator tag, in order of preference: in a base without a
     * mapping, the first one a subtype carries confirms its tag. By default AutoRest's `x-ms-discriminator-value`; an
     * empty list reads none.
     */
    val discriminatorValueExtensions: ListProperty<String> = objects.listProperty(String::class.java)
    /** Inclusive JVM slot budget for ordinary data classes, from 1 to 255. */
    val maxDataClassJvmSlots: Property<Int> = objects.property(Int::class.javaObjectType)
    /** Inclusive slot budget for ordinary operation methods, from 1 to 255. */
    val maxOperationJvmSlots: Property<Int> = objects.property(Int::class.javaObjectType)
    val targets: SetProperty<String> = objects.setProperty(String::class.java)
    val excludedPaths: SetProperty<String> = objects.setProperty(String::class.java)

    /**
     * Where the generated sources are written, by default `build/generated/openapi`. The directory belongs to the
     * task: every run empties it before it writes, so it must not hold files written by hand.
     */
    val outputDirectory: DirectoryProperty = objects.directoryProperty()
}
