package com.jrb.divishare.data.datasource.local.db

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.web.WebWorkerSQLiteDriver
import org.w3c.dom.Worker

/**
 * In the browser the database is SQLite compiled to WebAssembly, running in a Web Worker so it never blocks the page,
 * and stored in the private file system of the site (OPFS), so it survives reloads. The worker is the npm package in
 * composeApp/sqlite-wasm-worker (see docs/WEB.md).
 */
actual fun getDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> {
    return Room.databaseBuilder<AppDatabase>(name = dbFileName)
        .setDriver(WebWorkerSQLiteDriver(createSqliteWorker()))
}

// Written as new Worker(new URL(...)) so webpack recognises it and bundles the worker with its own imports
@JsFun("() => new Worker(new URL('sqlite-wasm-worker/worker.js', import.meta.url))")
private external fun createSqliteWorker(): Worker
