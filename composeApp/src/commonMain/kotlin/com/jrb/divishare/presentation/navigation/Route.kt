package com.jrb.divishare.presentation.navigation

import kotlinx.serialization.Serializable

sealed interface Route {
    @Serializable data object Splash : Route
    @Serializable data object Onboarding : Route

    @Serializable data object Login : Route
    @Serializable data object Register : Route
    // [email] comes filled in when the recovery starts from a signed-in account (changing the password)
    @Serializable data class ForgotPassword(val email: String = "") : Route

    @Serializable data object Home : Route

    @Serializable data class ProjectView(val groupId: String) : Route
    @Serializable data object NewProject : Route
    @Serializable data object JoinGroup : Route
    @Serializable data class ActivityView(val groupId: String) : Route
    @Serializable data class ExpenseView(val groupId: String, val expenseId: String? = null) : Route
    @Serializable data object Profile : Route

    @Serializable data object Calculator : Route
    @Serializable data object Settings : Route
}