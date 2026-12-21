package com.broeski.launcher.data.repository

import com.broeski.launcher.data.model.AppPolicy
import kotlinx.coroutines.flow.Flow

sealed interface LaunchDecision {
    data object AllowImmediate : LaunchDecision
    data class RequireChallenge(val policy: AppPolicy) : LaunchDecision
}

interface AppPolicyRepository {
    fun observePolicies(): Flow<Map<String, AppPolicy>>
    suspend fun getPolicy(packageName: String): AppPolicy?
    suspend fun savePolicy(policy: AppPolicy)
    suspend fun deletePolicy(packageName: String)
    suspend fun recordChallengePassed(
        packageName: String,
        timestampMillis: Long = System.currentTimeMillis(),
    )
    suspend fun resetCooldown(packageName: String)
    suspend fun evaluateLaunch(
        packageName: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): LaunchDecision
}
