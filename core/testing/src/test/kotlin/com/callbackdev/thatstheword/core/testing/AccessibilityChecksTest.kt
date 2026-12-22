package com.callbackdev.thatstheword.core.testing

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.designsystem.components.Announcer
import com.callbackdev.thatstheword.core.designsystem.components.Voice
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/** The checks themselves: each finds what it is for, and lets pass what is meant. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccessibilityChecksTest {
    @get:Rule val compose = createComposeRule()

    private val sentence = "A sentence long enough to need three lines in so narrow a box"

    @Test
    fun `a text in a box too short for it is cut`() {
        compose.setContent { Box(Modifier.width(120.dp).height(20.dp)) { Text(sentence) } }
        val failure = runCatching { compose.assertAccessible() }.exceptionOrNull()
        assertThat(failure).hasMessageThat().contains("is cut")
    }

    @Test
    fun `a text with a few lines and an ellipsis, on purpose, is not`() {
        compose.setContent {
            Box(Modifier.width(120.dp)) { Text(sentence, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        }
        compose.assertAccessible()
    }

    @Test
    fun `a text given its room is not`() {
        compose.setContent { Box(Modifier.width(120.dp)) { Text(sentence) } }
        compose.assertAccessible()
    }

    @Test
    fun `a button says that it is selected, and never that it is not`() {
        var chosen by mutableStateOf<Boolean?>(false)
        var one by mutableStateOf(Role.Button)
        compose.setContent {
            Box(
                Modifier.size(48.dp).testTag("cell").clickable {}.semantics {
                    contentDescription = "row 1"
                    role = one
                    chosen?.let { selected = it }
                },
            )
        }
        val failure = runCatching { compose.assertAccessible() }.exceptionOrNull()
        assertThat(failure).hasMessageThat().contains("«row 1» is read as not selected")
        assertThat(TalkBack(compose).state("cell")).isEqualTo("Not selected")
        chosen = true
        compose.waitForIdle()
        compose.assertAccessible()
        assertThat(TalkBack(compose).state("cell")).isEqualTo("Selected")
        chosen = null
        compose.waitForIdle()
        compose.assertAccessible()
        assertThat(TalkBack(compose).state("cell")).isNull()
        // One of a choice says which it is, either way.
        chosen = false
        one = Role.RadioButton
        compose.waitForIdle()
        compose.assertAccessible()
    }

    @Test
    fun `words lying whole under others are covered, side by side they are not`() {
        var stacked by mutableStateOf(true)
        compose.setContent {
            val under = Modifier.size(80.dp).semantics { contentDescription = "under" }
            val over = Modifier.size(80.dp).semantics { contentDescription = "over" }
            if (stacked) {
                Box {
                    Box(under)
                    Box(over)
                }
            } else {
                Row {
                    Box(under)
                    Box(over)
                }
            }
        }
        val failure = runCatching { compose.assertAccessible() }.exceptionOrNull()
        assertThat(failure).hasMessageThat().contains("«under» is covered")
        stacked = false
        compose.assertAccessible()
    }

    /** The page's voice, as the phone hears it: every sentence, from whichever of its nodes. */
    @Test
    fun `the page's voice is heard whole, a sentence at a time, the same one twice`() {
        val voice = Voice()
        compose.mainClock.autoAdvance = false
        compose.setContent { Box { Announcer(voice) } }
        compose.mainClock.advanceTimeByFrame()
        val talk = TalkBack(compose)
        val told = listOf("one", "two", "two", "three", "four", "four", "five")
        told.forEach(voice::tell)
        assertThat(talk.listen()).containsExactlyElementsIn(told).inOrder()
        assertThat(talk.appeared).isEmpty()
    }

    @Test
    fun `a page without a heading is refused by the walk`() {
        compose.setContent { Text(sentence) }
        val failure = runCatching { compose.walkPage(isRoot(), "no-heading") }.exceptionOrNull()
        assertThat(failure).hasMessageThat().contains("heading")
    }

    @Test
    fun `a page with one is walked`() {
        compose.setContent { Text(sentence, Modifier.semantics { heading() }) }
        compose.walkPage(isRoot(), "a-heading")
    }
}
