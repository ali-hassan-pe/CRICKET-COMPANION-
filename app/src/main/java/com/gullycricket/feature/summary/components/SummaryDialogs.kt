package com.gullycricket.feature.summary.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.NeonConfirmDialog
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.feature.summary.SummaryAction
import com.gullycricket.feature.summary.SummaryDialogUi
import com.gullycricket.feature.summary.SummaryTestTags

/** Asks before Undo takes the result out of history and reopens the match. */
@Composable
fun SummaryDialogs(dialog: SummaryDialogUi?, onAction: (SummaryAction) -> Unit) {
    when (dialog) {
        SummaryDialogUi.ConfirmUndo -> NeonConfirmDialog(
            title = stringResource(R.string.summary_undo_title),
            message = stringResource(R.string.summary_undo_message),
            confirmLabel = stringResource(R.string.summary_undo_confirm),
            dismissLabel = stringResource(R.string.summary_undo_cancel),
            onConfirm = { onAction(SummaryAction.UndoConfirmed) },
            onDismiss = { onAction(SummaryAction.DialogDismissed) },
            dialogTag = SummaryTestTags.UNDO_DIALOG,
            confirmTag = SummaryTestTags.UNDO_CONFIRM,
            dismissTag = SummaryTestTags.UNDO_DISMISS
        )

        null -> Unit
    }
}

@ThemePreviews
@Composable
private fun SummaryDialogsPreview() {
    CricketCompanionTheme {
        SummaryDialogs(dialog = SummaryDialogUi.ConfirmUndo, onAction = {})
    }
}
