package com.example.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.R
import com.example.audio.AudioEngine
import com.example.model.MusicPlaylist
import com.example.model.Track
import com.example.ui.theme.AppThemeCatalog
import com.example.ui.theme.AppThemeId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class MusicRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _isDarkMode = MutableStateFlow(prefs.getBoolean(KEY_DARK_MODE, false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _appThemeId = MutableStateFlow(
        AppThemeId.fromKey(
            prefs.getString(KEY_APP_THEME_ID, null),
            fallbackDark = prefs.getBoolean(KEY_DARK_MODE, false)
        )
    )
    val appThemeId: StateFlow<AppThemeId> = _appThemeId.asStateFlow()

    private val _liquidGlassEnabled = MutableStateFlow(prefs.getBoolean(KEY_LIQUID_GLASS, true))
    val liquidGlassEnabled: StateFlow<Boolean> = _liquidGlassEnabled.asStateFlow()

    private val _ultraLiteMode = MutableStateFlow(prefs.getBoolean(KEY_ULTRA_LITE_MODE, false))
    val ultraLiteMode: StateFlow<Boolean> = _ultraLiteMode.asStateFlow()

    private val _favoriteTrackIds = MutableStateFlow(loadFavorites())
    val favoriteTrackIds: StateFlow<Set<String>> = _favoriteTrackIds.asStateFlow()

    private val _totalPlayCount = MutableStateFlow(prefs.getInt(KEY_TOTAL_PLAY_COUNT, 0))
    val totalPlayCount: StateFlow<Int> = _totalPlayCount.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(prefs.getFloat(KEY_PLAYBACK_SPEED, 1.0f))
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _autoPlayNext = MutableStateFlow(prefs.getBoolean(KEY_AUTO_PLAY_NEXT, true))
    val autoPlayNext: StateFlow<Boolean> = _autoPlayNext.asStateFlow()

    private val _updateRepoSlug = MutableStateFlow(
        prefs.getString(KEY_UPDATE_REPO_SLUG, DEFAULT_UPDATE_REPO_SLUG)
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_UPDATE_REPO_SLUG
    )
    val updateRepoSlug: StateFlow<String> = _updateRepoSlug.asStateFlow()

    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks.asStateFlow()

    private val _playlists = MutableStateFlow(loadPlaylists())
    val playlists: StateFlow<List<MusicPlaylist>> = _playlists.asStateFlow()

    private val _trackLyrics = MutableStateFlow(loadTrackLyrics())
    val trackLyrics: StateFlow<Map<String, String>> = _trackLyrics.asStateFlow()

    private val playCounts = loadPlayCounts().toMutableMap()
    private val trackOverrides = loadTrackOverrides().toMutableMap()
    private val customTracks = loadCustomTracks().toMutableList()
    private var deviceTracksCache: List<Track> = emptyList()
    private var sampleTracksCache: List<Track> = emptyList()

    suspend fun initializeLibrary() {
        withContext(Dispatchers.IO) {
            val sampleFiles = AudioEngine.ensureSampleAudioFiles(appContext)
            sampleTracksCache = listOf(
                Track(
                    id = "sample_1",
                    title = "Aura Horizon",
                    artist = "ASD Studio",
                    album = "Liquid Glass Sessions",
                    durationMs = sampleFiles["sample_1"]?.second ?: 16000L,
                    uriString = sampleFiles["sample_1"]?.first.orEmpty(),
                    coverResId = R.drawable.img_cover_aurora_pulse_1798695265023,
                    isSample = true
                ),
                Track(
                    id = "sample_2",
                    title = "Golden Prism",
                    artist = "Solar Echoes",
                    album = "Warm Sessions",
                    durationMs = sampleFiles["sample_2"]?.second ?: 18000L,
                    uriString = sampleFiles["sample_2"]?.first.orEmpty(),
                    coverResId = R.drawable.img_cover_neon_vinyl_1798695279148,
                    isSample = true
                ),
                Track(
                    id = "sample_3",
                    title = "Midnight Vinyl",
                    artist = "Luna Waves",
                    album = "Pure Soundscapes",
                    durationMs = sampleFiles["sample_3"]?.second ?: 15000L,
                    uriString = sampleFiles["sample_3"]?.first.orEmpty(),
                    coverResId = R.drawable.img_cover_midnight_1794679657170,
                    isSample = true
                ),
                Track(
                    id = "sample_4",
                    title = "Velvet Pulse",
                    artist = "Amber Drift",
                    album = "Warm Sessions",
                    durationMs = sampleFiles["sample_4"]?.second ?: 17000L,
                    uriString = sampleFiles["sample_4"]?.first.orEmpty(),
                    coverResId = R.drawable.img_cover_sunrise_1794679657619,
                    isSample = true
                )
            )
            rebuildTracks()
        }
    }

    suspend fun scanDeviceAudio(): Int = withContext(Dispatchers.IO) {
        val found = mutableListOf<Track>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        try {
            appContext.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Untitled Track"
                    val artist = cursor.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown Artist"
                    val album = cursor.getString(albumCol)?.takeIf { it.isNotBlank() } ?: "Unknown Album"
                    val duration = cursor.getLong(durationCol).coerceAtLeast(0L)
                    val albumId = cursor.getLong(albumIdCol)

                    if (duration < 2000L) continue

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val artUri = ContentUris.withAppendedId(
                        Uri.parse("content://media/external/audio/albumart"),
                        albumId
                    ).toString()

                    found.add(
                        Track(
                            id = "device_$id",
                            title = title,
                            artist = artist,
                            album = album,
                            durationMs = duration,
                            uriString = contentUri.toString(),
                            albumArtUri = artUri,
                            coverResId = R.drawable.img_cover_midnight_1794679657170,
                            isSample = false
                        )
                    )
                }
            }
        } catch (_: Exception) {
        }

        deviceTracksCache = found
        rebuildTracks()
        found.size
    }

    fun addCustomTrack(title: String, artist: String, url: String): Track {
        val track = Track(
            id = "custom_${System.currentTimeMillis()}",
            title = title.trim().ifBlank { "Custom Track" },
            artist = artist.trim().ifBlank { "ASD Stream" },
            album = "Added Tracks",
            durationMs = 0L,
            uriString = url.trim(),
            coverResId = R.drawable.img_cover_sunrise_1794679657619,
            isSample = false
        )
        customTracks.add(0, track)
        saveCustomTracks()
        rebuildTracks()
        return track
    }

    @Synchronized
    fun addDownloadedTrack(
        id: String,
        title: String,
        artist: String,
        album: String,
        uriString: String,
        durationMs: Long
    ): Track {
        val existing = customTracks.firstOrNull { it.id == id }
        if (existing != null) {
            return existing.copy(playCount = playCounts[existing.id] ?: 0)
        }
        val track = Track(
            id = id,
            title = title.trim().ifBlank { "Downloaded Audio" },
            artist = artist.trim().ifBlank { "ASD Downloads" },
            album = album,
            durationMs = durationMs.coerceAtLeast(0L),
            uriString = uriString,
            coverResId = if (album.contains("Instagram", ignoreCase = true)) {
                R.drawable.img_cover_sunrise_1794679657619
            } else {
                R.drawable.img_cover_midnight_1794679657170
            },
            isSample = false
        )
        customTracks.add(0, track)
        saveCustomTracks()
        rebuildTracks()
        return track
    }

    fun addPickedAudioUri(uri: Uri): Track {
        try {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }

        var displayName = "Local Audio"
        try {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        displayName = c.getString(idx)?.substringBeforeLast('.') ?: displayName
                    }
                }
            }
        } catch (_: Exception) {
        }

        val track = Track(
            id = "picked_${uri.toString().hashCode()}",
            title = displayName,
            artist = "Device Audio",
            album = "Picked Files",
            durationMs = 0L,
            uriString = uri.toString(),
            coverResId = R.drawable.img_cover_midnight_1794679657170,
            isSample = false
        )
        if (customTracks.none { it.id == track.id }) {
            customTracks.add(0, track)
            saveCustomTracks()
            rebuildTracks()
        }
        return track.copy(playCount = playCounts[track.id] ?: 0)
    }

    fun recordTrackPlay(trackId: String): Int {
        val nextCount = (playCounts[trackId] ?: 0) + 1
        playCounts[trackId] = nextCount
        val nextTotal = _totalPlayCount.value + 1
        _totalPlayCount.value = nextTotal

        savePlayCounts()
        prefs.edit().putInt(KEY_TOTAL_PLAY_COUNT, nextTotal).apply()
        rebuildTracks()
        return nextCount
    }

    fun resetPlayCounts() {
        playCounts.clear()
        _totalPlayCount.value = 0
        prefs.edit()
            .remove(KEY_TRACK_PLAY_COUNTS)
            .putInt(KEY_TOTAL_PLAY_COUNT, 0)
            .apply()
        rebuildTracks()
    }

    fun setDarkMode(enabled: Boolean) {
        val nextTheme = if (enabled) AppThemeId.OBSIDIAN_DARK else AppThemeId.PURE_WHITE
        setAppTheme(nextTheme)
    }

    fun toggleDarkMode() {
        setDarkMode(!_isDarkMode.value)
    }

    fun setAppTheme(themeId: AppThemeId) {
        val spec = AppThemeCatalog.specFor(themeId)
        _appThemeId.value = themeId
        _isDarkMode.value = spec.isDark
        prefs.edit()
            .putString(KEY_APP_THEME_ID, themeId.storageKey)
            .putBoolean(KEY_DARK_MODE, spec.isDark)
            .apply()
    }

    fun setLiquidGlassEnabled(enabled: Boolean) {
        _liquidGlassEnabled.value = enabled
        prefs.edit().putBoolean(KEY_LIQUID_GLASS, enabled).apply()
    }

    fun setUltraLiteMode(enabled: Boolean) {
        _ultraLiteMode.value = enabled
        prefs.edit().putBoolean(KEY_ULTRA_LITE_MODE, enabled).apply()
    }

    fun updateTrackMetadata(trackId: String, newTitle: String, newArtist: String) {
        val cleanTitle = newTitle.trim()
        val cleanArtist = newArtist.trim()
        if (cleanTitle.isBlank()) return
        trackOverrides[trackId] = cleanTitle to cleanArtist.ifBlank { "Unknown Artist" }
        saveTrackOverrides()
        rebuildTracks()
    }

    fun toggleFavorite(trackId: String) {
        val next = _favoriteTrackIds.value.toMutableSet()
        if (!next.add(trackId)) {
            next.remove(trackId)
        }
        _favoriteTrackIds.value = next
        prefs.edit().putStringSet(KEY_FAVORITES, next).apply()
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _playbackSpeed.value = clamped
        prefs.edit().putFloat(KEY_PLAYBACK_SPEED, clamped).apply()
    }

    fun setAutoPlayNext(enabled: Boolean) {
        _autoPlayNext.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_PLAY_NEXT, enabled).apply()
    }

    fun setUpdateRepoSlug(slug: String) {
        val clean = slug.trim().ifBlank { DEFAULT_UPDATE_REPO_SLUG }
        _updateRepoSlug.value = clean
        prefs.edit().putString(KEY_UPDATE_REPO_SLUG, clean).apply()
    }

    fun createPlaylist(rawName: String): MusicPlaylist? {
        val cleanName = rawName.trim()
        if (cleanName.isBlank()) return null
        val playlist = MusicPlaylist(
            id = "pl_${System.currentTimeMillis()}_${_playlists.value.size}",
            name = cleanName
        )
        val updated = listOf(playlist) + _playlists.value
        _playlists.value = updated
        savePlaylists(updated)
        return playlist
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isBlank()) return
        val updated = _playlists.value.map {
            if (it.id == playlistId) it.copy(name = cleanName) else it
        }
        _playlists.value = updated
        savePlaylists(updated)
    }

    fun deletePlaylist(playlistId: String) {
        val updated = _playlists.value.filterNot { it.id == playlistId }
        _playlists.value = updated
        savePlaylists(updated)
    }

    fun toggleTrackInPlaylist(playlistId: String, trackId: String): Boolean {
        var added = false
        val updated = _playlists.value.map { pl ->
            if (pl.id != playlistId) {
                pl
            } else {
                val nextIds = if (pl.trackIds.contains(trackId)) {
                    added = false
                    pl.trackIds.filterNot { it == trackId }
                } else {
                    added = true
                    pl.trackIds + trackId
                }
                pl.copy(trackIds = nextIds)
            }
        }
        _playlists.value = updated
        savePlaylists(updated)
        return added
    }

    fun addTrackToPlaylist(playlistId: String, trackId: String) {
        val updated = _playlists.value.map { pl ->
            if (pl.id == playlistId && !pl.trackIds.contains(trackId)) {
                pl.copy(trackIds = pl.trackIds + trackId)
            } else {
                pl
            }
        }
        _playlists.value = updated
        savePlaylists(updated)
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        val updated = _playlists.value.map { pl ->
            if (pl.id == playlistId) {
                pl.copy(trackIds = pl.trackIds.filterNot { it == trackId })
            } else {
                pl
            }
        }
        _playlists.value = updated
        savePlaylists(updated)
    }

    fun saveTrackLyrics(trackId: String, rawLyrics: String) {
        val next = _trackLyrics.value.toMutableMap()
        val trimmed = rawLyrics.trim()
        if (trimmed.isEmpty()) {
            next.remove(trackId)
        } else {
            next[trackId] = trimmed
        }
        _trackLyrics.value = next
        saveTrackLyricsMap(next)
    }

    private fun rebuildTracks() {
        val merged = (deviceTracksCache + customTracks + sampleTracksCache)
            .distinctBy { it.id }
            .map { track ->
                val override = trackOverrides[track.id]
                track.copy(
                    title = override?.first ?: track.title,
                    artist = override?.second ?: track.artist,
                    playCount = playCounts[track.id] ?: 0
                )
            }
        _tracks.value = merged
    }

    private fun loadTrackOverrides(): Map<String, Pair<String, String>> {
        val raw = prefs.getString(KEY_TRACK_OVERRIDES_JSON, null) ?: return emptyMap()
        return try {
            val json = JSONObject(raw)
            val map = mutableMapOf<String, Pair<String, String>>()
            json.keys().forEach { key ->
                val obj = json.optJSONObject(key)
                if (obj != null) {
                    val t = obj.optString("title").trim()
                    val a = obj.optString("artist").trim()
                    if (t.isNotBlank()) {
                        map[key] = t to a.ifBlank { "Unknown Artist" }
                    }
                }
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun saveTrackOverrides() {
        val json = JSONObject()
        trackOverrides.forEach { (id, pair) ->
            val obj = JSONObject()
            obj.put("title", pair.first)
            obj.put("artist", pair.second)
            json.put(id, obj)
        }
        prefs.edit().putString(KEY_TRACK_OVERRIDES_JSON, json.toString()).apply()
    }

    private fun loadFavorites(): Set<String> {
        return prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()
    }

    private fun loadPlayCounts(): Map<String, Int> {
        val raw = prefs.getString(KEY_TRACK_PLAY_COUNTS, null) ?: return emptyMap()
        return try {
            val json = JSONObject(raw)
            val map = mutableMapOf<String, Int>()
            json.keys().forEach { key ->
                map[key] = json.optInt(key, 0)
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun savePlayCounts() {
        val json = JSONObject()
        playCounts.forEach { (k, v) -> json.put(k, v) }
        prefs.edit().putString(KEY_TRACK_PLAY_COUNTS, json.toString()).apply()
    }

    private fun loadCustomTracks(): List<Track> {
        val raw = prefs.getString(KEY_CUSTOM_TRACKS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                Track(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    artist = obj.getString("artist"),
                    album = obj.optString("album", "Added Tracks"),
                    durationMs = obj.optLong("durationMs", 0L),
                    uriString = obj.getString("uriString"),
                    coverResId = R.drawable.img_cover_sunrise_1794679657619
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveCustomTracks() {
        val arr = JSONArray()
        customTracks.forEach { track ->
            val obj = JSONObject()
            obj.put("id", track.id)
            obj.put("title", track.title)
            obj.put("artist", track.artist)
            obj.put("album", track.album)
            obj.put("durationMs", track.durationMs)
            obj.put("uriString", track.uriString)
            arr.put(obj)
        }
        prefs.edit().putString(KEY_CUSTOM_TRACKS, arr.toString()).apply()
    }

    private fun loadPlaylists(): List<MusicPlaylist> {
        val raw = prefs.getString(KEY_PLAYLISTS_JSON, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                val idsArr = obj.optJSONArray("trackIds") ?: JSONArray()
                val ids = List(idsArr.length()) { i -> idsArr.optString(i) }.filter { it.isNotBlank() }
                MusicPlaylist(
                    id = obj.getString("id"),
                    name = obj.optString("name", "Playlist").ifBlank { "Playlist" },
                    trackIds = ids,
                    createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis())
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun savePlaylists(playlists: List<MusicPlaylist>) {
        val arr = JSONArray()
        playlists.forEach { pl ->
            val obj = JSONObject()
            obj.put("id", pl.id)
            obj.put("name", pl.name)
            obj.put("createdAtMs", pl.createdAtMs)
            val idsArr = JSONArray()
            pl.trackIds.forEach { idsArr.put(it) }
            obj.put("trackIds", idsArr)
            arr.put(obj)
        }
        prefs.edit().putString(KEY_PLAYLISTS_JSON, arr.toString()).apply()
    }

    private fun loadTrackLyrics(): Map<String, String> {
        val raw = prefs.getString(KEY_TRACK_LYRICS_JSON, null) ?: return emptyMap()
        return try {
            val json = JSONObject(raw)
            val map = mutableMapOf<String, String>()
            json.keys().forEach { key ->
                val text = json.optString(key).trim()
                if (text.isNotBlank()) {
                    map[key] = text
                }
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun saveTrackLyricsMap(map: Map<String, String>) {
        val json = JSONObject()
        map.forEach { (k, v) -> json.put(k, v) }
        prefs.edit().putString(KEY_TRACK_LYRICS_JSON, json.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "asd_music_prefs"
        private const val KEY_DARK_MODE = "is_dark_mode"
        private const val KEY_APP_THEME_ID = "app_theme_id"
        private const val KEY_LIQUID_GLASS = "liquid_glass_enabled"
        private const val KEY_ULTRA_LITE_MODE = "ultra_lite_mode"
        private const val KEY_TRACK_OVERRIDES_JSON = "track_overrides_json"
        private const val KEY_FAVORITES = "favorite_track_ids"
        private const val KEY_TOTAL_PLAY_COUNT = "total_play_count"
        private const val KEY_TRACK_PLAY_COUNTS = "track_play_counts_json"
        private const val KEY_PLAYBACK_SPEED = "playback_speed"
        private const val KEY_AUTO_PLAY_NEXT = "auto_play_next"
        private const val KEY_CUSTOM_TRACKS = "custom_tracks_json"
        private const val KEY_PLAYLISTS_JSON = "playlists_json"
        private const val KEY_TRACK_LYRICS_JSON = "track_lyrics_json"
        private const val KEY_UPDATE_REPO_SLUG = "update_repo_slug"
        private const val DEFAULT_UPDATE_REPO_SLUG = "jafar4686/apk-music-"
    }
}
