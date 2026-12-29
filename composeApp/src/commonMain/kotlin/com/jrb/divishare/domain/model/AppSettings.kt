package com.jrb.divishare.domain.model

// What decides the colors: the system setting or a fixed choice
enum class ThemeMode { SYSTEM, LIGHT, DARK, DRACULA, PAPER }

data class AppSettings(
    // Currency of the groups created from now on, and the one the calculator starts from
    val defaultCurrency: String = DEFAULT_CURRENCY,
    // Claiming a former member renames it to "Account (Previous)"; this shows the old name in the member list
    val showPreviousNames: Boolean = true,
    // The floating mark that tells changes are waiting for a connection
    val showSyncIndicator: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    // Asks for the fingerprint or the code of the phone when the app is opened
    val lockApp: Boolean = false
)
