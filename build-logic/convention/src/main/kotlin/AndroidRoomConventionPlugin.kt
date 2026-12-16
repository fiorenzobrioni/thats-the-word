import androidx.room.gradle.RoomExtension
import com.android.build.api.variant.AndroidComponentsExtension
import com.android.build.api.variant.HasUnitTest
import com.callbackdev.thatstheword.buildlogic.kspOneAtATime
import com.callbackdev.thatstheword.buildlogic.library
import com.callbackdev.thatstheword.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * Room with KSP. Schemas are exported to `<module>/schemas` and committed (PLANNING.md §5), so
 * every auto-migration is generated from a schema that is in the repo's history.
 */
class AndroidRoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("androidx.room")
            pluginManager.apply("com.google.devtools.ksp")
            // KSP2's runs take turns across the build (`kspOneAtATime`).
            kspOneAtATime()

            extensions.configure<RoomExtension> {
                schemaDirectory("$projectDir/schemas")
            }
            // MigrationTestHelper reads the committed schemas as assets: the Robolectric tests
            // (the unit tests) open them, so every migration is tested without a device.
            extensions.getByType(AndroidComponentsExtension::class.java).apply {
                onVariants { variant ->
                    (variant as? HasUnitTest)?.unitTest?.sources?.assets?.addStaticSourceDirectory(
                        "$projectDir/schemas",
                    )
                }
            }

            dependencies {
                add("implementation", libs.library("androidx-room-runtime"))
                add("ksp", libs.library("androidx-room-compiler"))
                add("testImplementation", libs.library("androidx-room-testing"))
                add("testImplementation", libs.library("robolectric"))
                add("testImplementation", libs.library("androidx-junit"))
            }
        }
    }
}
