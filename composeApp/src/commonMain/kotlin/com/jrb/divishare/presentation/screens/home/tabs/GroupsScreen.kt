package com.jrb.divishare.presentation.screens.home.tabs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jrb.divishare.presentation.screens.home.HomeUiIntent
import com.jrb.divishare.presentation.screens.home.HomeUiState
import com.jrb.divishare.presentation.component.EmptyScreen
import com.jrb.divishare.presentation.component.ProjectItem
import divishare.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun GroupsScreen(
    state: HomeUiState,
    onIntent: (HomeUiIntent) -> Unit,
    isExpanded: Boolean
) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.weight(1f)) {
            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (state.groups.isEmpty()) {
                EmptyScreen(
                    title = stringResource(Res.string.no_shared_expenses_title),
                    description = stringResource(Res.string.no_shared_expenses_desc),
                    image = Res.drawable.no_results_ilustration
                )
            } else {
                if (isExpanded) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(state.groups) { group ->
                            ProjectItem(
                                projectName = group.name,
                                icon = group.icon,
                                onProjectClick = { onIntent(HomeUiIntent.ClickGroup(group.id)) }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(state.groups) { group ->
                            ProjectItem(
                                projectName = group.name,
                                icon = group.icon,
                                onProjectClick = { onIntent(HomeUiIntent.ClickGroup(group.id)) }
                            )
                        }
                    }
                }
            }
        }

        if (state.groups.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.no_shared_expenses_desc),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp, vertical = 20.dp),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
        }
    }
}