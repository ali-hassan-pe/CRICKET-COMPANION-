package com.gullycricket.feature.setup

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gullycricket.core.ui.ObserveEffects
import com.gullycricket.core.ui.asString
import kotlinx.coroutines.launch

/** Connects [SetupScreen] to its ViewModel: collects state and handles one-time effects. */
@Composable
fun SetupRoute(
    onNavigateToScorepad: (matchId: String) -> Unit,
    onNavigateToSummary: (matchId: String) -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SetupViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            is SetupEffect.NavigateToScorepad -> onNavigateToScorepad(effect.matchId)

            is SetupEffect.NavigateToSummary -> onNavigateToSummary(effect.matchId)

            SetupEffect.NavigateToHistory -> onNavigateToHistory()

            is SetupEffect.ShowSnackbar -> scope.launch {
                snackbarHostState.showSnackbar(effect.message.asString(resources))
            }
        }
    }

    SetupScreen(
        state = state,
        onAction = viewModel::onAction,
        modifier = modifier,
        snackbarHostState = snackbarHostState
    )
}
