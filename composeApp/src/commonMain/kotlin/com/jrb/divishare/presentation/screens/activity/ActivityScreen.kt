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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrb.divishare.presentation.component.EmptyScreen
import com.jrb.divishare.presentation.component.FeedbackSnackbarHost
import com.jrb.divishare.presentation.component.FeedbackType
import com.jrb.divishare.presentation.component.LocalBottomBarInset
import com.jrb.divishare.presentation.component.showFeedback
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.utils.atThisTime
import com.jrb.divishare.utils.dayOf
import com.jrb.divishare.utils.formatMillisDateOnly
import com.jrb.divishare.utils.nowMillis
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.activity_empty
import divishare.composeapp.generated.resources.activity_load_more
import divishare.composeapp.generated.resources.day_today
import divishare.composeapp.generated.resources.day_yesterday
import divishare.composeapp.generated.resources.illustration_nobody_home
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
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
            state.entries.isEmpty() -> EmptyScreen(
                title = stringResource(Res.string.activity_empty),
                image = Res.drawable.illustration_nobody_home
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
                state.entries.groupBy { dayOf(it.createdAt) }.forEach { (day, entries) ->
                    item(key = day.toString()) { DayHeader(day) }
                    items(entries, key = { it.id }) { entry ->
                        ActivityRow(entry, creatorId = state.creatorId, members = state.members, settlements = state.settlements, currency = state.currency)
                    }
                }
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

@Composable
private fun DayHeader(day: LocalDate) {
    val today = dayOf(nowMillis())
    Text(
        text = when (day) {
            today -> stringResource(Res.string.day_today)
            today.minus(DatePeriod(days = 1)) -> stringResource(Res.string.day_yesterday)
            else -> formatMillisDateOnly(atThisTime(day), withYear = false)
        },
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
}
