package com.jrb.divishare.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jrb.divishare.presentation.navigation.ItemBottomNav
import com.jrb.divishare.presentation.navigation.Route
import com.jrb.divishare.presentation.theme.DiviShareDimens
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
private fun NavItemIcon(item: ItemBottomNav) {
    Icon(painter = painterResource(item.icon), contentDescription = stringResource(item.title))
}

@Composable
fun BottomBar(
    list: List<ItemBottomNav>,
    currentRoute: Route?,
    onNavigate: (Route) -> Unit
) {
    val scheme = MaterialTheme.colorScheme

    NavigationBar(
        modifier = Modifier
            // Clear of the gesture bar of the phone, with a small margin below the bar
            .windowInsetsPadding(WindowInsets.navigationBars)
            // No top margin: the bar sits right under the content to leave it the most room
            .padding(start = DiviShareDimens.SpacingMedium, end = DiviShareDimens.SpacingMedium, bottom = DiviShareDimens.SpacingSmall)
            .clip(RoundedCornerShape(DiviShareDimens.CornerRadiusLarge)),
        containerColor = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets(0.dp)
    ) {
        list.forEach { item ->
            NavigationBarItem(
                selected = item.route == currentRoute,
                onClick = { onNavigate(item.route) },
                icon = { NavItemIcon(item) },
                label = { Text(stringResource(item.title), style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = scheme.onPrimary,
                    indicatorColor = scheme.primary,
                    selectedTextColor = scheme.onPrimaryContainer,
                    unselectedTextColor = scheme.onPrimaryContainer.copy(alpha = 0.7f),
                    unselectedIconColor = scheme.onPrimaryContainer.copy(alpha = 0.7f)
                )
            )
        }
    }
}

@Composable
fun NavigationSideBar(
    items: List<ItemBottomNav>,
    currentRoute: Route?,
    onItemClick: (Route) -> Unit
) {
    val scheme = MaterialTheme.colorScheme

    NavigationRail(
        containerColor = scheme.surfaceContainer,
        contentColor = scheme.onSurfaceVariant,
        windowInsets = WindowInsets(0.dp)
    ) {
        // Together in the middle: spread along a tall window they were far from one another
        Spacer(modifier = Modifier.weight(1f))
        items.forEach { item ->
            val isSelected = item.route == currentRoute
            NavigationRailItem(
                selected = isSelected,
                onClick = { onItemClick(item.route) },
                icon = { NavItemIcon(item) },
                modifier = Modifier.padding(vertical = DiviShareDimens.SpacingMedium),
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = scheme.onPrimary,
                    indicatorColor = scheme.primary,
                    selectedTextColor = scheme.primary,
                    unselectedIconColor = scheme.onSurfaceVariant,
                    unselectedTextColor = scheme.onSurfaceVariant
                ),
                label = {
                    Text(
                        text = stringResource(item.title),
                        style = if (isSelected) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}

@Preview(showBackground = true, name = "Navigation components")
@Composable
private fun NavigationComponentsPreview() {
    val navItems = listOf(ItemBottomNav.Home, ItemBottomNav.Calculator, ItemBottomNav.Settings)

    PreviewSurface {
        Text(text = "Bottom bar", style = MaterialTheme.typography.labelLarge)
        BottomBar(list = navItems, currentRoute = Route.Home, onNavigate = {})

        Text(text = "Side bar", style = MaterialTheme.typography.labelLarge)
        Row(modifier = Modifier.height(300.dp)) {
            NavigationSideBar(items = navItems, currentRoute = Route.Calculator, onItemClick = {})
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = DiviShareDimens.SpacingSmall)
                    .clip(RoundedCornerShape(DiviShareDimens.CornerRadiusSmall))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
    }
}