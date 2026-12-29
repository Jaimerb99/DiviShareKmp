package com.jrb.divishare.data.datasource.local.db

import kotlinx.coroutines.Dispatchers
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.room3.Room
import androidx.room3.RoomDatabase
import com.jrb.divishare.storage.AppDataDirectory
import java.io.File

actual fun getDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> {
    // Earlier versions kept the database in the temporary folder, which the system may empty
    val previous = File(System.getProperty("java.io.tmpdir"), dbFileName)
    return Room.databaseBuilder<AppDatabase>(
        name = AppDataDirectory.file(dbFileName, previous).absolutePath,
    )
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
}
