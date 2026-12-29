package com.jrb.divishare.presentation.navigation

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController

/**
 * Goes back, unless there is nothing underneath: taking the first screen away leaves the app blank.
 *
 * [from] is the screen that asks. While it goes away it can still be tapped, and a second tap must not close the next one too.
 */
fun NavController.goBack(from: NavBackStackEntry? = null) {
    if (previousBackStackEntry == null) return
    if (from != null && currentBackStackEntry?.id != from.id) return
    popBackStack()
}
