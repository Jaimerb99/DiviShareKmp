package com.jrb.divishare.presentation.screens.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.component.TextButtonBox
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.presentation.theme.DiviShareDimens
import divishare.composeapp.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.jetbrains.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel = koinViewModel(),
    onNavigateToLogin: () -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsState()
    val pagerState = rememberPagerState(pageCount = { state.pages.size })
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.sendIntent(OnboardingUiIntent.LoadPages)
        viewModel.effectFlow.collect { effect ->
            if (effect is OnboardingUiEffect.NavigateToLogin) onNavigateToLogin()
        }
    }

    LaunchedEffect(state.currentPage) {
        if (state.pages.isNotEmpty() && pagerState.currentPage != state.currentPage) {
            pagerState.animateScrollToPage(state.currentPage)
        }
    }

    OnboardingContent(
        state = state,
        pagerState = pagerState,
        onNextClick = {
            coroutineScope.launch {
                if (pagerState.currentPage == state.pages.size - 1) {
                    viewModel.sendIntent(OnboardingUiIntent.ClickNext)
                } else {
                    val nextPage = pagerState.currentPage + 1
                    pagerState.animateScrollToPage(nextPage)
                    viewModel.sendIntent(OnboardingUiIntent.ClickNext)
                }
            }
        }
    )
}

@Composable
private fun OnboardingContent(
    state: OnboardingUiState,
    pagerState: PagerState,
    onNextClick: () -> Unit
) {
    Scaffold(
        modifier = Modifier.background(MaterialTheme.colorScheme.background),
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
        if (state.pages.isNotEmpty()) {

            val rawProgress = (pagerState.currentPage + pagerState.currentPageOffsetFraction + 1f) / state.pages.size.toFloat()
            val fillProgress = rawProgress.coerceIn(0f, 1f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Spacer(modifier = Modifier.weight(0.55f))
                    EvolvingSwoopBar(
                        progress = fillProgress,
                        modifier = Modifier.fillMaxWidth().height(60.dp)
                    )
                    Spacer(modifier = Modifier.weight(0.45f))
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { pageIndex ->
                    val page = state.pages[pageIndex]

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.55f),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(page.image),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }

                        Spacer(modifier = Modifier.height(60.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.45f)
                                .padding(horizontal = DiviShareDimens.ScreenPadding)
                                .padding(top = 30.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = page.title,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                ),
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = page.description,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                }
            }
        }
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
private fun OnboardingBottomBar(
    pageCount: Int,
    currentPage: Int,
    onNextClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DiviShareDimens.ScreenPadding)
            .padding(bottom = DiviShareDimens.SpacingExtraLarge, top = DiviShareDimens.SpacingLarge),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pageCount) { index ->
                val isActive = index == currentPage
                Box(
                    modifier = Modifier
                        .width(if (isActive) 24.dp else 10.dp)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            if (isActive) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primaryContainer
                        )
                )
            }
        }

        TextButtonBox(
            modifier = Modifier.width(140.dp).height(DiviShareDimens.ButtonHeight),
            text = if (currentPage == pageCount - 1) stringResource(Res.string.onboarding_get_started) else stringResource(Res.string.onboarding_next),
            onClick = onNextClick
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
private fun OnboardingPreview() {
    DiviShareTheme {
        val pagerState = rememberPagerState(pageCount = { 3 })

        val mockPages = listOf(
            OnboardingPage(
                image = Res.drawable.onboarding1,
                title = "Save money",
                description = "Save time and money by clearly showing how much each person owes"
            ),
            OnboardingPage(
                image = Res.drawable.onboarding2,
                title = "Meet your contacts",
                description = "Easily share expenses with your contacts for any situation"
            ),
            OnboardingPage(
                image = Res.drawable.onboarding3,
                title = "Share your expenses",
                description = "Effortlessly split payments with others"
            )
        )

        OnboardingContent(
            state = OnboardingUiState(
                pages = mockPages,
                currentPage = 0
            ),
            pagerState = pagerState,
            onNextClick = {}
        )
    }
}