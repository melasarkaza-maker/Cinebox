package com.example.data.model

enum class MediaType(val code: Int, val label: String) {
    MOVIE(1, "Film"),
    SERIES(2, "Serial TV");

    companion object {
        fun fromCode(code: Int): MediaType =
            entries.firstOrNull { it.code == code } ?: MOVIE
    }
}

data class MovieItem(
    val subjectId: String,
    val title: String,
    val description: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val releaseYear: String = "",
    val rating: Double = 0.0,
    val durationMinutes: Int = 0,
    val country: String = "",
    val genres: List<String> = emptyList(),
    val subjectType: Int = MediaType.MOVIE.code,
    val detailPath: String = "",
) {
    val isSeries: Boolean
        get() = subjectType == MediaType.SERIES.code

    val genreLabel: String
        get() = genres.take(3).joinToString(" • ")
}

enum class SectionLayout {
    HERO,
    ROW,
    TOP_CHART,
}

data class HomeSection(
    val id: String,
    val title: String,
    val layout: SectionLayout = SectionLayout.ROW,
    val items: List<MovieItem>,
)

data class HomeFeed(
    val banners: List<MovieItem>,
    val sections: List<HomeSection>,
    val activeHost: String,
)

data class EpisodeItem(
    val episodeNumber: Int,
    val title: String,
    val durationMinutes: Int = 0,
    val thumbnailUrl: String = "",
)

data class SeasonItem(
    val seasonNumber: Int,
    val episodeCount: Int,
    val episodes: List<EpisodeItem> = emptyList(),
)

data class CastMember(
    val name: String,
    val character: String = "",
    val avatarUrl: String = "",
)

data class MovieDetail(
    val item: MovieItem,
    val seasons: List<SeasonItem> = emptyList(),
    val cast: List<CastMember> = emptyList(),
    val recommendations: List<MovieItem> = emptyList(),
    val trailerUrl: String? = null,
    val activeHost: String = "",
)

data class StreamSource(
    val id: String,
    val qualityLabel: String,
    val url: String,
    val format: String = "mp4",
    val sizeLabel: String = "",
    val headers: Map<String, String> = emptyMap(),
)

data class SubtitleTrack(
    val id: String,
    val language: String,
    val label: String,
    val url: String,
    val format: String = "srt",
)

data class PlaybackInfo(
    val sources: List<StreamSource>,
    val subtitles: List<SubtitleTrack> = emptyList(),
    val activeHost: String = "",
)

data class ConnectionDiagnostic(
    val host: String,
    val reachable: Boolean,
    val latencyMs: Long,
    val message: String,
)
