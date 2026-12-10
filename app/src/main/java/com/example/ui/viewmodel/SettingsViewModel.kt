package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ConnectionDiagnostic
import com.example.data.remote.MovieBoxApiClient
import com.example.data.remote.MovieBoxSettings
import com.example.data.remote.MovieBoxSettingsStore
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsStore: MovieBoxSettingsStore,
    private val apiClient: MovieBoxApiClient,
) : ViewModel() {

    val settings: StateFlow<MovieBoxSettings> = settingsStore.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = MovieBoxSettings(),
        )

    private val _diagnostics = MutableStateFlow<List<ConnectionDiagnostic>>(emptyList())
    val diagnostics: StateFlow<List<ConnectionDiagnostic>> = _diagnostics.asStateFlow()

    private val _isTestingMirrors = MutableStateFlow(false)
    val isTestingMirrors: StateFlow<Boolean> = _isTestingMirrors.asStateFlow()

    fun selectHost(host: String) {
        viewModelScope.launch {
            settingsStore.setPreferredHost(host)
        }
    }

    fun saveCustomProxyUrl(proxyUrl: String) {
        viewModelScope.launch {
            settingsStore.setCustomProxyUrl(proxyUrl)
        }
    }

    fun selectPreferredQuality(quality: String) {
        viewModelScope.launch {
            settingsStore.setPreferredQuality(quality)
        }
    }

    fun runMirrorDiagnostics() {
        viewModelScope.launch {
            _isTestingMirrors.value = true
            val currentSettings = settings.value
            val hostsToTest = buildList {
                if (currentSettings.customProxyUrl.isNotBlank()) {
                    add(currentSettings.customProxyUrl)
                }
                addAll(MovieBoxSettings.BUILT_IN_MIRRORS)
            }.distinct()

            val results = hostsToTest.map { host ->
                async { apiClient.testHostConnection(host) }
            }.awaitAll()
            _diagnostics.value = results
            _isTestingMirrors.value = false
        }
    }
}
