package com.thesis.fursight.di

import com.thesis.fursight.MyApp
import java.io.File
import java.lang.reflect.Modifier
import java.util.jar.JarFile
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.core.module.Module

/**
 * Guards against Koin modules that are declared but never registered in
 * [allModules]. An unregistered module is invisible at compile time but
 * throws `NoBeanDefFoundException` at runtime, which previously crashed the
 * app on sign-in because `dashboardModule` and `calendarModule` were missing.
 *
 * Every Kotlin file named `*Module.kt` compiles to a `*ModuleKt` file facade
 * exposing its top-level `val ...: Module` as a public static getter, so the
 * discovered set is derived from the compiled output rather than a hand-made
 * list that can drift.
 */
class AppModuleRegistrationTest {

    @Test
    fun `every declared Koin module is registered in allModules`() {
        val declared = declaredKoinModules()
        val registered = allModules.toSet()

        assertTrue(
            "Koin module discovery found nothing, so the guard is not working. " +
                "Classpath roots searched: ${packageLocations()}",
            declared.isNotEmpty()
        )

        val missing = declared.filterNot { it.module in registered }

        assertTrue(
            "These Kotlin files declare a Koin module that is missing from " +
                "allModules, which throws NoBeanDefFoundException at runtime: " +
                missing.map { it.origin },
            missing.isEmpty()
        )
    }

    private fun declaredKoinModules(): List<DeclaredModule> {
        val loader = javaClass.classLoader ?: return emptyList()

        return packageLocations()
            .flatMap(::classNamesIn)
            .distinct()
            .sorted()
            .flatMap { koinModulesIn(it, loader) }
    }

    /**
     * Classpath roots holding the production classes of this module. Anchoring
     * on a real production class is required because the compiled output is not
     * reliably reachable through package-directory classloader lookups.
     */
    private fun packageLocations(): List<File> =
        listOf(MyApp::class.java, javaClass)
            .mapNotNull { it.protectionDomain?.codeSource?.location }
            .map { File(it.toURI()) }
            .distinct()

    private fun classNamesIn(root: File): List<String> = when {
        root.isDirectory -> {
            val packageDirectory = File(root, PACKAGE_PATH)
            if (packageDirectory.isDirectory) {
                packageDirectory.walkTopDown()
                    .filter { it.isFile && it.name.endsWith(FILE_FACADE_SUFFIX) }
                    .map { facadeClassName(packageDirectory, it) }
                    .toList()
            } else {
                emptyList()
            }
        }

        root.name.endsWith(JAR_SUFFIX, ignoreCase = true) ->
            JarFile(root).use(::facadeClassNamesIn)

        else -> emptyList()
    }

    private fun facadeClassName(packageDirectory: File, facade: File): String =
        PACKAGE_NAME +
            "." +
            facade.relativeTo(packageDirectory).invariantSeparatorsPath
                .removeSuffix(".class")

    private fun facadeClassNamesIn(archive: JarFile): List<String> =
        archive.entries().asSequence()
            .filter { entry ->
                !entry.isDirectory &&
                    entry.name.startsWith("$PACKAGE_PATH/") &&
                    entry.name.endsWith(FILE_FACADE_SUFFIX)
            }
            .map { it.name.removeSuffix(".class").replace('/', '.') }
            .toList()

    /**
     * Reads the top-level `val ...: Module` declarations of one compiled
     * `*Module.kt` file facade. The facade's own name is carried along so the
     * failure message can point at the Kotlin file that needs registering.
     */
    private fun koinModulesIn(className: String, loader: ClassLoader): List<DeclaredModule> {
        val facade = Class.forName(className, false, loader)
        val fileFacade = className.substringAfterLast('.')
        return facade.declaredMethods
            .filter { method ->
                Modifier.isStatic(method.modifiers) &&
                    method.parameterCount == 0 &&
                    Module::class.java.isAssignableFrom(method.returnType)
            }
            .map { method ->
                DeclaredModule(
                    origin = "$fileFacade.${method.name}",
                    module = method.invoke(null) as Module
                )
            }
    }

    private data class DeclaredModule(val origin: String, val module: Module)

    private companion object {
        private const val PACKAGE_NAME = "com.thesis.fursight"
        private const val PACKAGE_PATH = "com/thesis/fursight"
        private const val FILE_FACADE_SUFFIX = "ModuleKt.class"
        private const val JAR_SUFFIX = ".jar"
    }
}
