package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.firebase.GoogleSignInButton
import com.example.data.model.MovieItem
import com.example.data.model.WatchProgress
import com.example.data.model.WatchlistItem
import com.example.ui.components.PosterArtwork
import com.example.ui.components.PosterCard
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSlate
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.MistGray
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PearlWhite
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.UiState

@Composable
fun LibrarySignInGate(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CinemaObsidian)
            .statusBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_watchlist_1796942696923),
            contentDescription = "Koleksi Daftar Tonton",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(240.dp)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(20.dp)),
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Simpan & Sinkronkan Tontonan",
            style = MaterialTheme.typography.headlineSmall,
            color = PearlWhite,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Masuk dengan Google untuk menyimpan Daftar Tonton dan melanjutkan progres film MovieBox di semua perangkat.",
            style = MaterialTheme.typography.bodyMedium,
            color = MistGray,
            textAlign = TextAlign.Center,
        )
        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = errorMessage!!,
                style = MaterialTheme.typography.bodySmall,
                color = ErrorCoral,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(modifier = Modifier.height(22.dp))
        GoogleSignInButton(
            onAuthSuccess = {
                errorMessage = null
                onAuthSuccess()
            },
            onAuthError = { msg -> errorMessage = msg },
            modifier = Modifier.height(50.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthenticatedLibraryScreen(
    viewModel: LibraryViewModel,
    userDisplayName: String,
    onMovieClick: (MovieItem) -> Unit,
    onResumeClick: (WatchProgress) -> Unit,
    modifier: Modifier = Modifier,
) {
    val watchlistState by viewModel.watchlistState.collectAsStateWithLifecycle()
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CinemaObsidian)
            .statusBarsPadding(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Koleksi Saya",
                style = MaterialTheme.typography.headlineMedium,
                color = PearlWhite,
            )
            if (userDisplayName.isNotBlank()) {
                Text(
                    text = "Tersinkron untuk $userDisplayName",
                    style = MaterialTheme.typography.bodySmall,
                    color = CinemaGold,
                )
            }
        }

        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = CinemaObsidian,
            contentColor = CinemaCrimson,
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Daftar Tonton") },
                modifier = Modifier.testTag("tab_watchlist"),
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Riwayat Tonton") },
                modifier = Modifier.testTag("tab_history"),
            )
        }

        if (selectedTab == 0) {
            WatchlistTabContent(
                state = watchlistState,
                onMovieClick = onMovieClick,
                onRemove = viewModel::removeFromWatchlist,
            )
        } else {
            HistoryTabContent(
                state = historyState,
                onResumeClick = onResumeClick,
                onRemove = viewModel::removeFromHistory,
            )
        }
    }
}

@Composable
private fun WatchlistTabContent(
    state: UiState<List<WatchlistItem>>,
    onMovieClick: (MovieItem) -> Unit,
    onRemove: (String) -> Unit,
) {
    when (state) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CinemaCrimson)
            }
        }

        is UiState.Error -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(state.message, color = ErrorCoral, textAlign = TextAlign.Center)
            }
        }

        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptyLibraryState(
                    title = "Daftar Tonton Masih Kosong",
                    subtitle = "Ketuk ikon simpan pada film atau serial MovieBox favoritmu untuk menontonnya nanti.",
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(116.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.data, key = { it.id.ifBlank { it.subjectId } }) { item ->
                        Box {
                            val movie = item.toMovieItem()
                            PosterCard(
                                item = movie,
                                onClick = { onMovieClick(movie) },
                            )
                            IconButton(
                                onClick = { onRemove(item.subjectId) },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(2.dp)
                                    .size(48.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.BookmarkRemove,
                                    contentDescription = "Hapus dari Daftar Saya",
                                    tint = PearlWhite,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryTabContent(
    state: UiState<List<WatchProgress>>,
    onResumeClick: (WatchProgress) -> Unit,
    onRemove: (String) -> Unit,
) {
    when (state) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CinemaCrimson)
            }
        }

        is UiState.Error -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(state.message, color = ErrorCoral, textAlign = TextAlign.Center)
            }
        }

        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptyLibraryState(
                    title = "Belum Ada Riwayat Tontonan",
                    subtitle = "Film dan episode yang kamu putar di MovieBox akan tercatat otomatis di sini.",
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.data, key = { it.id.ifBlank { it.subjectId } }) { progress ->
                        Surface(
                            onClick = { onResumeClick(progress) },
                            color = CinemaSlate,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, OutlineSubtle, RoundedCornerShape(14.dp)),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PosterArtwork(
                                    imageUrl = progress.posterUrl.ifBlank { progress.backdropUrl },
                                    contentDescription = progress.title,
                                    modifier = Modifier
                                        .width(72.dp)
                                        .aspectRatio(2f / 3f)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = progress.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PearlWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val sub = if (progress.subjectType == 2L && progress.episodeNumber > 0L) {
                                        "Musim ${progress.seasonNumber} • Episode ${progress.episodeNumber}"
                                    } else {
                                        "Film"
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CinemaGold,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { progress.progressFraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp)),
                                        color = CinemaCrimson,
                                        trackColor = Color.White.copy(alpha = 0.2f),
                                    )
                                }
                                IconButton(
                                    onClick = { onResumeClick(progress) },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Putar", tint = CinemaCrimson)
                                }
                                IconButton(
                                    onClick = { onRemove(progress.id.ifBlank { progress.subjectId }) },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus riwayat", tint = MistGray)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryState(
    title: String,
    subtitle: String,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_watchlist_1796942696923),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(200.dp)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(16.dp)),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = PearlWhite,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MistGray,
            textAlign = TextAlign.Center,
        )
    }
}
