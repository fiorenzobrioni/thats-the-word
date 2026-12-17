package com.callbackdev.thatstheword.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import com.callbackdev.thatstheword.core.designsystem.theme.entryFacesFor
import com.callbackdev.thatstheword.core.designsystem.theme.familyFor
import com.callbackdev.thatstheword.core.designsystem.theme.thatsTheWordType
import com.callbackdev.thatstheword.core.designsystem.theme.thatsTheWordTypography
import com.callbackdev.thatstheword.core.model.AppFont
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

/**
 * The typeface setting reaches every line of the app: Material's roles are found by reflection,
 * so a role added by a new Material version and not copied would fail here instead of setting one
 * line of the app in the platform face.
 */
class TypographyTest {
    @Test
    fun `every Material role is set in the chosen family`() {
        for (font in AppFont.entries) {
            val typography = thatsTheWordTypography(font)
            val roles = Typography::class.java.methods
                .filter {
                    it.parameterCount == 0 && it.returnType == TextStyle::class.java && it.name.startsWith("get")
                }
                .filterNot { it.name.contains("Emphasized") }
            assertThat(roles).isNotEmpty()
            for (role in roles) {
                val style = role.invoke(typography) as TextStyle
                assertWithMessage("${font.name}.${role.name}").that(style.fontFamily).isEqualTo(familyFor(font))
            }
        }
    }

    @Test
    fun `the game's own roles are in the chosen family, the hero tabular`() {
        for (font in AppFont.entries) {
            val type = thatsTheWordType(font)
            for (style in listOf(type.wordmark, type.eyebrow, type.tileLetter, type.heroNumber)) {
                assertThat(style.fontFamily).isEqualTo(familyFor(font))
            }
            assertThat(type.heroNumber.fontFeatureSettings).isEqualTo("tnum")
        }
    }

    @Test
    fun `a word and its meaning are in the dictionary's face, the phone's own when the player chose it`() {
        for (font in AppFont.entries) {
            val type = thatsTheWordType(font)
            val faces = entryFacesFor(font)
            assertThat(type.foundWord.fontFamily).isEqualTo(faces.headline)
            assertThat(type.entryTitle.fontFamily).isEqualTo(faces.headline)
            for (style in listOf(type.entryWord, type.entryKind, type.entryMeaning)) {
                assertThat(style.fontFamily).isEqualTo(faces.text)
            }
            assertThat(type.entryKind.fontStyle).isEqualTo(FontStyle.Italic)
        }
        // Neither bundled sans draws a word's entry; the phone's own face draws all of its player's.
        assertThat(entryFacesFor(AppFont.GOOGLE_SANS).text).isNotEqualTo(familyFor(AppFont.GOOGLE_SANS))
        assertThat(entryFacesFor(AppFont.INTER).text).isEqualTo(entryFacesFor(AppFont.GOOGLE_SANS).text)
        assertThat(entryFacesFor(AppFont.SYSTEM).text).isEqualTo(familyFor(AppFont.SYSTEM))
    }
}
