package com.gullycricket.feature.history.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.NeonConfirmDialog
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.feature.history.HistoryAction
import com.gullycricket.feature.history.HistoryDialogUi
import com.gullycricket.feature.history.HistoryTestTags

/** HIS-06: "Delete all matches?" before anything is deleted. */
@Composable
fun HistoryDialogs(dialog: HistoryDialogUi?, onAction: (HistoryAction) -> Unit) {
    when (dialog) {
        is HistoryDialogUi.ConfirmClear -> NeonConfirmDialog(
            title = stringResource(R.string.history_clear_title),
            message = pluralStringResource(
                R.plurals.history_clear_message,
                dialog.matches,
                dialog.matches
            ),
            confirmLabel = stringResource(R.string.history_clear_confirm),
            dismissLabel = stringResource(R.string.history_clear_cancel),
            onConfirm = { onAction(HistoryAction.ClearConfirmed) },
            onDismiss = { onAction(HistoryAction.DialogDismissed) },
            dialogTag = HistoryTestTags.CLEAR_DIALOG,
            confirmTag = HistoryTestTags.CLEAR_CONFIRM,
            dismissTag = HistoryTestTags.CLEAR_CANCEL
        )

        null -> Unit
    }
}

@ThemePreviews
@Composable
private fun ClearHistoryDialogPreview() {
    CricketCompanionTheme {
        HistoryDialogs(dialog = HistoryDialogUi.ConfirmClear(matches = 28), onAction = {})
    }
}
