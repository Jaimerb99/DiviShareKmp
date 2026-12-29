package com.jrb.divishare.presentation.screens.home.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jrb.divishare.domain.model.CurrencyTotal
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.totalsOf
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.presentation.component.AddButton
import com.jrb.divishare.presentation.component.AddButtonRoom
import com.jrb.divishare.presentation.component.EmptyScreen
import com.jrb.divishare.presentation.component.FeedbackType
import com.jrb.divishare.presentation.component.GroupItemSkeleton
import com.jrb.divishare.presentation.component.LocalBottomBarInset
import com.jrb.divishare.presentation.component.NoticesOffer
import com.jrb.divishare.presentation.component.ProjectItem
import com.jrb.divishare.presentation.component.TextButtonBox
import com.jrb.divishare.presentation.component.rememberNoticesControl
import com.jrb.divishare.presentation.component.shouldOfferNotices
import com.jrb.divishare.presentation.model.toGroupIcon
import com.jrb.divishare.presentation.screens.home.HomeUiIntent
import com.jrb.divishare.presentation.screens.home.HomeUiState
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.utils.formatMoney
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.add_project_button_desc
import divishare.composeapp.generated.resources.archived_groups
import divishare.composeapp.generated.resources.create_btn
import divishare.composeapp.generated.resources.group_even
import divishare.composeapp.generated.resources.group_you_are_owed
import divishare.composeapp.generated.resources.group_you_owe
import divishare.composeapp.generated.resources.have_invitation_code
import divishare.composeapp.generated.resources.home_owe
import divishare.composeapp.generated.resources.home_owed
import divishare.composeapp.generated.resources.home_total
import divishare.composeapp.generated.resources.illustration_no_results
import divishare.composeapp.generated.resources.no_shared_expenses_desc
import divishare.composeapp.generated.resources.no_shared_expenses_title
import org.jetbrains.compose.resources.stringResource

private val GroupCardMinWidth = 320.dp
private const val SKELETON_COUNT = 5
private const val FEW_GROUPS = 2

@Composable
fun GroupsScreen(
    state: HomeUiState,
    onIntent: (HomeUiIntent) -> Unit,
    onMessage: (UiText, FeedbackType) -> Unit,
    onJoin: () -> Unit,
    // Beside a screen that is open: the group it is about, or an empty text when it is about none
    openGroupId: String? = null
) {
    val offersNotices = shouldOfferNotices()
    val notices = rememberNoticesControl(onMessage)
    val gridState = rememberLazyGridState()
    StayAtTheTop(gridState, listOf(state.activeGroups.map { it.id }, state.balances.isEmpty(), offersNotices))
    Box(modifier = Modifier.fillMaxSize()) {
        when {
            state.isLoading && state.groups.isEmpty() -> GroupGrid {
                items(SKELETON_COUNT) { GroupItemSkeleton() }
            }

            state.groups.isEmpty() -> Column(
                modifier = Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, bottom = LocalBottomBarInset.current),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    EmptyScreen(
                        title = stringResource(Res.string.no_shared_expenses_title),
                        description = stringResource(Res.string.no_shared_expenses_desc),
                        image = Res.drawable.illustration_no_results
                    )
                }
                TextButtonBox(
                    text = stringResource(Res.string.create_btn),
                    onClick = { onIntent(HomeUiIntent.ClickAddProject) },
                    modifier = Modifier.widthIn(max = DiviShareDimens.FormMaxWidth).fillMaxWidth()
                )
                TextButton(onClick = onJoin, modifier = Modifier.padding(vertical = DiviShareDimens.SpacingSmall)) { Text(stringResource(Res.string.have_invitation_code)) }
            }

            else -> GroupGrid(state = gridState) {
                if (offersNotices) item(key = "notices", span = { GridItemSpan(maxLineSpan) }) { NoticesOffer(notices) }
                val totals = totalsOf(state.activeGroups, state.balances)
                // With one group its card already says it
                if (state.activeGroups.size > 1 && totals.isNotEmpty()) item(key = "totals", span = { GridItemSpan(maxLineSpan) }) { TotalsCard(totals) }
                groupItems(state.activeGroups, state, openGroupId, onIntent)
                if (state.archivedGroups.isNotEmpty()) {
                    item(key = "archived", span = { GridItemSpan(maxLineSpan) }) {
                        TextButton(onClick = { onIntent(HomeUiIntent.ToggleArchived) }) {
                            Icon(if (state.showArchived) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                            Text(stringResource(Res.string.archived_groups, state.archivedGroups.size), modifier = Modifier.padding(start = DiviShareDimens.SpacingSmall))
                        }
                    }
                    if (state.showArchived) groupItems(state.archivedGroups, state, openGroupId, onIntent)
                }
                // For people who are just starting; later on it is in the screen of a new group
                if (state.groups.size <= FEW_GROUPS) {
                    item(key = "join", span = { GridItemSpan(maxLineSpan) }) {
                        TextButton(onClick = onJoin) { Text(stringResource(Res.string.have_invitation_code)) }
                    }
                }
            }
        }
        if (state.groups.isNotEmpty()) {
            AddButton(
                text = stringResource(Res.string.add_project_button_desc),
                // Beside a group, the one to add an expense is the one that matters
                isExpanded = openGroupId == null && (!gridState.canScrollBackward || gridState.lastScrolledBackward),
                onClick = { onIntent(HomeUiIntent.ClickAddProject) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp)
            )
        }
    }
}

/**
 * The groups come first and their balances and order a moment later. The list would go on showing the one that was at the top,
 * with the new first ones hidden above it: while nobody has moved it, it stays at the top.
 */
@Composable
private fun StayAtTheTop(gridState: LazyGridState, content: Any) {
    var hasMoved by remember { mutableStateOf(false) }
    LaunchedEffect(gridState) {
        snapshotFlow { gridState.isScrollInProgress to gridState.canScrollBackward }.collect { (isMoving, isDown) ->
            if (!isDown) hasMoved = false else if (isMoving) hasMoved = true
        }
    }
    LaunchedEffect(content) { if (!hasMoved) gridState.scrollToItem(0) }
}

private fun LazyGridScope.groupItems(groups: List<Group>, state: HomeUiState, openGroupId: String?, onIntent: (HomeUiIntent) -> Unit) = items(groups, key = { it.id }) { group ->
    ProjectItem(
        projectName = group.name,
        icon = group.icon.toGroupIcon(),
        detail = state.balances[group.id]?.let { balanceText(it, group.currency) },
        onProjectClick = { onIntent(HomeUiIntent.ClickGroup(group.id)) },
        isDimmed = openGroupId != null && openGroupId != group.id
    )
}

/** What the person has in all their groups, a line for each currency. */
@Composable
private fun TotalsCard(totals: List<CurrencyTotal>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DiviShareDimens.CornerRadius),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Column(modifier = Modifier.padding(DiviShareDimens.SpacingMedium)) {
            Text(stringResource(Res.string.home_total), style = MaterialTheme.typography.bodyMedium)
            totals.forEach { total ->
                FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingLarge)) {
                    if (total.owedCents > 0) TotalText(stringResource(Res.string.home_owed, formatMoney(total.owedCents, total.currency)), DiviShareTheme.colors.positiveBalance)
                    if (total.owesCents > 0) TotalText(stringResource(Res.string.home_owe, formatMoney(total.owesCents, total.currency)), DiviShareTheme.colors.negativeBalance)
                }
            }
        }
    }
}

@Composable
private fun TotalText(text: String, color: Color) = Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)

@Composable
private fun balanceText(cents: Long, currency: String): String = when {
    cents > 0 -> stringResource(Res.string.group_you_are_owed, formatMoney(cents, currency))
    cents < 0 -> stringResource(Res.string.group_you_owe, formatMoney(-cents, currency))
    else -> stringResource(Res.string.group_even)
}

// One column on phones, more as the width allows
@Composable
private fun GroupGrid(
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
    content: LazyGridScope.() -> Unit
) {
    val bottomInset = LocalBottomBarInset.current
    LazyVerticalGrid(
        state = state,
        columns = GridCells.Adaptive(GroupCardMinWidth),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, top = DiviShareDimens.SpacingSmall, end = 20.dp, bottom = AddButtonRoom + bottomInset),
        horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium),
        verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium),
        content = content
    )
}
