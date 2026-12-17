package com.callbackdev.thatstheword.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * The app's own colour inside the app (PLANNING.md §7.12; the owner, §15, 17 Dec 2026): the
 * launcher mark's berry, one step deeper where it stands on a page, the «mora». Like the
 * feedback's, it follows neither the dress nor the wallpaper: it is the game's signature, and it is
 * spent on very little, the one thing to do today and the moments a word is found for good. The
 * hue is the only one free: the ink blue and the amber are the marks', and the page's own azure
 * would stand beside them as a third.
 */
object AccentColors {
    /** On a light page: a button's ground under white, and the ink of a line set on the page. */
    val Mora = Color(0xFF96297C)

    /**
     * On a dark page a button's ground: the launcher's middle tone, a touch lighter. The mora is
     * too near a dark page to read as a button there; this stands 3:1 from the card under it and
     * keeps its white words above 4.5:1.
     */
    val Berry = Color(0xFFB23B95)

    /** On a dark page the ink of a line: the mora, lit, 4.5:1 on every dark ground. */
    val MoraLight = Color(0xFFE48FCF)

    /** What is written on a button's ground, light or dark. */
    val OnAccent = Color.White
}

/** The accent as a page wears it: a button's [ground] and what is written [onGround], and the [ink] of a line. */
@Immutable
data class Accent(val ground: Color, val onGround: Color, val ink: Color)

/** The accent for a page whose ground is [surface]: the dark tones where the page is dark. */
fun accentOn(surface: Color): Accent = if (surface.luminance() < DARK_PAGE) {
    Accent(AccentColors.Berry, AccentColors.OnAccent, AccentColors.MoraLight)
} else {
    Accent(AccentColors.Mora, AccentColors.OnAccent, AccentColors.Mora)
}

/** The accent for the page being drawn. */
@Composable
@ReadOnlyComposable
fun accent(): Accent = accentOn(MaterialTheme.colorScheme.surface)
