package com.callbackdev.thatstheword.widget

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * What a card's settings page asks for, carried out by the process and not by the page
 * (`docs/adr/0004-home-screen-card.md`, decision 9).
 *
 * The page's own scope ends with the page. A choice made as the player leaves (a tap, then «Done»
 * or back at once) was cut short there: saved and never redrawn, or not saved at all, and the card
 * stayed as it was until the next game or midnight redrew it. [scope] is the process's, so nothing
 * a page does to itself reaches the work.
 *
 * The saves are done one at a time, in the order asked: a coroutine starts in the caller's own
 * thread and takes its turn before it first suspends, so the order of the calls is the order of
 * the saves on any dispatcher. A redraw follows its own save and holds up nothing: a save never
 * waits for the redraw of the choice before it (queued as one piece, a slow redraw kept the next
 * choice unsaved). A redraw carries no look of its own, it draws what is saved when it runs, so
 * redraws may overlap; what must hold is that the last one, as the page closes, comes after every
 * save.
 */
internal class SettingsWork(private val scope: CoroutineScope) {
    private val saves = Mutex()

    /** [save], in its turn, and then [repaint]. */
    fun apply(save: suspend () -> Unit, repaint: suspend () -> Unit): Job =
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            saves.withLock { save() }
            repaint()
        }

    /** [repaint] once every save asked before this is done. */
    fun settle(repaint: suspend () -> Unit): Job = scope.launch(start = CoroutineStart.UNDISPATCHED) {
        saves.withLock { }
        repaint()
    }
}
