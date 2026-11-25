package com.gullycricket.feature.scorepad.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.gullycricket.core.designsystem.components.Dot
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.ui.UiText
import com.gullycricket.core.ui.asString
import com.gullycricket.feature.scorepad.BallChipUi
import com.gullycricket.feature.scorepad.BallKind
import com.gullycricket.feature.scorepad.ScorepadTestTags
import com.gullycricket.feature.scorepad.ThisOverUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * SCO-04: every ball of the over being bowled, extras included, then a dashed place for each
 * ball still to come. With six balls they spread across the card as in the design; with extras
 * the row scrolls and keeps the newest ball in view.
 */
@Composable
fun ThisOverCard(thisOver: ThisOverUi, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(Dimensions.BorderThin, colors.keyBorder, shape)
            .padding(horizontal = Dimensions.SpacingMedium, vertical = Dimensions.SpacingSmallPlus)
            .testTag(ScorepadTestTags.THIS_OVER),
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Dot(color = colors.lime, size = Dimensions.StatusDotSize)
            Text(
                text = thisOver.title.asString().uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
            )
            Text(
                text = thisOver.summary.asString(),
                style = MaterialTheme.typography.labelMedium,
                color = colors.lime,
                maxLines = 1,
                modifier = Modifier.testTag(ScorepadTestTags.THIS_OVER_SUMMARY)
            )
        }
        BallStrip(balls = thisOver.balls)
    }
}

@Composable
private fun BallStrip(balls: ImmutableList<BallChipUi>) {
    val listState = rememberLazyListState()
    val newest = balls.indexOfLast { it.kind != BallKind.UPCOMING }
    LaunchedEffect(newest) {
        if (newest >= 0) listState.animateScrollToItem(newest)
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val chip = Dimensions.BallChipSize
        val gap = if (balls.size > 1) {
            ((maxWidth - chip * balls.size) / (balls.size - 1))
                .coerceIn(Dimensions.SpacingXSmall, Dimensions.SpacingXxLarge)
        } else {
            Dimensions.SpacingNone
        }
        LazyRow(
            state = listState,
            horizontalArrangement = Arrangement.spacedBy(gap),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(balls, key = { _, ball -> ball.key }) { index, ball ->
                BallChip(ball = ball, modifier = Modifier.testTag(ScorepadTestTags.ball(index)))
            }
        }
    }
}

@Immutable
private data class ChipColors(
    val fill: Color,
    val border: Color,
    val text: Color,
    val label: Color,
    val glow: Color = Color.Unspecified
)

@Composable
private fun chipColors(kind: BallKind): ChipColors {
    val colors = CricketCompanionTheme.colors
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    return when (kind) {
        BallKind.DOT -> ChipColors(colors.key, colors.keyBorder, dim, dim)

        BallKind.RUNS -> ChipColors(colors.key, colors.fieldBorder, colors.textGlare, dim)

        BallKind.FOUR -> ChipColors(
            colors.key,
            colors.lime.copy(alpha = NeonAlpha.INK_MUTED),
            colors.lime,
            colors.lime
        )

        BallKind.SIX -> ChipColors(
            colors.key,
            colors.amber.copy(alpha = NeonAlpha.INK_MUTED),
            colors.amber,
            colors.amber
        )

        BallKind.WICKET -> ChipColors(
            colors.crimson,
            colors.crimson,
            colors.textGlare,
            MaterialTheme.colorScheme.error,
            glow = colors.crimson
        )

        BallKind.EXTRA -> ChipColors(
            colors.key,
            colors.cyan.copy(alpha = NeonAlpha.BORDER_STRONG),
            colors.cyan,
            colors.cyan
        )

        BallKind.UPCOMING -> ChipColors(
            MaterialTheme.colorScheme.surfaceContainerLowest,
            colors.fieldBorder,
            dim,
            dim
        )
    }
}

@Composable
private fun BallChip(ball: BallChipUi, modifier: Modifier = Modifier) {
    val spoken = ball.spoken.asString()
    val chip = chipColors(ball.kind)
    val upcoming = ball.kind == BallKind.UPCOMING
    val outline = if (upcoming) {
        Modifier.drawBehind {
            val stroke = Dimensions.BorderThin.toPx()
            drawCircle(
                color = chip.border,
                radius = size.minDimension / 2 - stroke / 2,
                style = Stroke(
                    width = stroke,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(Dimensions.DashLength.toPx(), Dimensions.DashGap.toPx())
                    )
                )
            )
        }
    } else {
        Modifier.border(Dimensions.BorderThin, chip.border, CircleShape)
    }
    val glow = if (chip.glow == Color.Unspecified) {
        Modifier
    } else {
        Modifier.shadow(
            Dimensions.GlowSmall,
            CircleShape,
            ambientColor = chip.glow,
            spotColor = chip.glow
        )
    }
    Column(
        modifier = modifier
            .graphicsLayer { alpha = if (upcoming) NeonAlpha.DISABLED else 1f }
            .semantics(mergeDescendants = true) { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingXxSmall)
    ) {
        Box(
            modifier = Modifier
                .size(Dimensions.BallChipSize)
                .then(glow)
                .clip(CircleShape)
                .background(chip.fill)
                .then(outline),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = ball.text.asString(),
                style = CricketCompanionTheme.typography.numberChip,
                color = chip.text,
                maxLines = 1
            )
        }
        Text(
            text = ball.label.asString(),
            style = MaterialTheme.typography.labelSmall,
            color = chip.label,
            maxLines = 1
        )
    }
}

@ThemePreviews
@Composable
private fun ThisOverCardPreview() {
    CricketCompanionTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
            ThisOverCard(
                thisOver = ThisOverUi(
                    title = UiText.Dynamic("This over (5th)"),
                    summary = UiText.Dynamic("3 runs · 1 wk"),
                    balls = persistentListOf(
                        previewChip("a", "1", "4.1", BallKind.RUNS),
                        previewChip("b", "W", "4.2", BallKind.WICKET),
                        previewChip("c", "4", "4.3", BallKind.FOUR),
                        previewChip("d", "Wd", "4.4", BallKind.EXTRA),
                        previewChip("e", "•", "4.4", BallKind.DOT),
                        previewChip("f", "–", "4.5", BallKind.UPCOMING),
                        previewChip("g", "–", "4.6", BallKind.UPCOMING)
                    )
                ),
                modifier = Modifier.padding(Dimensions.SpacingMedium)
            )
        }
    }
}

private fun previewChip(key: String, text: String, label: String, kind: BallKind) = BallChipUi(
    key = key,
    text = UiText.Dynamic(text),
    label = UiText.Dynamic(label),
    kind = kind,
    spoken = UiText.Dynamic(label)
)
