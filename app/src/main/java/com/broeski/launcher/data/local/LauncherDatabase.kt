package com.broeski.launcher.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.broeski.launcher.data.model.AppPolicy

@Database(
    entities = [AppPolicy::class],
    version = 1,
    exportSchema = false,
)
@TypeConverters(PolicyTypeConverters::class)
abstract class LauncherDatabase : RoomDatabase() {
    abstract fun appPolicyDao(): AppPolicyDao

    companion object {
        const val DATABASE_NAME = "broeski_launcher.db"
    }
}
