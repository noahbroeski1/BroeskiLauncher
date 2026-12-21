package com.broeski.launcher.data.repository

import com.broeski.launcher.data.local.AppPolicyDao
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.di.IoDispatcher
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
class RoomAppPolicyRepository @Inject constructor(
    private val appPolicyDao: AppPolicyDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : AppPolicyRepository {

    override fun observePolicies(): Flow<Map<String, AppPolicy>> =
        appPolicyDao.observeAllPolicies()
            .map { policies -> policies.associateBy { it.packageName } }
            .flowOn(ioDispatcher)

    override suspend fun getPolicy(packageName: String): AppPolicy? =
        withContext(ioDispatcher) {
            appPolicyDao.getPolicy(packageName)
        }

    override suspend fun savePolicy(policy: AppPolicy) {
        withContext(ioDispatcher) {
            appPolicyDao.upsertPolicy(policy)
        }
    }

    override suspend fun deletePolicy(packageName: String) {
        withContext(ioDispatcher) {
            appPolicyDao.deletePolicy(packageName)
        }
    }

    override suspend fun recordChallengePassed(packageName: String, timestampMillis: Long) {
        withContext(ioDispatcher) {
            appPolicyDao.updateLastPassedTimestamp(packageName, timestampMillis)
        }
    }

    override suspend fun resetCooldown(packageName: String) {
        withContext(ioDispatcher) {
            appPolicyDao.updateLastPassedTimestamp(packageName, 0L)
        }
    }

    override suspend fun evaluateLaunch(
        packageName: String,
        nowMillis: Long,
    ): LaunchDecision = withContext(ioDispatcher) {
        val policy = appPolicyDao.getPolicy(packageName)
        if (policy != null && policy.isActivePolicy && policy.isCooldownExpired(nowMillis)) {
            LaunchDecision.RequireChallenge(policy)
        } else {
            LaunchDecision.AllowImmediate
        }
    }
}
