package com.jrb.divishare.presentation.screens.activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrb.divishare.presentation.component.FeedbackSnackbarHost
import com.jrb.divishare.presentation.component.FeedbackType
import com.jrb.divishare.presentation.component.LocalBottomBarInset
import com.jrb.divishare.presentation.component.showFeedback
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.activity_empty
import divishare.composeapp.generated.resources.activity_load_more
import divishare.composeapp.generated.resources.activity_open
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val ContentMaxWidth = DiviShareDimens.FormMaxWidth * 2

@Composable
fun ActivityScreen(
    groupId: String,
    viewModel: ActivityViewModel = koinViewModel()
) {
    val state by viewModel.stateStateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(groupId) { viewModel.sendIntent(ActivityUiIntent.LoadActivity(groupId)) }

    LaunchedEffect(Unit) {
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                // showFeedback suspends until dismissed, so it must not block the collector
                is ActivityUiEffect.ShowError -> launch { snackbarHostState.showFeedback(effect.message, FeedbackType.ERROR) }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        when {
            state.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            state.entries.isEmpty() -> Text(
                text = stringResource(Res.string.activity_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center)
            )
            else -> LazyColumn(
                modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxSize(),
                contentPadding = PaddingValues(
                    start = DiviShareDimens.ScreenPadding,
                    top = DiviShareDimens.ScreenPadding,
                    end = DiviShareDimens.ScreenPadding,
                    bottom = DiviShareDimens.ScreenPadding + LocalBottomBarInset.current
                ),
                verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
            ) {
                item {
                    Text(
                        text = stringResource(Res.string.activity_open),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(state.entries, key = { it.id }) { entry -> ActivityRow(entry, creatorId = state.creatorId, members = state.members, settlements = state.settlements) }
                if (state.hasMore) {
                    item {
                        TextButton(
                            onClick = { viewModel.sendIntent(ActivityUiIntent.LoadMore) },
                            enabled = !state.isLoadingMore,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(Res.string.activity_load_more)) }
                    }
                }
            }
        }
        FeedbackSnackbarHost(snackbarHostState)
    }
}
