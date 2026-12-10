package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.data.model.HomeFeed
import com.example.data.model.MovieItem
import com.example.data.model.SectionLayout
import com.example.data.model.WatchProgress
import com.example.ui.components.CinemaErrorState
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.PosterArtwork
import com.example.ui.components.PosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShimmerCatalogPlaceholder
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSlate
import com.example.ui.theme.CinemaSurfaceHigh
import com.example.ui.theme.MistGray
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.SuccessMint
import com.example.ui.viewmodel.HomeFilter
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.UiState
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    watchlistIds: Set<String>,
    continueWatching: List<WatchProgress>,
    onMovieClick: (MovieItem) -> Unit,
    onPlayClick: (MovieItem) -> Unit,
    onContinueClick: (WatchProgress) -> Unit,
    onToggleWatchlist: (MovieItem) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val filteredState by viewModel.filteredItemsState.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CinemaObsidian),
    ) {
        when (val state = homeState) {
            is UiState.Loading -> {
                ShimmerCatalogPlaceholder()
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
                        onRetry = { viewModel.loadHomeFeed() },
                        onOpenSettings = onOpenSettings,
                    )
                }
            }

            is UiState.Success -> {
                HomeFeedContent(
                    feed = state.data,
                    selectedFilter = selectedFilter,
                    filteredState = filteredState,
                    watchlistIds = watchlistIds,
                    continueWatching = continueWatching,
                    onSelectFilter = viewModel::selectFilter,
                    onRefresh = { viewModel.loadHomeFeed(isRefresh = true) },
                    onMovieClick = onMovieClick,
                    onPlayClick = onPlayClick,
                    onContinueClick = onContinueClick,
                    onToggleWatchlist = onToggleWatchlist,
                )
            }
        }
    }
}

@Composable
private fun HomeFeedContent(
    feed: HomeFeed,
    selectedFilter: HomeFilter,
    filteredState: UiState<List<MovieItem>>?,
    watchlistIds: Set<String>,
    continueWatching: List<WatchProgress>,
    onSelectFilter: (HomeFilter) -> Unit,
    onRefresh: () -> Unit,
    onMovieClick: (MovieItem) -> Unit,
    onPlayClick: (MovieItem) -> Unit,
    onContinueClick: (WatchProgress) -> Unit,
    onToggleWatchlist: (MovieItem) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        // 1. Hero Banner Carousel
        if (feed.banners.isNotEmpty()) {
            item(key = "hero_banner") {
                HeroBannerPager(
                    banners = feed.banners,
                    activeHost = feed.activeHost,
                    watchlistIds = watchlistIds,
                    onMovieClick = onMovieClick,
                    onPlayClick = onPlayClick,
                    onToggleWatchlist = onToggleWatchlist,
                    onRefresh = onRefresh,
                )
            }
        }

        // 2. Category / Genre Filter Chips
        item(key = "category_chips") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(HomeFilter.entries, key = { it.name }) { filter ->
                    val selected = filter == selectedFilter
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilter(filter) },
                        label = {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaCrimson,
                            selectedLabelColor = Color.White,
                            containerColor = CinemaSlate,
                            labelColor = MistGray,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = OutlineSubtle,
                            selectedBorderColor = CinemaCrimson,
                        ),
                        modifier = Modifier.testTag("home_filter_${filter.name.lowercase()}"),
                    )
                }
            }
        }

        // 3. Continue Watching Rail
        if (selectedFilter == HomeFilter.ALL && continueWatching.isNotEmpty()) {
            item(key = "continue_watching_header") {
                SectionHeader(
                    title = "Lanjutkan Menonton",
                    badge = "Tersinkron",
                    modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
                )
            }
            item(key = "continue_watching_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(continueWatching, key = { it.id.ifBlank { it.subjectId } }) { prog ->
                        ContinueWatchingCard(
                            progress = prog,
                            onClick = { onContinueClick(prog) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }
        }

        // 4. Filtered Results OR Home Sections
        if (selectedFilter != HomeFilter.ALL && filteredState != null) {
            when (filteredState) {
                is UiState.Loading -> {
                    item(key = "filter_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Memuat ${selectedFilter.label} dari MovieBox...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistGray,
                            )
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "filter_error") {
                        CinemaErrorState(
                            message = filteredState.message,
                            onRetry = { onSelectFilter(selectedFilter) },
                        )
                    }
                }

                is UiState.Success -> {
                    val rows = filteredState.data.chunked(3)
                    item(key = "filter_title") {
                        SectionHeader(
                            title = "Kategori: ${selectedFilter.label}",
                            badge = "${filteredState.data.size} judul",
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                    }
                    items(rows.size, key = { "filtered_row_$it" }) { rowIdx ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            val rowItems = rows[rowIdx]
                            rowItems.forEach { movie ->
                                PosterCard(
                                    item = movie,
                                    onClick = { onMovieClick(movie) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        } else {
            items(feed.sections, key = { it.id }) { section ->
                SectionHeader(
                    title = section.title,
                    badge = if (section.layout == SectionLayout.TOP_CHART) "TOP" else null,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(
                        items = section.items,
                        key = { idx, item -> "${section.id}_${item.subjectId}_$idx" },
                    ) { index, item ->
                        PosterCard(
                            item = item,
                            rankBadge = if (section.layout == SectionLayout.TOP_CHART && index < 10) index + 1 else null,
                            onClick = { onMovieClick(item) },
                            modifier = Modifier.width(126.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun HeroBannerPager(
    banners: List<MovieItem>,
    activeHost: String,
    watchlistIds: Set<String>,
    onMovieClick: (MovieItem) -> Unit,
    onPlayClick: (MovieItem) -> Unit,
    onToggleWatchlist: (MovieItem) -> Unit,
    onRefresh: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { banners.size })

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(430.dp),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val banner = banners[page]
            val inWatchlist = watchlistIds.contains(banner.subjectId)

            Box(modifier = Modifier.fillMaxSize()) {
                PosterArtwork(
                    imageUrl = banner.backdropUrl.ifBlank { banner.posterUrl },
                    contentDescription = banner.title,
                    isBackdrop = true,
                    modifier = Modifier.fillMaxSize(),
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to CinemaObsidian.copy(alpha = 0.65f),
                                    0.45f to Color.Transparent,
                                    0.78f to CinemaObsidian.copy(alpha = 0.85f),
                                    1.0f to CinemaObsidian,
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (banner.rating > 0.0) {
                            Surface(
                                color = CinemaGold.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.border(
                                    1.dp,
                                    CinemaGold.copy(alpha = 0.5f),
                                    RoundedCornerShape(8.dp),
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = CinemaGold,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = String.format(Locale.US, "%.1f", banner.rating),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CinemaGold,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                        if (banner.releaseYear.isNotBlank()) {
                            Text(
                                text = banner.releaseYear,
                                style = MaterialTheme.typography.labelLarge,
                                color = MistGray,
                            )
                        }
                        if (banner.genreLabel.isNotBlank()) {
                            Text(
                                text = "• ${banner.genreLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MistGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = banner.title,
                        style = MaterialTheme.typography.displaySmall,
                        color = PearlWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { onPlayClick(banner) },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hero_play_button"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Putar Sekarang",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        OutlinedButton(
                            onClick = { onToggleWatchlist(banner) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hero_watchlist_button"),
                        ) {
                            Icon(
                                imageVector = if (inWatchlist) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                                contentDescription = null,
                                tint = if (inWatchlist) CinemaGold else PearlWhite,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (inWatchlist) "Tersimpan" else "Daftar Saya",
                                color = PearlWhite,
                            )
                        }

                        OutlinedButton(
                            onClick = { onMovieClick(banner) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hero_detail_button"),
                        ) {
                            Text("Info", color = PearlWhite)
                        }
                    }
                }
            }
        }

        // Top Bar Overlay: Brand & Live MovieBox Host Indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = CinemaCrimson,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LiveTv,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(18.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "CineBox",
                        style = MaterialTheme.typography.titleLarge,
                        color = PearlWhite,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(SuccessMint),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = activeHost.removePrefix("https://").removePrefix("http://"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MistGray,
                        )
                    }
                }
            }

            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(CinemaObsidian.copy(alpha = 0.55f))
                    .testTag("home_refresh_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Muat ulang MovieBox",
                    tint = PearlWhite,
                )
            }
        }

        // Pager Indicator Dots
        if (banners.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                repeat(banners.size) { idx ->
                    val active = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(if (active) 18.dp else 5.dp)
                            .clip(CircleShape)
                            .background(if (active) CinemaCrimson else PearlWhite.copy(alpha = 0.35f)),
                    )
                }
            }
        }
    }
}
