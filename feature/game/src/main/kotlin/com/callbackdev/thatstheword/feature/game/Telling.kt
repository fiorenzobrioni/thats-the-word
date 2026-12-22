package com.callbackdev.thatstheword.feature.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.callbackdev.thatstheword.core.designsystem.components.Voice
import com.callbackdev.thatstheword.core.domain.game.Lesson
import com.callbackdev.thatstheword.core.model.Milestone
import kotlinx.coroutines.delay

/*
 * What the game pages tell TalkBack beside a row and a refusal (PLANNING.md §7.7). Each appears on the
 * page with its words, which the phone does not speak by itself: the page's voice says it.
 */

/**
 * The guided game's lessons, each time new ones come: [afterMillis] later, so that a row is heard before
 * what it teaches. The ones the page opened with are on it at rest, and are read with it.
 */
@Composable
internal fun TellLessons(voice: Voice, lessons: List<Lesson>, afterMillis: Long) {
    var told by remember { mutableStateOf(lessons) }
    val sentence = lessons.map { lessonText(it) }.joinToString(" ")
    LaunchedEffect(lessons) {
        if (lessons == told) return@LaunchedEffect
        if (afterMillis > 0) delay(afterMillis + 1)
        told = lessons
        voice.tell(sentence)
    }
}

/**
 * How a game that ended on this page went, once its end card has come ([told]): its [lines], then each
 * milestone it reached, as the database answers with them. A page opened on a game over tells nothing.
 */
@Composable
internal fun TellEnd(voice: Voice, told: Boolean, lines: List<String>, milestones: List<Milestone>) {
    val eyebrow = stringResource(R.string.milestone_eyebrow)
    val said = milestones.map {
        stringResource(R.string.bridge_word_found, eyebrow, stringResource(milestoneSentence(it)))
    }
    var linesTold by remember { mutableStateOf(false) }
    var milestonesTold by remember { mutableIntStateOf(0) }
    LaunchedEffect(told, said.size) {
        if (!told) return@LaunchedEffect
        if (!linesTold) {
            lines.forEach(voice::tell)
            linesTold = true
        }
        said.drop(milestonesTold).forEach(voice::tell)
        milestonesTold = said.size
    }
}
