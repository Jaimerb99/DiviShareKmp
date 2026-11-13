package com.jrb.divishare.presentation.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.jrb.divishare.presentation.component.BottomBar
import com.jrb.divishare.presentation.component.NavigationSideBar
import com.jrb.divishare.presentation.navigation.ItemBottomNav
import com.jrb.divishare.presentation.navigation.Route
import com.jrb.divishare.presentation.screens.home.tabs.CalculatorScreen
import com.jrb.divishare.presentation.screens.home.tabs.GroupsScreen
import com.jrb.divishare.presentation.screens.home.tabs.SettingsScreen
import com.jrb.divishare.presentation.screens.project.ProjectScreen
import com.jrb.divishare.presentation.component.ToolBar
import com.jrb.divishare.presentation.screens.expense.ExpenseScreen
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = koinViewModel(),
    onNavigateToNewProject: () -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsState()


    val innerNavController = rememberNavController()

    val navBackStackEntry by innerNavController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination?.route

    val isRootScreen = currentDestination?.contains(Route.Home::class.qualifiedName ?: "") == true || currentDestination == null
    val showBackButton = !isRootScreen

    val navItems = listOf(
        ItemBottomNav.Home,
        ItemBottomNav.Calculator,
        ItemBottomNav.Settings
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            topBar = {
                ToolBar(
                    showBackButton = showBackButton,
                    onBackClick = { innerNavController.popBackStack() }, // Volver atrás en el historial
                    onAddNewProject = { onNavigateToNewProject() },
                    onProfileClick = { viewModel.sendIntent(HomeUiIntent.ChangeTab(Route.Settings)) }
                )
            },
            bottomBar = {
                if (!isExpanded) {
                    val currentTabVisual = when {
                        state.currentTab is Route.Calculator -> Route.Calculator
                        state.currentTab is Route.Settings -> Route.Settings
                        else -> Route.Home
                    }

                    BottomBar(
                        list = navItems,
                        currentRoute = currentTabVisual,
                        onNavigate = { route ->
                            viewModel.sendIntent(HomeUiIntent.ChangeTab(route))
                            if (route != Route.Home) {
                                innerNavController.popBackStack(Route.Home, false)
                            }
                        }
                    )
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { paddingValues ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (isExpanded) {
                    NavigationSideBar(
                        items = navItems,
                        currentRoute = state.currentTab,
                        onItemClick = { route -> viewModel.sendIntent(HomeUiIntent.ChangeTab(route)) }
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (state.currentTab) {
                        is Route.Calculator -> CalculatorScreen()
                        is Route.Settings -> SettingsScreen()
                        else -> {
                            NavHost(
                                navController = innerNavController,
                                startDestination = Route.Home,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable<Route.Home> {
                                    LaunchedEffect(Unit) {
                                        viewModel.sendIntent(HomeUiIntent.LoadGroups)
                                    }

                                    GroupsScreen(
                                        state = state,
                                        onIntent = { intent ->
                                            when(intent) {
                                                is HomeUiIntent.ClickGroup -> innerNavController.navigate(Route.ProjectView(intent.groupId))
                                                else -> viewModel.sendIntent(intent)
                                            }
                                        },
                                        isExpanded = isExpanded
                                    )
                                }

                                composable<Route.ProjectView> { backStackEntry ->
                                    val route = backStackEntry.toRoute<Route.ProjectView>()
                                    ProjectScreen(
                                        projectId = route.groupId,
                                        onNavigateToNewExpense = { groupId ->
                                            innerNavController.navigate(Route.ExpenseView(groupId = groupId))
                                        },
                                        onNavigateToExpenseDetail = { expenseId ->
                                            innerNavController.navigate(Route.ExpenseView(groupId = route.groupId, expenseId = expenseId))
                                        }
                                    )
                                }

                                composable<Route.ExpenseView> { backStackEntry ->
                                    val route = backStackEntry.toRoute<Route.ExpenseView>()
                                    ExpenseScreen(
                                        groupId = route.groupId,
                                        expenseId = route.expenseId,
                                        onBack = { innerNavController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}