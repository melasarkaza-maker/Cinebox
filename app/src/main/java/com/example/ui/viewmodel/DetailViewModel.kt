package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.MovieDetail
import com.example.data.model.MovieItem
import com.example.data.remote.MovieBoxApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DetailViewModel(
    private val apiClient: MovieBoxApiClient,
    private val subjectId: String,
    private val detailPath: String,
    private val initialItem: MovieItem,
) : ViewModel() {

    private val _detailState = MutableStateFlow<UiState<MovieDetail>>(UiState.Loading)
    val detailState: StateFlow<UiState<MovieDetail>> = _detailState.asStateFlow()

    private val _selectedSeason = MutableStateFlow(1)
    val selectedSeason: StateFlow<Int> = _selectedSeason.asStateFlow()

    init {
        loadDetail()
    }

    fun loadDetail() {
        viewModelScope.launch {
            _detailState.value = UiState.Loading
            apiClient.fetchDetail(
                subjectId = subjectId,
                detailPath = detailPath,
                fallbackItem = initialItem,
            )
                .onSuccess { detail ->
                    _detailState.value = UiState.Success(detail)
                    val firstSeason = detail.seasons.firstOrNull()?.seasonNumber ?: 1
                    _selectedSeason.value = firstSeason
                }
                .onFailure { error ->
                    // Surface usable metadata if initialItem has basic info, or show error
                    if (initialItem.title.isNotBlank()) {
                        _detailState.value = UiState.Success(
                            MovieDetail(
                                item = initialItem,
                                activeHost = "Cache lokal",
                            )
                        )
                    } else {
                        _detailState.value = UiState.Error(
                            error.localizedMessage ?: "Gagal memuat detail dari MovieBox."
                        )
                    }
                }
        }
    }

    fun selectSeason(seasonNumber: Int) {
        _selectedSeason.value = seasonNumber
    }
}
