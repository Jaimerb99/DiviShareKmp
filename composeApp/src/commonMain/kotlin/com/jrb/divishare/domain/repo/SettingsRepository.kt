package com.jrb.divishare.domain.repo

import com.jrb.divishare.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {

    fun observeSettings(): Flow<AppSettings>

    suspend fun setDefaultCurrency(currency: String)

    suspend fun setShowPreviousNames(show: Boolean)

    suspend fun setShowSyncIndicator(show: Boolean)
}
