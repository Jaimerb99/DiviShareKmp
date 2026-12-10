package com.jrb.divishare.presentation.screens.home.tabs

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jrb.divishare.presentation.component.EmptyScreen
import com.jrb.divishare.presentation.component.GroupItemSkeleton
import com.jrb.divishare.presentation.component.LocalBottomBarInset
import com.jrb.divishare.presentation.component.ProjectItem
import com.jrb.divishare.presentation.model.toGroupIcon
import com.jrb.divishare.presentation.screens.home.HomeUiIntent
import com.jrb.divishare.presentation.screens.home.HomeUiState
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.illustration_no_results
import divishare.composeapp.generated.resources.no_shared_expenses_desc
import divishare.composeapp.generated.resources.no_shared_expenses_title
import org.jetbrains.compose.resources.stringResource

private val GroupCardMinWidth = 320.dp
private const val SKELETON_COUNT = 5
private const val TIP_MAX_GROUPS = 1

@Composable
fun GroupsScreen(
    state: HomeUiState,
    onIntent: (HomeUiIntent) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        when {
            state.isLoading && state.groups.isEmpty() -> GroupGrid {
                items(SKELETON_COUNT) { GroupItemSkeleton() }
            }

            state.groups.isEmpty() -> Box(modifier = Modifier.fillMaxSize().padding(bottom = LocalBottomBarInset.current)) {
                EmptyScreen(
                    title = stringResource(Res.string.no_shared_expenses_title),
                    description = stringResource(Res.string.no_shared_expenses_desc),
                    image = Res.drawable.illustration_no_results
                )
            }

            else -> GroupGrid {
                items(state.groups, key = { it.id }) { group ->
                    ProjectItem(
                        projectName = group.name,
                        icon = group.icon.toGroupIcon(),
                        onProjectClick = { onIntent(HomeUiIntent.ClickGroup(group.id)) }
                    )
                }
                // The tip is for people who are just starting; with more groups it would only cover the list
                if (state.groups.size <= TIP_MAX_GROUPS) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(Res.string.no_shared_expenses_desc),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

// One column on phones, more as the width allows
@Composable
private fun GroupGrid(
    modifier: Modifier = Modifier,
    content: LazyGridScope.() -> Unit
) {
    val bottomInset = LocalBottomBarInset.current
    LazyVerticalGrid(
        columns = GridCells.Adaptive(GroupCardMinWidth),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, top = 20.dp, end = 20.dp, bottom = 20.dp + bottomInset),
        horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium),
        verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium),
        content = content
    )
}
