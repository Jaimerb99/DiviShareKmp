package com.jrb.divishare.data.datasource.local.db

import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor

/**
 * The builder of each platform: where the file lives and which SQLite driver opens it (the native one on Android, iOS
 * and desktop, a Web Worker in the browser).
 */
expect fun getDatabaseBuilder(): RoomDatabase.Builder<AppDatabase>

// Since version 5 the database also holds changes that were not sent yet, so those versions are migrated;
// only a database older than that, which was just a cache of the server, is dropped
fun createDatabase(builder: RoomDatabase.Builder<AppDatabase>): AppDatabase {
    return builder
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
