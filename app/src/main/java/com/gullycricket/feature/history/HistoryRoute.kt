package com.gullycricket.feature.history

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gullycricket.R
import com.gullycricket.core.ui.ObserveEffects
import com.gullycricket.core.ui.asString
import kotlinx.coroutines.launch

/** Connects [HistoryScreen] to its ViewModel: collects state and handles one-time effects. */
@Composable
fun HistoryRoute(
    onNavigateToSummary: (matchId: String) -> Unit,
    onNavigateToSetup: () -> Unit,
    onNavigateToScorepad: (matchId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            is HistoryEffect.NavigateToSummary -> onNavigateToSummary(effect.matchId)

            HistoryEffect.NavigateToSetup -> onNavigateToSetup()

            is HistoryEffect.NavigateToScorepad -> onNavigateToScorepad(effect.matchId)

            is HistoryEffect.ShowSnackbar -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(effect.message.asString(resources))
            }
        }
    }

    // HIS-07: "Match deleted" with Undo shows while the state offers it, so it comes back after
    // the screen is rebuilt (rotation). A newer deletion replaces it; only that one can be undone.
    val pendingUndo = state.pendingUndo
    LaunchedEffect(pendingUndo) {
        if (pendingUndo == null) return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        val result = snackbarHostState.showSnackbar(
            message = resources.getString(R.string.history_deleted),
            actionLabel = resources.getString(R.string.history_undo),
            duration = SnackbarDuration.Long
        )
        viewModel.onAction(
            if (result == SnackbarResult.ActionPerformed) {
                HistoryAction.UndoDeleteClicked(pendingUndo)
            } else {
                HistoryAction.UndoExpired(pendingUndo)
            }
        )
    }

    HistoryScreen(
        state = state,
        onAction = viewModel::onAction,
        modifier = modifier,
        snackbarHostState = snackbarHostState
    )
}
