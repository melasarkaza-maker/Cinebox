package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.MediaType
import com.example.data.model.MovieItem
import com.example.data.remote.MovieBoxApiClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class SearchTypeFilter(val label: String, val code: Int) {
    ALL("Semua", 0),
    MOVIE("Film", MediaType.MOVIE.code),
    SERIES("Serial TV", MediaType.SERIES.code),
}

class SearchViewModel(
    private val apiClient: MovieBoxApiClient,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _typeFilter = MutableStateFlow(SearchTypeFilter.ALL)
    val typeFilter: StateFlow<SearchTypeFilter> = _typeFilter.asStateFlow()

    private val _resultsState = MutableStateFlow<UiState<List<MovieItem>>>(UiState.Loading)
    val resultsState: StateFlow<UiState<List<MovieItem>>> = _resultsState.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            loadTrending()
        }
    }

    fun onQueryChanged(newQuery: String) {
        _query.value = newQuery
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (newQuery.isBlank()) {
                loadTrending()
            } else {
                delay(350L)
                executeSearch(newQuery, _typeFilter.value.code)
            }
        }
    }

    fun onTypeFilterChanged(filter: SearchTypeFilter) {
        _typeFilter.value = filter
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (_query.value.isBlank()) {
                loadTrending()
            } else {
                executeSearch(_query.value, filter.code)
            }
        }
    }

    fun retry() {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (_query.value.isBlank()) {
                loadTrending()
            } else {
                executeSearch(_query.value, _typeFilter.value.code)
            }
        }
    }

    private suspend fun loadTrending() {
        _resultsState.value = UiState.Loading
        apiClient.fetchTrending(page = 1, subjectType = _typeFilter.value.code)
            .onSuccess { items ->
                _resultsState.value = UiState.Success(items)
            }
            .onFailure { err ->
                _resultsState.value = UiState.Error(
                    err.localizedMessage ?: "Gagal memuat daftar populer MovieBox."
                )
            }
    }

    private suspend fun executeSearch(q: String, subjectType: Int) {
        _resultsState.value = UiState.Loading
        apiClient.search(query = q, subjectType = subjectType)
            .onSuccess { items ->
                val filtered = if (subjectType == 0) items else items.filter { it.subjectType == subjectType }
                _resultsState.value = UiState.Success(filtered)
            }
            .onFailure { err ->
                _resultsState.value = UiState.Error(
                    err.localizedMessage ?: "Pencarian di MovieBox gagal."
                )
            }
    }
}
