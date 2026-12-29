package com.jrb.divishare.presentation.navigation

import androidx.compose.runtime.getValue
import androidx.navigation.compose.currentBackStackEntryAsState
import com.jrb.divishare.platform.AppLinks
import com.jrb.divishare.platform.isBrowser
import com.jrb.divishare.platform.PlatformBackHandler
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

    // The back button of a browser is not a gesture of the system: it has to be told where to go
    if (isBrowser) {
        val entry by navController.currentBackStackEntryAsState()
        PlatformBackHandler(enabled = entry != null && navController.previousBackStackEntry != null) { navController.goBack() }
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
                onNavigateToOnboarding = { navController.navigate(Route.Onboarding) { launchSingleTop = true } },
                onNavigateToHome = { navController.navigate(Route.Home) { popUpTo(navController.graph.id) { inclusive = true } } },
                onNavigateToForgotPassword = { email -> navController.navigate(Route.ForgotPassword(email)) { launchSingleTop = true } },
                onNavigateToRegister = { navController.navigate(Route.Register) { launchSingleTop = true } }
            )
        }

        composable<Route.Register> { entry ->
            RegistrationScreen(
                onBack = { navController.goBack(entry) },
                onNavigateToHome = { navController.navigate(Route.Home) { popUpTo(navController.graph.id) { inclusive = true } } }
            )
        }

        composable<Route.ForgotPassword> { entry ->
            ForgotPasswordScreen(
                initialEmail = entry.toRoute<Route.ForgotPassword>().email,
                onBack = { navController.goBack(entry) },
                onNavigateToLogin = { navController.navigate(Route.Login) { popUpTo(Route.Login) { inclusive = true } } }
            )
        }

        composable<Route.Home> {
            HomeScreen(
                onNavigateToNewProject = { navController.navigate(Route.NewProject) { launchSingleTop = true } },
                onNavigateToProfile = { navController.navigate(Route.Profile) { launchSingleTop = true } },
                onNavigateToLogin = { navController.navigate(Route.Login) { popUpTo(Route.Home) { inclusive = true }; launchSingleTop = true } },
                onNavigateToChangePassword = { email ->
                    // Login stays underneath, so going back from the recovery leads somewhere
                    navController.navigate(Route.Login) { popUpTo(Route.Home) { inclusive = true }; launchSingleTop = true }
                    navController.navigate(Route.ForgotPassword(email))
                }
            )
        }

        composable<Route.Profile> { entry ->
            ProfileScreen(
                onBack = { navController.goBack(entry) },
                onNavigateToLogin = { navController.navigate(Route.Login) { popUpTo(Route.Home) { inclusive = true }; launchSingleTop = true } },
                onNavigateToRecoverPassword = { email ->
                    navController.navigate(Route.Login) { popUpTo(Route.Home) { inclusive = true }; launchSingleTop = true }
                    navController.navigate(Route.ForgotPassword(email))
                }
            )
        }

        composable<Route.NewProject> { entry ->
            NewProjectScreen(
                onBack = { navController.goBack(entry) },
                // The home screen opens it: that is where the first expense is added and the rest are invited
                onNavigateToProject = { groupId ->
                    AppLinks.openGroup(groupId)
                    navController.popBackStack(Route.Home, false)
                }
            )
        }

    }
}

// The screens that need a session; the rest (splash, onboarding and the sign-in flow) must not be thrown to the login
private fun NavHostController.isInsideSignedInArea(): Boolean {
    val destination = currentDestination ?: return false
    return listOf(Route.Home::class, Route.Profile::class, Route.NewProject::class)
        .any { destination.hasRoute(it) }
}
