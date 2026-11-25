package com.gullycricket.feature.setup.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.IconTile
import com.gullycricket.core.designsystem.components.NeonCard
import com.gullycricket.core.designsystem.components.rememberPressScale
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.ui.asString
import com.gullycricket.feature.setup.OversUi
import com.gullycricket.feature.setup.SetupTestTags
import kotlin.math.roundToInt

/**
 * SET-03: overs per innings. The big value, one-tap chips for the usual formats, and a slider
 * for anything from 1 to 25. Dragging sends a change only when the whole number moves, with a
 * light haptic tick on each step.
 */
@Composable
fun OversCard(overs: OversUi, onOversChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val title = stringResource(R.string.setup_overs_title)
    val spokenValue = overs.label.asString()
    NeonCard(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(
                icon = R.drawable.ic_timelapse,
                accent = colors.lime,
                size = Dimensions.IconTileSmall,
                iconSize = Dimensions.IconMedium
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textGlare,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Dimensions.SpacingSmall)
            )
            OversValuePill(
                overs = overs.value,
                modifier = Modifier
                    .testTag(SetupTestTags.OVERS_VALUE)
                    .semantics { contentDescription = spokenValue }
            )
        }
        QuickPickRow(picks = overs, onPick = onOversChange)
        OversSlider(
            overs = overs,
            title = title,
            spokenValue = spokenValue,
            onOversChange = onOversChange
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SliderLabel(text = overs.minLabel.asString())
            SliderLabel(
                text = spokenValue,
                highlighted = true,
                modifier = Modifier.testTag(SetupTestTags.OVERS_LABEL)
            )
            SliderLabel(text = overs.maxLabel.asString())
        }
    }
}

@Composable
private fun OversValuePill(overs: Int, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.large
    Row(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(Dimensions.BorderThin, colors.lime.copy(alpha = NeonAlpha.BORDER), shape)
            .padding(horizontal = Dimensions.SpacingMedium, vertical = Dimensions.SpacingXxSmall),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXxSmall),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = overs.toString(),
            style = CricketCompanionTheme.typography.numberHero,
            color = colors.lime
        )
        Text(
            text = stringResource(R.string.setup_overs_unit).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = Dimensions.SpacingXxSmall)
        )
    }
}

@Composable
private fun QuickPickRow(picks: OversUi, onPick: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall)
    ) {
        picks.quickPicks.forEach { overs ->
            QuickPickChip(
                overs = overs,
                selected = overs == picks.value,
                onClick = { onPick(overs) }
            )
        }
    }
}

@Composable
private fun QuickPickChip(overs: Int, selected: Boolean, onClick: () -> Unit) {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.medium
    val interactionSource = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interactionSource)
    val description = pluralStringResource(R.plurals.setup_overs_value, overs, overs)
    val glow = if (selected) {
        Modifier.shadow(
            Dimensions.GlowSmall,
            shape,
            ambientColor = colors.lime,
            spotColor = colors.lime
        )
    } else {
        Modifier
    }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(Dimensions.QuickPickHeight)
            .widthIn(min = Dimensions.QuickPickMinWidth)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(glow)
            .clip(shape)
            .background(
                if (selected) {
                    CricketCompanionTheme.brushes.limeToCyan
                } else {
                    SolidColor(MaterialTheme.colorScheme.surfaceContainer)
                }
            )
            .border(
                Dimensions.BorderThin,
                if (selected) colors.lime else colors.fieldBorder,
                shape
            )
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = Dimensions.SpacingMedium)
            .testTag(SetupTestTags.oversQuickPick(overs))
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = overs.toString(),
            style = CricketCompanionTheme.typography.numberChip,
            color = if (selected) colors.ink else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OversSlider(
    overs: OversUi,
    title: String,
    spokenValue: String,
    onOversChange: (Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(overs.value)
    Slider(
        value = overs.value.toFloat(),
        onValueChange = { raw ->
            val picked = raw.roundToInt()
            if (picked != current) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOversChange(picked)
            }
        },
        valueRange = overs.min.toFloat()..overs.max.toFloat(),
        steps = overs.max - overs.min - 1,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(SetupTestTags.OVERS_SLIDER)
            .semantics {
                contentDescription = title
                stateDescription = spokenValue
            },
        thumb = { NeonSliderThumb() },
        track = { state -> NeonSliderTrack(state) }
    )
}

@Composable
private fun NeonSliderThumb() {
    val lime = CricketCompanionTheme.colors.lime
    Box(
        modifier = Modifier
            .size(Dimensions.SliderThumbSize)
            .shadow(Dimensions.GlowSmall, CircleShape, ambientColor = lime, spotColor = lime)
            .clip(CircleShape)
            .background(lime)
            .border(Dimensions.BorderThin, CricketCompanionTheme.colors.ink, CircleShape)
    )
}

/** Inactive navy track with the chosen part in neon. Drawn, not recomposed, while dragging. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NeonSliderTrack(state: SliderState) {
    val inactive = MaterialTheme.colorScheme.surfaceContainer
    val active = CricketCompanionTheme.brushes.limeToCyan
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(Dimensions.SliderTrackHeight)
    ) {
        val range = state.valueRange
        val fraction = ((state.value - range.start) / (range.endInclusive - range.start))
            .coerceIn(0f, 1f)
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(color = inactive, cornerRadius = radius)
        val activeWidth = size.width * fraction
        val left = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - activeWidth
        drawRoundRect(
            brush = active,
            topLeft = Offset(left, 0f),
            size = Size(activeWidth, size.height),
            cornerRadius = radius
        )
    }
}

@Composable
private fun SliderLabel(text: String, modifier: Modifier = Modifier, highlighted: Boolean = false) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = if (highlighted) {
            CricketCompanionTheme.colors.lime
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = modifier
    )
}

@ThemePreviews
@Composable
private fun OversCardPreview() {
    CricketCompanionTheme {
        OversCard(
            overs = OversUi(),
            onOversChange = {},
            modifier = Modifier.padding(Dimensions.SpacingLarge)
        )
    }
}
