package com.broeski.launcher.data.repository

import kotlinx.coroutines.flow.Flow

interface OnboardingRepository {
    val hasCompletedOnboarding: Flow<Boolean>

    suspend fun setOnboardingCompleted(completed: Boolean)
}
