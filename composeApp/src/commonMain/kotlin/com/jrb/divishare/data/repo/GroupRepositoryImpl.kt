package com.jrb.divishare.data.repo

import com.jrb.divishare.data.remote.SupabaseClient
import com.jrb.divishare.data.datasource.local.db.dao.GroupDao
import com.jrb.divishare.data.datasource.local.db.entity.toDomain
import com.jrb.divishare.data.datasource.local.db.entity.toEntity
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.GroupBalance
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.domain.repo.GroupRepository
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class CreateGroupRequest(
    val name: String,
    val currency: String,
    val type: String,
    @SerialName("invite_code") val inviteCode: String
)

@Serializable
private data class AddMemberRequest(
    @SerialName("group_id") val groupId: Int,
    @SerialName("user_id") val userId: String
)

class GroupRepositoryImpl(
    private val groupDao: GroupDao
) : GroupRepository {

    private val client = SupabaseClient.httpClient

    @Serializable
    private data class InsertProfileRequest(
        val name: String,
        @SerialName("is_active") val isActive: Boolean = false
    )

    override suspend fun getMyGroups(userId: String): DiviResult<List<Group>> {
        return try {
            val response = client.get("groups") {
                parameter("select", "*,group_members!inner(*)")
                parameter("group_members.user_id", "eq.$userId")
            }
            val groups: List<Group> = response.body()

            groupDao.upsertGroups(groups.map { it.toEntity() })

            DiviResult.Success(groups)
        } catch (e: Exception) {
            e.printStackTrace()
            DiviResult.Error(DiviError.NetworkError)
        }
    }

    override suspend fun createGroup(
        name: String, currency: String, type: String, inviteCode: String,
        creatorUserId: String, participants: List<Profile>
    ): DiviResult<Group> {
        return try {
            val newGroupRequest = CreateGroupRequest(name, currency, type, inviteCode)

            // 1. Crear el grupo
            val createdGroups: List<Group> = client.post("groups") { setBody(newGroupRequest) }.body()
            val newGroup = createdGroups.first()

            // Aquí guardaremos los IDs reales de todos los que van a ir al grupo (empezando por el creador)
            val finalUserIds = mutableSetOf(creatorUserId)

            // 2. Separar los usuarios que ya tienen cuenta de los manuales inventados
            val (manualProfiles, realProfiles) = participants.partition { it.id.startsWith("manual_") }

            // Los reales van directos a la lista final
            finalUserIds.addAll(realProfiles.map { it.id })

            // 3. Convertir a los "manuales" en perfiles reales en la BD
            if (manualProfiles.isNotEmpty()) {
                val manualRequests = manualProfiles.map { InsertProfileRequest(name = it.name) }
                // Supabase los inserta y nos devuelve los objetos con los UUIDs reales recién generados
                val insertedManuals: List<Profile> = client.post("profiles") {
                    setBody(manualRequests)
                }.body()

                finalUserIds.addAll(insertedManuals.map { it.id })
            }

            // 4. Meter a TODOS (creador, reales e invitados) en el grupo
            val memberRequests = finalUserIds.map { userId ->
                AddMemberRequest(groupId = newGroup.id, userId = userId)
            }
            client.post("group_members") { setBody(memberRequests) }

            groupDao.upsertGroups(listOf(newGroup.toEntity()))
            DiviResult.Success(newGroup)
        } catch (e: Exception) {
            e.printStackTrace()
            DiviResult.Error(DiviError.NetworkError)
        }
    }

    override suspend fun getGroupBalances(groupId: Int): DiviResult<List<GroupBalance>> {
        return try {
            val response = client.get("group_balances") {
                parameter("group_id", "eq.$groupId")
            }
            DiviResult.Success(response.body())
        } catch (e: Exception) {
            e.printStackTrace()
            DiviResult.Error(DiviError.NetworkError)
        }
    }

    // Añade esta función dentro de tu GroupRepositoryImpl.kt
    override suspend fun getGroupById(id: Int): DiviResult<Group> {
        return try {
            // 1. Buscamos primero en la base de datos local (¡súper rápido!)
            val localGroup = groupDao.getGroupById(id)
            if (localGroup != null) {
                return DiviResult.Success(localGroup.toDomain())
            }

            // 2. Si no está en local por algún motivo, lo pedimos a Supabase
            val response: List<Group> = client.get("groups") {
                parameter("id", "eq.$id")
            }.body()

            if (response.isNotEmpty()) {
                val group = response.first()
                groupDao.upsertGroups(listOf(group.toEntity())) // Lo guardamos en local
                DiviResult.Success(group)
            } else {
                DiviResult.Error(DiviError.NetworkError)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            DiviResult.Error(DiviError.NetworkError)
        }
    }

    override suspend fun getGroupMembers(groupId: Int): DiviResult<List<Profile>> {
        return try {
            // Buscamos en la tabla profiles cruzando con group_members
            val response: List<Profile> = client.get("profiles") {
                parameter("select", "*,group_members!inner(*)")
                parameter("group_members.group_id", "eq.$groupId")
            }.body()

            DiviResult.Success(response)
        } catch (e: Exception) {
            e.printStackTrace()
            DiviResult.Error(DiviError.NetworkError)
        }
    }
}