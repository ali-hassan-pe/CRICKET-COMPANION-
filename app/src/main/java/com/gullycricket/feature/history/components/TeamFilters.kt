package com.gullycricket.feature.history.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.ui.asString
import com.gullycricket.feature.history.HistoryAction
import com.gullycricket.feature.history.HistoryPreviews
import com.gullycricket.feature.history.HistoryTestTags
import com.gullycricket.feature.history.HistoryUiState
import com.gullycricket.feature.history.TeamFilterUi
import kotlinx.collections.immutable.ImmutableList

/**
 * The design's team filters on a phone: one row of pills that scrolls sideways, "All matches (N)"
 * first. Picking a pill shows only that team's matches; TalkBack hears it as a set of options.
 */
@Composable
fun TeamFilterRow(
    filters: ImmutableList<TeamFilterUi>,
    onAction: (HistoryAction) -> Unit,
    modifier: Modifier = Modifier,
    edgePadding: Dp = Dimensions.ScreenMargin
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup()
            .testTag(HistoryTestTags.FILTERS),
        contentPadding = PaddingValues(horizontal = edgePadding),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(items = filters, key = { it.key }) { filter ->
            FilterPill(filter = filter, onAction = onAction)
        }
    }
}

/** The same filters beside the list in landscape, wrapping onto as many lines as they need. */
@OptIn(ExperimentalLayoutApi::class) // FlowRow is still experimental in Compose 1.7.
@Composable
fun TeamFilterFlow(
    filters: ImmutableList<TeamFilterUi>,
    onAction: (HistoryAction) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup()
            .testTag(HistoryTestTags.FILTERS),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall)
    ) {
        filters.forEach { filter ->
            key(filter.key) { FilterPill(filter = filter, onAction = onAction) }
        }
    }
}

/** A pill: neon when picked, navy otherwise. Drawn 36dp tall, touched at 48dp. */
@Composable
private fun FilterPill(filter: TeamFilterUi, onAction: (HistoryAction) -> Unit) {
    val colors = CricketCompanionTheme.colors
    val selected = filter.isSelected
    val spoken = filter.spoken.asString()
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = Dimensions.FilterPillHeight)
            .clip(CircleShape)
            .background(
                if (selected) colors.lime else MaterialTheme.colorScheme.surfaceContainerLow
            )
            .border(
                Dimensions.BorderThin,
                if (selected) colors.lime else colors.fieldBorder,
                CircleShape
            )
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = { onAction(HistoryAction.TeamSelected(filter.team)) }
            )
            .semantics { contentDescription = spoken }
            .testTag(HistoryTestTags.filter(filter.key))
            .padding(horizontal = Dimensions.SpacingLarge),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = filter.label.asString().uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.ink else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@ThemePreviews
@Composable
private fun TeamFilterRowPreview() {
    CricketCompanionTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
            val state = HistoryPreviews.matches(team = "Gully Kings") as HistoryUiState.Matches
            TeamFilterRow(
                filters = state.filters,
                onAction = {},
                modifier = Modifier.padding(vertical = Dimensions.SpacingLarge)
            )
        }
    }
}

@ThemePreviews
@Composable
private fun TeamFilterFlowPreview() {
    CricketCompanionTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
            val state = HistoryPreviews.matches() as HistoryUiState.Matches
            TeamFilterFlow(
                filters = state.filters,
                onAction = {},
                modifier = Modifier.padding(Dimensions.SpacingLarge)
            )
        }
    }
}
