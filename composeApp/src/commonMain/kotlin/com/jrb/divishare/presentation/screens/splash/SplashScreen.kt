package com.jrb.divishare.presentation.screens.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.theme.DiviShareDimens
import com.jrb.divishare.presentation.theme.DiviShareTheme
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.app_name
import divishare.composeapp.generated.resources.logo
import divishare.composeapp.generated.resources.logo_dark
import divishare.composeapp.generated.resources.logo_header_desc
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SplashScreen(
    viewModel: SplashViewModel = koinViewModel(),
    onNavigateToLogin: () -> Unit,
    onNavigateToHome: () -> Unit
) {
    LaunchedEffect(Unit) {
        viewModel.sendIntent(SplashUiIntent.CheckDestination)
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                is SplashUiEffect.NavigateToLogin -> onNavigateToLogin()
                is SplashUiEffect.NavigateToHome -> onNavigateToHome()
            }
        }
    }

    SplashContent()
}

@Composable
private fun SplashContent() {
    // Light: brand color with the white logo. Dark: the dark surface with the logo in the brand colors of that theme
    val isDark = DiviShareTheme.isDark
    val backgroundColor = if (isDark) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.primary
    val contentColor = if (isDark) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onPrimary
    val logoScale = remember { Animatable(0.5f) }
    val contentAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { contentAlpha.animateTo(targetValue = 1f, animationSpec = tween(durationMillis = 1000)) }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(if (isDark) Res.drawable.logo_dark else Res.drawable.logo),
            contentDescription = stringResource(Res.string.logo_header_desc),
            colorFilter = if (isDark) null else ColorFilter.tint(contentColor),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth(0.5f)
                .widthIn(max = 240.dp)
                .graphicsLayer {
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                    alpha = contentAlpha.value
                }
        )

        Spacer(modifier = Modifier.height(DiviShareDimens.SpacingMedium))

        Text(
            text = stringResource(Res.string.app_name),
            color = contentColor,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.graphicsLayer { alpha = contentAlpha.value }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SplashScreenPreview() {
    DiviShareTheme { SplashContent() }
}