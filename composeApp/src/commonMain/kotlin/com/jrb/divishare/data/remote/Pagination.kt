package com.jrb.divishare.data.remote

import com.jrb.divishare.data.remote.dto.PaginatedResponseDto

internal const val PAGE_SIZE = 100

internal suspend fun <T> fetchAllPages(
    fetchPage: suspend (page: Int) -> PaginatedResponseDto<T>
): List<T> {
    val items = mutableListOf<T>()
    var page = 1
    do {
        val response = fetchPage(page)
        items += response.items
        page++
    } while (response.hasMore)
    return items
}