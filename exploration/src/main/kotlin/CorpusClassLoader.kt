package exploration

import java.io.File

/** Load each compiled class without running static initializers. Run with only one document on the classpath. */
internal object CorpusClassLoader {
    @JvmStatic
    fun main(args: Array<String>) {
        val directory = File(args.single())
        val loader = ClassLoader.getSystemClassLoader()
        var checked = 0
        var failures = 0
        directory.walkTopDown().filter { it.isFile && it.extension == "class" }.forEach { file ->
            val name = file.relativeTo(directory).invariantSeparatorsPath.removeSuffix(".class").replace('/', '.')
            checked++
            try {
                Class.forName(name, false, loader)
            } catch (failure: LinkageError) {
                System.err.println("$name: $failure")
                failures++
            }
        }
        check(checked > 0) { "No compiled classes found in $directory" }
        check(failures == 0) { "$failures of $checked classes failed to load" }
    }
}
