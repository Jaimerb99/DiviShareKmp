package com.jrb.divishare.presentation.navigation

import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.ic_calculator
import divishare.composeapp.generated.resources.ic_home
import divishare.composeapp.generated.resources.ic_settings_gear
import divishare.composeapp.generated.resources.nav_calculator
import divishare.composeapp.generated.resources.nav_home
import divishare.composeapp.generated.resources.nav_settings
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

sealed class ItemBottomNav(
    val route: Route,
    val icon: DrawableResource,
    val title: StringResource
) {
    data object Home : ItemBottomNav(
        route = Route.Home,
        icon = Res.drawable.ic_home,
        title = Res.string.nav_home
    )

    data object Calculator : ItemBottomNav(
        route = Route.Calculator,
        icon = Res.drawable.ic_calculator,
        title = Res.string.nav_calculator
    )

    data object Settings : ItemBottomNav(
        route = Route.Settings,
        icon = Res.drawable.ic_settings_gear,
        title = Res.string.nav_settings
    )
}