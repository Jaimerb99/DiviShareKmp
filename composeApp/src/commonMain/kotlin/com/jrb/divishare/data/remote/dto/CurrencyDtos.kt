package com.jrb.divishare.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class CurrencyRatesDto(
    val success: Boolean,
    val message: String? = null,
    val lastUpdatedAt: Long = 0L,
    val rates: Map<String, Double> = emptyMap()
)

/** What is kept on the device between launches. */
@Serializable
data class CachedRatesDto(
    val rates: Map<String, Double>,
    val updatedAt: Long
)
