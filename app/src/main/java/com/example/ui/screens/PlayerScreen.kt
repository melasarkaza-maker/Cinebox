package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.PlaybackInfo
import com.example.data.model.StreamSource
import com.example.data.model.SubtitleTrack
import com.example.ui.components.CinemaErrorState
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSlate
import com.example.ui.theme.MistGray
import com.example.ui.theme.PearlWhite
import com.example.ui.viewmodel.PlayerViewModel
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import okhttp3.OkHttpClient
import java.util.Locale
import java.util.concurrent.TimeUnit

private enum class PlayerSheetMode {
    QUALITY,
    SUBTITLE,
    SPEED,
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    okHttpClient: OkHttpClient,
    title: String,
    episodeLabel: String,
    startPositionMs: Long,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val selectedSource by viewModel.selectedSource.collectAsStateWithLifecycle()
    val selectedSubtitle by viewModel.selectedSubtitle.collectAsStateWithLifecycle()
    val playbackSpeed by viewModel.playbackSpeed.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = context as? Activity
    var isLandscape by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        when (val state = playbackState) {
            is UiState.Loading -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(color = CinemaCrimson)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Menyiapkan stream MovieBox...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistGray,
                    )
                }
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(12.dp)
                        .size(48.dp)
                        .align(Alignment.TopStart)
                        .testTag("player_loading_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = PearlWhite)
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
                        onRetry = viewModel::resolveStreams,
                        onOpenSettings = onOpenSettings,
                    )
                }
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(12.dp)
                        .size(48.dp)
                        .align(Alignment.TopStart),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = PearlWhite)
                }
            }

            is UiState.Success -> {
                val activeSource = selectedSource ?: state.data.sources.firstOrNull()
                if (activeSource == null) {
                    CinemaErrorState(
                        message = "Tidak ada sumber video yang kompatibel.",
                        onRetry = viewModel::resolveStreams,
                        onOpenSettings = onOpenSettings,
                        modifier = Modifier.align(Alignment.Center),
                    )
                } else {
                    VideoPlayerViewport(
                        playbackInfo = state.data,
                        activeSource = activeSource,
                        selectedSubtitle = selectedSubtitle,
                        playbackSpeed = playbackSpeed,
                        okHttpClient = okHttpClient,
                        title = title,
                        episodeLabel = episodeLabel,
                        startPositionMs = startPositionMs,
                        isLandscape = isLandscape,
                        onToggleLandscape = {
                            isLandscape = !isLandscape
                            activity?.requestedOrientation = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            }
                        },
                        onSelectSource = viewModel::selectSource,
                        onSelectSubtitle = viewModel::selectSubtitle,
                        onSelectSpeed = viewModel::setPlaybackSpeed,
                        onSaveProgress = viewModel::saveWatchProgress,
                        onBack = onBack,
                    )
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@OptIn(UnstableApi::class)
@Composable
private fun VideoPlayerViewport(
    playbackInfo: PlaybackInfo,
    activeSource: StreamSource,
    selectedSubtitle: SubtitleTrack?,
    playbackSpeed: Float,
    okHttpClient: OkHttpClient,
    title: String,
    episodeLabel: String,
    startPositionMs: Long,
    isLandscape: Boolean,
    onToggleLandscape: () -> Unit,
    onSelectSource: (StreamSource) -> Unit,
    onSelectSubtitle: (SubtitleTrack?) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSaveProgress: (positionMs: Long, durationMs: Long) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var showControls by remember { mutableStateOf(true) }
    var activeSheet by remember { mutableStateOf<PlayerSheetMode?>(null) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var playerErrorMsg by remember { mutableStateOf<String?>(null) }
    var currentPosMs by remember { mutableLongStateOf(startPositionMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }

    val exoPlayer = remember(activeSource.url) {
        val dataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
            .setDefaultRequestProperties(activeSource.headers)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build()
    }

    LaunchedEffect(activeSource.url, selectedSubtitle?.url) {
        playerErrorMsg = null
        val resumeAt = currentPosMs.coerceAtLeast(startPositionMs)
        val itemBuilder = MediaItem.Builder().setUri(activeSource.url)
        if (selectedSubtitle != null) {
            val mimeType = if (selectedSubtitle.format.equals("vtt", ignoreCase = true)) {
                MimeTypes.TEXT_VTT
            } else {
                MimeTypes.APPLICATION_SUBRIP
            }
            val subConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(selectedSubtitle.url))
                .setMimeType(mimeType)
                .setLanguage(selectedSubtitle.language)
                .setLabel(selectedSubtitle.label)
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            itemBuilder.setSubtitleConfigurations(listOf(subConfig))
        }
        exoPlayer.setMediaItem(itemBuilder.build())
        if (resumeAt > 0L) {
            exoPlayer.seekTo(resumeAt)
        }
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    LaunchedEffect(playbackSpeed) {
        exoPlayer.setPlaybackSpeed(playbackSpeed)
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) {
                    onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                playerErrorMsg = error.localizedMessage ?: "Gagal memutar stream video."
                isBuffering = false
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Periodic position update & Firestore sync
    LaunchedEffect(exoPlayer) {
        var tick = 0
        while (isActive) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration
            if (dur > 0L) durationMs = dur
            tick++
            if (tick % 30 == 0 && exoPlayer.isPlaying) {
                onSaveProgress(currentPosMs, durationMs)
            }
            delay(500L)
        }
    }

    // Auto-hide controls
    LaunchedEffect(showControls, isPlaying) {
        if (showControls && isPlaying) {
            delay(3800L)
            showControls = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { showControls = !showControls },
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = exoPlayer
                    this.resizeMode = resizeMode
                }
            },
            update = { view ->
                view.player = exoPlayer
                view.resizeMode = resizeMode
            },
            modifier = Modifier.fillMaxSize(),
        )

        if (isBuffering && playerErrorMsg == null) {
            CircularProgressIndicator(
                color = CinemaCrimson,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        if (playerErrorMsg != null) {
            Surface(
                color = CinemaObsidian.copy(alpha = 0.88f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = playerErrorMsg ?: "Pemutaran terhenti",
                        style = MaterialTheme.typography.bodyLarge,
                        color = PearlWhite,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    TextButton(
                        onClick = {
                            playerErrorMsg = null
                            exoPlayer.prepare()
                            exoPlayer.play()
                        },
                    ) {
                        Text("Muat Ulang Stream", color = CinemaCrimson)
                    }
                }
            }
        }

        // Custom Cinema HUD Controls
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("player_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali",
                            tint = PearlWhite,
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = PearlWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (episodeLabel.isNotBlank()) {
                            Text(
                                text = episodeLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = CinemaGold,
                            )
                        }
                    }
                    Surface(
                        color = CinemaCrimson.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = activeSource.qualityLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                // Center Play / Pause / Seek 10s
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)) },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .testTag("player_rewind_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Replay10,
                            contentDescription = "Mundur 10 detik",
                            tint = PearlWhite,
                            modifier = Modifier.size(30.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        },
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(CinemaCrimson)
                            .testTag("player_play_pause_button"),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Jeda" else "Putar",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            val target = exoPlayer.currentPosition + 10_000L
                            exoPlayer.seekTo(if (durationMs > 0L) target.coerceAtMost(durationMs) else target)
                        },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .testTag("player_forward_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Forward10,
                            contentDescription = "Maju 10 detik",
                            tint = PearlWhite,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }

                // Bottom Bar: Slider + Action Buttons
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = formatDuration(currentPosMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = PearlWhite,
                        )
                        Slider(
                            value = if (durationMs > 0L) (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                            onValueChange = { fraction ->
                                if (durationMs > 0L) {
                                    exoPlayer.seekTo((fraction * durationMs).toLong())
                                }
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = CinemaCrimson,
                                activeTrackColor = CinemaCrimson,
                                inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp),
                        )
                        Text(
                            text = formatDuration(durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = MistGray,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = { activeSheet = PlayerSheetMode.QUALITY },
                                modifier = Modifier.testTag("player_quality_button"),
                            ) {
                                Icon(Icons.Rounded.HighQuality, contentDescription = null, tint = PearlWhite, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(activeSource.qualityLabel, color = PearlWhite)
                            }
                            TextButton(
                                onClick = { activeSheet = PlayerSheetMode.SUBTITLE },
                                modifier = Modifier.testTag("player_subtitle_button"),
                            ) {
                                Icon(Icons.Rounded.ClosedCaption, contentDescription = null, tint = PearlWhite, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(selectedSubtitle?.language?.uppercase() ?: "Sub", color = PearlWhite)
                            }
                            TextButton(
                                onClick = { activeSheet = PlayerSheetMode.SPEED },
                                modifier = Modifier.testTag("player_speed_button"),
                            ) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, tint = PearlWhite, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${playbackSpeed}x", color = PearlWhite)
                            }
                        }

                        Row {
                            IconButton(
                                onClick = {
                                    resizeMode = if (resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FIT) {
                                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                    } else {
                                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    }
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.Rounded.AspectRatio, contentDescription = "Mode layar", tint = PearlWhite)
                            }
                            IconButton(
                                onClick = onToggleLandscape,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("player_fullscreen_button"),
                            ) {
                                Icon(
                                    imageVector = if (isLandscape) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                    contentDescription = "Layar penuh",
                                    tint = PearlWhite,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (activeSheet != null) {
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            containerColor = CinemaSlate,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                when (activeSheet) {
                    PlayerSheetMode.QUALITY -> {
                        Text("Kualitas Video MovieBox", style = MaterialTheme.typography.titleLarge, color = PearlWhite)
                        Spacer(modifier = Modifier.height(12.dp))
                        playbackInfo.sources.forEach { src ->
                            val selected = src.url == activeSource.url
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onSelectSource(src)
                                        activeSheet = null
                                    }
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = listOfNotNull(src.qualityLabel, src.format.uppercase(), src.sizeLabel.takeIf { it.isNotBlank() }).joinToString(" • "),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (selected) CinemaCrimson else PearlWhite,
                                )
                                if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = CinemaCrimson)
                            }
                        }
                    }

                    PlayerSheetMode.SUBTITLE -> {
                        Text("Subtitle / Teks", style = MaterialTheme.typography.titleLarge, color = PearlWhite)
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSelectSubtitle(null)
                                    activeSheet = null
                                }
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Matikan Subtitle", color = if (selectedSubtitle == null) CinemaCrimson else PearlWhite)
                            if (selectedSubtitle == null) Icon(Icons.Rounded.Check, contentDescription = null, tint = CinemaCrimson)
                        }
                        if (playbackInfo.subtitles.isEmpty()) {
                            Text(
                                text = "Tidak ada track subtitle eksternal untuk judul ini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MistGray,
                                modifier = Modifier.padding(12.dp),
                            )
                        } else {
                            playbackInfo.subtitles.forEach { sub ->
                                val selected = sub.url == selectedSubtitle?.url
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onSelectSubtitle(sub)
                                            activeSheet = null
                                        }
                                        .padding(horizontal = 12.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(sub.label, color = if (selected) CinemaCrimson else PearlWhite)
                                    if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = CinemaCrimson)
                                }
                            }
                        }
                    }

                    PlayerSheetMode.SPEED -> {
                        Text("Kecepatan Putar", style = MaterialTheme.typography.titleLarge, color = PearlWhite)
                        Spacer(modifier = Modifier.height(12.dp))
                        listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                            val selected = spd == playbackSpeed
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onSelectSpeed(spd)
                                        activeSheet = null
                                    }
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("${spd}x", color = if (selected) CinemaCrimson else PearlWhite)
                                if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = CinemaCrimson)
                            }
                        }
                    }

                    null -> Unit
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSeconds = TimeUnit.MILLISECONDS.toSeconds(ms)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
