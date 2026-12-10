package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CastMember
import com.example.data.model.EpisodeItem
import com.example.data.model.MovieDetail
import com.example.data.model.MovieItem
import com.example.data.model.WatchProgress
import com.example.ui.components.CinemaErrorState
import com.example.ui.components.PosterArtwork
import com.example.ui.components.PosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSlate
import com.example.ui.theme.CinemaSurfaceHigh
import com.example.ui.theme.MistGray
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.viewmodel.DetailViewModel
import com.example.ui.viewmodel.UiState
import java.util.Locale

@Composable
fun DetailScreen(
    viewModel: DetailViewModel,
    inWatchlist: Boolean,
    savedProgress: WatchProgress?,
    onBack: () -> Unit,
    onPlay: (item: MovieItem, season: Int, episode: Int, episodeTitle: String, startPosMs: Long) -> Unit,
    onToggleWatchlist: (MovieItem) -> Unit,
    onRecommendationClick: (MovieItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val selectedSeason by viewModel.selectedSeason.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CinemaObsidian),
    ) {
        when (val state = detailState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = CinemaCrimson)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                    contentAlignment = Alignment.Center,
                ) {
                    CinemaErrorState(
                        message = state.message,
                        onRetry = viewModel::loadDetail,
                    )
                }
            }

            is UiState.Success -> {
                DetailContent(
                    detail = state.data,
                    selectedSeason = selectedSeason,
                    inWatchlist = inWatchlist,
                    savedProgress = savedProgress,
                    onBack = onBack,
                    onSelectSeason = viewModel::selectSeason,
                    onPlay = onPlay,
                    onToggleWatchlist = onToggleWatchlist,
                    onRecommendationClick = onRecommendationClick,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailContent(
    detail: MovieDetail,
    selectedSeason: Int,
    inWatchlist: Boolean,
    savedProgress: WatchProgress?,
    onBack: () -> Unit,
    onSelectSeason: (Int) -> Unit,
    onPlay: (item: MovieItem, season: Int, episode: Int, episodeTitle: String, startPosMs: Long) -> Unit,
    onToggleWatchlist: (MovieItem) -> Unit,
    onRecommendationClick: (MovieItem) -> Unit,
) {
    val item = detail.item
    val activeSeason = detail.seasons.firstOrNull { it.seasonNumber == selectedSeason }
        ?: detail.seasons.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 36.dp),
    ) {
        // 1. Backdrop + Overlapping Poster Header
        item(key = "detail_header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(330.dp),
            ) {
                PosterArtwork(
                    imageUrl = item.backdropUrl.ifBlank { item.posterUrl },
                    contentDescription = item.title,
                    isBackdrop = true,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to CinemaObsidian.copy(alpha = 0.55f),
                                    0.5f to CinemaObsidian.copy(alpha = 0.25f),
                                    1.0f to CinemaObsidian,
                                )
                            )
                        )
                )

                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(12.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(CinemaObsidian.copy(alpha = 0.65f))
                        .testTag("detail_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        tint = PearlWhite,
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    PosterArtwork(
                        imageUrl = item.posterUrl,
                        contentDescription = item.title,
                        modifier = Modifier
                            .width(104.dp)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.5.dp, OutlineSubtle, RoundedCornerShape(12.dp)),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = CinemaCrimson.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = if (item.isSeries) "SERIAL TV" else "FILM",
                                style = MaterialTheme.typography.labelMedium,
                                color = CinemaCrimson,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = PearlWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (item.rating > 0.0) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = CinemaGold,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = String.format(Locale.US, "%.1f", item.rating),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CinemaGold,
                                    )
                                }
                            }
                            if (item.releaseYear.isNotBlank()) {
                                Text(item.releaseYear, style = MaterialTheme.typography.bodySmall, color = MistGray)
                            }
                            if (item.durationMinutes > 0) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MistGray,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "${item.durationMinutes} mnt",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MistGray,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Primary Action Buttons
        item(key = "detail_actions") {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                val defaultSeason = if (item.isSeries) (savedProgress?.seasonNumber?.toInt()?.takeIf { it > 0 } ?: activeSeason?.seasonNumber ?: 1) else 0
                val defaultEpisode = if (item.isSeries) (savedProgress?.episodeNumber?.toInt()?.takeIf { it > 0 } ?: 1) else 0
                val resumePos = savedProgress?.positionMs ?: 0L
                val playLabel = when {
                    resumePos > 5000L && item.isSeries -> "Lanjutkan S$defaultSeason E$defaultEpisode"
                    resumePos > 5000L -> "Lanjutkan Menonton"
                    item.isSeries -> "Putar S$defaultSeason • Episode $defaultEpisode"
                    else -> "Putar Film"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            val epTitle = if (item.isSeries) "Episode $defaultEpisode" else ""
                            onPlay(item, defaultSeason, defaultEpisode, epTitle, resumePos)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("detail_play_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(playLabel, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { onToggleWatchlist(item) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("detail_watchlist_button"),
                    ) {
                        Icon(
                            imageVector = if (inWatchlist) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                            contentDescription = "Daftar Saya",
                            tint = if (inWatchlist) CinemaGold else PearlWhite,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (inWatchlist) "Tersimpan" else "Simpan",
                            color = PearlWhite,
                        )
                    }
                }

                if (item.genres.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        item.genres.forEach { genre ->
                            Surface(
                                color = CinemaSurfaceHigh,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = genre,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MistGray,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }

                if (item.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MistGray,
                    )
                }
            }
        }

        // 3. Cast Members
        if (detail.cast.isNotEmpty()) {
            item(key = "detail_cast") {
                Spacer(modifier = Modifier.height(14.dp))
                SectionHeader(title = "Pemeran", modifier = Modifier.padding(bottom = 10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(detail.cast, key = { it.name }) { member ->
                        CastChip(member)
                    }
                }
            }
        }

        // 4. Seasons & Episodes (for TV Series)
        if (detail.seasons.isNotEmpty()) {
            item(key = "detail_seasons") {
                Spacer(modifier = Modifier.height(20.dp))
                SectionHeader(
                    title = "Daftar Episode",
                    badge = "${detail.seasons.size} Musim",
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(detail.seasons, key = { it.seasonNumber }) { season ->
                        val selected = season.seasonNumber == (activeSeason?.seasonNumber ?: 1)
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectSeason(season.seasonNumber) },
                            label = { Text("Musim ${season.seasonNumber}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaCrimson,
                                selectedLabelColor = Color.White,
                                containerColor = CinemaSlate,
                                labelColor = MistGray,
                            ),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            val episodes = activeSeason?.episodes.orEmpty()
            items(episodes, key = { "${activeSeason?.seasonNumber}_${it.episodeNumber}" }) { ep ->
                EpisodeRowCard(
                    seasonNumber = activeSeason?.seasonNumber ?: 1,
                    episode = ep,
                    onClick = {
                        onPlay(item, activeSeason?.seasonNumber ?: 1, ep.episodeNumber, ep.title, 0L)
                    },
                )
            }
        }

        // 5. Recommendations
        if (detail.recommendations.isNotEmpty()) {
            item(key = "detail_recommendations") {
                Spacer(modifier = Modifier.height(22.dp))
                SectionHeader(title = "Rekomendasi Serupa", modifier = Modifier.padding(bottom = 10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(detail.recommendations, key = { it.subjectId }) { rec ->
                        PosterCard(
                            item = rec,
                            onClick = { onRecommendationClick(rec) },
                            modifier = Modifier.width(120.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CastChip(member: CastMember) {
    Surface(
        color = CinemaSlate,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .width(140.dp)
            .border(1.dp, OutlineSubtle, RoundedCornerShape(12.dp)),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = member.name,
                style = MaterialTheme.typography.titleSmall,
                color = PearlWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (member.character.isNotBlank()) {
                Text(
                    text = member.character,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun EpisodeRowCard(
    seasonNumber: Int,
    episode: EpisodeItem,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = CinemaSlate,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .border(1.dp, OutlineSubtle, RoundedCornerShape(12.dp))
            .testTag("episode_s${seasonNumber}_e${episode.episodeNumber}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(CinemaCrimson.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Putar episode",
                    tint = CinemaCrimson,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Episode ${episode.episodeNumber}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CinemaGold,
                )
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PearlWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (episode.durationMinutes > 0) {
                Text(
                    text = "${episode.durationMinutes} mnt",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )
            }
        }
    }
}
