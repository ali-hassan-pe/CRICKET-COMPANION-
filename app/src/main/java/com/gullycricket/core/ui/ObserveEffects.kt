package com.gullycricket.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow

/**
 * Collects a ViewModel's one-time effects (navigation, snackbars) inside a [LaunchedEffect],
 * only while the screen is visible (guidelines §1 and §3). Effects still waiting when the screen
 * stops are not run then: they wait until it is visible again.
 */
@Composable
fun <T> ObserveEffects(effects: Flow<T>, onEffect: (T) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnEffect by rememberUpdatedState(onEffect)
    LaunchedEffect(effects, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            effects.collect { effect ->
                currentCoroutineContext().ensureActive()
                currentOnEffect(effect)
            }
        }
    }
}
