package com.callbackdev.thatstheword.buildlogic

import org.gradle.api.Action
import org.gradle.api.GradleException
import org.gradle.api.Task
import java.io.File

/**
 * After a module's run of KSP: every class Hilt or Room has to write code for has its generated file
 * (PLANNING.md §15, 16 Dec 2026, «The start page that did not open»).
 *
 * A run once wrote nothing for `:feature:home`'s release, with no error: the module compiled, the
 * app's component was assembled without the start page's view model, and the installed game crashed
 * at the end of the first run, «Cannot create an instance of HomeViewModel». Nothing in the build
 * notices a file that is not there, so this does: each declaration under one of [ANNOTATIONS] in
 * [sources] must be named by a file KSP wrote under [generated] (`HomeViewModel_HiltModules.java`,
 * `HiltWrapper_WidgetEntryPoint.java`, `Hilt_MainActivity.java`, `ThatsTheWordDatabase_Impl.kt`), or
 * the task fails, naming them.
 *
 * A class rather than a lambda, so the configuration cache can keep it: it holds paths alone.
 */
class KspOutputCheck(private val module: String, private val sources: File, private val generated: File) :
    Action<Task> {
    override fun execute(task: Task) {
        val written = generated.walkTopDown().filter { it.isFile }.map { it.nameWithoutExtension }.toList()
        val missing = sources.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .flatMap { declared(it.readText()) }
            .filter { name -> written.none { file -> wrote(file, name) } }
            .toList()
        if (missing.isNotEmpty()) {
            throw GradleException(
                "KSP wrote no code for ${missing.joinToString()} in $module ($generated). " +
                    "Run the build again with --rerun-tasks; an app built from this run would crash " +
                    "where it asks for them.",
            )
        }
    }

    companion object {
        /**
         * The annotations whose classes get code of their own, found at run time (by Hilt's maps, by
         * Room's reflection) and so missed only there: Hilt's, and Room's database and DAOs.
         */
        private val ANNOTATIONS =
            listOf("HiltViewModel", "EntryPoint", "AndroidEntryPoint", "HiltAndroidApp", "Module", "Database", "Dao")

        /**
         * One of [ANNOTATIONS] at the start of a line (its arguments on as many lines as they take),
         * then the first line that declares a class, an interface or an object, and its name; a
         * comment's line, which starts with its own mark, never counts.
         */
        private val DECLARATION = Regex(
            """(?m)^[ \t]*@(${ANNOTATIONS.joinToString("|")})\b[\s\S]*?""" +
                """^[ \t]*(?:[a-z]+[ \t]+)*(?:class|interface|object)[ \t]+(\w+)""",
        )

        /** The names declared under one of the annotations in [text]. */
        fun declared(text: String): Sequence<String> = DECLARATION.findAll(text).map { it.groupValues[2] }

        /** Whether a generated file named [file] is one written for [name]. */
        fun wrote(file: String, name: String): Boolean =
            file.startsWith("${name}_") || file.endsWith("_$name") || file.contains("_${name}_")

        /** The variant a KSP task runs for ("release" for kspReleaseKotlin); null for the tests' runs. */
        fun variantOf(taskName: String): String? {
            if (!taskName.startsWith("ksp") || !taskName.endsWith("Kotlin")) return null
            val variant = taskName.removePrefix("ksp").removeSuffix("Kotlin")
            if (variant.isEmpty() || variant.endsWith("UnitTest") || variant.endsWith("AndroidTest")) return null
            return variant.replaceFirstChar { it.lowercase() }
        }
    }
}
