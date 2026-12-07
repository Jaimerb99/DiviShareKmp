package com.jrb.divishare.presentation.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavHostController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.jrb.divishare.presentation.screens.auth.forgotpassword.ForgotPasswordScreen
import com.jrb.divishare.presentation.screens.auth.login.LoginScreen
import com.jrb.divishare.presentation.screens.auth.registration.RegistrationScreen
import com.jrb.divishare.presentation.screens.home.HomeScreen
import com.jrb.divishare.presentation.screens.joingroup.JoinGroupScreen
import com.jrb.divishare.presentation.screens.newproject.NewProjectScreen
import com.jrb.divishare.presentation.screens.profile.ProfileScreen
import com.jrb.divishare.presentation.screens.onboarding.OnboardingScreen
import com.jrb.divishare.presentation.screens.splash.SplashScreen
import com.jrb.divishare.data.sync.SyncTrigger
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    sessionViewModel: SessionViewModel = koinViewModel()
) {
    // Changes made offline are sent whenever the app comes back to the front
    val syncTrigger = koinInject<SyncTrigger>()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { syncTrigger.requestSync() }

    LaunchedEffect(sessionViewModel, navController) {
        sessionViewModel.effectFlow.collect { effect ->
            when (effect) {
                SessionUiEffect.SessionEnded -> if (navController.isInsideSignedInArea()) {
                    navController.navigate(Route.Login) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Route.Splash,
        modifier = modifier.fillMaxSize()
    ) {
        composable<Route.Splash> {
            SplashScreen(
                onNavigateToLogin = { navController.navigate(Route.Login) { popUpTo(Route.Splash) { inclusive = true } } },
                onNavigateToHome = { navController.navigate(Route.Home) { popUpTo(Route.Splash) { inclusive = true } } }
            )
        }

        composable<Route.Onboarding> {
            OnboardingScreen(
                onNavigateToLogin = { navController.navigate(Route.Login) { popUpTo(Route.Onboarding) { inclusive = true } } }
            )
        }

        composable<Route.Login> {
            LoginScreen(
                onNavigateToOnboarding = { navController.navigate(Route.Onboarding) },
                onNavigateToHome = { navController.navigate(Route.Home) { popUpTo(navController.graph.id) { inclusive = true } } },
                onNavigateToForgotPassword = { email -> navController.navigate(Route.ForgotPassword(email)) },
                onNavigateToRegister = { navController.navigate(Route.Register) }
            )
        }

        composable<Route.Register> {
            RegistrationScreen(
                onBack = { navController.popBackStack() },
                onNavigateToHome = { navController.navigate(Route.Home) { popUpTo(navController.graph.id) { inclusive = true } } }
            )
        }

        composable<Route.ForgotPassword> { entry ->
            ForgotPasswordScreen(
                initialEmail = entry.toRoute<Route.ForgotPassword>().email,
                onBack = { navController.popBackStack() },
                onNavigateToLogin = { navController.navigate(Route.Login) { popUpTo(Route.Login) { inclusive = true } } }
            )
        }

        composable<Route.Home> {
            HomeScreen(
                onNavigateToNewProject = { navController.navigate(Route.NewProject) },
                onNavigateToProfile = { navController.navigate(Route.Profile) },
                onNavigateToLogin = { navController.navigate(Route.Login) { popUpTo(Route.Home) { inclusive = true }; launchSingleTop = true } },
                onNavigateToChangePassword = { email ->
                    // Login stays underneath, so going back from the recovery leads somewhere
                    navController.navigate(Route.Login) { popUpTo(Route.Home) { inclusive = true }; launchSingleTop = true }
                    navController.navigate(Route.ForgotPassword(email))
                }
            )
        }

        composable<Route.Profile> {
            ProfileScreen(
                onBack = { navController.popBackStack() },
                onNavigateToLogin = { navController.navigate(Route.Login) { popUpTo(Route.Home) { inclusive = true }; launchSingleTop = true } },
                onNavigateToRecoverPassword = { email ->
                    navController.navigate(Route.Login) { popUpTo(Route.Home) { inclusive = true }; launchSingleTop = true }
                    navController.navigate(Route.ForgotPassword(email))
                }
            )
        }

        composable<Route.NewProject> {
            NewProjectScreen(
                onBack = { navController.popBackStack() },
                onNavigateToProject = { _ -> navController.popBackStack(Route.Home, false) },
                onNavigateToJoinGroup = { navController.navigate(Route.JoinGroup) }
            )
        }

        composable<Route.JoinGroup> {
            JoinGroupScreen(
                onBack = { navController.popBackStack() },
                onNavigateToHome = { navController.popBackStack(Route.Home, false) }
            )
        }
    }
}

// The screens that need a session; the rest (splash, onboarding and the sign-in flow) must not be thrown to the login
private fun NavHostController.isInsideSignedInArea(): Boolean {
    val destination = currentDestination ?: return false
    return listOf(Route.Home::class, Route.Profile::class, Route.NewProject::class, Route.JoinGroup::class)
        .any { destination.hasRoute(it) }
}
