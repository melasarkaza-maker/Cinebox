package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.MovieItem
import com.example.ui.components.CinemaErrorState
import com.example.ui.components.PosterCard
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSlate
import com.example.ui.theme.CinemaSurfaceHigh
import com.example.ui.theme.MistGray
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.viewmodel.SearchTypeFilter
import com.example.ui.viewmodel.SearchViewModel
import com.example.ui.viewmodel.UiState

private val POPULAR_SEARCH_CHIPS = listOf(
    "Dune",
    "Severance",
    "Avengers",
    "One Piece",
    "Oppenheimer",
    "Interstellar",
    "Solo Leveling",
)

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onMovieClick: (MovieItem) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val typeFilter by viewModel.typeFilter.collectAsStateWithLifecycle()
    val resultsState by viewModel.resultsState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CinemaObsidian)
            .statusBarsPadding(),
    ) {
        Text(
            text = "Cari di MovieBox",
            style = MaterialTheme.typography.headlineMedium,
            color = PearlWhite,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )

        OutlinedTextField(
            value = query,
            onValueChange = viewModel::onQueryChanged,
            placeholder = {
                Text("Judul film, serial TV, atau anime...", color = SlateMuted)
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = MistGray)
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { viewModel.onQueryChanged("") },
                        modifier = Modifier.testTag("clear_search_button"),
                    ) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Hapus pencarian", tint = MistGray)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CinemaSlate,
                unfocusedContainerColor = CinemaSlate,
                focusedBorderColor = CinemaCrimson,
                unfocusedBorderColor = OutlineSubtle,
                focusedTextColor = PearlWhite,
                unfocusedTextColor = PearlWhite,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("search_input"),
        )

        // Type Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchTypeFilter.entries.forEach { filter ->
                val selected = filter == typeFilter
                FilterChip(
                    selected = selected,
                    onClick = { viewModel.onTypeFilterChanged(filter) },
                    label = { Text(filter.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CinemaCrimson,
                        selectedLabelColor = Color.White,
                        containerColor = CinemaSlate,
                        labelColor = MistGray,
                    ),
                    modifier = Modifier.testTag("search_type_${filter.name.lowercase()}"),
                )
            }
        }

        if (query.isBlank()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(POPULAR_SEARCH_CHIPS) { chip ->
                    SuggestionChip(
                        onClick = { viewModel.onQueryChanged(chip) },
                        label = { Text(chip, color = PearlWhite) },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = CinemaSurfaceHigh,
                        ),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        when (val state = resultsState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = CinemaCrimson,
                        modifier = Modifier.size(38.dp),
                    )
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CinemaErrorState(
                        message = state.message,
                        onRetry = viewModel::retry,
                        onOpenSettings = onOpenSettings,
                    )
                }
            }

            is UiState.Success -> {
                val items = state.data
                if (items.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (query.isBlank()) {
                                "Belum ada rekomendasi populer yang dimuat."
                            } else {
                                "Tidak ditemukan hasil untuk \"$query\" di MovieBox."
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MistGray,
                        )
                    }
                } else {
                    Text(
                        text = if (query.isBlank()) "Populer Sekarang" else "Hasil Pencarian (${items.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MistGray,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 110.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(items, key = { it.subjectId }) { item ->
                            PosterCard(
                                item = item,
                                onClick = { onMovieClick(item) },
                            )
                        }
                    }
                }
            }
        }
    }
}
