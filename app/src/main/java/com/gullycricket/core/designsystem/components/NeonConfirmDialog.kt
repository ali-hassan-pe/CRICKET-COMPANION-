package com.gullycricket.core.designsystem.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.gullycricket.R
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.ThemePreviews

/**
 * "Are you sure?" on a raised navy panel. The confirm action is red, because every use of this
 * dialog throws something away or ends something.
 */
@Composable
fun NeonConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dialogTag: String,
    confirmTag: String,
    modifier: Modifier = Modifier,
    dismissTag: String = ""
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier.testTag(dialogTag),
        title = { Text(text = title) },
        text = { Text(text = message) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(confirmTag)) {
                Text(text = confirmLabel, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag(dismissTag)) {
                Text(text = dismissLabel)
            }
        },
        containerColor = CricketCompanionTheme.colors.raised,
        titleContentColor = CricketCompanionTheme.colors.textGlare,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@ThemePreviews
@Composable
private fun NeonConfirmDialogPreview() {
    CricketCompanionTheme {
        NeonConfirmDialog(
            title = stringResource(R.string.scorepad_quit_title),
            message = stringResource(R.string.scorepad_quit_message),
            confirmLabel = stringResource(R.string.scorepad_quit_confirm),
            dismissLabel = stringResource(R.string.scorepad_keep_playing),
            onConfirm = {},
            onDismiss = {},
            dialogTag = "",
            confirmTag = ""
        )
    }
}
