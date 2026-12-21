package com.broeski.launcher.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.broeski.launcher.data.model.AppPolicy
import kotlinx.coroutines.flow.Flow

@Dao
interface AppPolicyDao {
    @Query("SELECT * FROM app_policies ORDER BY packageName ASC")
    fun observeAllPolicies(): Flow<List<AppPolicy>>

    @Query("SELECT * FROM app_policies WHERE packageName = :packageName LIMIT 1")
    suspend fun getPolicy(packageName: String): AppPolicy?

    @Upsert
    suspend fun upsertPolicy(policy: AppPolicy)

    @Query("UPDATE app_policies SET lastPassedTimestamp = :timestamp WHERE packageName = :packageName")
    suspend fun updateLastPassedTimestamp(packageName: String, timestamp: Long)

    @Query("DELETE FROM app_policies WHERE packageName = :packageName")
    suspend fun deletePolicy(packageName: String)
}
