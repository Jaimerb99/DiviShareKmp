package com.jrb.divishare.data.repo

import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.mapper.toDomain
import com.jrb.divishare.data.remote.datasource.ActivityRemoteDataSource
import com.jrb.divishare.data.remote.safeApiCall
import com.jrb.divishare.domain.model.ActivityEntry
import com.jrb.divishare.domain.model.ActivityPage
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.ActivityRepository

class ActivityRepositoryImpl(
    private val remote: ActivityRemoteDataSource,
    private val session: SessionLocalDataSource
) : ActivityRepository {

    // The activity log lives on the server: an account that only exists on this device has none yet
    override suspend fun getActivity(groupId: String, page: Int): DiviResult<ActivityPage> {
        if (session.isLocalAccount()) return DiviResult.Success(ActivityPage(entries = emptyList(), hasMore = false))
        return fetchActivity(groupId, page)
    }

    // An older server ignores what is asked for and answers with everything
    override suspend fun getStory(groupId: String, expenseId: String): DiviResult<List<ActivityEntry>> {
        if (session.isLocalAccount()) return DiviResult.Success(emptyList())
        return safeApiCall { remote.getActivity(groupId, page = 1, entityId = expenseId).items.filter { it.entityId == expenseId }.map { it.toDomain() } }
    }

    private suspend fun fetchActivity(groupId: String, page: Int): DiviResult<ActivityPage> = safeApiCall {
        val response = remote.getActivity(groupId, page)
        ActivityPage(entries = response.items.map { it.toDomain() }, hasMore = response.hasMore)
    }
}
