package com.example.download

import com.example.model.DownloadSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class ResolvedMedia(
    val mediaUrl: String,
    val suggestedTitle: String? = null,
    val suggestedArtist: String? = null,
    val extensionHint: String = "mp3",
    val referer: String? = null
)

sealed class ResolveResult {
    data class Success(val media: ResolvedMedia) : ResolveResult()
    data class Failure(val reason: String, val retryable: Boolean = false) : ResolveResult()
}

/**
 * Multi-platform media resolver supporting Instagram, TikTok, YouTube, Telegram,
 * and direct audio URLs. Honors a user-configured Cobalt/extractor endpoint first.
 */
class InstagramLinkResolver(private val client: OkHttpClient) {

    private val fastClient: OkHttpClient by lazy {
        client.newBuilder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    suspend fun resolve(
        rawUrl: String,
        sourceType: DownloadSource,
        customExtractorApiUrl: String
    ): ResolveResult = withContext(Dispatchers.IO) {
        val cleanUrl = extractFirstHttpUrl(rawUrl)
            ?: return@withContext ResolveResult.Failure("Invalid link. Please enter an http:// or https:// URL.")

        if (!isSafeHttpUrl(cleanUrl)) {
            return@withContext ResolveResult.Failure("Only http:// and https:// links are supported.")
        }

        val detectedSource = if (sourceType == DownloadSource.DIRECT_URL) {
            detectSource(cleanUrl)
        } else {
            sourceType
        }

        // Direct audio/video file URL
        if (detectedSource == DownloadSource.DIRECT_URL) {
            return@withContext ResolveResult.Success(
                ResolvedMedia(
                    mediaUrl = cleanUrl,
                    extensionHint = guessExtension(cleanUrl, fallback = "mp3")
                )
            )
        }

        // 1. User-configured custom Cobalt / extractor API endpoint takes highest priority
        val apiEndpoint = customExtractorApiUrl.trim()
        if (apiEndpoint.isNotEmpty()) {
            if (!isSafeHttpUrl(apiEndpoint)) {
                return@withContext ResolveResult.Failure(
                    "Invalid extractor API URL in Settings. Use https://..."
                )
            }
            val apiResult = tryCustomExtractorApi(fastClient, apiEndpoint, cleanUrl)
            if (apiResult is ResolveResult.Success) {
                return@withContext apiResult
            }
        }

        // 2. Platform-specific real extractors
        when (detectedSource) {
            DownloadSource.TIKTOK -> {
                tryTikTokViaTikwm(cleanUrl)?.let { return@withContext ResolveResult.Success(it) }
                tryPublicCobaltPool(cleanUrl)?.let { return@withContext ResolveResult.Success(it) }
                tryGenericHtmlScrape(cleanUrl, "TikTok", "https://www.tiktok.com/")?.let {
                    return@withContext ResolveResult.Success(it)
                }
                ResolveResult.Failure(
                    "Could not extract audio from this TikTok link. Check if the video is public or add an extractor API URL in Settings.",
                    retryable = false
                )
            }

            DownloadSource.TELEGRAM -> {
                tryTelegramEmbed(cleanUrl)?.let { return@withContext ResolveResult.Success(it) }
                tryGenericHtmlScrape(cleanUrl, "Telegram", "https://t.me/")?.let {
                    return@withContext ResolveResult.Success(it)
                }
                ResolveResult.Failure(
                    "Could not extract media from this Telegram link. Make sure the channel/post is public (t.me/channel/id).",
                    retryable = false
                )
            }

            DownloadSource.INSTAGRAM -> {
                tryPublicCobaltPool(cleanUrl)?.let { return@withContext ResolveResult.Success(it) }
                val publicResult = tryPublicInstagramPage(cleanUrl)
                if (publicResult is ResolveResult.Success) {
                    return@withContext publicResult
                }
                val hint = if (apiEndpoint.isEmpty()) {
                    "Instagram blocked direct extraction (login wall). Add a Cobalt/extractor API URL in Settings for 100% reliable Instagram downloads."
                } else {
                    (publicResult as? ResolveResult.Failure)?.reason
                        ?: "Could not extract audio from this Instagram link."
                }
                ResolveResult.Failure(hint, retryable = false)
            }

            DownloadSource.YOUTUBE -> {
                tryPublicCobaltPool(cleanUrl)?.let { return@withContext ResolveResult.Success(it) }
                val hint = if (apiEndpoint.isEmpty()) {
                    "YouTube blocked public extraction right now. Add a Cobalt/extractor API URL in Settings to download YouTube audio reliably."
                } else {
                    "Could not extract audio from YouTube using the configured extractor API. Verify the endpoint URL in Settings."
                }
                ResolveResult.Failure(hint, retryable = false)
            }

            DownloadSource.DIRECT_URL -> ResolveResult.Success(
                ResolvedMedia(
                    mediaUrl = cleanUrl,
                    extensionHint = guessExtension(cleanUrl, fallback = "mp3")
                )
            )
        }
    }

    private fun tryTikTokViaTikwm(targetUrl: String): ResolvedMedia? {
        return try {
            val encoded = URLEncoder.encode(targetUrl, "UTF-8")
            val req = Request.Builder()
                .url("https://www.tikwm.com/api/?url=$encoded")
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT_MOBILE)
                .get()
                .build()

            fastClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) return null
                val root = JSONObject(raw)
                val data = root.optJSONObject("data") ?: return null
                val musicUrl = data.optString("music").takeIf { isSafeHttpUrl(it) }
                val playUrl = data.optString("play").takeIf { isSafeHttpUrl(it) }
                val wmUrl = data.optString("wmplay").takeIf { isSafeHttpUrl(it) }
                val chosenUrl = musicUrl ?: playUrl ?: wmUrl ?: return null

                val musicInfo = data.optJSONObject("music_info")
                val authorObj = data.optJSONObject("author")
                val title = listOf(
                    musicInfo?.optString("title").orEmpty(),
                    data.optString("title")
                ).firstOrNull { it.isNotBlank() }?.take(64)
                val artist = listOf(
                    musicInfo?.optString("author").orEmpty(),
                    authorObj?.optString("nickname").orEmpty(),
                    authorObj?.optString("unique_id").orEmpty()
                ).firstOrNull { it.isNotBlank() } ?: "TikTok"

                val ext = if (chosenUrl == musicUrl) {
                    guessExtension(chosenUrl, fallback = "mp3")
                } else {
                    guessExtension(chosenUrl, fallback = "mp4")
                }
                ResolvedMedia(
                    mediaUrl = chosenUrl,
                    suggestedTitle = title,
                    suggestedArtist = artist,
                    extensionHint = ext,
                    referer = "https://www.tikwm.com/"
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun tryTelegramEmbed(targetUrl: String): ResolvedMedia? {
        val match = Regex("(?:t\\.me|telegram\\.me)/(?:s/)?([A-Za-z0-9_]+)/(\\d+)").find(targetUrl)
            ?: return null
        val channel = match.groupValues.getOrNull(1) ?: return null
        val messageId = match.groupValues.getOrNull(2) ?: return null
        val embedUrl = "https://t.me/$channel/$messageId?embed=1&single=1"

        return try {
            val req = Request.Builder()
                .url(embedUrl)
                .header("User-Agent", USER_AGENT_DESKTOP)
                .header("Accept", "text/html,application/xhtml+xml")
                .header("Referer", "https://t.me/$channel/$messageId")
                .get()
                .build()

            fastClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val html = resp.body?.string().orEmpty()
                if (html.isBlank()) return null

                val mediaPatterns = listOf(
                    Regex("<audio[^>]+src=[\"'](https://[^\"']+)[\"']", RegexOption.IGNORE_CASE),
                    Regex("<source[^>]+src=[\"'](https://[^\"']+\\.(?:mp3|m4a|ogg|aac|wav|mp4)[^\"']*)[\"']", RegexOption.IGNORE_CASE),
                    Regex("<video[^>]+src=[\"'](https://[^\"']+)[\"']", RegexOption.IGNORE_CASE),
                    Regex("data-audio=[\"'](https://[^\"']+)[\"']", RegexOption.IGNORE_CASE),
                    Regex("(https://cdn\\d*\\.telesco\\.pe/file/[^\"'\\s<>]+)", RegexOption.IGNORE_CASE)
                )
                val found = mediaPatterns.firstNotNullOfOrNull { pattern ->
                    pattern.find(html)?.groupValues?.getOrNull(1)?.let { unescapeHtmlAndJson(it) }
                        ?.takeIf { isSafeHttpUrl(it) }
                } ?: return null

                val rawTitle = Regex("tgme_widget_message_document_title[^>]*>([^<]+)<")
                    .find(html)?.groupValues?.getOrNull(1)?.trim()
                    ?: Regex("tgme_widget_message_text[^>]*>([^<]+)<")
                        .find(html)?.groupValues?.getOrNull(1)?.trim()?.take(60)
                val artist = Regex("tgme_widget_message_document_extra[^>]*>([^<]+)<")
                    .find(html)?.groupValues?.getOrNull(1)?.trim()
                    ?: "@$channel"

                ResolvedMedia(
                    mediaUrl = found,
                    suggestedTitle = rawTitle?.takeIf { it.isNotBlank() }?.let { unescapeHtmlAndJson(it) },
                    suggestedArtist = artist.takeIf { it.isNotBlank() } ?: "Telegram",
                    extensionHint = guessExtension(found, fallback = "mp3"),
                    referer = "https://t.me/"
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun tryPublicCobaltPool(targetUrl: String): ResolvedMedia? {
        for (endpoint in PUBLIC_COBALT_ENDPOINTS) {
            val result = tryCustomExtractorApi(fastClient, endpoint, targetUrl)
            if (result is ResolveResult.Success) {
                return result.media
            }
        }
        return null
    }

    private fun tryCustomExtractorApi(
        httpClient: OkHttpClient,
        apiEndpoint: String,
        targetUrl: String
    ): ResolveResult {
        val jsonPayload = JSONObject().apply {
            put("url", targetUrl)
            put("downloadMode", "audio")
            put("audioFormat", "mp3")
            put("isAudioOnly", true)
            put("aFormat", "mp3")
        }.toString()

        try {
            val postReq = Request.Builder()
                .url(apiEndpoint)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .header("User-Agent", USER_AGENT_MOBILE)
                .post(jsonPayload.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            httpClient.newCall(postReq).execute().use { resp ->
                val bodyText = resp.body?.string().orEmpty()
                if (resp.isSuccessful && bodyText.isNotBlank()) {
                    parseExtractorJson(bodyText)?.let { return ResolveResult.Success(it) }
                }
            }
        } catch (_: Exception) {
            // Fall through to GET variant
        }

        return try {
            val sep = if (apiEndpoint.contains("?")) "&" else "?"
            val encoded = URLEncoder.encode(targetUrl, "UTF-8")
            val getReq = Request.Builder()
                .url("${apiEndpoint}${sep}url=$encoded")
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT_MOBILE)
                .get()
                .build()

            httpClient.newCall(getReq).execute().use { resp ->
                val bodyText = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return ResolveResult.Failure(
                        "Extractor API returned HTTP ${resp.code}.",
                        retryable = resp.code >= 500
                    )
                }
                val parsed = parseExtractorJson(bodyText)
                    ?: return ResolveResult.Failure(
                        "Extractor API response did not include a media URL.",
                        retryable = false
                    )
                ResolveResult.Success(parsed)
            }
        } catch (e: Exception) {
            ResolveResult.Failure(
                "Could not reach extractor API: ${e.message ?: "network error"}",
                retryable = true
            )
        }
    }

    private fun parseExtractorJson(rawJson: String): ResolvedMedia? {
        return try {
            val json = JSONObject(rawJson)
            val directCandidates = listOf(
                json.optString("audioUrl"),
                json.optString("audio_url"),
                json.optString("audio"),
                json.optString("url"),
                json.optString("downloadUrl"),
                json.optString("download_url"),
                json.optString("media_url"),
                json.optString("video_url"),
                json.optString("video")
            )
            var foundUrl = directCandidates.firstOrNull { isSafeHttpUrl(it) }

            if (foundUrl == null) {
                val dataObj = json.optJSONObject("data")
                if (dataObj != null) {
                    foundUrl = listOf(
                        dataObj.optString("music"),
                        dataObj.optString("audioUrl"),
                        dataObj.optString("audio_url"),
                        dataObj.optString("audio"),
                        dataObj.optString("url"),
                        dataObj.optString("play"),
                        dataObj.optString("video_url")
                    ).firstOrNull { isSafeHttpUrl(it) }
                }
            }

            if (foundUrl == null) {
                val picker = json.optJSONArray("picker")
                if (picker != null && picker.length() > 0) {
                    for (i in 0 until picker.length()) {
                        val item = picker.optJSONObject(i) ?: continue
                        val candidate = item.optString("url")
                        if (isSafeHttpUrl(candidate)) {
                            foundUrl = candidate
                            break
                        }
                    }
                }
            }

            val finalUrl = foundUrl ?: return null
            val title = listOf(
                json.optString("title"),
                json.optString("filename"),
                json.optJSONObject("data")?.optString("title").orEmpty()
            ).firstOrNull { it.isNotBlank() }?.substringBeforeLast('.')?.take(64)

            val artist = listOf(
                json.optString("artist"),
                json.optString("author"),
                json.optJSONObject("data")?.optString("author").orEmpty()
            ).firstOrNull { it.isNotBlank() }

            ResolvedMedia(
                mediaUrl = finalUrl,
                suggestedTitle = title,
                suggestedArtist = artist,
                extensionHint = guessExtension(finalUrl, fallback = "mp3")
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun tryGenericHtmlScrape(url: String, defaultArtist: String, referer: String): ResolvedMedia? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT_MOBILE)
                .header("Accept", "text/html,application/xhtml+xml")
                .header("Referer", referer)
                .get()
                .build()

            fastClient.newCall(request).execute().use { response ->
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (contentType.startsWith("audio/") || contentType.startsWith("video/")) {
                    return ResolvedMedia(
                        mediaUrl = response.request.url.toString(),
                        suggestedArtist = defaultArtist,
                        extensionHint = if (contentType.contains("mp4")) "mp4" else "mp3",
                        referer = referer
                    )
                }
                if (!response.isSuccessful) return null
                val html = response.body?.string().orEmpty()
                val mediaUrl = extractMediaUrlFromHtml(html) ?: return null
                val title = extractMetaContent(html, "og:title")?.trim()?.take(60)
                ResolvedMedia(
                    mediaUrl = mediaUrl,
                    suggestedTitle = title,
                    suggestedArtist = defaultArtist,
                    extensionHint = guessExtension(mediaUrl, fallback = "mp4"),
                    referer = referer
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun tryPublicInstagramPage(originalUrl: String): ResolveResult {
        val embedUrl = buildEmbedUrl(originalUrl)
        val candidates = listOfNotNull(embedUrl, originalUrl).distinct()

        for (candidate in candidates) {
            try {
                val request = Request.Builder()
                    .url(candidate)
                    .header("User-Agent", USER_AGENT_MOBILE)
                    .header("Accept", "text/html,application/xhtml+xml")
                    .header("Accept-Language", "en-US,en;q=0.9")
                    .header("Referer", "https://www.instagram.com/")
                    .get()
                    .build()

                fastClient.newCall(request).execute().use { response ->
                    val contentType = response.header("Content-Type").orEmpty().lowercase()
                    if (contentType.startsWith("audio/") || contentType.startsWith("video/")) {
                        return ResolveResult.Success(
                            ResolvedMedia(
                                mediaUrl = response.request.url.toString(),
                                extensionHint = if (contentType.contains("mp4")) "mp4" else "mp3",
                                referer = "https://www.instagram.com/"
                            )
                        )
                    }

                    if (!response.isSuccessful) return@use
                    val html = response.body?.string().orEmpty()
                    if (html.isBlank()) return@use

                    val mediaUrl = extractMediaUrlFromHtml(html)
                    if (mediaUrl != null && isSafeHttpUrl(mediaUrl)) {
                        val title = extractMetaContent(html, "og:title")
                            ?.replace("on Instagram", "")
                            ?.trim()
                            ?.takeIf { it.isNotBlank() }
                            ?.take(60)
                        return ResolveResult.Success(
                            ResolvedMedia(
                                mediaUrl = mediaUrl,
                                suggestedTitle = title,
                                suggestedArtist = "Instagram",
                                extensionHint = guessExtension(mediaUrl, fallback = "mp4"),
                                referer = "https://www.instagram.com/"
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                return ResolveResult.Failure(
                    "Connection error while resolving link: ${e.message ?: "offline"}",
                    retryable = true
                )
            }
        }

        return ResolveResult.Failure(
            "Instagram requires login for this post. Add a Cobalt/extractor API URL in Settings.",
            retryable = false
        )
    }

    private fun extractMediaUrlFromHtml(html: String): String? {
        val ogKeys = listOf("og:audio", "og:video:secure_url", "og:video")
        for (key in ogKeys) {
            val found = extractMetaContent(html, key)
            if (!found.isNullOrBlank()) {
                val decoded = unescapeHtmlAndJson(found)
                if (isSafeHttpUrl(decoded)) return decoded
            }
        }

        val jsonPatterns = listOf(
            Regex("\"audio_url\"\\s*:\\s*\"([^\"]+)\""),
            Regex("\"browser_native_hd_url\"\\s*:\\s*\"([^\"]+)\""),
            Regex("\"browser_native_sd_url\"\\s*:\\s*\"([^\"]+)\""),
            Regex("\"video_url\"\\s*:\\s*\"([^\"]+)\""),
            Regex("\"playable_url_quality_hd\"\\s*:\\s*\"([^\"]+)\""),
            Regex("\"playable_url\"\\s*:\\s*\"([^\"]+)\""),
            Regex("\"playAddr\"\\s*:\\s*\"([^\"]+)\""),
            Regex("src=\"(https://[^\"\\s]*cdninstagram[^\"\\s]*\\.mp4[^\"]*)\"")
        )
        for (pattern in jsonPatterns) {
            val match = pattern.find(html)?.groupValues?.getOrNull(1) ?: continue
            val decoded = unescapeHtmlAndJson(match)
            if (isSafeHttpUrl(decoded)) return decoded
        }

        return null
    }

    private fun extractMetaContent(html: String, propertyName: String): String? {
        val escaped = Regex.escape(propertyName)
        val regexA = Regex(
            "<meta[^>]+property=[\"']$escaped[\"'][^>]+content=[\"']([^\"']+)[\"']",
            RegexOption.IGNORE_CASE
        )
        val regexB = Regex(
            "<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+property=[\"']$escaped[\"']",
            RegexOption.IGNORE_CASE
        )
        return regexA.find(html)?.groupValues?.getOrNull(1)
            ?: regexB.find(html)?.groupValues?.getOrNull(1)
    }

    private fun buildEmbedUrl(url: String): String? {
        val match = Regex("instagram\\.com/(?:reel|reels|p|tv)/([A-Za-z0-9_-]+)").find(url)
            ?: return null
        val code = match.groupValues.getOrNull(1) ?: return null
        return "https://www.instagram.com/p/$code/embed/captioned/"
    }

    private fun unescapeHtmlAndJson(value: String): String {
        return value
            .replace("\\u0026", "&")
            .replace("\\u0025", "%")
            .replace("\\u002F", "/")
            .replace("\\u002f", "/")
            .replace("\\/", "/")
            .replace("&amp;", "&")
            .replace("\\u003d", "=")
            .trim()
    }

    private fun guessExtension(url: String, fallback: String): String {
        val path = runCatching { URI(url).path.orEmpty().lowercase() }.getOrDefault("")
        return when {
            path.endsWith(".mp3") -> "mp3"
            path.endsWith(".m4a") -> "m4a"
            path.endsWith(".aac") -> "aac"
            path.endsWith(".wav") -> "wav"
            path.endsWith(".ogg") -> "ogg"
            path.endsWith(".flac") -> "flac"
            path.endsWith(".mp4") -> "mp4"
            else -> fallback
        }
    }

    companion object {
        private const val USER_AGENT_MOBILE =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
        private const val USER_AGENT_DESKTOP =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val PUBLIC_COBALT_ENDPOINTS = listOf(
            "https://api.cobalt.tools/",
            "https://cobalt-api.kwiatekmiki.com/",
            "https://co.eepy.today/"
        )

        private val URL_REGEX = Regex("https?://[^\\s<>\"']+", RegexOption.IGNORE_CASE)

        fun extractFirstHttpUrl(text: String): String? {
            return URL_REGEX.find(text.trim())?.value?.trimEnd('.', ',', ')', ']')
        }

        fun detectSource(url: String): DownloadSource {
            val host = runCatching { URI(url.trim()).host?.lowercase().orEmpty() }.getOrDefault("")
            return when {
                host.contains("instagram.com") || host.contains("instagr.am") -> DownloadSource.INSTAGRAM
                host.contains("tiktok.com") || host.contains("tikwm.com") -> DownloadSource.TIKTOK
                host.contains("youtube.com") || host.contains("youtu.be") -> DownloadSource.YOUTUBE
                host == "t.me" || host.endsWith(".t.me") || host.contains("telegram.me") || host.contains("telegram.org") ->
                    DownloadSource.TELEGRAM
                else -> DownloadSource.DIRECT_URL
            }
        }

        fun isInstagramUrl(url: String): Boolean = detectSource(url) == DownloadSource.INSTAGRAM

        fun defaultArtistFor(source: DownloadSource): String = when (source) {
            DownloadSource.INSTAGRAM -> "Instagram"
            DownloadSource.TIKTOK -> "TikTok"
            DownloadSource.YOUTUBE -> "YouTube"
            DownloadSource.TELEGRAM -> "Telegram"
            DownloadSource.DIRECT_URL -> "Web Audio"
        }

        fun isSafeHttpUrl(url: String): Boolean {
            return try {
                val uri = URI(url.trim())
                val scheme = uri.scheme?.lowercase()
                (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
            } catch (_: Exception) {
                false
            }
        }

        fun decodeTitleFromUrl(url: String): String {
            val source = detectSource(url)
            if (source != DownloadSource.DIRECT_URL) {
                return "${defaultArtistFor(source)} Audio"
            }
            return try {
                val path = URI(url).path.orEmpty().trimEnd('/')
                val raw = path.substringAfterLast('/').substringBeforeLast('.')
                val decoded = URLDecoder.decode(raw, "UTF-8")
                    .replace('_', ' ')
                    .replace('-', ' ')
                    .trim()
                if (decoded.length in 2..60) decoded else "Web Audio Track"
            } catch (_: Exception) {
                "Web Audio Track"
            }
        }
    }
}
