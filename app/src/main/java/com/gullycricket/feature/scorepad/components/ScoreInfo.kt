package com.gullycricket.feature.scorepad.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.Dot
import com.gullycricket.core.designsystem.components.IconTile
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.Motion
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.ui.asString
import com.gullycricket.feature.scorepad.AtCreaseUi
import com.gullycricket.feature.scorepad.BatterUi
import com.gullycricket.feature.scorepad.BowlerUi
import com.gullycricket.feature.scorepad.ChaseUi
import com.gullycricket.feature.scorepad.InningsHeaderUi
import com.gullycricket.feature.scorepad.ScoreboardUi
import com.gullycricket.feature.scorepad.ScorepadTestTags

/**
 * SCO-05: what the last tap recorded, with Undo beside it. TalkBack announces each new ball,
 * so a blind or busy umpire hears that the tap counted.
 */
@Composable
fun StatusStrip(text: String, canUndo: Boolean, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.medium
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.key)
            .border(Dimensions.BorderThin, colors.keyBorder, shape)
            .padding(start = Dimensions.SpacingMedium)
            .testTag(ScorepadTestTags.STATUS),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Dot(color = colors.lime, size = Dimensions.LiveDotSize)
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = Dimensions.SpacingSmall)
                .semantics { liveRegion = LiveRegionMode.Polite }
        )
        if (canUndo) {
            val description = stringResource(R.string.scorepad_undo_description)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(),
                        role = Role.Button,
                        onClick = onUndo
                    )
                    .semantics { contentDescription = description }
                    .padding(horizontal = Dimensions.SpacingMedium)
                    .testTag(ScorepadTestTags.STATUS_UNDO),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.scorepad_undo).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.lime
                )
            }
        }
    }
}

/** "CHASING Gully Kings · Tgt 75 · Tigers 74/5 (5.0)". The pill takes the team's colour. */
@Composable
fun InningsHeader(header: InningsHeaderUi, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val accent = CricketCompanionTheme.team(header.battingSide).accent
    val shape = MaterialTheme.shapes.medium
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(Dimensions.BorderThin, colors.keyBorder, shape)
            .padding(horizontal = Dimensions.SpacingMedium, vertical = Dimensions.SpacingSmall)
            .semantics(mergeDescendants = true) {}
            .testTag(ScorepadTestTags.HEADER),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = header.tag.asString().uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.ink,
            maxLines = 1,
            modifier = Modifier
                .clip(MaterialTheme.shapes.extraSmall)
                .background(accent)
                .padding(
                    horizontal = Dimensions.SpacingSmall,
                    vertical = Dimensions.SpacingHairline
                )
        )
        Text(
            text = header.battingTeam.asString(),
            style = MaterialTheme.typography.titleMedium,
            color = colors.textGlare,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        header.target?.let { target ->
            Text(
                text = target.asString(),
                style = MaterialTheme.typography.labelMedium,
                color = colors.lime,
                maxLines = 1,
                modifier = Modifier.testTag(ScorepadTestTags.TARGET)
            )
        }
        header.otherInnings?.let { other ->
            Text(
                text = other.asString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(colors.key)
                    .border(
                        Dimensions.BorderThin,
                        colors.keyBorder,
                        MaterialTheme.shapes.extraSmall
                    )
                    .padding(
                        horizontal = Dimensions.SpacingXSmall,
                        vertical = Dimensions.SpacingHairline
                    )
                    .testTag(ScorepadTestTags.OTHER_INNINGS)
            )
        }
    }
}

/**
 * SCO-01 and SCO-02: the score, overs, chase, rates, extras, and who is batting and bowling.
 * A glowing bar runs down the leading edge, on the right in right-to-left languages.
 */
@Composable
fun ScoreboardCard(scoreboard: ScoreboardUi, compact: Boolean, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val accentBar = CricketCompanionTheme.brushes.scoreAccent
    val shape = MaterialTheme.shapes.large
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CricketCompanionTheme.brushes.scoreCard)
            .drawBehind {
                val width = Dimensions.ScoreAccentWidth.toPx()
                val left = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - width
                drawRect(accentBar, Offset(left, 0f), Size(width, size.height))
            }
            .border(Dimensions.BorderThin, colors.cardBorder, shape)
            .padding(
                start = Dimensions.SpacingMediumPlus + Dimensions.ScoreAccentWidth,
                end = Dimensions.SpacingMediumPlus,
                top = Dimensions.SpacingMediumPlus,
                bottom = Dimensions.SpacingMediumPlus
            )
    ) {
        ScoreRow(scoreboard = scoreboard, compact = compact)
        scoreboard.chase?.let { chase ->
            ChaseBanner(
                chase = chase,
                modifier = Modifier.padding(top = Dimensions.SpacingMediumPlus)
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(top = Dimensions.SpacingSmallPlus),
            thickness = Dimensions.BorderThin,
            color = colors.keyBorder
        )
        StatsRow(
            scoreboard = scoreboard,
            compact = compact,
            modifier = Modifier.padding(top = Dimensions.SpacingSmallPlus)
        )
        scoreboard.atCrease?.let { atCrease ->
            AtCreasePanel(
                atCrease = atCrease,
                modifier = Modifier.padding(top = Dimensions.SpacingSmallPlus)
            )
        }
    }
}

/**
 * "68/4 in 4.2 ov" with the overs limit beside it, as in the design. When a long innings makes
 * the line too wide for the phone ("125/10 in 12.4 ov"), the limit drops to its own line instead
 * of squeezing the score.
 */
@Composable
private fun ScoreRow(scoreboard: ScoreboardUi, compact: Boolean) {
    val colors = CricketCompanionTheme.colors
    val scoreStyle = if (compact) {
        CricketCompanionTheme.typography.scoreCompact
    } else {
        CricketCompanionTheme.typography.score
    }
    val spoken = scoreboard.spoken.asString()
    val gap = Dimensions.SpacingSmall
    Layout(
        content = {
            Row(
                modifier = Modifier
                    .semantics(mergeDescendants = true) { contentDescription = spoken }
                    .testTag(ScorepadTestTags.SCORE),
                verticalAlignment = Alignment.Bottom
            ) {
                ScoreNumber(
                    value = scoreboard.runs,
                    style = scoreStyle,
                    color = colors.textGlare,
                    modifier = Modifier.alignByBaseline()
                )
                Text(
                    text = stringResource(R.string.scorepad_score_separator),
                    style = scoreStyle,
                    color = colors.crimson,
                    modifier = Modifier.alignByBaseline()
                )
                ScoreNumber(
                    value = scoreboard.wickets,
                    style = scoreStyle,
                    color = colors.textGlare,
                    modifier = Modifier.alignByBaseline()
                )
                Spacer(modifier = Modifier.width(Dimensions.SpacingSmallPlus))
                Text(
                    text = stringResource(R.string.scorepad_overs_in),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alignByBaseline()
                )
                Spacer(modifier = Modifier.width(Dimensions.SpacingXxSmall))
                Text(
                    text = scoreboard.overs.asString(),
                    style = CricketCompanionTheme.typography.oversValue,
                    color = colors.cyan,
                    modifier = Modifier
                        .alignByBaseline()
                        .testTag(ScorepadTestTags.OVERS)
                )
                Spacer(modifier = Modifier.width(Dimensions.SpacingXxSmall))
                Text(
                    text = stringResource(R.string.scorepad_overs_unit),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alignByBaseline()
                )
            }
            Text(
                text = scoreboard.maxOvers.asString().uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .background(colors.key)
                    .border(Dimensions.BorderThin, colors.keyBorder, MaterialTheme.shapes.small)
                    .padding(
                        horizontal = Dimensions.SpacingSmallPlus,
                        vertical = Dimensions.SpacingXxSmall
                    )
                    .testTag(ScorepadTestTags.MAX_OVERS)
            )
        }
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val score = measurables[0].measure(loose)
        val chip = measurables[1].measure(loose)
        val spacing = gap.roundToPx()
        val oneLineWidth = score.width + spacing + chip.width
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else oneLineWidth
        val oneLine = oneLineWidth <= width
        val height = if (oneLine) {
            maxOf(score.height, chip.height)
        } else {
            score.height + spacing + chip.height
        }
        layout(width, height) {
            if (oneLine) {
                score.placeRelative(0, height - score.height)
                chip.placeRelative(width - chip.width, (height - chip.height) / 2)
            } else {
                score.placeRelative(0, 0)
                chip.placeRelative(width - chip.width, score.height + spacing)
            }
        }
    }
}

/**
 * A score number that pops briefly when it changes, so a glance confirms the tap counted. The
 * pop is drawn in the graphics layer: it never recomposes or re-lays out the scoreboard.
 */
@Composable
private fun ScoreNumber(value: Int, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    val pop = remember { Animatable(1f) }
    val previous = remember { mutableIntStateOf(value) }
    LaunchedEffect(value) {
        if (value != previous.intValue) {
            previous.intValue = value
            pop.snapTo(Motion.SCORE_POP_SCALE)
            pop.animateTo(1f, tween(Motion.SCORE_ROLL_MILLIS))
        }
    }
    Text(
        text = value.toString(),
        style = style,
        color = color,
        modifier = modifier.graphicsLayer {
            scaleX = pop.value
            scaleY = pop.value
        }
    )
}

@Composable
private fun ChaseBanner(chase: ChaseUi, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.medium
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.key)
            .border(Dimensions.ChaseBorder, colors.lime.copy(alpha = NeonAlpha.INK_MUTED), shape)
            .padding(
                horizontal = Dimensions.SpacingMediumPlus,
                vertical = Dimensions.SpacingSmallPlus
            )
            .semantics(mergeDescendants = true) {}
            .testTag(ScorepadTestTags.CHASE),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmallPlus),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(
            icon = R.drawable.ic_bolt,
            accent = colors.lime,
            size = Dimensions.IconTileSmall,
            iconSize = Dimensions.IconMedium,
            bordered = true
        )
        val spoken = chase.spoken.asString()
        Text(
            text = chase.equation.asString().uppercase(),
            style = MaterialTheme.typography.titleLarge,
            color = colors.textGlare,
            modifier = Modifier
                .weight(1f)
                .semantics { contentDescription = spoken }
        )
        Text(
            text = chase.requiredChip.asString().uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = colors.lime,
            maxLines = 1,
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
    }
}

@Composable
private fun StatsRow(scoreboard: ScoreboardUi, compact: Boolean, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Stat(
            label = stringResource(R.string.scorepad_crr),
            value = scoreboard.runRate.asString(),
            labelColor = dim,
            valueColor = colors.textGlare,
            modifier = Modifier
                .weight(1f)
                .testTag(ScorepadTestTags.RUN_RATE)
        )
        scoreboard.requiredRate?.let { required ->
            Stat(
                label = stringResource(R.string.scorepad_rrr),
                value = required.asString(),
                labelColor = colors.lime,
                valueColor = colors.lime,
                modifier = Modifier
                    .weight(1f)
                    .testTag(ScorepadTestTags.REQUIRED_RATE)
            )
        }
        val extrasSpoken = scoreboard.extrasSpoken.asString()
        Column(
            modifier = Modifier
                .weight(1f)
                .clearAndSetSemantics { contentDescription = extrasSpoken }
                .testTag(ScorepadTestTags.EXTRAS),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = stringResource(R.string.scorepad_extras).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = dim
            )
            val detail: @Composable () -> Unit = {
                Text(
                    text = scoreboard.extrasDetail.asString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = dim,
                    maxLines = 1
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = scoreboard.extras.toString(),
                    style = CricketCompanionTheme.typography.statValue,
                    color = colors.textGlare
                )
                if (!compact) {
                    Spacer(modifier = Modifier.width(Dimensions.SpacingXxSmall))
                    detail()
                }
            }
            // On narrow phones the breakdown goes under the number, so neither is cut off.
            if (compact) detail()
        }
    }
}

@Composable
private fun Stat(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.semantics(mergeDescendants = true) {}) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = labelColor
        )
        Text(text = value, style = CricketCompanionTheme.typography.statValue, color = valueColor)
    }
}

/** The striker (with the live dot and *), the bowler, and the batter at the other end. */
@Composable
private fun AtCreasePanel(atCrease: AtCreaseUi, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.medium
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.key)
            .border(Dimensions.BorderThin, colors.keyBorder, shape)
            .padding(horizontal = Dimensions.SpacingSmallPlus, vertical = Dimensions.SpacingSmall),
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            BatterLine(
                batter = atCrease.striker,
                onStrike = true,
                modifier = Modifier.testTag(ScorepadTestTags.STRIKER)
            )
            OtherEndLine(
                batter = atCrease.nonStriker,
                modifier = Modifier.testTag(ScorepadTestTags.NON_STRIKER)
            )
        }
        BowlerLine(
            bowler = atCrease.bowler,
            modifier = Modifier
                .weight(1f)
                .testTag(ScorepadTestTags.BOWLER)
        )
    }
}

/** The batter at the other end, on one quieter line under the striker. */
@Composable
private fun OtherEndLine(batter: BatterUi?, modifier: Modifier = Modifier) {
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.size(Dimensions.AtCreaseDotSize))
        if (batter == null) {
            Text(
                text = stringResource(R.string.scorepad_new_batter_due),
                style = MaterialTheme.typography.bodySmall,
                color = dim
            )
            return@Row
        }
        Text(
            text = batter.name.asString(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Text(
            text = batter.score.asString(),
            style = MaterialTheme.typography.labelSmall,
            color = dim,
            maxLines = 1
        )
    }
}

@Composable
private fun BatterLine(batter: BatterUi?, onStrike: Boolean, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onStrike) {
            Dot(color = colors.lime, size = Dimensions.AtCreaseDotSize)
        } else {
            Spacer(modifier = Modifier.size(Dimensions.AtCreaseDotSize))
        }
        if (batter == null) {
            Text(
                text = stringResource(R.string.scorepad_new_batter_due),
                style = MaterialTheme.typography.bodySmall,
                color = dim
            )
            return@Row
        }
        Column {
            val name = batter.name.asString()
            val spokenName = if (onStrike) {
                stringResource(
                    R.string.scorepad_on_strike,
                    name
                )
            } else {
                name
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (onStrike) colors.textGlare else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .semantics { contentDescription = spokenName }
                )
                if (onStrike) {
                    Text(
                        text = stringResource(R.string.scorepad_strike_mark),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textGlare,
                        modifier = Modifier
                            .padding(start = Dimensions.SpacingXxSmall)
                            .clearAndSetSemantics {}
                    )
                }
            }
            Text(
                text = listOfNotNull(batter.score.asString(), batter.boundaries?.asString())
                    .joinToString(separator = stringResource(R.string.scorepad_separator)),
                style = MaterialTheme.typography.labelMedium,
                color = dim,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BowlerLine(bowler: BowlerUi?, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall, Alignment.End),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_ball),
            contentDescription = null,
            tint = colors.cyan,
            modifier = Modifier.size(Dimensions.IconMedium)
        )
        if (bowler == null) {
            Text(
                text = stringResource(R.string.scorepad_bowler_due),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@Row
        }
        Column(horizontalAlignment = Alignment.End) {
            val name = bowler.name.asString()
            val spokenName = stringResource(R.string.scorepad_bowling, name)
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textGlare,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.semantics { contentDescription = spokenName }
            )
            Text(
                text = bowler.figures.asString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
