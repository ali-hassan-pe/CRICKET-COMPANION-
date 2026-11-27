package com.gullycricket.feature.summary

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gullycricket.core.ui.ObserveEffects
import com.gullycricket.core.ui.asString
import kotlinx.coroutines.launch

/** Connects [SummaryScreen] to its ViewModel: collects state and handles one-time effects. */
@Composable
fun SummaryRoute(
    onNavigateToSetup: () -> Unit,
    onNavigateToScorepad: (matchId: String) -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SummaryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            SummaryEffect.NavigateToSetup -> onNavigateToSetup()

            SummaryEffect.NavigateToHistory -> onNavigateToHistory()

            is SummaryEffect.NavigateToScorepad -> onNavigateToScorepad(effect.matchId)

            is SummaryEffect.ShowSnackbar -> scope.launch {
                snackbarHostState.showSnackbar(effect.message.asString(context))
            }
        }
    }

    SummaryScreen(
        state = state,
        onAction = viewModel::onAction,
        modifier = modifier,
        snackbarHostState = snackbarHostState
    )
}
