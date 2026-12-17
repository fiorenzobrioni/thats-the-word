package com.callbackdev.thatstheword.widget

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.WidgetCardColor
import com.callbackdev.thatstheword.core.model.WidgetFinish
import com.callbackdev.thatstheword.core.model.WidgetGround
import com.callbackdev.thatstheword.core.model.WidgetLook
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class WidgetLookStoreTest {
    @get:Rule val folder = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val store by lazy {
        WidgetLookStore(PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "look.preferences_pb") })
    }

    @After
    fun close() = scope.cancel()

    @Test
    fun `a card nobody configured wears the defaults`() = runTest {
        val look = store.lookFor(7)
        assertThat(look).isEqualTo(WidgetLook())
        assertThat(look.ground).isEqualTo(WidgetGround.COLOR)
        assertThat(look.cardColor).isEqualTo(WidgetCardColor.CLAY)
        assertThat(look.opacityPct).isEqualTo(100)
        assertThat(look.finish).isEqualTo(WidgetFinish.FLAT)
        assertThat(look.showStreak).isTrue()
        assertThat(look.showDate).isTrue()
    }

    @Test
    fun `each card keeps its own look`() = runTest {
        val ochre = WidgetLook(
            cardColor = WidgetCardColor.OCHRE,
            opacityPct = 40,
            finish = WidgetFinish.AURORA,
            languages = setOf(Language.SPANISH, Language.ITALIAN),
        )
        val light =
            WidgetLook(ground = WidgetGround.LIGHT, finish = WidgetFinish.GLASS, showStreak = false, showDate = false)
        store.set(1, ochre)
        store.set(2, light)
        assertThat(store.lookFor(1)).isEqualTo(ochre)
        assertThat(store.lookFor(2)).isEqualTo(light)
    }

    @Test
    fun `a removed card leaves nothing behind`() = runTest {
        store.set(3, WidgetLook(finish = WidgetFinish.GLOW))
        store.forget(intArrayOf(3))
        assertThat(store.lookFor(3)).isEqualTo(WidgetLook())
    }

    @Test
    fun `an opacity out of range is clamped`() = runTest {
        store.set(4, WidgetLook(opacityPct = 140))
        assertThat(store.lookFor(4).opacityPct).isEqualTo(100)
    }

    @Test
    fun `a card never shows no language`() = runTest {
        store.set(5, WidgetLook(languages = emptySet()))
        assertThat(store.lookFor(5).languages).isEqualTo(Language.entries.toSet())
    }

    @Test
    fun `the notebook card's language, named or the game's`() = runTest {
        store.set(6, WidgetLook(wordLanguage = Language.SPANISH))
        assertThat(store.lookFor(6).wordLanguage).isEqualTo(Language.SPANISH)
        store.set(6, WidgetLook(wordLanguage = null))
        assertThat(store.lookFor(6).wordLanguage).isNull()
    }
}
