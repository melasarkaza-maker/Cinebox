package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.HomeFeed
import com.example.data.model.HomeSection
import com.example.data.model.MediaType
import com.example.data.model.MovieItem
import com.example.data.model.SectionLayout
import com.example.data.remote.MovieBoxApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class HomeFilter(val label: String, val subjectType: Int, val queryHint: String?) {
    ALL("Semua", 0, null),
    MOVIES("Film", MediaType.MOVIE.code, null),
    SERIES("Serial TV", MediaType.SERIES.code, null),
    ACTION("Aksi", 0, "action"),
    SCIFI("Sci-Fi", 0, "sci-fi"),
    DRAMA("Drama", 0, "drama"),
    HORROR("Horor", 0, "horror"),
    ANIME("Anime", 0, "anime"),
}

class HomeViewModel(
    private val apiClient: MovieBoxApiClient,
) : ViewModel() {

    private val _homeState = MutableStateFlow<UiState<HomeFeed>>(UiState.Loading)
    val homeState: StateFlow<UiState<HomeFeed>> = _homeState.asStateFlow()

    private val _selectedFilter = MutableStateFlow(HomeFilter.ALL)
    val selectedFilter: StateFlow<HomeFilter> = _selectedFilter.asStateFlow()

    private val _filteredItemsState = MutableStateFlow<UiState<List<MovieItem>>?>(null)
    val filteredItemsState: StateFlow<UiState<List<MovieItem>>?> = _filteredItemsState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        loadHomeFeed()
    }

    fun loadHomeFeed(isRefresh: Boolean = false) {
        viewModelScope.launch {
            if (isRefresh) {
                _isRefreshing.value = true
            } else {
                _homeState.value = UiState.Loading
            }
            apiClient.fetchHomeFeed()
                .onSuccess { feed ->
                    _homeState.value = UiState.Success(feed)
                }
                .onFailure { error ->
                    _homeState.value = UiState.Error(
                        error.localizedMessage ?: "Tidak dapat terhubung ke server MovieBox."
                    )
                }
            _isRefreshing.value = false
        }
    }

    fun selectFilter(filter: HomeFilter) {
        _selectedFilter.value = filter
        if (filter == HomeFilter.ALL) {
            _filteredItemsState.value = null
            return
        }

        viewModelScope.launch {
            _filteredItemsState.value = UiState.Loading
            val currentFeed = (_homeState.value as? UiState.Success)?.data
            val localMatches = currentFeed?.sections
                ?.flatMap { it.items }
                ?.distinctBy { it.subjectId }
                ?.filter { item ->
                    when {
                        filter.subjectType != 0 -> item.subjectType == filter.subjectType
                        filter.queryHint != null -> item.genres.any {
                            it.contains(filter.queryHint, ignoreCase = true)
                        } || item.title.contains(filter.queryHint, ignoreCase = true)
                        else -> true
                    }
                }.orEmpty()

            val remoteResult = if (filter.queryHint != null) {
                apiClient.search(filter.queryHint, subjectType = 0)
            } else {
                apiClient.fetchTrending(page = 1, subjectType = filter.subjectType)
            }

            remoteResult
                .onSuccess { remoteItems ->
                    val merged = (remoteItems + localMatches).distinctBy { it.subjectId }
                    _filteredItemsState.value = UiState.Success(merged)
                }
                .onFailure { err ->
                    if (localMatches.isNotEmpty()) {
                        _filteredItemsState.value = UiState.Success(localMatches)
                    } else {
                        _filteredItemsState.value = UiState.Error(
                            err.localizedMessage ?: "Gagal memuat kategori ${filter.label}"
                        )
                    }
                }
        }
    }
}
