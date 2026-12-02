package com.gullycricket.feature.scorepad.components

import android.view.HapticFeedbackConstants
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.rememberPressScale
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.KeyLabelMinFontSize
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.domain.common.CricketConstants
import com.gullycricket.feature.scorepad.MenuUi
import com.gullycricket.feature.scorepad.ScorepadAction
import com.gullycricket.feature.scorepad.ScorepadTestTags

/** How a key is painted: the design's navy key, or a neon fill for 4, 6 and Wicket. */
@Immutable
data class KeyStyle(
    val fill: Brush,
    val border: Color,
    val content: Color,
    val glow: Color = Color.Unspecified
)

object KeyStyles {
    val navy: KeyStyle
        @Composable get() = KeyStyle(
            fill = SolidColor(CricketCompanionTheme.colors.key),
            border = CricketCompanionTheme.colors.keyBorder,
            content = CricketCompanionTheme.colors.textGlare
        )

    val four: KeyStyle
        @Composable get() = KeyStyle(
            fill = CricketCompanionTheme.brushes.four,
            border = MaterialTheme.colorScheme.onSecondaryContainer.copy(
                alpha = NeonAlpha.BUTTON_EDGE
            ),
            content = CricketCompanionTheme.colors.ink,
            glow = CricketCompanionTheme.colors.lime
        )

    val six: KeyStyle
        @Composable get() = KeyStyle(
            fill = CricketCompanionTheme.brushes.six,
            border = MaterialTheme.colorScheme.onTertiaryContainer.copy(
                alpha = NeonAlpha.BUTTON_EDGE
            ),
            content = CricketCompanionTheme.colors.ink,
            glow = CricketCompanionTheme.colors.amber
        )

    val wicket: KeyStyle
        @Composable get() = KeyStyle(
            fill = CricketCompanionTheme.brushes.wicket,
            border = MaterialTheme.colorScheme.error.copy(alpha = NeonAlpha.BUTTON_EDGE),
            content = CricketCompanionTheme.colors.textGlare,
            glow = CricketCompanionTheme.colors.crimson
        )
}

/**
 * One scorepad key: at least 72dp tall (SCO-03), shrinks a little while pressed and gives a
 * short buzz, so the umpire feels every tap without looking. The press animation runs in the
 * draw phase only.
 */
@Composable
fun ScorepadKey(
    onClick: () -> Unit,
    style: KeyStyle,
    modifier: Modifier = Modifier,
    minHeight: Dp = Dimensions.KeyMinHeight,
    enabled: Boolean = true,
    contentDescription: String? = null,
    strongHaptic: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interactionSource)
    val view = LocalView.current
    val shape = MaterialTheme.shapes.large
    val glow = if (enabled && style.glow.isSpecified) {
        Modifier.shadow(
            elevation = Dimensions.GlowMedium,
            shape = shape,
            ambientColor = style.glow,
            spotColor = style.glow
        )
    } else {
        Modifier
    }
    Column(
        modifier = modifier
            .heightIn(min = minHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else NeonAlpha.DISABLED
            }
            .then(glow)
            .clip(shape)
            .background(style.fill)
            .border(Dimensions.BorderThin, style.border, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                enabled = enabled,
                role = Role.Button
            ) {
                view.performHapticFeedback(
                    if (strongHaptic) {
                        HapticFeedbackConstants.LONG_PRESS
                    } else {
                        HapticFeedbackConstants.VIRTUAL_KEY
                    }
                )
                onClick()
            }
            .semantics {
                if (contentDescription !=
                    null
                ) {
                    this.contentDescription = contentDescription
                }
            }
            .padding(Dimensions.SpacingXSmall),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CompositionLocalProvider(LocalContentColor provides style.content) {
            content()
        }
    }
}

/**
 * SCO-03. In portrait, the design's layout: wide, no ball, byes and the menu; then the runs in
 * two rows; then Wicket and Undo. When [dense] (landscape, where height is short), the spec's
 * own four-column layout fits every key in three rows.
 */
@Composable
fun Keypad(
    canUndo: Boolean,
    menu: MenuUi,
    onAction: (ScorepadAction) -> Unit,
    modifier: Modifier = Modifier,
    dense: Boolean = false,
    compact: Boolean = false
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(ScorepadTestTags.KEYPAD),
        verticalArrangement = Arrangement.spacedBy(Dimensions.KeyGap)
    ) {
        if (dense) {
            KeyRow {
                RunKey(0, onAction)
                RunKey(1, onAction)
                RunKey(2, onAction)
                RunKey(3, onAction)
            }
            KeyRow {
                RunKey(CricketConstants.FOUR, onAction)
                RunKey(CricketConstants.SIX, onAction)
                WideKey(onAction)
                NoBallKey(onAction)
            }
            KeyRow {
                ByesKey(onAction)
                ScorepadMenu(
                    menu = menu,
                    onAction = onAction,
                    asKey = true,
                    modifier = Modifier.weight(1f)
                )
                WicketKey(
                    onClick = { onAction(ScorepadAction.WicketClicked) },
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
                UndoKey(
                    enabled = canUndo,
                    onClick = { onAction(ScorepadAction.UndoClicked) },
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall)) {
                WideKey(onAction)
                NoBallKey(onAction)
                ByesKey(onAction)
                ScorepadMenu(
                    menu = menu,
                    onAction = onAction,
                    asKey = true,
                    modifier = Modifier.weight(1f)
                )
            }
            KeyRow {
                RunKey(0, onAction)
                RunKey(1, onAction)
                RunKey(2, onAction)
            }
            KeyRow {
                RunKey(3, onAction)
                RunKey(CricketConstants.FOUR, onAction)
                RunKey(CricketConstants.SIX, onAction)
            }
            KeyRow {
                WicketKey(
                    onClick = { onAction(ScorepadAction.WicketClicked) },
                    compact = compact,
                    modifier = Modifier.weight(2f)
                )
                UndoKey(
                    enabled = canUndo,
                    onClick = { onAction(ScorepadAction.UndoClicked) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun KeyRow(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimensions.KeyGap), content = content)
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.WideKey(
    onAction: (ScorepadAction) -> Unit
) {
    ExtraKey(
        label = R.string.scorepad_wide_key,
        description = R.string.scorepad_wide_description,
        color = CricketCompanionTheme.colors.lime,
        tag = ScorepadTestTags.WIDE,
        onClick = { onAction(ScorepadAction.WideClicked) },
        modifier = Modifier.weight(1f)
    )
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.NoBallKey(
    onAction: (ScorepadAction) -> Unit
) {
    ExtraKey(
        label = R.string.scorepad_no_ball_key,
        description = R.string.scorepad_no_ball_description,
        color = CricketCompanionTheme.colors.lime,
        tag = ScorepadTestTags.NO_BALL,
        onClick = { onAction(ScorepadAction.NoBallClicked) },
        modifier = Modifier.weight(1f)
    )
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.ByesKey(
    onAction: (ScorepadAction) -> Unit
) {
    ExtraKey(
        label = R.string.scorepad_byes_key,
        description = R.string.scorepad_byes_description,
        color = MaterialTheme.colorScheme.onSurface,
        tag = ScorepadTestTags.BYES,
        onClick = { onAction(ScorepadAction.ByesClicked) },
        modifier = Modifier.weight(1f)
    )
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.RunKey(
    runs: Int,
    onAction: (ScorepadAction) -> Unit
) {
    RunKey(
        runs = runs,
        onClick = { onAction(ScorepadAction.RunsClicked(runs)) },
        modifier = Modifier.weight(1f)
    )
}

@Composable
private fun ExtraKey(
    @StringRes label: Int,
    @StringRes description: Int,
    color: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ScorepadKey(
        onClick = onClick,
        style = KeyStyles.navy,
        contentDescription = stringResource(description),
        modifier = modifier.testTag(tag)
    ) {
        // One line, shrinking only as far as the key needs: at large text sizes "+1 WD" was
        // losing its "WD".
        val style = MaterialTheme.typography.labelMedium
        Text(
            text = stringResource(label).uppercase(),
            style = style,
            color = color,
            textAlign = TextAlign.Center,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(
                minFontSize = KeyLabelMinFontSize,
                maxFontSize = style.fontSize
            )
        )
    }
}

@Composable
private fun RunKey(runs: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val boundary = runs == CricketConstants.FOUR || runs == CricketConstants.SIX
    val style = when (runs) {
        CricketConstants.FOUR -> KeyStyles.four
        CricketConstants.SIX -> KeyStyles.six
        else -> KeyStyles.navy
    }
    val description = if (runs == 0) {
        stringResource(R.string.scorepad_key_dot_description)
    } else {
        pluralStringResource(R.plurals.scorepad_runs, runs, runs)
    }
    ScorepadKey(
        onClick = onClick,
        style = style,
        minHeight = Dimensions.KeyHeight,
        contentDescription = description,
        modifier = modifier.testTag(ScorepadTestTags.runs(runs))
    ) {
        Text(
            text = runs.toString(),
            style = CricketCompanionTheme.typography.keyNumber,
            color = when {
                boundary -> LocalContentColor.current
                runs == 0 -> MaterialTheme.colorScheme.onSurface
                else -> CricketCompanionTheme.colors.textGlare
            }
        )
        Text(
            text = stringResource(runs.caption).uppercase(),
            style = CricketCompanionTheme.typography.keyCaption,
            color = if (boundary) {
                LocalContentColor.current
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1
        )
    }
}

@Composable
private fun WicketKey(onClick: () -> Unit, compact: Boolean, modifier: Modifier = Modifier) {
    ScorepadKey(
        onClick = onClick,
        style = KeyStyles.wicket,
        strongHaptic = true,
        modifier = modifier.testTag(ScorepadTestTags.WICKET)
    ) {
        if (compact) {
            Text(
                text = stringResource(R.string.scorepad_wicket_key).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1
            )
            return@ScorepadKey
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(Dimensions.WicketIconTile)
                    .clip(MaterialTheme.shapes.medium)
                    .background(
                        MaterialTheme.colorScheme.scrim.copy(alpha = NeonAlpha.WICKET_TILE)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_warning),
                    contentDescription = null,
                    modifier = Modifier.size(Dimensions.IconCta)
                )
            }
            Column {
                Text(
                    text = stringResource(R.string.scorepad_wicket_key).uppercase(),
                    style = CricketCompanionTheme.typography.wicketKey
                )
                Text(
                    text = stringResource(R.string.scorepad_wicket_key_caption).uppercase(),
                    style = CricketCompanionTheme.typography.keyCaption,
                    color = CricketCompanionTheme.colors.textGlare
                )
            }
        }
    }
}

@Composable
private fun UndoKey(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ScorepadKey(
        onClick = onClick,
        style = KeyStyles.navy,
        enabled = enabled,
        contentDescription = stringResource(R.string.scorepad_undo_description),
        modifier = modifier.testTag(ScorepadTestTags.UNDO)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_undo),
            contentDescription = null,
            tint = CricketCompanionTheme.colors.cyan,
            modifier = Modifier.size(Dimensions.IconXxLarge)
        )
        Text(
            text = stringResource(R.string.scorepad_undo).uppercase(),
            style = CricketCompanionTheme.typography.keyCaption,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** A plain navy button inside a panel ("Undo", "Back", "Cancel"), 48dp tall at least. */
@Composable
fun PanelButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Int? = null,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interactionSource)
    val shape = MaterialTheme.shapes.medium
    Row(
        modifier = modifier
            .heightIn(min = Dimensions.MinTouchTarget)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else NeonAlpha.DISABLED
            }
            .clip(shape)
            .background(CricketCompanionTheme.colors.key)
            .border(Dimensions.BorderThin, CricketCompanionTheme.colors.fieldBorder, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = Dimensions.SpacingLarge),
        horizontalArrangement = Arrangement.spacedBy(
            Dimensions.SpacingXSmall,
            Alignment.CenterHorizontally
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = CricketCompanionTheme.colors.cyan,
                modifier = Modifier.size(Dimensions.IconMedium)
            )
        }
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

/** The word under each run key, as the design labels them. */
@get:StringRes
private val Int.caption: Int
    get() = when (this) {
        0 -> R.string.scorepad_key_dot
        1 -> R.string.scorepad_key_single
        2 -> R.string.scorepad_key_double
        3 -> R.string.scorepad_key_triple
        CricketConstants.FOUR -> R.string.scorepad_key_four
        else -> R.string.scorepad_key_six
    }

@ThemePreviews
@Composable
private fun KeypadPreview() {
    CricketCompanionTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
            Keypad(
                canUndo = true,
                menu = MenuUi(isOpen = false, canSwapStrike = true, canEndInnings = true),
                onAction = {},
                modifier = Modifier.padding(Dimensions.SpacingMedium)
            )
        }
    }
}
