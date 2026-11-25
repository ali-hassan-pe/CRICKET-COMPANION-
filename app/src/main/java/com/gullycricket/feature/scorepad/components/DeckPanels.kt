package com.gullycricket.feature.scorepad.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.GradientButton
import com.gullycricket.core.designsystem.components.IconTile
import com.gullycricket.core.designsystem.components.rememberPressScale
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.ui.asString
import com.gullycricket.domain.common.CricketConstants
import com.gullycricket.domain.scoring.BatterEnd
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.feature.scorepad.DeckUi
import com.gullycricket.feature.scorepad.MenuUi
import com.gullycricket.feature.scorepad.PlayerPick
import com.gullycricket.feature.scorepad.ScorepadAction
import com.gullycricket.feature.scorepad.ScorepadTestTags
import com.gullycricket.feature.scorepad.label
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

/** The navy panel a picker or the innings break sits on, in place of the keypad. */
@Composable
fun DeckPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.large
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.key)
            .border(Dimensions.BorderThin, colors.keyBorder, shape)
            .padding(Dimensions.SpacingMediumPlus),
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmallPlus),
        content = content
    )
}

@Composable
private fun DeckTitle(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = CricketCompanionTheme.colors.textGlare,
                modifier = Modifier.semantics { heading() }
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        trailing?.invoke()
    }
}

/** One choice in a picker: a name, and an optional detail under it. */
@Composable
private fun PickButton(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interactionSource)
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier = modifier
            .heightIn(min = Dimensions.PickButtonMinHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else NeonAlpha.DISABLED
            }
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(Dimensions.BorderThin, colors.fieldBorder, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = Dimensions.SpacingMedium, vertical = Dimensions.SpacingSmall),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textGlare,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Lays [items] out two to a row. */
@Composable
private fun <T> TwoColumns(items: ImmutableList<T>, cell: @Composable (T, Modifier) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall)) {
        items.chunked(PICKER_COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall)) {
                row.forEach { item -> cell(item, Modifier.weight(1f)) }
                repeat(PICKER_COLUMNS - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

/** Openers, a new batter or the next bowler. One tap picks, and Undo is always at hand. */
@Composable
fun PlayerPicker(
    deck: DeckUi.PickPlayer,
    canUndo: Boolean,
    menu: MenuUi,
    onAction: (ScorepadAction) -> Unit,
    modifier: Modifier = Modifier
) {
    DeckPanel(modifier = modifier.testTag(ScorepadTestTags.PICKER)) {
        DeckTitle(
            title = deck.title.asString(),
            subtitle = deck.team.asString(),
            trailing = { ScorepadMenu(menu = menu, onAction = onAction, asKey = false) }
        )
        TwoColumns(items = deck.options) { option, cellModifier ->
            PickButton(
                title = option.name.asString(),
                detail = option.detail?.asString(),
                enabled = option.enabled,
                onClick = { onAction(ScorepadAction.PlayerPicked(deck.pick, option.player)) },
                modifier = cellModifier.testTag(ScorepadTestTags.player(deck.pick, option.player))
            )
        }
        val showBack = deck.pick == PlayerPick.NON_STRIKER
        if (showBack || canUndo) {
            Row(horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall)) {
                if (showBack) {
                    PanelButton(
                        text = stringResource(R.string.scorepad_pick_back),
                        onClick = { onAction(ScorepadAction.PickCancelled) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag(ScorepadTestTags.PICK_CANCEL)
                    )
                }
                if (canUndo) {
                    PanelButton(
                        text = stringResource(R.string.scorepad_undo),
                        icon = R.drawable.ic_undo,
                        onClick = { onAction(ScorepadAction.UndoClicked) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag(ScorepadTestTags.PICKER_UNDO)
                    )
                }
            }
        }
    }
}

/** After Wicket: how the batter was out. Run out then asks which batter. */
@Composable
fun DismissalPicker(onAction: (ScorepadAction) -> Unit, modifier: Modifier = Modifier) {
    DeckPanel(modifier = modifier.testTag(ScorepadTestTags.DISMISSAL_PICKER)) {
        DeckTitle(title = stringResource(R.string.scorepad_pick_dismissal), subtitle = null)
        TwoColumns(items = DISMISSALS) { dismissal, cellModifier ->
            PickButton(
                title = stringResource(dismissal.label),
                onClick = { onAction(ScorepadAction.DismissalChosen(dismissal)) },
                modifier = cellModifier.testTag(ScorepadTestTags.dismissal(dismissal))
            )
        }
        CancelButton(onAction)
    }
}

@Composable
fun RunOutPicker(
    deck: DeckUi.PickRunOutBatter,
    onAction: (ScorepadAction) -> Unit,
    modifier: Modifier = Modifier
) {
    DeckPanel(modifier = modifier.testTag(ScorepadTestTags.RUN_OUT_PICKER)) {
        DeckTitle(title = stringResource(R.string.scorepad_pick_run_out), subtitle = null)
        Row(horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall)) {
            PickButton(
                title = deck.striker.asString(),
                detail = stringResource(R.string.scorepad_end_on_strike),
                onClick = { onAction(ScorepadAction.RunOutBatterChosen(BatterEnd.STRIKER)) },
                modifier = Modifier
                    .weight(1f)
                    .testTag(ScorepadTestTags.runOut(BatterEnd.STRIKER))
            )
            PickButton(
                title = deck.nonStriker.asString(),
                detail = stringResource(R.string.scorepad_end_other),
                onClick = { onAction(ScorepadAction.RunOutBatterChosen(BatterEnd.NON_STRIKER)) },
                modifier = Modifier
                    .weight(1f)
                    .testTag(ScorepadTestTags.runOut(BatterEnd.NON_STRIKER))
            )
        }
        CancelButton(onAction)
    }
}

/** After Byes: 1 to 4 runs, each a full-size key. */
@Composable
fun ByesPicker(onAction: (ScorepadAction) -> Unit, modifier: Modifier = Modifier) {
    DeckPanel(modifier = modifier.testTag(ScorepadTestTags.BYES_PICKER)) {
        DeckTitle(title = stringResource(R.string.scorepad_pick_byes), subtitle = null)
        Row(horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall)) {
            (CricketConstants.MIN_BYES..CricketConstants.MAX_BYES).forEach { runs ->
                ScorepadKey(
                    onClick = { onAction(ScorepadAction.ByesChosen(runs)) },
                    style = KeyStyles.navy,
                    contentDescription = pluralStringResource(
                        R.plurals.scorepad_ball_byes,
                        runs,
                        runs
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(ScorepadTestTags.byes(runs))
                ) {
                    Text(text = runs.toString(), style = CricketCompanionTheme.typography.keyNumber)
                }
            }
        }
        CancelButton(onAction)
    }
}

@Composable
private fun CancelButton(onAction: (ScorepadAction) -> Unit) {
    PanelButton(
        text = stringResource(R.string.scorepad_cancel),
        onClick = { onAction(ScorepadAction.PickCancelled) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag(ScorepadTestTags.PICK_CANCEL)
    )
}

/** SCO-06: the first innings' score and the target, with "Start second innings" and Undo. */
@Composable
fun InningsBreakPanel(
    deck: DeckUi.InningsBreak,
    canUndo: Boolean,
    menu: MenuUi,
    onAction: (ScorepadAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CricketCompanionTheme.colors
    DeckPanel(modifier = modifier.testTag(ScorepadTestTags.BREAK_PANEL)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmallPlus),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconTile(
                icon = R.drawable.ic_timelapse,
                accent = colors.amber,
                size = Dimensions.IconTileLarge,
                iconSize = Dimensions.IconLarge,
                bordered = true
            )
            Text(
                text = stringResource(R.string.scorepad_break_title).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = colors.amber,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
            )
            ScorepadMenu(menu = menu, onAction = onAction, asKey = false)
        }
        Text(
            text = deck.summary.asString(),
            style = MaterialTheme.typography.titleMedium,
            color = colors.textGlare
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = deck.target.asString().uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = colors.lime,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(colors.lime.copy(alpha = NeonAlpha.TINT))
                    .border(
                        Dimensions.BorderThin,
                        colors.lime.copy(alpha = NeonAlpha.BORDER),
                        MaterialTheme.shapes.extraSmall
                    )
                    .padding(
                        horizontal = Dimensions.SpacingSmall,
                        vertical = Dimensions.SpacingHairline
                    )
            )
            Text(
                text = deck.chase.asString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }
        GradientButton(
            onClick = { onAction(ScorepadAction.StartSecondInningsClicked) },
            brush = CricketCompanionTheme.brushes.primaryAction,
            height = Dimensions.PrimaryButtonHeight,
            glowColor = colors.lime,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(ScorepadTestTags.START_SECOND_INNINGS)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_play_circle),
                contentDescription = null,
                modifier = Modifier.size(Dimensions.IconCta)
            )
            Text(
                text = stringResource(R.string.scorepad_start_second_innings).uppercase(),
                style = MaterialTheme.typography.titleMedium
            )
        }
        PanelButton(
            text = stringResource(R.string.scorepad_undo),
            icon = R.drawable.ic_undo,
            enabled = canUndo,
            onClick = { onAction(ScorepadAction.UndoClicked) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(ScorepadTestTags.BREAK_UNDO)
        )
    }
}

/** SCO-07: seen only for a moment, while the Summary opens by itself. */
@Composable
fun MatchOverPanel(onAction: (ScorepadAction) -> Unit, modifier: Modifier = Modifier) {
    DeckPanel(modifier = modifier.testTag(ScorepadTestTags.MATCH_OVER)) {
        Text(
            text = stringResource(R.string.scorepad_match_over_title).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = CricketCompanionTheme.colors.lime,
            modifier = Modifier.semantics { heading() }
        )
        GradientButton(
            onClick = { onAction(ScorepadAction.ViewSummaryClicked) },
            brush = CricketCompanionTheme.brushes.primaryAction,
            height = Dimensions.PrimaryButtonHeight,
            glowColor = CricketCompanionTheme.colors.lime,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(ScorepadTestTags.VIEW_SUMMARY)
        ) {
            Text(
                text = stringResource(R.string.scorepad_view_summary).uppercase(),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

private const val PICKER_COLUMNS = 2

private val DISMISSALS = Dismissal.entries.toImmutableList()
