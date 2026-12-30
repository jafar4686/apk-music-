package com.example.update

import com.example.download.formatBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AppReleaseInfo(
    val versionTag: String,
    val title: String,
    val releaseNotes: String,
    val apkDownloadUrl: String?,
    val releasePageUrl: String,
    val apkFileName: String?,
    val apkSizeBytes: Long,
    val publishedAt: String
) {
    val formattedSize: String
        get() = if (apkSizeBytes > 0L) formatBytes(apkSizeBytes) else ""

    val primaryDownloadUrl: String
        get() = apkDownloadUrl ?: releasePageUrl
}

sealed class AppUpdateUiState {
    data object Idle : AppUpdateUiState()
    data object Checking : AppUpdateUiState()
    data class UpToDate(val currentVersion: String, val repoSlug: String) : AppUpdateUiState()
    data class UpdateAvailable(val currentVersion: String, val release: AppReleaseInfo) : AppUpdateUiState()
    data class Error(val message: String) : AppUpdateUiState()
}

class AppUpdateChecker {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun checkLatestRelease(
        rawRepoInput: String,
        currentVersionName: String
    ): AppUpdateUiState = withContext(Dispatchers.IO) {
        val repoSlug = normalizeRepoSlug(rawRepoInput)
            ?: return@withContext AppUpdateUiState.Error(
                "Invalid repository format. Use owner/repo (for example: jafar4686/apk-music-)."
            )

        val apiUrl = "https://api.github.com/repos/$repoSlug/releases/latest"
        val request = Request.Builder()
            .url(apiUrl)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "ASD-MUSIC-Android/$currentVersionName")
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    404 -> return@withContext AppUpdateUiState.Error(
                        "No published release found for $repoSlug. Make sure the repository is Public and has a Release."
                    )
                    403 -> return@withContext AppUpdateUiState.Error(
                        "GitHub rate limit reached or access blocked. Please try again shortly."
                    )
                    !in 200..299 -> return@withContext AppUpdateUiState.Error(
                        "GitHub returned HTTP ${response.code}."
                    )
                }

                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext AppUpdateUiState.Error("Empty response from GitHub Releases.")
                }

                val json = JSONObject(body)
                val tagName = json.optString("tag_name").trim()
                val title = json.optString("name").ifBlank { tagName }
                val notes = json.optString("body").trim()
                val htmlUrl = json.optString("html_url").ifBlank { "https://github.com/$repoSlug/releases" }
                val publishedAt = json.optString("published_at").take(10)

                var apkUrl: String? = null
                var apkName: String? = null
                var apkSize = 0L

                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name")
                        val downloadUrl = asset.optString("browser_download_url")
                        if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.startsWith("https://")) {
                            apkUrl = downloadUrl
                            apkName = name
                            apkSize = asset.optLong("size", 0L)
                            break
                        }
                    }
                }

                val safeReleaseUrl = if (htmlUrl.startsWith("https://")) {
                    htmlUrl
                } else {
                    "https://github.com/$repoSlug/releases"
                }

                val info = AppReleaseInfo(
                    versionTag = tagName.ifBlank { "latest" },
                    title = title,
                    releaseNotes = notes,
                    apkDownloadUrl = apkUrl,
                    releasePageUrl = safeReleaseUrl,
                    apkFileName = apkName,
                    apkSizeBytes = apkSize,
                    publishedAt = publishedAt
                )

                if (isNewerVersion(remoteTag = tagName, localVersion = currentVersionName)) {
                    AppUpdateUiState.UpdateAvailable(currentVersion = currentVersionName, release = info)
                } else {
                    AppUpdateUiState.UpToDate(currentVersion = currentVersionName, repoSlug = repoSlug)
                }
            }
        } catch (e: Exception) {
            AppUpdateUiState.Error(
                "Could not check for updates: ${e.message ?: "Check your internet connection."}"
            )
        }
    }

    companion object {
        const val DEFAULT_REPO_SLUG = "jafar4686/apk-music-"

        private val SLUG_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

        fun normalizeRepoSlug(raw: String): String? {
            val trimmed = raw.trim()
                .removePrefix("https://github.com/")
                .removePrefix("http://github.com/")
                .removePrefix("github.com/")
                .removeSuffix("/")
                .removeSuffix(".git")

            val parts = trimmed.split("/").filter { it.isNotBlank() }
            if (parts.size < 2) return null
            val slug = "${parts[0]}/${parts[1]}"
            return slug.takeIf { SLUG_REGEX.matches(it) }
        }

        fun isNewerVersion(remoteTag: String, localVersion: String): Boolean {
            val remoteParts = parseVersionParts(remoteTag)
            val localParts = parseVersionParts(localVersion)
            if (remoteParts.isEmpty() || localParts.isEmpty()) return false

            val maxLen = maxOf(remoteParts.size, localParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val l = localParts.getOrElse(i) { 0 }
                if (r > l) return true
                if (r < l) return false
            }
            return false
        }

        private fun parseVersionParts(raw: String): List<Int> {
            val cleaned = raw.trim().removePrefix("v").removePrefix("V")
            val match = Regex("^\\d+(?:\\.\\d+)*").find(cleaned)?.value ?: return emptyList()
            return match.split(".").mapNotNull { it.toIntOrNull() }
        }
    }
}
