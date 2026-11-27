package com.gullycricket.feature.history

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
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
    val context = LocalContext.current

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            is HistoryEffect.NavigateToSummary -> onNavigateToSummary(effect.matchId)

            HistoryEffect.NavigateToSetup -> onNavigateToSetup()

            is HistoryEffect.NavigateToScorepad -> onNavigateToScorepad(effect.matchId)

            is HistoryEffect.ShowSnackbar -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(effect.message.asString(context))
            }

            // HIS-07: a newer deletion replaces the older one's snackbar, and only it can be undone.
            is HistoryEffect.ShowUndoSnackbar -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = context.getString(R.string.history_deleted),
                    actionLabel = context.getString(R.string.history_undo),
                    duration = SnackbarDuration.Long
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.onAction(HistoryAction.UndoDeleteClicked(effect.matchId))
                }
            }
        }
    }

    HistoryScreen(
        state = state,
        onAction = viewModel::onAction,
        modifier = modifier,
        snackbarHostState = snackbarHostState
    )
}
