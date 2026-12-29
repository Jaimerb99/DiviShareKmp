package com.jrb.divishare.domain.repo

import com.jrb.divishare.domain.model.GoogleStart
import com.jrb.divishare.domain.model.GoogleReturn
import com.jrb.divishare.domain.model.GoogleResult
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.domain.model.ProfileChanges
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    suspend fun signUpWithEmail(
        email: String,
        password: String,
        fullName: String,
        phone: String? = null,
        birthDate: String? = null
    ): DiviResult<Unit>

    suspend fun loginWithEmail(email: String, password: String): DiviResult<String>

    /** Whether the server offers signing in with Google. */
    suspend fun canUseGoogle(): Boolean

    /** [returnTo] is where the browser has to come back once they have chosen their account. */
    suspend fun startGoogle(returnTo: String): DiviResult<GoogleStart>

    suspend fun finishGoogle(back: GoogleReturn, password: String? = null): DiviResult<GoogleResult>

    /** The email of whoever was signed in until the server stopped accepting their session. It is given only once. */
    suspend fun takeExpiredSession(): String?

    suspend fun logout()

    suspend fun deleteAccount(): DiviResult<Unit>

    /** Creates the account once the code that [signUpWithEmail] sent to the email is entered. */
    suspend fun confirmRegistration(email: String, pin: String): DiviResult<String>

    /** Creates an account that only exists on this device, for when the sign-up cannot reach the server. */
    suspend fun createLocalAccount(name: String, email: String)

    /** True while the account was created offline and has not been activated yet. */
    fun observeIsLocalAccount(): Flow<Boolean>

    /** False once the session is gone, for example because the server no longer accepts the refresh token. */
    fun observeIsSignedIn(): Flow<Boolean>

    suspend fun sendRecoveryEmail(email: String): DiviResult<String>

    /** Checks the code sent for a password recovery so the new password is only asked once it is right. */
    suspend fun verifyRecoveryPin(email: String, pin: String): DiviResult<String>

    suspend fun resetPassword(email: String, pin: String, newPassword: String): DiviResult<String>

    /** Last known profile of the signed-in user; null when there is none yet. */
    fun observeProfile(): Flow<Profile?>

    /** Fetches the profile from the server and keeps it as the last known one. */
    suspend fun getMyProfile(): DiviResult<Profile>

    suspend fun updateProfile(changes: ProfileChanges): DiviResult<Profile>

    /** Small copy of the user's own picture, kept on the device so it never depends on a cache that can be purged. */
    fun observeOwnAvatar(): Flow<ByteArray?>

    suspend fun saveOwnAvatar(jpeg: ByteArray)

    /** Keeps the picture (base64 of the image bytes) to be uploaded, replacing any earlier one that was not. */
    suspend fun keepAvatarForUpload(base64Image: String)

    /** True while the last picture chosen has not reached the server. */
    fun observeAvatarPending(): Flow<Boolean>

    /** Uploads the picture kept by [keepAvatarForUpload]; nothing happens when there is none. */
    suspend fun uploadPendingAvatar(): DiviResult<Unit>
}
