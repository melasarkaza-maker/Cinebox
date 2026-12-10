package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.firebase.GoogleSignInButton
import com.example.data.firebase.signOut
import com.example.data.remote.MovieBoxSettings
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSlate
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.MistGray
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SuccessMint
import com.example.ui.viewmodel.SettingsViewModel
import com.google.firebase.auth.FirebaseUser

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    currentUser: FirebaseUser?,
    onAuthChanged: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val diagnostics by viewModel.diagnostics.collectAsStateWithLifecycle()
    val isTesting by viewModel.isTestingMirrors.collectAsStateWithLifecycle()

    var customProxyInput by remember { mutableStateOf(settings.customProxyUrl) }
    LaunchedEffect(settings.customProxyUrl) {
        customProxyInput = settings.customProxyUrl
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CinemaObsidian)
            .statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                text = "Koneksi MovieBox & Akun",
                style = MaterialTheme.typography.headlineMedium,
                color = PearlWhite,
            )
        }

        // 1. Account Card
        item {
            Surface(
                color = CinemaSlate,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, OutlineSubtle, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Akun Sinkronisasi", style = MaterialTheme.typography.titleMedium, color = PearlWhite)
                    Spacer(modifier = Modifier.height(6.dp))
                    if (currentUser != null) {
                        Text(
                            text = currentUser.displayName ?: "Pengguna Google",
                            style = MaterialTheme.typography.bodyLarge,
                            color = CinemaGold,
                        )
                        if (!currentUser.email.isNullOrBlank()) {
                            Text(
                                text = currentUser.email!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MistGray,
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                signOut(credentialManager, scope) {
                                    onAuthChanged()
                                }
                            },
                            modifier = Modifier.testTag("sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Keluar Akun", color = PearlWhite)
                        }
                    } else {
                        Text(
                            text = "Masuk untuk menyinkronkan Daftar Tonton dan progres film.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistGray,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        GoogleSignInButton(onAuthSuccess = onAuthChanged)
                    }
                }
            }
        }

        // 2. Mirror Server Selector
        item {
            Surface(
                color = CinemaSlate,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, OutlineSubtle, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Server Mirror MovieBox", style = MaterialTheme.typography.titleMedium, color = PearlWhite)
                        Button(
                            onClick = viewModel::runMirrorDiagnostics,
                            enabled = !isTesting,
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                            modifier = Modifier.testTag("test_mirrors_button"),
                        ) {
                            if (isTesting) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Uji Koneksi")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    MovieBoxSettings.BUILT_IN_MIRRORS.forEach { host ->
                        val selected = settings.preferredHost == host
                        val diag = diagnostics.firstOrNull { it.host == host }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewModel.selectHost(host) }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (selected) CinemaCrimson else MistGray,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(host, style = MaterialTheme.typography.bodyLarge, color = PearlWhite)
                                if (diag != null) {
                                    Text(
                                        text = diag.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (diag.reachable) SuccessMint else ErrorCoral,
                                    )
                                }
                            }
                            if (diag != null) {
                                Icon(
                                    imageVector = if (diag.reachable) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (diag.reachable) SuccessMint else ErrorCoral,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Custom Proxy URL (for self-hosted MovieBox-API / Cloudflare Worker proxy)
        item {
            Surface(
                color = CinemaSlate,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, OutlineSubtle, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Proxy / API MovieBox Kustom (Opsional)", style = MaterialTheme.typography.titleMedium, color = PearlWhite)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Jika jaringan memblokir domain MovieBox standar, masukkan URL proxy MovieBox-API kamu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MistGray,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = customProxyInput,
                        onValueChange = { customProxyInput = it },
                        placeholder = { Text("https://moviebox-proxy.example.com", color = SlateMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CinemaCrimson,
                            unfocusedBorderColor = OutlineSubtle,
                            focusedTextColor = PearlWhite,
                            unfocusedTextColor = PearlWhite,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_proxy_input"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { viewModel.saveCustomProxyUrl(customProxyInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                            modifier = Modifier.testTag("save_proxy_button"),
                        ) {
                            Text("Simpan Proxy")
                        }
                        if (settings.customProxyUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    customProxyInput = ""
                                    viewModel.saveCustomProxyUrl("")
                                },
                            ) {
                                Text("Reset", color = PearlWhite)
                            }
                        }
                    }
                }
            }
        }

        // 4. Default Streaming Quality
        item {
            Surface(
                color = CinemaSlate,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, OutlineSubtle, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Kualitas Streaming Default", style = MaterialTheme.typography.titleMedium, color = PearlWhite)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MovieBoxSettings.QUALITY_OPTIONS.forEach { q ->
                            val selected = settings.preferredQuality == q
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectPreferredQuality(q) },
                                label = { Text(q) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CinemaCrimson,
                                    selectedLabelColor = Color.White,
                                    containerColor = CinemaObsidian,
                                    labelColor = MistGray,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}
