package com.pecheverriam.bachewatch.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.pecheverriam.bachewatch.data.model.LocalReportEntity

@Database(entities = [LocalReportEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun reportDao(): ReportDao
}
