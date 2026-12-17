// The guide (PLANNING.md §2, §7.10): every part of the game, with examples drawn by the game's own
// tiles, keys and marks. It reads nothing but the interface's language; reached from Settings.
plugins {
    alias(libs.plugins.thatstheword.android.feature)
}

android {
    namespace = "com.callbackdev.thatstheword.feature.guide"
}

dependencies {
    // The tests check the examples against the real words' files: every one a word of the game.
    testImplementation(project(":core:words"))
    testImplementation(libs.androidx.junit)
}
