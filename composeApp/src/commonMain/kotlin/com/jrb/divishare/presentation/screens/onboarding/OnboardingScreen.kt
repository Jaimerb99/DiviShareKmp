package com.jrb.divishare.presentation.screens.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jrb.divishare.presentation.component.AdaptiveLayout
import com.jrb.divishare.presentation.component.TextButtonBox
import com.jrb.divishare.presentation.component.WindowWidthClass
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.onboarding1
import divishare.composeapp.generated.resources.onboarding2
import divishare.composeapp.generated.resources.onboarding3
import divishare.composeapp.generated.resources.onboarding_desc_1
import divishare.composeapp.generated.resources.onboarding_desc_2
import divishare.composeapp.generated.resources.onboarding_desc_3
import divishare.composeapp.generated.resources.onboarding_get_started
import divishare.composeapp.generated.resources.onboarding_next
import divishare.composeapp.generated.resources.onboarding_title_1
import divishare.composeapp.generated.resources.onboarding_title_2
import divishare.composeapp.generated.resources.onboarding_title_3
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val SwoopHeight = 60.dp

// Centers the bar at 55% of the free height, matching the 0.55 / 0.45 split of the pages
private val SwoopAlignment = BiasAlignment(horizontalBias = 0f, verticalBias = 0.1f)

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel = koinViewModel(),
    onNavigateToLogin: () -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(pageCount = { state.pages.size })

    LaunchedEffect(Unit) {
        viewModel.sendIntent(OnboardingUiIntent.LoadPages)
        viewModel.effectFlow.collect { effect ->
            if (effect is OnboardingUiEffect.NavigateToLogin) onNavigateToLogin()
        }
    }

    // Swipes update the ViewModel; the ViewModel drives programmatic scrolls
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { viewModel.sendIntent(OnboardingUiIntent.PageChanged(it)) }
    }

    LaunchedEffect(state.currentPage) {
        if (state.pages.isNotEmpty() && pagerState.currentPage != state.currentPage) {
            pagerState.animateScrollToPage(state.currentPage)
        }
    }

    OnboardingContent(
        state = state,
        pagerState = pagerState,
        onNextClick = { viewModel.sendIntent(OnboardingUiIntent.ClickNext) }
    )
}

@Composable
private fun OnboardingContent(
    state: OnboardingUiState,
    pagerState: PagerState,
    onNextClick: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (state.pages.isNotEmpty()) {
                OnboardingBottomBar(
                    pageCount = state.pages.size,
                    currentPage = pagerState.currentPage,
                    onNextClick = onNextClick
                )
            }
        }
    ) { paddingValues ->
        if (state.pages.isEmpty()) return@Scaffold

        val progress = ((pagerState.currentPage + pagerState.currentPageOffsetFraction + 1f) / state.pages.size)
            .coerceIn(0f, 1f)

        AdaptiveLayout(Modifier.fillMaxSize().padding(paddingValues)) { widthClass ->
            val isExpanded = widthClass == WindowWidthClass.Expanded

            if (isExpanded) {
                Column(modifier = Modifier.fillMaxSize()) {
                    OnboardingPager(state, pagerState, isExpanded = true, modifier = Modifier.weight(1f))
                    EvolvingSwoopBar(progress = progress, modifier = Modifier.fillMaxWidth().height(SwoopHeight))
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    EvolvingSwoopBar(
                        progress = progress,
                        modifier = Modifier
                            .align(SwoopAlignment)
                            .fillMaxWidth()
                            .height(SwoopHeight)
                    )
                    OnboardingPager(state, pagerState, isExpanded = false, modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun OnboardingPager(
    state: OnboardingUiState,
    pagerState: PagerState,
    isExpanded: Boolean,
    modifier: Modifier = Modifier
) {
    HorizontalPager(state = pagerState, modifier = modifier) { pageIndex ->
        val page = state.pages[pageIndex]

        if (isExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = DiviShareDimens.SpacingExtraLarge),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingExtraLarge)
            ) {
                OnboardingPageImage(page, Modifier.weight(1f).fillMaxHeight())
                OnboardingPageText(page, Modifier.weight(1f))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OnboardingPageImage(page, Modifier.fillMaxWidth().weight(0.55f))
                Spacer(modifier = Modifier.height(SwoopHeight))
                OnboardingPageText(
                    page = page,
                    modifier = Modifier
                        .weight(0.45f)
                        .widthIn(max = DiviShareDimens.FormMaxWidth)
                        .fillMaxWidth()
                        .padding(horizontal = DiviShareDimens.ScreenPadding)
                        .padding(top = DiviShareDimens.SpacingLarge)
                )
            }
        }
    }
}

@Composable
private fun OnboardingPageImage(page: OnboardingPage, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(page.image),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
private fun OnboardingPageText(page: OnboardingPage, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingMedium)
    ) {
        Text(
            text = stringResource(page.title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(page.description),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = DiviShareDimens.SpacingSmall)
        )
    }
}

@Composable
fun EvolvingSwoopBar(progress: Float, modifier: Modifier = Modifier) {
    val trackColor = MaterialTheme.colorScheme.primaryContainer
    val fillColor = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier) {
        val swoopWidth = 80.dp.toPx()
        val barThickness = size.height * 0.35f

        val topFlatY = size.height - barThickness
        val bottomFlatY = size.height

        val customShapePath = Path().apply {
            moveTo(0f, 0f)
            quadraticTo(0f, topFlatY, swoopWidth, topFlatY)
            lineTo(size.width, topFlatY)
            lineTo(size.width, bottomFlatY)
            lineTo(swoopWidth, bottomFlatY)
            quadraticTo(0f, bottomFlatY, 0f, size.height * 0.5f)
            close()
        }

        drawPath(path = customShapePath, color = trackColor)

        clipRect(right = size.width * progress) {
            drawPath(path = customShapePath, color = fillColor)
        }
    }
}

@Composable
private fun PageIndicator(pageCount: Int, currentPage: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(DiviShareDimens.SpacingSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val isActive = index == currentPage
            Box(
                modifier = Modifier
                    .width(if (isActive) 24.dp else 10.dp)
                    .height(10.dp)
                    .background(
                        color = if (isActive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape
                    )
            )
        }
    }
}

@Composable
private fun OnboardingBottomBar(
    pageCount: Int,
    currentPage: Int,
    onNextClick: () -> Unit
) {
    val isLastPage = currentPage == pageCount - 1

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DiviShareDimens.ScreenPadding)
            .padding(top = DiviShareDimens.SpacingLarge, bottom = DiviShareDimens.SpacingExtraLarge),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PageIndicator(pageCount = pageCount, currentPage = currentPage)

        TextButtonBox(
            modifier = Modifier.width(140.dp),
            text = stringResource(
                if (isLastPage) Res.string.onboarding_get_started else Res.string.onboarding_next
            ),
            onClick = onNextClick
        )
    }
}

private val PreviewPages = listOf(
    OnboardingPage(Res.string.onboarding_title_1, Res.string.onboarding_desc_1, Res.drawable.onboarding1),
    OnboardingPage(Res.string.onboarding_title_2, Res.string.onboarding_desc_2, Res.drawable.onboarding2),
    OnboardingPage(Res.string.onboarding_title_3, Res.string.onboarding_desc_3, Res.drawable.onboarding3)
)

@Composable
private fun OnboardingPreviewContent(darkTheme: Boolean = false) {
    DiviShareTheme(darkTheme = darkTheme) {
        OnboardingContent(
            state = OnboardingUiState(pages = PreviewPages, currentPage = 0),
            pagerState = rememberPagerState(pageCount = { PreviewPages.size }),
            onNextClick = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 740, name = "Compact")
@Composable
private fun OnboardingCompactPreview() = OnboardingPreviewContent()

@Preview(showBackground = true, widthDp = 900, heightDp = 520, name = "Expanded")
@Composable
private fun OnboardingExpandedPreview() = OnboardingPreviewContent()

@Preview(showBackground = true, widthDp = 360, heightDp = 740, name = "Compact dark")
@Composable
private fun OnboardingDarkPreview() = OnboardingPreviewContent(darkTheme = true)