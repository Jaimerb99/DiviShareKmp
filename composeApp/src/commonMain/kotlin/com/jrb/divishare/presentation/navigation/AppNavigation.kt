package com.jrb.divishare.presentation.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.jrb.divishare.presentation.screens.auth.forgotpassword.ForgotPasswordScreen
import com.jrb.divishare.presentation.screens.auth.login.LoginScreen
import com.jrb.divishare.presentation.screens.onboarding.OnboardingScreen
import com.jrb.divishare.presentation.screens.auth.registration.RegistrationScreen
import com.jrb.divishare.presentation.screens.home.HomeScreen
import com.jrb.divishare.presentation.screens.newproject.NewProjectScreen
import com.jrb.divishare.presentation.screens.project.ProjectScreen
import com.jrb.divishare.presentation.screens.splash.SplashScreen

@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Route.Splash,
        modifier = modifier.fillMaxSize()
    ) {

        // --- 1. SPLASH & ONBOARDING ---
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

        // --- 2. AUTH ---
        composable<Route.Login> {
            LoginScreen(
                onNavigateToOnboarding = { navController.navigate(Route.Onboarding) },
                onNavigateToHome = { navController.navigate(Route.Home) { popUpTo(Route.Login) { inclusive = true } } },
                onNavigateToForgotPassword = { navController.navigate(Route.ForgotPassword) },
                onNavigateToRegister = { navController.navigate(Route.Register) },
            )
        }

        composable<Route.Register> {
            RegistrationScreen(
                onBack = { navController.popBackStack() },
                onNavigateToHome = { navController.navigate(Route.Home) { popUpTo(Route.Login) { inclusive = true } } }
            )
        }

        composable<Route.ForgotPassword> {
            ForgotPasswordScreen(
                onBack = { navController.popBackStack() },
                onNavigateToLogin = { navController.navigate(Route.Login) { popUpTo(Route.Login) { inclusive = true } } }
            )
        }

        composable<Route.Home> {
            HomeScreen(
                onNavigateToNewProject = { navController.navigate(Route.NewProject) }
            )
        }

        composable<Route.NewProject> {
            NewProjectScreen(
                onBack = { navController.popBackStack() },
                onNavigateToProject = { groupId ->
                    navController.popBackStack(Route.Home, false)
                }
            )
        }

        // --- 4. PROYECTOS / GASTOS ---
        composable<Route.ProjectView> { backStackEntry ->
            val route = backStackEntry.toRoute<Route.ProjectView>()
            // --- CONECTAMOS LA PANTALLA AQUÍ ---
            ProjectScreen(
                projectId = route.groupId,
                //onBack = { navController.popBackStack() },
                onNavigateToNewExpense = { groupId ->
                    navController.navigate(Route.NewExpense(groupId = groupId))
                },
                onNavigateToExpenseDetail = { expenseId ->
                    // De momento no hace nada o puedes enviarlo a otra ruta
                }
            )
        }
    }
}

@Composable
private fun DummyScreen(title: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = title)
        Button(onClick = onClick) { Text("Siguiente") }
    }
}