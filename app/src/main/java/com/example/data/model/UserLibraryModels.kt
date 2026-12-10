package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class WatchlistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val title: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val subjectType: Long = 1L,
    val releaseYear: String = "",
    val rating: Double = 0.0,
    val detailPath: String = "",
    val genreLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toMovieItem(): MovieItem = MovieItem(
        subjectId = subjectId,
        title = title,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        releaseYear = releaseYear,
        rating = rating,
        genres = if (genreLabel.isBlank()) emptyList() else genreLabel.split(" • ", ", ").filter { it.isNotBlank() },
        subjectType = subjectType.toInt(),
        detailPath = detailPath,
    )
}

@Keep
@IgnoreExtraProperties
data class WatchProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val title: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val subjectType: Long = 1L,
    val seasonNumber: Long = 0L,
    val episodeNumber: Long = 0L,
    val episodeTitle: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val detailPath: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}
