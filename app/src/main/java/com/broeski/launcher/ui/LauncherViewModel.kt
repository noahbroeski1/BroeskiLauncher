package com.broeski.launcher.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.repository.AppRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class LauncherViewModel @Inject constructor(
    private val appRepository: AppRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    init {
        loadApps(forceRefresh = false)
        viewModelScope.launch {
            appRepository.observeAppChanges().collect {
                loadApps(forceRefresh = true)
            }
        }
    }

    private fun loadApps(forceRefresh: Boolean) {
        viewModelScope.launch {
            val apps = appRepository.getInstalledApps(forceRefresh = forceRefresh)
            val favorites = apps.take(DEFAULT_FAVORITES_COUNT)
            val letters = apps
                .map { it.firstLetter }
                .distinct()
                .sortedWith(
                    compareBy<Char> { if (it == '#') 1 else 0 }.thenBy { it },
                )

            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    allApps = apps,
                    favoriteApps = favorites,
                    availableLetters = letters,
                )
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { state ->
            state.copy(
                searchQuery = query,
                activeAlphabetLetter = null,
                isScrubbingAlphabet = false,
            )
        }
    }

    fun onClearSearch() {
        _uiState.update { state ->
            state.copy(searchQuery = "")
        }
    }

    fun onExpandDrawer() {
        _uiState.update { state ->
            state.copy(isDrawerExpanded = true)
        }
    }

    fun onCollapseDrawer() {
        _uiState.update { state ->
            state.copy(
                isDrawerExpanded = false,
                activeAlphabetLetter = null,
                isScrubbingAlphabet = false,
            )
        }
    }

    fun onAlphabetScrub(letter: Char) {
        _uiState.update { state ->
            state.copy(
                isDrawerExpanded = true,
                searchQuery = "",
                activeAlphabetLetter = letter,
                isScrubbingAlphabet = true,
            )
        }
    }

    fun onAlphabetScrubEnd() {
        _uiState.update { state ->
            state.copy(isScrubbingAlphabet = false)
        }
    }

    fun onLaunchApp(app: AppInfo) {
        appRepository.launchApp(app)
        _uiState.update { state ->
            state.copy(
                searchQuery = "",
                isDrawerExpanded = false,
                activeAlphabetLetter = null,
                isScrubbingAlphabet = false,
            )
        }
    }

    fun onSubmitSearch() {
        val firstMatch = _uiState.value.filteredApps.firstOrNull() ?: return
        onLaunchApp(firstMatch)
    }

    private companion object {
        const val DEFAULT_FAVORITES_COUNT = 6
    }
}
