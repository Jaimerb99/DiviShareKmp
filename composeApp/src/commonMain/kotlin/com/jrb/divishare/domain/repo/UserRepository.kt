package com.jrb.divishare.domain.repo

import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.Profile

interface UserRepository {
    suspend fun signUpWithEmail(email: String, password: String, fullName: String): DiviResult<String>
    suspend fun deactivateUser(userId: String): DiviResult<Unit>

    suspend fun sendRecoveryEmail(email: String): DiviResult<Unit>
    suspend fun updatePassword(newPassword: String, token: String): DiviResult<Unit>

    suspend fun loginWithEmail(email: String, password: String): DiviResult<String>

    suspend fun verifyRecoveryOtp(email: String, pin: String): DiviResult<String>

    suspend fun verifySignUpOtp(email: String, pin: String): DiviResult<String>

    suspend fun getAllProfiles(): DiviResult<List<Profile>>
}