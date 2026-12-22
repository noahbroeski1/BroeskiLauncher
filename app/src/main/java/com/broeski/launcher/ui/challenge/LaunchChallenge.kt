package com.broeski.launcher.ui.challenge

import androidx.compose.runtime.Composable
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.AppShortcutItem
import com.broeski.launcher.data.model.ChallengeType
import javax.inject.Inject
import javax.inject.Singleton

interface LaunchChallenge {
    val type: ChallengeType
    val title: String
    val subtitle: String

    @Composable
    fun Content(
        onSuccess: () -> Unit,
        onCancel: () -> Unit,
    )
}

interface LaunchChallengePlugin {
    val type: ChallengeType
    fun create(policy: AppPolicy): LaunchChallenge
}

@Singleton
class LaunchChallengeRegistry @Inject constructor(
    plugins: Set<@JvmSuppressWildcards LaunchChallengePlugin>,
) {
    private val pluginMap: Map<ChallengeType, LaunchChallengePlugin> =
        plugins.associateBy { it.type }

    fun createChallenge(policy: AppPolicy): LaunchChallenge? {
        if (policy.challengeType == ChallengeType.NONE) return null
        return pluginMap[policy.challengeType]?.create(policy)
    }
}

data class ActiveChallengeSession(
    val sessionId: Long,
    val app: AppInfo,
    val policy: AppPolicy,
    val challenge: LaunchChallenge,
    val shortcut: AppShortcutItem? = null,
)
