package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.UserLibraryRepository
import com.example.data.model.MovieItem
import com.example.data.model.WatchProgress
import com.example.data.model.WatchlistItem
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LibraryViewModel(
    private val repository: UserLibraryRepository,
    private val currentUserId: String,
) : ViewModel() {

    val watchlistState: StateFlow<UiState<List<WatchlistItem>>> = repository.observeWatchlist(currentUserId)
        .map<List<WatchlistItem>, UiState<List<WatchlistItem>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing watchlist", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat Daftar Saya."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val historyState: StateFlow<UiState<List<WatchProgress>>> = repository.observeWatchHistory(currentUserId)
        .map<List<WatchProgress>, UiState<List<WatchProgress>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing watch history", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat riwayat tontonan."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun toggleWatchlist(item: MovieItem) {
        viewModelScope.launch {
            val currentList = (watchlistState.value as? UiState.Success)?.data.orEmpty()
            val exists = currentList.any { it.subjectId == item.subjectId }
            val result = if (exists) {
                repository.removeFromWatchlist(item.subjectId)
            } else {
                repository.addToWatchlist(item)
            }
            result
                .onSuccess {
                    _actionMessage.value = if (exists) {
                        "Dihapus dari Daftar Saya"
                    } else {
                        "Ditambahkan ke Daftar Saya"
                    }
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Gagal memperbarui Daftar Saya."
                }
        }
    }

    fun removeFromWatchlist(subjectId: String) {
        viewModelScope.launch {
            repository.removeFromWatchlist(subjectId)
                .onSuccess { _actionMessage.value = "Dihapus dari Daftar Saya" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Gagal menghapus item." }
        }
    }

    fun removeFromHistory(historyId: String) {
        viewModelScope.launch {
            repository.removeFromHistory(historyId)
                .onSuccess { _actionMessage.value = "Riwayat tontonan dihapus" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Gagal menghapus riwayat." }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    private companion object {
        const val TAG = "LibraryVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
