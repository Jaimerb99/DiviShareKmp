package com.jrb.divishare.domain.repo

import com.jrb.divishare.domain.model.ActivityEntry
import com.jrb.divishare.domain.model.ActivityPage
import com.jrb.divishare.domain.model.DiviResult

interface ActivityRepository {

    /** Newest first; [page] starts at 1. */
    suspend fun getActivity(groupId: String, page: Int): DiviResult<ActivityPage>

    /** What has happened to an expense, newest first. */
    suspend fun getStory(groupId: String, expenseId: String): DiviResult<List<ActivityEntry>>
}
