package com.callbackdev.thatstheword.feature.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.callbackdev.thatstheword.core.designsystem.sound.rememberGameSounds
import com.callbackdev.thatstheword.core.domain.share.ShareText
import com.callbackdev.thatstheword.feature.game.share.ShareSheet

/**
 * The set of Several grids of [setId] (its first grid's id), on screen: its view model, and the share
 * sheet for its result (PLANNING.md §4.14, §7.6). [onOpenSet] takes the id of the set the end card
 * offers next, which stands in this one's place. With [askToLeave], the page opens on the question
 * whether to leave this set for a new one, asked once.
 *
 * The sounds are decoded while the page is started and released when it stops (PLANNING.md §9).
 */
@Composable
fun GridsRoute(
    setId: Long,
    onBack: () -> Unit,
    onOpenSet: (Long) -> Unit,
    modifier: Modifier = Modifier,
    askToLeave: Boolean = false,
) {
    val viewModel = hiltViewModel<GridsViewModel, GridsViewModel.Factory>(
        key = "grids-$setId",
        creationCallback = { it.create(setId) },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptics by viewModel.haptics.collectAsStateWithLifecycle()
    val sound by viewModel.sound.collectAsStateWithLifecycle()
    val play = rememberGameSounds(enabled = sound)
    val current = state ?: return
    val resources = LocalResources.current
    val labels = ShareText.Labels(
        appName = stringResource(R.string.share_app_name),
        languageName = stringResource(languageName(current.language)),
        modeName = stringResource(modeName(current.mode)),
        hard = stringResource(R.string.share_hard),
        hints = { n -> resources.getQuantityString(R.plurals.share_hints, n, n) },
    )
    // Saved, so a sheet open when the phone turns is open after; the question answered once.
    var sharing by rememberSaveable { mutableStateOf(false) }
    var asking by rememberSaveable { mutableStateOf(askToLeave) }
    GridsScreen(
        state = current,
        haptics = haptics,
        onBack = onBack,
        onLetter = viewModel::type,
        onDelete = viewModel::delete,
        onEnter = viewModel::submit,
        onHardwareChar = viewModel::typeChar,
        onNext = { viewModel.next(onOpenSet) },
        onShare = { sharing = true },
        onSound = play,
        askToLeave = asking,
        onLeave = {
            asking = false
            viewModel.leave()
        },
        onKeep = { asking = false },
        modifier = modifier,
    )
    if (sharing) {
        viewModel.resultFacts()?.let { facts ->
            ShareSheet(facts = facts, text = { viewModel.shareText(labels) }, onDismiss = { sharing = false })
        }
    }
}
