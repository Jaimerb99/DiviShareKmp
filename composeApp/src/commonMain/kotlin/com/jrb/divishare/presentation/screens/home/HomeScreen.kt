package com.jrb.divishare.presentation.screens.home

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.platform.AppLink
import com.jrb.divishare.platform.AppLinks
import com.jrb.divishare.platform.PlatformBackHandler
import com.jrb.divishare.platform.isBrowser
import com.jrb.divishare.platform.sideSafeArea
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.presentation.component.BottomBar
import com.jrb.divishare.presentation.component.FeedbackSnackbarHost
import com.jrb.divishare.presentation.component.FeedbackType
import com.jrb.divishare.presentation.component.LocalBottomBarInset
import com.jrb.divishare.presentation.component.LocalRootImeHeight
import com.jrb.divishare.presentation.component.MovableSyncIndicator
import com.jrb.divishare.presentation.component.NavigationSideBar
import com.jrb.divishare.presentation.component.SyncFailedDialog
import com.jrb.divishare.presentation.component.ToolBar
import com.jrb.divishare.presentation.component.isOnItsSide
import com.jrb.divishare.presentation.component.showFeedback
import com.jrb.divishare.presentation.navigation.ItemBottomNav
import com.jrb.divishare.presentation.navigation.Route
import com.jrb.divishare.presentation.navigation.goBack
import com.jrb.divishare.presentation.screens.activity.ActivityScreen
import com.jrb.divishare.presentation.screens.calculator.CalculatorScreen
import com.jrb.divishare.presentation.screens.expense.ExpenseScreen
import com.jrb.divishare.presentation.screens.home.tabs.GroupsScreen
import com.jrb.divishare.presentation.screens.joingroup.JoinGroupSheet
import com.jrb.divishare.presentation.screens.profile.ProfileScreen
import com.jrb.divishare.presentation.screens.project.ProjectScreen
import com.jrb.divishare.presentation.screens.settings.SettingsScreen
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.activity_open
import divishare.composeapp.generated.resources.calculator_title
import divishare.composeapp.generated.resources.edit_expense_title
import divishare.composeapp.generated.resources.new_expense_title
import divishare.composeapp.generated.resources.press_back_again_to_exit
import divishare.composeapp.generated.resources.settings_title
import divishare.composeapp.generated.resources.sync_pending
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val ExpandedMinWidth = 840.dp
private val GroupListPaneWidth = 380.dp
private const val GROUP_LIST_MAX_FRACTION = 0.45f
private val NavItems = listOf(ItemBottomNav.Home, ItemBottomNav.Calculator, ItemBottomNav.Settings)

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = koinViewModel(),
    onNavigateToNewProject: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onNavigateToChangePassword: (email: String) -> Unit
) {
    val state by viewModel.stateStateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val innerNavController = rememberNavController()
    val onIntent = viewModel::sendIntent
    // Known by the effect collector, which lives outside the layout that measures the width
    val isExpandedState = remember { mutableStateOf(false) }
    // The inner navigation only exists while the groups tab is shown, so anything meant for it waits there
    val isOnGroupsTabState = remember { mutableStateOf(true) }
    var profilePending by remember { mutableStateOf(false) }
    val isProfileOpenState = remember { mutableStateOf(false) }

    val backStackEntry by innerNavController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val isRootScreen = destination?.hasRoute<Route.Home>() ?: true
    val isWriting = destination?.hasRoute<Route.ExpenseView>() == true
    val isDeepScreen = destination?.hasRoute<Route.ExpenseView>() == true ||
            destination?.hasRoute<Route.ActivityView>() == true

    SideEffect { isProfileOpenState.value = destination?.hasRoute<Route.Profile>() == true }

    var showSyncFailed by remember { mutableStateOf(false) }
    if (showSyncFailed && state.syncStatus.failed > 0) {
        SyncFailedDialog(
            failed = state.syncStatus.failed,
            onRetry = {
                showSyncFailed = false
                onIntent(HomeUiIntent.RetrySync)
            },
            onDiscard = {
                showSyncFailed = false
                onIntent(HomeUiIntent.DiscardFailedSync)
            },
            onDismiss = { showSyncFailed = false }
        )
    }

    // What a link or a notification asks for, now that there is somebody signed in
    val link by AppLinks.pending.collectAsState()
    var joinCode by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(link) {
        val asked = link ?: return@LaunchedEffect
        AppLinks.done(asked)
        when (asked) {
            is AppLink.Join -> joinCode = asked.code
            is AppLink.OpenGroup -> {
                onIntent(HomeUiIntent.ChangeTab(Route.Home))
                onIntent(HomeUiIntent.ClickGroup(asked.groupId))
            }
        }
    }
    // With the code of a link or, asked for from the list, without any yet
    var isJoining by remember { mutableStateOf(false) }
    if (joinCode != null || isJoining) {
        val close = {
            joinCode = null
            isJoining = false
        }
        JoinGroupSheet(
            initialCode = joinCode,
            onDismiss = close,
            onJoined = { groupId ->
                close()
                onIntent(HomeUiIntent.ClickGroup(groupId))
            }
        )
    }

    // Back on the root screen only exits on a second press shortly after the first
    var exitArmed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    if (isBrowser) PlatformBackHandler(enabled = !isRootScreen) { innerNavController.goBack() }
    PlatformBackHandler(enabled = isRootScreen && !exitArmed) {
        exitArmed = true
        scope.launch {
            snackbarHostState.showFeedback(UiText.Resource(Res.string.press_back_again_to_exit), FeedbackType.INFO)
        }
    }
    LaunchedEffect(exitArmed) {
        if (exitArmed) {
            delay(BACK_EXIT_WINDOW_MS)
            exitArmed = false
            snackbarHostState.currentSnackbarData?.dismiss()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effectFlow.collect { effect ->
            when (effect) {
                // Only one group is open at a time: choosing another replaces the previous one
                is HomeUiEffect.NavigateToProject -> innerNavController.navigate(Route.ProjectView(effect.groupId)) {
                    popUpTo<Route.Home>()
                }
                is HomeUiEffect.NavigateToNewProject -> onNavigateToNewProject()
                // Wide screens open the profile next to the groups; narrow ones give it the whole screen
                is HomeUiEffect.NavigateToProfile -> when {
                    !isExpandedState.value -> onNavigateToProfile()
                    // Pressing the profile again while it is open hides it
                    isProfileOpenState.value -> innerNavController.goBack()
                    isOnGroupsTabState.value -> innerNavController.navigate(Route.Profile) { popUpTo<Route.Home>() }
                    else -> {
                        profilePending = true
                        onIntent(HomeUiIntent.ChangeTab(Route.Home))
                    }
                }
                is HomeUiEffect.NavigateToLogin -> onNavigateToLogin()
                // showFeedback suspends until dismissed, so it must not block the collector
                is HomeUiEffect.ShowError -> launch {
                    snackbarHostState.showFeedback(effect.message, FeedbackType.ERROR)
                }
            }
        }
    }

    // Surface provides the content color, so texts without an explicit color follow the theme (dark mode)
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().sideSafeArea()) {
            val isExpanded = maxWidth >= ExpandedMinWidth
            val useRail = maxWidth >= 600.dp || isOnItsSide(maxWidth, maxHeight)
            SideEffect { isExpandedState.value = isExpanded }
            val isOnGroupsTab = state.currentTab == Route.Home
            SideEffect { isOnGroupsTabState.value = isOnGroupsTab }

            // The profile requested from another tab opens once the groups tab, which hosts it, is on screen
            LaunchedEffect(profilePending, isOnGroupsTab) {
                if (profilePending && isOnGroupsTab) {
                    profilePending = false
                    innerNavController.navigate(Route.Profile) { popUpTo<Route.Home>() }
                }
            }

            val changeTab: (Route) -> Unit = { route ->
                // Leaving the groups tab resets it to the list; the other tabs have no inner navigation to reset
                if (isOnGroupsTab) innerNavController.popBackStack(Route.Home, false)
                onIntent(HomeUiIntent.ChangeTab(route))
            }

            val toolbar: @Composable () -> Unit = {
                ToolBar(
                    // With the list always visible, only the screens opened from a group need a way back
                    showBackButton = isOnGroupsTab && (if (isExpanded) isDeepScreen else !isRootScreen),
                    onBackClick = { innerNavController.goBack() },
                    onProfileClick = { onIntent(HomeUiIntent.ClickProfile) },
                    profile = state.profile,
                    ownAvatar = state.ownAvatar,
                    title = when (state.currentTab) {
                        Route.Calculator -> stringResource(Res.string.calculator_title)
                        Route.Settings -> stringResource(Res.string.settings_title)
                        else -> titleOf(backStackEntry, state.groups)
                    },
                    screen = backStackEntry?.id
                )
            }
            val onMessage: (UiText, FeedbackType) -> Unit = { text, type -> scope.launch { snackbarHostState.showFeedback(text, type) } }
            val content: @Composable () -> Unit = {
                Box(modifier = Modifier.fillMaxSize()) {
                    HomeTabContent(
                        state = state,
                        isExpanded = isExpanded,
                        isRootScreen = isRootScreen,
                        navController = innerNavController,
                        onNavigateToLogin = onNavigateToLogin,
                        onNavigateToChangePassword = onNavigateToChangePassword,
                        onIntent = onIntent,
                        onMessage = onMessage,
                        onJoin = { isJoining = true }
                    )
                    if (state.showSyncIndicator) {
                        MovableSyncIndicator(
                            status = state.syncStatus,
                            onPendingClick = {
                                scope.launch {
                                    val message = getPluralString(Res.plurals.sync_pending, state.syncStatus.pending, state.syncStatus.pending)
                                    snackbarHostState.showFeedback(UiText.Dynamic(message), FeedbackType.INFO)
                                }
                            },
                            onFailedClick = { showSyncFailed = true },
                            bottomInset = LocalBottomBarInset.current
                        )
                    }
                }
            }

            if (useRail) {
                // The navigation bar goes from the top to the bottom edge; the toolbar only spans the content
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationSideBar(items = NavItems, currentRoute = state.currentTab, onItemClick = changeTab)
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Box(modifier = Modifier.statusBarsPadding()) { toolbar() }
                        Box(modifier = Modifier.weight(1f)) { content() }
                    }
                }
                FeedbackSnackbarHost(snackbarHostState)
            } else {
                Scaffold(
                    modifier = Modifier.statusBarsPadding(),
                    topBar = toolbar,
                    // A form takes the whole screen, and with the keyboard there is no room to spare
                    bottomBar = { if (!isOnGroupsTab || !isWriting) if (LocalRootImeHeight.current == 0.dp) BottomBar(list = NavItems, currentRoute = state.currentTab, onNavigate = changeTab) },
                    containerColor = MaterialTheme.colorScheme.background
                ) { paddingValues ->
                    // The content goes down to the bottom edge, behind the floating bar, so it shows up to the bar's rounded corners
                    Box(modifier = Modifier.fillMaxSize().padding(top = paddingValues.calculateTopPadding())) {
                        // The messages go above the floating bar, so they need to know how tall it is as well
                        CompositionLocalProvider(LocalBottomBarInset provides paddingValues.calculateBottomPadding()) {
                            content()
                            FeedbackSnackbarHost(snackbarHostState)
                        }
                    }
                }
            }
        }
    }
}

private fun NavBackStackEntry.openGroupId(): String? = when {
    destination.hasRoute<Route.ProjectView>() -> toRoute<Route.ProjectView>().groupId
    destination.hasRoute<Route.ExpenseView>() -> toRoute<Route.ExpenseView>().groupId
    destination.hasRoute<Route.ActivityView>() -> toRoute<Route.ActivityView>().groupId
    else -> null
}

@Composable
private fun titleOf(entry: NavBackStackEntry?, groups: List<Group>): String? {
    val destination = entry?.destination ?: return null
    return when {
        destination.hasRoute<Route.ProjectView>() -> entry.toRoute<Route.ProjectView>().groupId.let { id -> groups.firstOrNull { it.id == id }?.name }
        destination.hasRoute<Route.ExpenseView>() ->
            stringResource(if (entry.toRoute<Route.ExpenseView>().expenseId == null) Res.string.new_expense_title else Res.string.edit_expense_title)
        destination.hasRoute<Route.ActivityView>() -> stringResource(Res.string.activity_open)
        else -> null
    }
}

@Composable
private fun HomeTabContent(
    state: HomeUiState,
    isExpanded: Boolean,
    isRootScreen: Boolean,
    navController: NavHostController,
    onNavigateToLogin: () -> Unit,
    onNavigateToChangePassword: (email: String) -> Unit,
    onIntent: (HomeUiIntent) -> Unit,
    onMessage: (UiText, FeedbackType) -> Unit,
    onJoin: () -> Unit
) {
    when (state.currentTab) {
        is Route.Calculator -> CalculatorScreen()
        is Route.Settings -> SettingsScreen(
            onNavigateToChangePassword = onNavigateToChangePassword,
            onNavigateToLogin = onNavigateToLogin
        )
        else -> BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            // The list never takes so much that the detail gets squeezed
            val listWidth = (maxWidth * GROUP_LIST_MAX_FRACTION).coerceAtMost(GroupListPaneWidth)
            Row(modifier = Modifier.fillMaxSize()) {
                // With a group open on a wide screen the list moves to the left; otherwise the list takes the whole width
                if (isExpanded && !isRootScreen) {
                    Box(modifier = Modifier.width(listWidth).fillMaxHeight()) {
                        val entry by navController.currentBackStackEntryAsState()
                        GroupsScreen(state = state, onIntent = onIntent, onMessage = onMessage, onJoin = onJoin, openGroupId = entry?.openGroupId().orEmpty())
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    HomeNavHost(
                        navController = navController,
                        isExpanded = isExpanded,
                        state = state,
                        onNavigateToLogin = onNavigateToLogin,
                        onNavigateToChangePassword = onNavigateToChangePassword,
                        onIntent = onIntent,
                        onMessage = onMessage,
                        onJoin = onJoin
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeNavHost(
    navController: NavHostController,
    isExpanded: Boolean,
    state: HomeUiState,
    onNavigateToLogin: () -> Unit,
    onNavigateToChangePassword: (email: String) -> Unit,
    onIntent: (HomeUiIntent) -> Unit,
    onMessage: (UiText, FeedbackType) -> Unit,
    onJoin: () -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = Route.Home,
        modifier = Modifier.fillMaxSize(),
        // Next to the list, a crossfade makes the panes look like they are laid out again; they swap at once instead
        enterTransition = { if (isExpanded) EnterTransition.None else fadeIn() },
        exitTransition = { if (isExpanded) ExitTransition.None else fadeOut() },
        popEnterTransition = { if (isExpanded) EnterTransition.None else fadeIn() },
        popExitTransition = { if (isExpanded) ExitTransition.None else fadeOut() }
    ) {
        composable<Route.Home> {
            // Brings the cache up to date every time the list is shown again
            LaunchedEffect(Unit) { onIntent(HomeUiIntent.LoadGroups) }
            GroupsScreen(state = state, onIntent = onIntent, onMessage = onMessage, onJoin = onJoin)
        }

        composable<Route.ProjectView> { entry ->
            val route = entry.toRoute<Route.ProjectView>()
            ProjectScreen(
                projectId = route.groupId,
                onNavigateToNewExpense = { groupId -> navController.navigate(Route.ExpenseView(groupId = groupId)) { launchSingleTop = true } },
                onNavigateToExpenseDetail = { expenseId ->
                    navController.navigate(Route.ExpenseView(groupId = route.groupId, expenseId = expenseId)) { launchSingleTop = true }
                },
                onNavigateToActivity = { groupId -> navController.navigate(Route.ActivityView(groupId)) { launchSingleTop = true } },
                onNavigateBack = { navController.goBack(entry) }
            )
        }

        composable<Route.Profile> { entry ->
            ProfileScreen(
                // The way back is the home toolbar's, so the screen does not draw a second arrow
                showBackButton = false,
                onBack = { navController.goBack(entry) },
                onNavigateToLogin = onNavigateToLogin,
                onNavigateToRecoverPassword = onNavigateToChangePassword
            )
        }

        composable<Route.ActivityView> { entry ->
            ActivityScreen(groupId = entry.toRoute<Route.ActivityView>().groupId)
        }

        composable<Route.ExpenseView> { entry ->
            val route = entry.toRoute<Route.ExpenseView>()
            ExpenseScreen(
                groupId = route.groupId,
                expenseId = route.expenseId,
                onBack = { navController.goBack(entry) }
            )
        }
    }
}

private const val BACK_EXIT_WINDOW_MS = 2000L
