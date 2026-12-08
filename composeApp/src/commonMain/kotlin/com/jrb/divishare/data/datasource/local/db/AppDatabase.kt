package com.jrb.divishare.data.datasource.local.db

import androidx.room.AutoMigration
import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import com.jrb.divishare.data.datasource.local.db.dao.ExpenseDao
import com.jrb.divishare.data.datasource.local.db.dao.GroupDao
import com.jrb.divishare.data.datasource.local.db.dao.PendingOperationDao
import com.jrb.divishare.data.datasource.local.db.dao.SettlementDao
import com.jrb.divishare.data.datasource.local.db.entity.ExpenseEntity
import com.jrb.divishare.data.datasource.local.db.entity.ExpenseSplitEntity
import com.jrb.divishare.data.datasource.local.db.entity.GroupEntity
import com.jrb.divishare.data.datasource.local.db.entity.GroupMemberEntity
import com.jrb.divishare.data.datasource.local.db.entity.PendingOperationEntity
import com.jrb.divishare.data.datasource.local.db.entity.SettlementEntity

internal const val dbFileName = "divishare.db"

@Database(
    entities = [
        GroupEntity::class,
        GroupMemberEntity::class,
        ExpenseEntity::class,
        ExpenseSplitEntity::class,
        SettlementEntity::class,
        PendingOperationEntity::class
    ],
    version = 7,
    autoMigrations = [AutoMigration(from = 5, to = 6), AutoMigration(from = 6, to = 7)]
)
@ConstructedBy(AppDatabaseConstructor::class) // don't use actual(keyword) reference of DbFactory object as it is used with ConstructedBy
abstract class AppDatabase : RoomDatabase() {
    abstract fun groupDao(): GroupDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun settlementDao(): SettlementDao
    abstract fun pendingOperationDao(): PendingOperationDao
}