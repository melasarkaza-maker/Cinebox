package com.example.data.remote

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.movieBoxDataStore by preferencesDataStore(name = "moviebox_settings")

data class MovieBoxSettings(
    val preferredHost: String = DEFAULT_HOST,
    val customProxyUrl: String = "",
    val preferredQuality: String = "1080P",
) {
    companion object {
        const val DEFAULT_HOST = "https://h5.aoneroom.com"
        val BUILT_IN_MIRRORS = listOf(
            "https://h5.aoneroom.com",
            "https://h5-api.aoneroom.com",
            "https://movieboxapp.in",
            "https://h5.inmoviebox.com",
        )
        val QUALITY_OPTIONS = listOf("1080P", "720P", "480P", "360P")
    }
}

class MovieBoxSettingsStore(private val context: Context) {
    private val keyPreferredHost = stringPreferencesKey("preferred_host")
    private val keyCustomProxyUrl = stringPreferencesKey("custom_proxy_url")
    private val keyPreferredQuality = stringPreferencesKey("preferred_quality")

    val settingsFlow: Flow<MovieBoxSettings> = context.movieBoxDataStore.data.map { prefs ->
        MovieBoxSettings(
            preferredHost = prefs[keyPreferredHost]?.takeIf { it.isNotBlank() } ?: MovieBoxSettings.DEFAULT_HOST,
            customProxyUrl = prefs[keyCustomProxyUrl].orEmpty().trim(),
            preferredQuality = prefs[keyPreferredQuality]?.takeIf { it.isNotBlank() } ?: "1080P",
        )
    }

    suspend fun setPreferredHost(host: String) {
        val normalized = normalizeUrl(host)
        context.movieBoxDataStore.edit { prefs ->
            prefs[keyPreferredHost] = normalized.ifBlank { MovieBoxSettings.DEFAULT_HOST }
        }
    }

    suspend fun setCustomProxyUrl(proxyUrl: String) {
        val normalized = normalizeUrl(proxyUrl)
        context.movieBoxDataStore.edit { prefs ->
            prefs[keyCustomProxyUrl] = normalized
        }
    }

    suspend fun setPreferredQuality(quality: String) {
        context.movieBoxDataStore.edit { prefs ->
            prefs[keyPreferredQuality] = quality
        }
    }

    private fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isBlank()) return ""
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }
}
