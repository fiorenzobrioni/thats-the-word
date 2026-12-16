package com.callbackdev.thatstheword.buildlogic

import org.gradle.api.Project
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters

/**
 * The build's KSP runs, one at a time (PLANNING.md §15, 16 Dec 2026, «The start page that did not
 * open»). KSP2 runs in Gradle's own process, and two of its runs side by side, in two modules, can
 * leave one of them with nothing written and no error: measured here, `--rerun-tasks` on every KSP
 * task failed [KspOutputCheck] two runs in four with the build parallel (`:feature:home`'s view
 * model, once `:widget`'s entry point), whether KSP was incremental or not, and passed four in four
 * with the build serial. So the KSP tasks take turns, and everything else stays parallel.
 */
abstract class KspTurn : BuildService<BuildServiceParameters.None>

/**
 * Every KSP task of this module takes its turn at the build's one [KspTurn], and each run for a
 * variant is checked for what it had to write ([KspOutputCheck]). Once a module, whichever of the
 * conventions that bring KSP asks first.
 */
internal fun Project.kspOneAtATime() {
    if (extensions.extraProperties.has(GUARDED)) return
    extensions.extraProperties.set(GUARDED, true)
    val turn = gradle.sharedServices.registerIfAbsent("kspTurn", KspTurn::class.java) {
        maxParallelUsages.set(1)
    }
    val sources = file("src/main")
    tasks.matching { it.name.startsWith("ksp") && it.name.endsWith("Kotlin") }.configureEach {
        usesService(turn)
        // The variants' own runs (kspDebugKotlin, kspReleaseKotlin), not the tests'.
        val variant = KspOutputCheck.variantOf(name) ?: return@configureEach
        doLast(KspOutputCheck(path, sources, layout.buildDirectory.dir("generated/ksp/$variant").get().asFile))
    }
}

private const val GUARDED = "thatstheword.kspOneAtATime"
