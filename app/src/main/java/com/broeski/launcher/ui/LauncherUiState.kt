package com.broeski.launcher.ui

import androidx.compose.runtime.Immutable
import com.broeski.launcher.data.model.AppInfo

@Immutable
data class LauncherUiState(
    val isLoading: Boolean = true,
    val allApps: List<AppInfo> = emptyList(),
    val favoriteApps: List<AppInfo> = emptyList(),
    val searchQuery: String = "",
    val isDrawerExpanded: Boolean = false,
    val activeAlphabetLetter: Char? = null,
    val isScrubbingAlphabet: Boolean = false,
    val availableLetters: List<Char> = emptyList(),
) {
    val isSearching: Boolean
        get() = searchQuery.isNotBlank()

    val filteredApps: List<AppInfo>
        get() {
            val query = searchQuery.trim()
            if (query.isEmpty()) return allApps
            val prefixMatches = mutableListOf<AppInfo>()
            val substringMatches = mutableListOf<AppInfo>()
            for (app in allApps) {
                when {
                    app.label.startsWith(query, ignoreCase = true) -> prefixMatches.add(app)
                    app.label.contains(query, ignoreCase = true) -> substringMatches.add(app)
                }
            }
            return prefixMatches + substringMatches
        }
}
