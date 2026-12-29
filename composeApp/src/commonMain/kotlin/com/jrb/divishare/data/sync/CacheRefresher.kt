package com.jrb.divishare.data.sync

import com.jrb.divishare.data.datasource.local.db.dao.ExpenseDao
import com.jrb.divishare.data.datasource.local.db.dao.GroupDao
import com.jrb.divishare.data.datasource.local.db.dao.SettlementDao
import com.jrb.divishare.data.mapper.toEntity
import com.jrb.divishare.data.remote.datasource.ExpenseRemoteDataSource
import com.jrb.divishare.data.remote.datasource.GroupRemoteDataSource
import com.jrb.divishare.data.remote.datasource.SettlementRemoteDataSource
import com.jrb.divishare.data.remote.dto.GroupDto
import com.jrb.divishare.data.remote.safeApiCall
import com.jrb.divishare.data.repo.AccountCloser
import com.jrb.divishare.domain.model.DiviResult
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

// While a long queue is being sent there is always something new; the end of it refreshes everything anyway
private const val MAX_ATTEMPTS = 3
private const val GROUPS_AT_ONCE = 4

// Changes when the device starts to keep something else of what the server sends: what it had is brought again
private const val KEPT = "2/"

/** Brings the cache up to date with the server, leaving alone whatever has a change waiting in the [Outbox]. */
class CacheRefresher(
    private val groupRemote: GroupRemoteDataSource,
    private val expenseRemote: ExpenseRemoteDataSource,
    private val settlementRemote: SettlementRemoteDataSource,
    private val groupDao: GroupDao,
    private val expenseDao: ExpenseDao,
    private val settlementDao: SettlementDao,
    private val outbox: Outbox
) {

    private val closer = AccountCloser(expenseDao, settlementDao)

    // The calls are numbered as they start: several may be on their way at once and arrive in another order
    private var lastTurn = 0L
    private val storedTurns = mutableMapOf<String, Long>()

    suspend fun refreshGroups(): DiviResult<Unit> = refreshGroups {}

    private suspend fun refreshGroups(onAnswer: (List<GroupDto>) -> Unit): DiviResult<Unit> = refresh("groups", ask = { groupRemote.getGroups().also(onAnswer) }) { groups, protectedIds ->
        groupDao.replaceAll(
            groups = groups.map { it.toEntity() },
            members = groups.flatMap { group -> group.members.map { it.toEntity() } },
            protectedIds = protectedIds
        )
    }

    suspend fun refreshExpenses(groupId: String): DiviResult<Unit> =
        refresh("expenses $groupId", ask = { expenseRemote.getExpenses(groupId) }) { expenses, protectedIds ->
            expenseDao.replaceForGroup(
                groupId = groupId,
                expenses = expenses.map { it.toEntity() },
                splits = expenses.flatMap { expense -> expense.splits.map { it.toEntity() } },
                protectedIds = protectedIds
            )
        }

    suspend fun refreshSettlements(groupId: String): DiviResult<Unit> =
        refresh("settlements $groupId", ask = { settlementRemote.getSettlements(groupId) }) { settlements, protectedIds ->
            settlementDao.replaceForGroup(groupId, settlements.map { it.toEntity() }, protectedIds)
        }

    /**
     * Asks the server and keeps the answer, unless it is already old: another one asked for later has arrived first, the
     * session has changed, or something made here reached the server meanwhile and may not be in it (then it is asked for again).
     */
    private suspend fun <T> refresh(what: String, ask: suspend () -> T, store: suspend (T, Set<String>) -> Unit): DiviResult<Unit> = safeApiCall {
        val owner = outbox.owner()
        var isDone = false
        var attempt = 0
        while (!isDone) {
            attempt++
            val (turn, sentBefore) = outbox.exclusive { ++lastTurn to outbox.sentCount }
            val answer = ask()
            isDone = outbox.exclusive {
                when {
                    outbox.owner() != owner || turn < (storedTurns[what] ?: 0L) -> true
                    outbox.sentCount != sentBefore && attempt < MAX_ATTEMPTS -> false
                    else -> {
                        store(answer, outbox.protectedIds())
                        storedTurns[what] = turn
                        true
                    }
                }
            }
        }
    }

    /** Everything the device shows, for when it may have missed news. */
    suspend fun refreshAll(): DiviResult<Unit> = refreshChanged(only = null)

    suspend fun refreshGroupData(groupIds: Collection<String>): DiviResult<Unit> = refreshChanged(only = groupIds.toSet())

    /** Without looking at whether the server says that it has changed: the cache is not to be trusted. */
    suspend fun reloadGroupData(groupIds: Collection<String>): DiviResult<Unit> {
        val answers = listOf(refreshGroups()) + groupIds.flatMap { listOf(refreshExpenses(it), refreshSettlements(it)).also { _ -> closeWithWhatWaits(it) } }
        return answers.firstOrNull { it is DiviResult.Error } ?: DiviResult.Success(Unit)
    }

    // One call says which groups have changed since they were last brought; the expenses and payments of the others are not asked for
    private suspend fun refreshChanged(only: Set<String>?): DiviResult<Unit> {
        var groups = emptyList<GroupDto>()
        val result = refreshGroups { groups = it }
        if (result is DiviResult.Error) return result
        val changed = groups.filter { group ->
            (only == null || group.id in only) && (group.revision == null || groupDao.syncedRevision(group.id) != KEPT + group.revision)
        }
        // The first time there may be many: a few at once, so a slow connection does not add up the wait of each one
        val atOnce = Semaphore(GROUPS_AT_ONCE)
        val answers = coroutineScope { changed.map { group -> async { atOnce.withPermit { bring(group) } } }.awaitAll() }
        return answers.firstOrNull { it is DiviResult.Error } ?: result
    }

    // The server closes what is paid without knowing yet of the payments that wait here, made or taken back
    private suspend fun closeWithWhatWaits(groupId: String) = outbox.exclusive {
        if (outbox.hasAnyOf(groupId)) closer.look(groupId)
    }

    private suspend fun bring(group: GroupDto): DiviResult<Unit> {
        val answers = listOf(refreshExpenses(group.id), refreshSettlements(group.id))
        closeWithWhatWaits(group.id)
        answers.firstOrNull { it is DiviResult.Error }?.let { return it }
        if (group.revision != null) outbox.exclusive {
            // With something waiting to be sent the device does not have what the server has
            if (!outbox.hasAnyOf(group.id)) groupDao.setSyncedRevision(group.id, KEPT + group.revision)
        }
        return DiviResult.Success(Unit)
    }
}
