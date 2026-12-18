package com.callbackdev.thatstheword.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The start page on screen, from its view model; [onOpenGame] takes the id of the game a touch
 * started or took up, [onAskToLeave] the id of a free word or a ladder's rung tried, to open with
 * the question whether to leave it for a new one. Its state is collected in the page's lifecycle, so the ticker that sees the
 * change of day runs only while the page is seen (PLANNING.md §9).
 */
@Composable
fun HomeRoute(
    onOpenGame: (Long) -> Unit,
    onOpenNotebook: () -> Unit,
    onOpenProgress: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
    onAskToLeave: (Long) -> Unit = onOpenGame,
    onOpenGrids: (Long) -> Unit = {},
    onAskToLeaveGrids: (Long) -> Unit = onOpenGrids,
) {
    val viewModel = hiltViewModel<HomeViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val current = state ?: return
    HomeScreen(
        state = current,
        onLanguage = viewModel::selectLanguage,
        onPlayToday = { viewModel.openDaily(current.today, onOpenGame) },
        onDay = { viewModel.openDaily(it, onOpenGame) },
        onMonth = viewModel::showMonth,
        onLevel = viewModel::setLevel,
        onLetters = viewModel::toggleLetters,
        onPlayFree = { viewModel.openFree(onOpenGame) },
        onNewFree = { viewModel.newFree(onOpenGame, onAskToLeave) },
        onTranslate = { viewModel.openTranslate(onOpenGame) },
        onReview = { viewModel.openReview(onOpenGame) },
        onBridge = { viewModel.openBridge(onOpenGame) },
        onBridgeLanguage = viewModel::toggleBridgeLanguage,
        onLadder = { viewModel.openLadder(onOpenGame) },
        onNewLadder = { viewModel.newLadder(onOpenGame, onAskToLeave) },
        onGrids = { viewModel.openGrids(onOpenGrids) },
        onNewGrids = { count -> viewModel.newGrids(count, onOpenGrids, onAskToLeaveGrids) },
        onNotebook = onOpenNotebook,
        onProgress = onOpenProgress,
        onSettings = onOpenSettings,
        modifier = modifier,
    )
}
