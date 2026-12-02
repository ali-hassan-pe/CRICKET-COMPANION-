package com.gullycricket.feature.scorepad

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gullycricket.core.ui.ObserveEffects
import com.gullycricket.core.ui.asString
import kotlinx.coroutines.launch

/** Connects [ScorepadScreen] to its ViewModel: collects state and handles one-time effects. */
@Composable
fun ScorepadRoute(
    onNavigateToSummary: (matchId: String) -> Unit,
    onNavigateToSetup: () -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScorepadViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    KeepScreenOn()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            is ScorepadEffect.NavigateToSummary -> onNavigateToSummary(effect.matchId)

            ScorepadEffect.NavigateToSetup -> onNavigateToSetup()

            ScorepadEffect.NavigateToHistory -> onNavigateToHistory()

            is ScorepadEffect.ShowSnackbar -> scope.launch {
                snackbarHostState.showSnackbar(effect.message.asString(resources))
            }
        }
    }

    ScorepadScreen(
        state = state,
        onAction = viewModel::onAction,
        modifier = modifier,
        snackbarHostState = snackbarHostState
    )
}

/** SCO-11: the screen never dims or locks while the scorepad is open. */
@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}
