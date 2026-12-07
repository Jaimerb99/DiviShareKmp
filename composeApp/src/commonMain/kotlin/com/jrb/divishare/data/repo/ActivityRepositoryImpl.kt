package com.jrb.divishare.data.repo

import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.mapper.toDomain
import com.jrb.divishare.data.remote.datasource.ActivityRemoteDataSource
import com.jrb.divishare.data.remote.safeApiCall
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

    private suspend fun fetchActivity(groupId: String, page: Int): DiviResult<ActivityPage> = safeApiCall {
        val response = remote.getActivity(groupId, page)
        ActivityPage(entries = response.items.map { it.toDomain() }, hasMore = response.hasMore)
    }
}
