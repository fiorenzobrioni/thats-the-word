import com.callbackdev.thatstheword.buildlogic.kspOneAtATime
import com.callbackdev.thatstheword.buildlogic.library
import com.callbackdev.thatstheword.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * Hilt on an Android module, with its annotation processor run by KSP: one run at a time across the
 * build, and every run checked for what it had to write (`kspOneAtATime`), because a run that
 * writes nothing fails nowhere else.
 */
class AndroidHiltConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.google.devtools.ksp")
            pluginManager.apply("com.google.dagger.hilt.android")
            kspOneAtATime()

            dependencies {
                add("implementation", libs.library("hilt-android"))
                add("ksp", libs.library("hilt-compiler"))
            }
        }
    }
}
