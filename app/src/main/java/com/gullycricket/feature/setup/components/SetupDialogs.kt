package com.gullycricket.feature.setup.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.gullycricket.R
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.ui.UiText
import com.gullycricket.core.ui.asString
import com.gullycricket.domain.setup.TossDecision
import com.gullycricket.feature.setup.SetupAction
import com.gullycricket.feature.setup.SetupDialogUi
import com.gullycricket.feature.setup.SetupTestTags

/** The one dialog the screen may show: toss result, replace match, or discard match. */
@Composable
fun SetupDialogs(dialog: SetupDialogUi?, onAction: (SetupAction) -> Unit) {
    when (dialog) {
        null -> Unit

        is SetupDialogUi.TossResult -> TossResultDialog(
            winnerName = dialog.winnerName.asString(),
            onDecision = { decision -> onAction(SetupAction.TossDecisionSelected(decision)) },
            onDismiss = { onAction(SetupAction.DialogDismissed) }
        )

        SetupDialogUi.ConfirmReplaceMatch -> ConfirmDialog(
            title = stringResource(R.string.setup_replace_title),
            message = stringResource(R.string.setup_replace_message),
            confirmLabel = stringResource(R.string.setup_replace_confirm),
            dismissLabel = stringResource(R.string.setup_replace_cancel),
            onConfirm = { onAction(SetupAction.ReplaceMatchConfirmed) },
            onDismiss = { onAction(SetupAction.DialogDismissed) },
            dialogTag = SetupTestTags.REPLACE_DIALOG,
            confirmTag = SetupTestTags.REPLACE_CONFIRM
        )

        is SetupDialogUi.ConfirmDiscardMatch -> ConfirmDialog(
            title = stringResource(R.string.setup_discard_title),
            message = stringResource(R.string.setup_discard_message, dialog.teams.asString()),
            confirmLabel = stringResource(R.string.setup_discard_confirm),
            dismissLabel = stringResource(R.string.setup_discard_cancel),
            onConfirm = { onAction(SetupAction.DiscardMatchConfirmed) },
            onDismiss = { onAction(SetupAction.DialogDismissed) },
            dialogTag = SetupTestTags.DISCARD_DIALOG,
            confirmTag = SetupTestTags.DISCARD_CONFIRM
        )
    }
}

/** SET-06: the toss winner chooses to bat or bowl. */
@Composable
private fun TossResultDialog(
    winnerName: String,
    onDecision: (TossDecision) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag(SetupTestTags.TOSS_DIALOG),
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_coin),
                contentDescription = null,
                tint = CricketCompanionTheme.colors.cyan
            )
        },
        title = {
            Text(
                text = stringResource(R.string.setup_toss_result_title, winnerName),
                textAlign = TextAlign.Center
            )
        },
        text = { Text(text = stringResource(R.string.setup_toss_result_message)) },
        confirmButton = {
            Button(
                onClick = { onDecision(TossDecision.BAT) },
                modifier = Modifier.testTag(SetupTestTags.TOSS_BAT)
            ) {
                Text(text = stringResource(R.string.setup_toss_bat))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = { onDecision(TossDecision.BOWL) },
                modifier = Modifier.testTag(SetupTestTags.TOSS_BOWL)
            ) {
                Text(text = stringResource(R.string.setup_toss_bowl))
            }
        },
        containerColor = CricketCompanionTheme.colors.raised,
        titleContentColor = CricketCompanionTheme.colors.textGlare,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dialogTag: String,
    confirmTag: String
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag(dialogTag),
        title = { Text(text = title) },
        text = { Text(text = message) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(confirmTag)) {
                Text(text = confirmLabel, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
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
private fun TossResultDialogPreview() {
    CricketCompanionTheme {
        SetupDialogs(
            dialog = SetupDialogUi.TossResult(winnerName = UiText.Dynamic("Street Tigers")),
            onAction = {}
        )
    }
}

@ThemePreviews
@Composable
private fun DiscardDialogPreview() {
    CricketCompanionTheme {
        SetupDialogs(
            dialog = SetupDialogUi.ConfirmDiscardMatch(
                teams = UiText.Dynamic("Gully Kings vs Street Tigers")
            ),
            onAction = {}
        )
    }
}
