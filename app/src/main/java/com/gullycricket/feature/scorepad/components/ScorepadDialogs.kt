package com.gullycricket.feature.scorepad.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.NeonConfirmDialog
import com.gullycricket.core.ui.asString
import com.gullycricket.feature.scorepad.ScorepadAction
import com.gullycricket.feature.scorepad.ScorepadDialogUi
import com.gullycricket.feature.scorepad.ScorepadTestTags

/** SCO-08: "End innings" and "Quit match" each ask first. */
@Composable
fun ScorepadDialogs(dialog: ScorepadDialogUi?, onAction: (ScorepadAction) -> Unit) {
    when (dialog) {
        null -> Unit

        is ScorepadDialogUi.ConfirmEndInnings -> NeonConfirmDialog(
            title = dialog.title.asString(),
            message = dialog.message.asString(),
            confirmLabel = stringResource(R.string.scorepad_end_innings_confirm),
            dismissLabel = stringResource(R.string.scorepad_keep_playing),
            onConfirm = { onAction(ScorepadAction.EndInningsConfirmed) },
            onDismiss = { onAction(ScorepadAction.DialogDismissed) },
            dialogTag = ScorepadTestTags.END_INNINGS_DIALOG,
            confirmTag = ScorepadTestTags.END_INNINGS_CONFIRM,
            dismissTag = ScorepadTestTags.DIALOG_DISMISS
        )

        ScorepadDialogUi.ConfirmQuit -> NeonConfirmDialog(
            title = stringResource(R.string.scorepad_quit_title),
            message = stringResource(R.string.scorepad_quit_message),
            confirmLabel = stringResource(R.string.scorepad_quit_confirm),
            dismissLabel = stringResource(R.string.scorepad_keep_playing),
            onConfirm = { onAction(ScorepadAction.QuitConfirmed) },
            onDismiss = { onAction(ScorepadAction.DialogDismissed) },
            dialogTag = ScorepadTestTags.QUIT_DIALOG,
            confirmTag = ScorepadTestTags.QUIT_CONFIRM,
            dismissTag = ScorepadTestTags.DIALOG_DISMISS
        )
    }
}
