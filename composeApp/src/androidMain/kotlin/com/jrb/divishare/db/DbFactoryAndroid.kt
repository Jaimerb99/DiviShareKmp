package com.jrb.divishare.db

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import com.jrb.divishare.data.datasource.local.db.AppDatabase
import com.jrb.divishare.data.datasource.local.db.dbFileName
import org.koin.core.context.GlobalContext

actual fun getDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> {
    val appContext = GlobalContext.get().get<Context>()
    val dbFile = appContext.getDatabasePath(dbFileName)

    return Room.databaseBuilder<AppDatabase>(
        context = appContext,
        name = dbFile.absolutePath
    )
}