package com.example.data.remote

import com.example.data.model.CastMember
import com.example.data.model.ConnectionDiagnostic
import com.example.data.model.EpisodeItem
import com.example.data.model.HomeFeed
import com.example.data.model.HomeSection
import com.example.data.model.MediaType
import com.example.data.model.MovieDetail
import com.example.data.model.MovieItem
import com.example.data.model.PlaybackInfo
import com.example.data.model.SeasonItem
import com.example.data.model.SectionLayout
import com.example.data.model.StreamSource
import com.example.data.model.SubtitleTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class MovieBoxApiClient(
    private val settingsStore: MovieBoxSettingsStore,
) {
    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private suspend fun candidateHosts(): List<String> {
        val settings = settingsStore.settingsFlow.first()
        val ordered = linkedSetOf<String>()
        if (settings.customProxyUrl.isNotBlank()) {
            ordered.add(settings.customProxyUrl.trimEnd('/'))
        }
        if (settings.preferredHost.isNotBlank()) {
            ordered.add(settings.preferredHost.trimEnd('/'))
        }
        MovieBoxSettings.BUILT_IN_MIRRORS.forEach { ordered.add(it.trimEnd('/')) }
        return ordered.toList()
    }

    suspend fun fetchHomeFeed(): Result<HomeFeed> = withContext(Dispatchers.IO) {
        val hosts = candidateHosts()
        var lastError: Throwable? = null
        for (host in hosts) {
            val paths = listOf(
                "$host/wefeed-h5-bff/web/home",
                "$host/wefeed-h5api-bff/home",
                "$host/home",
            )
            for (url in paths) {
                try {
                    val body = executeGet(url, host)
                    val feed = parseHomeFeed(body, host)
                    if (feed.banners.isNotEmpty() || feed.sections.isNotEmpty()) {
                        return@withContext Result.success(feed)
                    }
                } catch (t: Throwable) {
                    lastError = t
                }
            }
            // Fallback to trending endpoint on the same host if /home returned empty
            val trendingPaths = listOf(
                "$host/wefeed-h5-bff/web/subject/trending?page=1&perPage=24",
                "$host/home/trending",
            )
            for (url in trendingPaths) {
                try {
                    val body = executeGet(url, host)
                    val items = extractItemList(JSONObject(body))
                    if (items.isNotEmpty()) {
                        return@withContext Result.success(
                            HomeFeed(
                                banners = items.take(5),
                                sections = listOf(
                                    HomeSection(
                                        id = "trending",
                                        title = "Sedang Tren di MovieBox",
                                        layout = SectionLayout.TOP_CHART,
                                        items = items,
                                    )
                                ),
                                activeHost = host,
                            )
                        )
                    }
                } catch (t: Throwable) {
                    lastError = t
                }
            }
        }
        Result.failure(lastError ?: IllegalStateException("Semua mirror MovieBox tidak dapat dijangkau"))
    }

    suspend fun fetchTrending(page: Int = 1, subjectType: Int = 0): Result<List<MovieItem>> = withContext(Dispatchers.IO) {
        val hosts = candidateHosts()
        var lastError: Throwable? = null
        for (host in hosts) {
            val urls = listOf(
                "$host/wefeed-h5-bff/web/subject/trending?page=$page&perPage=20&subjectType=$subjectType",
                "$host/home/trending",
                "$host/movies?page=$page",
            )
            for (url in urls) {
                try {
                    val body = executeGet(url, host)
                    val root = JSONObject(body)
                    val items = extractItemList(root)
                    if (items.isNotEmpty()) {
                        val filtered = if (subjectType == 0) items else items.filter { it.subjectType == subjectType }
                        return@withContext Result.success(filtered.ifEmpty { items })
                    }
                } catch (t: Throwable) {
                    lastError = t
                }
            }
        }
        Result.failure(lastError ?: IllegalStateException("Gagal memuat daftar tren MovieBox"))
    }

    suspend fun search(
        query: String,
        subjectType: Int = 0,
        page: Int = 1,
    ): Result<List<MovieItem>> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return@withContext Result.success(emptyList())

        val hosts = candidateHosts()
        val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
        var lastError: Throwable? = null

        for (host in hosts) {
            val postPayload = JSONObject().apply {
                put("keyword", cleanQuery)
                put("page", page)
                put("perPage", 24)
                put("subjectType", subjectType)
            }.toString()

            val postUrls = listOf(
                "$host/wefeed-h5-bff/web/subject/search",
                "$host/wefeed-h5api-bff/subject/search",
            )
            for (url in postUrls) {
                try {
                    val body = executePost(url, postPayload, host)
                    val items = extractItemList(JSONObject(body))
                    if (items.isNotEmpty()) {
                        return@withContext Result.success(items)
                    }
                } catch (t: Throwable) {
                    lastError = t
                }
            }

            val getUrls = listOf(
                "$host/wefeed-h5-bff/web/subject/search?keyword=$encoded&page=$page&perPage=24&subjectType=$subjectType",
                "$host/search?q=$encoded",
            )
            for (url in getUrls) {
                try {
                    val body = executeGet(url, host)
                    val items = extractItemList(JSONObject(body))
                    if (items.isNotEmpty()) {
                        return@withContext Result.success(items)
                    }
                } catch (t: Throwable) {
                    lastError = t
                }
            }
        }
        Result.failure(lastError ?: IllegalStateException("Pencarian MovieBox gagal"))
    }

    suspend fun fetchDetail(
        subjectId: String,
        detailPath: String = "",
        fallbackItem: MovieItem? = null,
    ): Result<MovieDetail> = withContext(Dispatchers.IO) {
        val hosts = candidateHosts()
        var lastError: Throwable? = null
        val encodedId = URLEncoder.encode(subjectId, "UTF-8")
        val encodedPath = URLEncoder.encode(detailPath, "UTF-8")

        for (host in hosts) {
            val detailUrls = buildList {
                if (detailPath.isNotBlank()) {
                    add("$host/wefeed-h5api-bff/detail?detailPath=$encodedPath")
                }
                add("$host/wefeed-h5-bff/web/subject/detail?subjectId=$encodedId&detailPath=$encodedPath")
                add("$host/wefeed-h5-bff/web/subject/detail-rec?subjectId=$encodedId&page=1&perPage=12")
            }

            for (url in detailUrls) {
                try {
                    val body = executeGet(url, host)
                    val parsed = parseDetailResponse(body, subjectId, detailPath, fallbackItem, host)
                    if (parsed != null) {
                        val enriched = if (parsed.recommendations.isEmpty()) {
                            val recs = runCatching {
                                val recBody = executeGet(
                                    "$host/wefeed-h5-bff/web/subject/detail-rec?subjectId=$encodedId&page=1&perPage=12",
                                    host,
                                )
                                extractItemList(JSONObject(recBody))
                            }.getOrDefault(emptyList())
                            parsed.copy(recommendations = recs)
                        } else {
                            parsed
                        }
                        return@withContext Result.success(enriched)
                    }
                } catch (t: Throwable) {
                    lastError = t
                }
            }

            // Try proxy /episodes/{subjectId} endpoint if available
            try {
                val epBody = executeGet("$host/episodes/$encodedId", host)
                val seasons = parseSeasonsFromJson(JSONObject(epBody))
                if (seasons.isNotEmpty() && fallbackItem != null) {
                    return@withContext Result.success(
                        MovieDetail(
                            item = fallbackItem,
                            seasons = seasons,
                            activeHost = host,
                        )
                    )
                }
            } catch (t: Throwable) {
                lastError = t
            }
        }

        Result.failure(lastError ?: IllegalStateException("Gagal memuat detail film dari MovieBox"))
    }

    suspend fun fetchPlaybackInfo(
        subjectId: String,
        detailPath: String = "",
        season: Int = 0,
        episode: Int = 0,
    ): Result<PlaybackInfo> = withContext(Dispatchers.IO) {
        val hosts = candidateHosts()
        var lastError: Throwable? = null
        val encodedId = URLEncoder.encode(subjectId, "UTF-8")
        val encodedPath = URLEncoder.encode(detailPath, "UTF-8")

        for (host in hosts) {
            val streamUrls = buildList {
                add("$host/wefeed-h5-bff/web/subject/play?subjectId=$encodedId&se=$season&ep=$episode&detailPath=$encodedPath")
                add("$host/wefeed-h5api-bff/subject/download?subjectId=$encodedId&se=$season&ep=$episode&detailPath=$encodedPath")
                if (season > 0 && episode > 0) {
                    add("$host/api/stream/$encodedId?se=$season&ep=$episode")
                } else {
                    add("$host/api/stream/$encodedId")
                }
            }

            for (url in streamUrls) {
                try {
                    val body = executeGet(url, host)
                    val playback = parsePlaybackResponse(body, host)
                    if (playback.sources.isNotEmpty()) {
                        val subtitles = if (playback.subtitles.isEmpty()) {
                            runCatching {
                                val capBody = executeGet("$host/api/stream/$encodedId/captions", host)
                                parseSubtitlesFromJson(JSONObject(capBody))
                            }.getOrDefault(emptyList())
                        } else {
                            playback.subtitles
                        }
                        return@withContext Result.success(playback.copy(subtitles = subtitles))
                    }
                } catch (t: Throwable) {
                    lastError = t
                }
            }
        }
        Result.failure(lastError ?: IllegalStateException("Stream video MovieBox belum tersedia untuk judul ini"))
    }

    suspend fun testHostConnection(hostUrl: String): ConnectionDiagnostic = withContext(Dispatchers.IO) {
        val cleanHost = hostUrl.trimEnd('/')
        val start = System.currentTimeMillis()
        return@withContext try {
            val body = executeGet("$cleanHost/wefeed-h5-bff/web/subject/trending?page=1&perPage=1", cleanHost)
            val elapsed = System.currentTimeMillis() - start
            val hasData = body.contains("subjectId") || body.contains("subject_id") || body.contains("items") || body.contains("data")
            ConnectionDiagnostic(
                host = cleanHost,
                reachable = hasData,
                latencyMs = elapsed,
                message = if (hasData) "Terhubung (${elapsed}ms)" else "Respon tidak dikenal",
            )
        } catch (t: Throwable) {
            val elapsed = System.currentTimeMillis() - start
            ConnectionDiagnostic(
                host = cleanHost,
                reachable = false,
                latencyMs = elapsed,
                message = t.localizedMessage ?: "Tidak dapat dijangkau",
            )
        }
    }

    private fun buildDefaultHeaders(host: String): Map<String, String> = mapOf(
        "User-Agent" to "Mozilla/5.0 (Linux; Android 15; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
        "Accept" to "application/json, text/plain, */*",
        "Accept-Language" to "en-US,en;q=0.9,id;q=0.8",
        "X-Client-Info" to "{\"timezone\":\"Asia/Jakarta\"}",
        "X-Request-Lang" to "en",
        "Origin" to host,
        "Referer" to "$host/",
    )

    private fun executeGet(url: String, host: String): String {
        val builder = Request.Builder().url(url).get()
        buildDefaultHeaders(host).forEach { (k, v) -> builder.header(k, v) }
        okHttpClient.newCall(builder.build()).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code} dari $host")
            }
            return raw
        }
    }

    private fun executePost(url: String, jsonBody: String, host: String): String {
        val builder = Request.Builder()
            .url(url)
            .post(jsonBody.toRequestBody(jsonMediaType))
        buildDefaultHeaders(host).forEach { (k, v) -> builder.header(k, v) }
        okHttpClient.newCall(builder.build()).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code} dari $host")
            }
            return raw
        }
    }

    private fun parseHomeFeed(raw: String, host: String): HomeFeed {
        val root = JSONObject(raw)
        val data = root.optJSONObject("data") ?: root
        val banners = mutableListOf<MovieItem>()
        val sections = mutableListOf<HomeSection>()

        val operatingList = data.optJSONArray("operatingList")
            ?: data.optJSONArray("sections")
            ?: data.optJSONArray("modules")
        if (operatingList != null) {
            for (i in 0 until operatingList.length()) {
                val block = operatingList.optJSONObject(i) ?: continue
                val blockType = block.optString("type").lowercase()
                val title = block.optString("title")
                    .ifBlank { block.optString("name") }
                    .ifBlank { "Pilihan MovieBox" }
                val bannerItems = block.optJSONObject("banner")?.optJSONArray("items")
                    ?.let { parseMovieArray(it) } ?: emptyList()
                val subjects = block.optJSONArray("subjects")?.let { parseMovieArray(it) }
                    ?: block.optJSONArray("items")?.let { parseMovieArray(it) }
                    ?: block.optJSONArray("list")?.let { parseMovieArray(it) }
                    ?: emptyList()

                if (blockType.contains("banner") && bannerItems.isNotEmpty()) {
                    banners.addAll(bannerItems)
                } else if (bannerItems.isNotEmpty() && banners.isEmpty()) {
                    banners.addAll(bannerItems)
                }

                if (subjects.isNotEmpty()) {
                    val layout = if (title.contains("top", ignoreCase = true) || title.contains("tren", ignoreCase = true) || blockType.contains("rank")) {
                        SectionLayout.TOP_CHART
                    } else {
                        SectionLayout.ROW
                    }
                    sections.add(
                        HomeSection(
                            id = block.optString("opId").ifBlank { "sec_$i" },
                            title = title,
                            layout = layout,
                            items = subjects,
                        )
                    )
                }
            }
        }

        if (banners.isEmpty()) {
            data.optJSONArray("banners")?.let { banners.addAll(parseMovieArray(it)) }
            data.optJSONObject("banner")?.optJSONArray("items")?.let { banners.addAll(parseMovieArray(it)) }
        }

        if (sections.isEmpty()) {
            val fallbackItems = extractItemList(root)
            if (fallbackItems.isNotEmpty()) {
                if (banners.isEmpty()) banners.addAll(fallbackItems.take(5))
                sections.add(
                    HomeSection(
                        id = "featured",
                        title = "Katalog MovieBox",
                        layout = SectionLayout.ROW,
                        items = fallbackItems,
                    )
                )
            }
        }

        if (banners.isEmpty() && sections.isNotEmpty()) {
            banners.addAll(sections.first().items.take(5))
        }

        return HomeFeed(
            banners = banners.distinctBy { it.subjectId }.take(6),
            sections = sections,
            activeHost = host,
        )
    }

    private fun extractItemList(root: JSONObject): List<MovieItem> {
        val data = root.optJSONObject("data") ?: root
        val arrays = listOfNotNull(
            data.optJSONArray("items"),
            data.optJSONArray("subjects"),
            data.optJSONArray("subjectList"),
            data.optJSONArray("list"),
            data.optJSONArray("results"),
            root.optJSONArray("items"),
            root.optJSONArray("results"),
        )
        for (arr in arrays) {
            val parsed = parseMovieArray(arr)
            if (parsed.isNotEmpty()) return parsed
        }
        return emptyList()
    }

    private fun parseMovieArray(array: JSONArray): List<MovieItem> {
        val out = mutableListOf<MovieItem>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val inner = obj.optJSONObject("subject") ?: obj
            val item = parseMovieObject(inner, obj)
            if (item != null) out.add(item)
        }
        return out
    }

    private fun parseMovieObject(obj: JSONObject, wrapper: JSONObject = obj): MovieItem? {
        val subjectId = obj.optString("subjectId")
            .ifBlank { obj.optString("subject_id") }
            .ifBlank { obj.optString("id") }
            .ifBlank { wrapper.optString("subjectId") }
        if (subjectId.isBlank()) return null

        val title = obj.optString("title")
            .ifBlank { obj.optString("name") }
            .ifBlank { wrapper.optString("title") }
        if (title.isBlank()) return null

        val coverObj = obj.optJSONObject("cover")
        val posterUrl = coverObj?.optString("url").orEmpty()
            .ifBlank { obj.optString("poster") }
            .ifBlank { obj.optString("posterUrl") }
            .ifBlank { obj.optString("coverUrl") }
            .ifBlank { obj.optString("image") }
            .ifBlank { wrapper.optJSONObject("image")?.optString("url").orEmpty() }

        val backdropUrl = obj.optJSONObject("stills")?.optString("url").orEmpty()
            .ifBlank { wrapper.optJSONObject("image")?.optString("url").orEmpty() }
            .ifBlank { obj.optString("backdrop") }
            .ifBlank { obj.optString("backdropUrl") }
            .ifBlank { posterUrl }

        val rawType = obj.optInt("subjectType", 0)
        val typeStr = obj.optString("type").lowercase()
        val subjectType = when {
            rawType == 1 || rawType == 2 -> rawType
            typeStr.contains("tv") || typeStr.contains("series") || typeStr.contains("drama") -> MediaType.SERIES.code
            else -> MediaType.MOVIE.code
        }

        val ratingRaw = obj.optString("imdbRatingValue")
            .ifBlank { obj.optString("rating") }
            .ifBlank { obj.optString("score") }
        val rating = ratingRaw.toDoubleOrNull() ?: obj.optDouble("rating", 0.0).let { if (it.isNaN()) 0.0 else it }

        val releaseRaw = obj.optString("releaseDate")
            .ifBlank { obj.optString("release_date") }
            .ifBlank { obj.optString("year") }
        val releaseYear = releaseRaw.take(4)

        val genreList = mutableListOf<String>()
        val genresArr = obj.optJSONArray("genres")
        if (genresArr != null) {
            for (g in 0 until genresArr.length()) {
                genresArr.optString(g).takeIf { it.isNotBlank() }?.let { genreList.add(it) }
            }
        } else {
            val genreStr = obj.optString("genre")
            if (genreStr.isNotBlank()) {
                genreStr.split(",", "/").map { it.trim() }.filter { it.isNotBlank() }.forEach { genreList.add(it) }
            }
        }

        val durationSec = obj.optInt("duration", 0)
        val durationMin = if (durationSec > 300) durationSec / 60 else durationSec

        return MovieItem(
            subjectId = subjectId,
            title = title,
            description = obj.optString("description").ifBlank { obj.optString("overview") }.ifBlank { obj.optString("desc") },
            posterUrl = posterUrl,
            backdropUrl = backdropUrl,
            releaseYear = releaseYear,
            rating = rating.coerceIn(0.0, 10.0),
            durationMinutes = durationMin,
            country = obj.optString("countryName").ifBlank { obj.optString("country") },
            genres = genreList,
            subjectType = subjectType,
            detailPath = obj.optString("detailPath").ifBlank { obj.optString("detail_path") }.ifBlank { wrapper.optString("detailPath") },
        )
    }

    private fun parseDetailResponse(
        raw: String,
        subjectId: String,
        detailPath: String,
        fallbackItem: MovieItem?,
        host: String,
    ): MovieDetail? {
        val root = JSONObject(raw)
        val data = root.optJSONObject("data") ?: root
        val subjectObj = data.optJSONObject("subject") ?: data
        val parsedItem = parseMovieObject(subjectObj, data) ?: fallbackItem?.copy(
            subjectId = subjectId,
            detailPath = detailPath.ifBlank { fallbackItem.detailPath },
        ) ?: return null

        val seasons = parseSeasonsFromJson(data)
        val cast = parseCastFromJson(data)
        val recs = data.optJSONArray("recommendList")?.let { parseMovieArray(it) }
            ?: data.optJSONArray("items")?.let { parseMovieArray(it) }
            ?: emptyList()
        val trailer = subjectObj.optJSONObject("trailer")?.optJSONObject("videoAddress")?.optString("url")
            ?.takeIf { it.isNotBlank() }

        return MovieDetail(
            item = parsedItem,
            seasons = seasons,
            cast = cast,
            recommendations = recs,
            trailerUrl = trailer,
            activeHost = host,
        )
    }

    private fun parseSeasonsFromJson(data: JSONObject): List<SeasonItem> {
        val resource = data.optJSONObject("resource") ?: data
        val seasonsArr = resource.optJSONArray("seasons") ?: data.optJSONArray("seasons") ?: return emptyList()
        val seasons = mutableListOf<SeasonItem>()
        for (i in 0 until seasonsArr.length()) {
            val sObj = seasonsArr.optJSONObject(i) ?: continue
            val seNum = sObj.optInt("se", sObj.optInt("season", i + 1))
            val epCount = sObj.optInt("maxEp", sObj.optInt("episode_count", 0))
            val epArr = sObj.optJSONArray("episodes")
            val episodes = mutableListOf<EpisodeItem>()
            if (epArr != null && epArr.length() > 0) {
                for (j in 0 until epArr.length()) {
                    val eObj = epArr.optJSONObject(j) ?: continue
                    val epNum = eObj.optInt("ep", eObj.optInt("episode", j + 1))
                    episodes.add(
                        EpisodeItem(
                            episodeNumber = epNum,
                            title = eObj.optString("title").ifBlank { "Episode $epNum" },
                            durationMinutes = eObj.optInt("duration", 0),
                            thumbnailUrl = eObj.optString("thumbnail"),
                        )
                    )
                }
            } else if (epCount > 0) {
                for (epNum in 1..epCount) {
                    episodes.add(EpisodeItem(episodeNumber = epNum, title = "Episode $epNum"))
                }
            }
            if (episodes.isNotEmpty() || epCount > 0) {
                seasons.add(
                    SeasonItem(
                        seasonNumber = seNum.coerceAtLeast(1),
                        episodeCount = maxOf(epCount, episodes.size),
                        episodes = episodes,
                    )
                )
            }
        }
        return seasons.sortedBy { it.seasonNumber }
    }

    private fun parseCastFromJson(data: JSONObject): List<CastMember> {
        val starsArr = data.optJSONArray("stars") ?: data.optJSONArray("cast") ?: return emptyList()
        val out = mutableListOf<CastMember>()
        for (i in 0 until starsArr.length()) {
            val obj = starsArr.optJSONObject(i) ?: continue
            val name = obj.optString("name").ifBlank { continue }
            out.add(
                CastMember(
                    name = name,
                    character = obj.optString("character"),
                    avatarUrl = obj.optString("avatarUrl").ifBlank { obj.optString("avatar") },
                )
            )
        }
        return out.take(15)
    }

    private fun parsePlaybackResponse(raw: String, host: String): PlaybackInfo {
        val root = JSONObject(raw)
        val data = root.optJSONObject("data") ?: root
        val streamHeaders = mapOf(
            "Referer" to "$host/",
            "Origin" to host,
            "User-Agent" to "Mozilla/5.0 (Linux; Android 15; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
        )

        val streamArrays = listOfNotNull(
            data.optJSONArray("streams"),
            data.optJSONArray("downloads"),
            data.optJSONArray("list"),
            root.optJSONArray("streams"),
        )
        val sources = mutableListOf<StreamSource>()
        for (arr in streamArrays) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("url").ifBlank { obj.optString("streamUrl") }
                if (url.isBlank() || (!url.startsWith("http://") && !url.startsWith("https://"))) continue

                val res = obj.optString("resolutions")
                    .ifBlank { obj.optString("resolution") }
                    .ifBlank { obj.optString("quality") }
                    .ifBlank { "HD" }
                    .uppercase()
                val fmt = obj.optString("format").ifBlank {
                    when {
                        url.contains(".m3u8", ignoreCase = true) -> "m3u8"
                        url.contains(".mpd", ignoreCase = true) -> "dash"
                        else -> "mp4"
                    }
                }
                val sizeBytes = obj.optLong("size", 0L)
                val sizeLabel = if (sizeBytes > 0L) "${sizeBytes / (1024 * 1024)} MB" else ""

                sources.add(
                    StreamSource(
                        id = obj.optString("id").ifBlank { "${res}_$i" },
                        qualityLabel = res,
                        url = url,
                        format = fmt,
                        sizeLabel = sizeLabel,
                        headers = streamHeaders,
                    )
                )
            }
            if (sources.isNotEmpty()) break
        }

        val sortedSources = sources.distinctBy { it.url }.sortedByDescending { src ->
            when {
                src.qualityLabel.contains("1080") -> 1080
                src.qualityLabel.contains("720") -> 720
                src.qualityLabel.contains("480") -> 480
                src.qualityLabel.contains("360") -> 360
                else -> 500
            }
        }

        val subtitles = parseSubtitlesFromJson(data)
        return PlaybackInfo(
            sources = sortedSources,
            subtitles = subtitles,
            activeHost = host,
        )
    }

    private fun parseSubtitlesFromJson(data: JSONObject): List<SubtitleTrack> {
        val capArr = data.optJSONArray("captions") ?: data.optJSONArray("subtitles") ?: return emptyList()
        val tracks = mutableListOf<SubtitleTrack>()
        for (i in 0 until capArr.length()) {
            val obj = capArr.optJSONObject(i) ?: continue
            val url = obj.optString("url")
            if (url.isBlank()) continue
            val lang = obj.optString("lan").ifBlank { obj.optString("lang") }.ifBlank { "en" }
            val label = obj.optString("lanName").ifBlank { obj.optString("label") }.ifBlank { lang.uppercase() }
            val fmt = if (url.contains(".vtt", ignoreCase = true)) "vtt" else "srt"
            tracks.add(
                SubtitleTrack(
                    id = obj.optString("id").ifBlank { "${lang}_$i" },
                    language = lang,
                    label = label,
                    url = url,
                    format = fmt,
                )
            )
        }
        return tracks
    }
}
