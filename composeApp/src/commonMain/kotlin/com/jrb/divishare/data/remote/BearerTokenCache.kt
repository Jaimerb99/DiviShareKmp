package com.jrb.divishare.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.plugins.auth.*
import io.ktor.client.plugins.auth.providers.*

/**
 * Ktor caches the bearer tokens it loads; this must be cleared whenever the stored session
 * changes, otherwise requests keep using the previous user's token.
 */
class BearerTokenCache(private val client: HttpClient) {

    fun clear() {
        client.authProviders.filterIsInstance<BearerAuthProvider>().forEach { it.clearToken() }
    }
}
