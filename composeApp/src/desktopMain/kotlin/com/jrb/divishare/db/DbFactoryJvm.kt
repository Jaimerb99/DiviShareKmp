package com.jrb.divishare.data.datasource.local.db

import androidx.room.Room
import androidx.room.RoomDatabase
import com.jrb.divishare.storage.AppDataDirectory
import java.io.File

actual fun getDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> {
    // Earlier versions kept the database in the temporary folder, which the system may empty
    val previous = File(System.getProperty("java.io.tmpdir"), dbFileName)
    return Room.databaseBuilder<AppDatabase>(
        name = AppDataDirectory.file(dbFileName, previous).absolutePath,
    )
}
