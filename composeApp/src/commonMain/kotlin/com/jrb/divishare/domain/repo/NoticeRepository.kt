package com.jrb.divishare.domain.repo

import com.jrb.divishare.domain.model.DiviResult
import kotlinx.coroutines.flow.Flow

data class Notice(val title: String, val body: String, val groupId: String)

/** BLOCKED: the person has to allow them in the settings of the device or the browser. */
enum class NoticesAnswer { ON, BLOCKED, NEEDS_INSTALL }

/** Being told what happens in the groups with the app closed. It is decided in each device. */
interface NoticeRepository {
    /** False where there is no way yet: iPhone (without installing the web version) and computers. */
    val isAvailable: Boolean
    /** True where a test can be sent. */
    val canTest: Boolean

    fun observeIsOn(): Flow<Boolean>
    /** The app offers them once; after that they are in the settings. */
    fun observeWasOffered(): Flow<Boolean>
    suspend fun setOffered()

    suspend fun turnOn(): DiviResult<NoticesAnswer>
    suspend fun turnOff()
    suspend fun test(): DiviResult<Unit>

    /** Every time the app starts with somebody signed in: the address of a browser changes by itself now and then. */
    suspend fun keep()
    /** What has been seen in the app does not have to be told again. */
    suspend fun markSeen()
    /** What there is to tell since the last time, once. */
    suspend fun takeNews(): List<Notice>
}
