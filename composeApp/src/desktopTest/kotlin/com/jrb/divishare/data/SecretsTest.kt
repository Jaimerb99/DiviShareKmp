package com.jrb.divishare.data

import androidx.datastore.preferences.core.stringPreferencesKey
import com.jrb.divishare.data.datasource.local.preferences.DataStoreLargeValues
import com.jrb.divishare.data.datasource.local.preferences.Session
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.datasource.local.preferences.createDataStore
import com.jrb.divishare.data.datasource.local.secure.SystemSecretStore
import java.nio.file.Files
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The tokens, in the protected place of the system. */
class SecretsTest {
    private class Vault : SystemSecretStore() {
        var kept: String? = null
        override suspend fun load() = kept
        override suspend fun save(text: String?): Boolean { kept = text; return true }
    }

    @Test
    fun theSessionOfTheVersionBeforeIsMovedAndNobodyIsSignedOut() = runBlocking {
        val store = Files.createTempDirectory("divishare").toFile().let { folder -> createDataStore { folder.resolve("t.preferences_pb").absolutePath } }
        val session = Session("me", "me@test.com", "access", "refresh")
        // As 1.0.3 left it
        SessionLocalDataSource(store).saveSession(session)
        val old = stringPreferencesKey("REFRESH_TOKEN")
        assertEquals("refresh", store.data.first()[old])

        val vault = Vault()
        val now = SessionLocalDataSource(store, DataStoreLargeValues(store), vault)
        assertEquals(session, now.getSession())
        assertNull(store.data.first()[old])
        assertEquals(session, now.getSession())

        now.updateTokens("access2", "refresh2")
        assertEquals("refresh2", now.getSession()?.refreshToken)
        now.clearSession()
        assertNull(now.getSession())
        assertNull(vault.kept)
    }

    @Test
    fun anAccountOfTheDeviceNeedsNoTokensAndOneOfTheServerDoes() = runBlocking {
        val store = Files.createTempDirectory("divishare").toFile().let { folder -> createDataStore { folder.resolve("t.preferences_pb").absolutePath } }
        val vault = Vault()
        val source = SessionLocalDataSource(store, DataStoreLargeValues(store), vault)
        source.saveLocalAccount("me", "me@test.com")
        assertEquals("", source.getSession()?.refreshToken)
        source.saveSession(Session("me", "me@test.com", "access", "refresh"))
        // The system has lost the key: it is better to sign in again than to look signed in and fail at everything
        val broken = SessionLocalDataSource(store, DataStoreLargeValues(store), Vault())
        assertNull(broken.getSession())
    }
}
