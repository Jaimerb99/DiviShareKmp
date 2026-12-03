package com.jrb.divishare.data.remote

object ApiRoutes {
    const val USERS = "users"
    const val USERS_REGISTER = "users/register"
    const val USERS_LOGIN = "users/login"
    const val USERS_REFRESH = "users/refresh"
    const val USERS_RECOVER_PASSWORD = "users/recover-password"
    const val USERS_RESET_PASSWORD = "users/reset-password"

    private val publicRoutes = setOf(
        USERS_REGISTER,
        USERS_LOGIN,
        USERS_REFRESH,
        USERS_RECOVER_PASSWORD,
        USERS_RESET_PASSWORD
    )

    fun isPublic(path: String): Boolean = publicRoutes.any { path.endsWith(it) }
}
