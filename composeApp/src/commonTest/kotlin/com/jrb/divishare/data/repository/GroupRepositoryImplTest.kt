package com.jrb.divishare.data.repository

import com.jrb.divishare.data.datasource.local.db.dao.GroupDao
import com.jrb.divishare.data.datasource.local.db.entity.GroupEntity
import com.jrb.divishare.data.repo.GroupRepositoryImpl
import com.jrb.divishare.domain.model.DiviResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

class GroupRepositoryImplTest {

    private val fakeGroupDao = object : GroupDao {
        override suspend fun upsertGroups(groups: List<GroupEntity>) {}
        override fun getAllGroups(): Flow<List<GroupEntity>> = flowOf(emptyList())
        override suspend fun getGroupById(id: Int): GroupEntity? = null
        override suspend fun deleteAll() {}
    }

    private val repository = GroupRepositoryImpl(fakeGroupDao)

    @Test
    fun testGetMyGroups_returnsSuccessAndData() = runTest {
        val result = repository.getMyGroups(userId = "1")
        assertTrue(result is DiviResult.Success, "La llamada a Supabase falló o dio error de red")
        val groups = result.data
        println("✅ Respuesta de Supabase: $groups")
        assertTrue(groups.isNotEmpty(), "La lista de grupos llegó vacía. ¿Añadiste grupos en Supabase?")
    }

    @Test
    fun testGetGroupBalances_returnsSuccess() = runTest {
        val result = repository.getGroupBalances(groupId = 1)
        assertTrue(result is DiviResult.Success, "Falló la consulta de saldos")
        println("✅ Saldos del grupo: ${result.data}")
    }
}
