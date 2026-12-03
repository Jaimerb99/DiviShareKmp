package com.jrb.divishare.domain.repo

import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.Profile

interface UserRepository {
    suspend fun signUpWithEmail(email: String, password: String, fullName: String): DiviResult<Unit>

    suspend fun loginWithEmail(email: String, password: String): DiviResult<String>

    suspend fun logout()

    suspend fun deleteAccount(): DiviResult<Unit>

    suspend fun sendRecoveryEmail(email: String): DiviResult<String>

    suspend fun resetPassword(email: String, pin: String, newPassword: String): DiviResult<String>

    suspend fun getAllProfiles(): DiviResult<List<Profile>>
}
