package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.UserLibraryRepository
import com.example.data.model.PlaybackInfo
import com.example.data.model.StreamSource
import com.example.data.model.SubtitleTrack
import com.example.data.remote.MovieBoxApiClient
import com.example.data.remote.MovieBoxSettingsStore
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PlayerViewModel(
    private val apiClient: MovieBoxApiClient,
    private val settingsStore: MovieBoxSettingsStore,
    private val libraryRepository: UserLibraryRepository,
    private val subjectId: String,
    private val detailPath: String,
    private val title: String,
    private val posterUrl: String,
    private val backdropUrl: String,
    private val subjectType: Int,
    private val seasonNumber: Int,
    private val episodeNumber: Int,
    private val episodeTitle: String,
) : ViewModel() {

    private val _playbackState = MutableStateFlow<UiState<PlaybackInfo>>(UiState.Loading)
    val playbackState: StateFlow<UiState<PlaybackInfo>> = _playbackState.asStateFlow()

    private val _selectedSource = MutableStateFlow<StreamSource?>(null)
    val selectedSource: StateFlow<StreamSource?> = _selectedSource.asStateFlow()

    private val _selectedSubtitle = MutableStateFlow<SubtitleTrack?>(null)
    val selectedSubtitle: StateFlow<SubtitleTrack?> = _selectedSubtitle.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    init {
        resolveStreams()
    }

    fun resolveStreams() {
        viewModelScope.launch {
            _playbackState.value = UiState.Loading
            val preferredQuality = settingsStore.settingsFlow.first().preferredQuality
            apiClient.fetchPlaybackInfo(
                subjectId = subjectId,
                detailPath = detailPath,
                season = seasonNumber,
                episode = episodeNumber,
            )
                .onSuccess { info ->
                    val preferredSource = info.sources.firstOrNull {
                        it.qualityLabel.contains(preferredQuality, ignoreCase = true)
                    } ?: info.sources.firstOrNull()
                    _selectedSource.value = preferredSource
                    val defaultSub = info.subtitles.firstOrNull {
                        it.language.equals("id", ignoreCase = true) ||
                            it.label.contains("Indonesia", ignoreCase = true)
                    } ?: info.subtitles.firstOrNull {
                        it.language.equals("en", ignoreCase = true)
                    }
                    _selectedSubtitle.value = defaultSub
                    _playbackState.value = UiState.Success(info)
                }
                .onFailure { err ->
                    _playbackState.value = UiState.Error(
                        err.localizedMessage ?: "Gagal mengambil stream MovieBox."
                    )
                }
        }
    }

    fun selectSource(source: StreamSource) {
        _selectedSource.value = source
    }

    fun selectSubtitle(track: SubtitleTrack?) {
        _selectedSubtitle.value = track
    }

    fun setPlaybackSpeed(speed: Float) {
        _playbackSpeed.value = speed
    }

    fun saveWatchProgress(positionMs: Long, durationMs: Long) {
        if (Firebase.auth.currentUser == null) return
        if (positionMs <= 0L) return
        viewModelScope.launch {
            libraryRepository.upsertWatchProgress(
                subjectId = subjectId,
                title = title,
                posterUrl = posterUrl,
                backdropUrl = backdropUrl,
                subjectType = subjectType,
                seasonNumber = seasonNumber,
                episodeNumber = episodeNumber,
                episodeTitle = episodeTitle,
                positionMs = positionMs,
                durationMs = durationMs.coerceAtLeast(positionMs),
                detailPath = detailPath,
            )
        }
    }
}
