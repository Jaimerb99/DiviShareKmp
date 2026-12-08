package com.jrb.divishare.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class PaginatedResponseDto<T>(
    val items: List<T>,
    val page: Int,
    val limit: Int,
    val totalItems: Int,
    val totalPages: Int,
    val hasMore: Boolean
)