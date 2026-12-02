package com.gullycricket.core.designsystem.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme

/**
 * Snackbars on a raised navy panel with a neon action, instead of Material's light bar. While the
 * keyboard is open they sit just above it, never behind it.
 */
@Composable
fun NeonSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier.windowInsetsPadding(
            WindowInsets.ime.exclude(WindowInsets.navigationBars)
        )
    ) { data ->
        Snackbar(
            snackbarData = data,
            shape = MaterialTheme.shapes.medium,
            containerColor = CricketCompanionTheme.colors.raised,
            contentColor = CricketCompanionTheme.colors.textGlare,
            actionColor = CricketCompanionTheme.colors.lime,
            dismissActionContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
