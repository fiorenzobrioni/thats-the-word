package com.callbackdev.thatstheword.core.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay

/**
 * What the page tells TalkBack (PLANNING.md §7.7), a sentence at a time and in the order its moments
 * come: a row's marks, a refusal, a hint, a lesson, how the game ended, a milestone; what a copy came
 * to; a word taken out. The page tells its [Announcer], which says each. Nothing that appears with its
 * words is a live region of its own: the phone does not speak a node it has not seen without them.
 */
@Stable
class Voice {
    private val sentences = Channel<String>(Channel.UNLIMITED)

    /** [words] said after what was told before them; nothing is said for no words. */
    fun tell(words: String?) {
        if (!words.isNullOrEmpty()) sentences.trySend(words)
    }

    internal suspend fun next(): String = sentences.receive()
}

@Composable
fun rememberVoice(): Voice = remember { Voice() }

/**
 * The page's voice: nodes that are always there, whose words change (PLANNING.md §7.7). The phone
 * looks at a page's words every tenth of a second and TalkBack speaks a polite live region whose
 * words changed, as they are then: so the voice is seen silent first, each sentence is given a look
 * of its own before the next comes, and each goes to the next of three nodes in turn, the others
 * falling silent, so that the same sentence twice (one word refused twice) is a change, and heard twice.
 *
 * The three stand side by side, never one on another: a node lying whole under one drawn after it is
 * not on the page for the phone, which says nothing of its words.
 */
@Composable
fun Announcer(voice: Voice, modifier: Modifier = Modifier) {
    var said by remember { mutableStateOf(Told("", 0)) }
    LaunchedEffect(voice) {
        // The phone has seen the voice silent before its first sentence: a node it never saw
        // without words did not change, and would not be heard.
        delay(LOOK_MILLIS)
        while (true) {
            val words = voice.next()
            said = Told(words, said.count + 1)
            delay(LOOK_MILLIS)
        }
    }
    Row(modifier) {
        for (slot in 0 until VOICES) {
            val words = if (said.count % VOICES == slot) said.words else ""
            Box(
                Modifier
                    .size(1.dp)
                    .testTag(VOICE_TAG)
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                        if (words.isNotEmpty()) contentDescription = words
                    },
            )
        }
    }
}

/** What the tests find the voice's nodes by. */
const val VOICE_TAG = "page_voice"

/** The sentence the voice says now, and how many it has said. */
private data class Told(val words: String, val count: Int)

/** How many nodes the voice speaks from, in turn. */
private const val VOICES = 3

/** Long enough for the phone to see each sentence: it looks every 100 ms. */
private const val LOOK_MILLIS = 200L
