package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.random.Random

@Keep
@IgnoreExtraProperties
data class ListeningRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val roomName: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val memberUids: List<String> = emptyList(),
    val currentTrackTitle: String = "",
    val currentTrackArtist: String = "",
    val currentTrackUrl: String = "",
    val playing: Boolean = false,
    val positionMs: Long = 0L,
    val trackChangedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val memberCount: Int
        get() = memberUids.size

    val hasPlayableStream: Boolean
        get() = currentTrackUrl.startsWith("http://", ignoreCase = true) ||
            currentTrackUrl.startsWith("https://", ignoreCase = true)
}

sealed interface RoomsListUiState {
    data object Loading : RoomsListUiState
    data class Success(val rooms: List<ListeningRoom>) : RoomsListUiState
    data class Error(val message: String) : RoomsListUiState
}

object RoomCodeGenerator {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val VALID_REGEX = Regex("^[A-Z0-9]{6}$")

    fun generate(): String {
        return buildString(6) {
            repeat(6) {
                append(ALPHABET[Random.nextInt(ALPHABET.length)])
            }
        }
    }

    fun normalize(raw: String): String {
        return raw.trim().uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(6)
    }

    fun isValid(code: String): Boolean = VALID_REGEX.matches(code)
}
