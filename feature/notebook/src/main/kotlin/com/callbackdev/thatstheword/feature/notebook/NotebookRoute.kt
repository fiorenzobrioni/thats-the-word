package com.callbackdev.thatstheword.feature.notebook

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.callbackdev.thatstheword.core.model.Language

/**
 * The notebook on screen, from its view model, collected in the page's lifecycle. Opened by the
 * notebook card on one of its words ([language], [word] as it is written: PLANNING.md §7.9), the page
 * shows it: its language, the word searched for, once, so the player's own search after it stays.
 * A review started from the page is opened by [onOpenGame], with its game's id.
 */
@Composable
fun NotebookRoute(
    onBack: () -> Unit,
    onOpenGame: (Long) -> Unit,
    modifier: Modifier = Modifier,
    language: Language? = null,
    word: String? = null,
) {
    val viewModel = hiltViewModel<NotebookViewModel>()
    LaunchedEffect(language, word) { if (language != null) viewModel.openOn(language, word) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val current = state ?: return
    NotebookScreen(
        state = current,
        onBack = onBack,
        onQuery = viewModel::search,
        onLanguage = viewModel::showLanguage,
        onKind = viewModel::showKind,
        onTakeOut = viewModel::takeOut,
        onPutBack = viewModel::putBack,
        onKnown = viewModel::setKnown,
        onAdd = viewModel::add,
        onReview = { viewModel.review(it, onOpenGame) },
        modifier = modifier,
    )
}
