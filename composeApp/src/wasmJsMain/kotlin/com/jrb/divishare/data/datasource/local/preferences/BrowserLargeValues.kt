package com.jrb.divishare.data.datasource.local.preferences

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map

/** Each value in its own entry of the localStorage. */
object BrowserLargeValues : LargeValues {
    private const val PREFIX = "divishare_large_"
    private val changes = MutableStateFlow(0)

    override fun observe(name: String): Flow<String?> = flow { emitAll(changes.map { read(PREFIX + name) }) }

    override suspend fun put(name: String, value: String) {
        check(write(PREFIX + name, value)) { "The browser has no room left for $name" }
        changes.value++
    }

    override suspend fun remove(names: List<String>) {
        names.forEach { delete(PREFIX + it) }
        changes.value++
    }
}

private fun read(key: String): String? = js("localStorage.getItem(key)")

private fun write(key: String, value: String): Boolean =
    js("{ try { localStorage.setItem(key, value); return true; } catch (e) { return false; } }")

private fun delete(key: String): Unit = js("localStorage.removeItem(key)")
