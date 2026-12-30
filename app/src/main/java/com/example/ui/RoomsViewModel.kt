package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.RoomRepository
import com.example.model.ListeningRoom
import com.example.model.RoomCodeGenerator
import com.example.model.RoomsListUiState
import com.example.model.Track
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RoomsViewModel(
    private val currentUserId: String,
    private val repository: RoomRepository
) : ViewModel() {

    val myRoomsState: StateFlow<RoomsListUiState> = repository.observeMyRooms(currentUserId)
        .map<List<ListeningRoom>, RoomsListUiState> { RoomsListUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(RoomsListUiState.Error(rootError.message ?: "Failed to load online rooms"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = RoomsListUiState.Loading
        )

    private val _activeRoom = MutableStateFlow<ListeningRoom?>(null)
    val activeRoom: StateFlow<ListeningRoom?> = _activeRoom.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _autoSyncAudio = MutableStateFlow(true)
    val autoSyncAudio: StateFlow<Boolean> = _autoSyncAudio.asStateFlow()

    private var activeRoomJob: Job? = null

    fun setAutoSyncAudio(enabled: Boolean) {
        _autoSyncAudio.value = enabled
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun openRoom(room: ListeningRoom) {
        startObservingRoom(room.roomCode, seed = room)
    }

    fun exitRoomView() {
        activeRoomJob?.cancel()
        activeRoomJob = null
        _activeRoom.value = null
    }

    fun createRoom(
        roomName: String,
        currentTrack: Track?,
        isPlaying: Boolean,
        positionMs: Long
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createRoom(
                roomName = roomName,
                initialTrackTitle = currentTrack?.title.orEmpty(),
                initialTrackArtist = currentTrack?.artist.orEmpty(),
                initialTrackUrl = currentTrack?.uriString.orEmpty(),
                initialPlaying = isPlaying,
                initialPositionMs = positionMs
            )
            _isBusy.value = false
            result.onSuccess { room ->
                startObservingRoom(room.roomCode, seed = room)
                _statusMessage.value = "Room created! Share code ${room.roomCode}"
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Could not create room"
            }
        }
    }

    fun joinRoomByCode(rawCode: String) {
        val code = RoomCodeGenerator.normalize(rawCode)
        if (!RoomCodeGenerator.isValid(code)) {
            _statusMessage.value = "Enter a valid 6-character room code"
            return
        }
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.joinRoom(code)
            _isBusy.value = false
            result.onSuccess { room ->
                startObservingRoom(room.roomCode, seed = room)
                _statusMessage.value = "Joined room ${room.roomName}"
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Could not join room $code"
            }
        }
    }

    fun syncCurrentTrackToRoom(
        track: Track?,
        overrideStreamUrl: String,
        playing: Boolean,
        positionMs: Long
    ) {
        val room = _activeRoom.value ?: return
        if (room.hostUid != currentUserId) return
        val title = track?.title ?: room.currentTrackTitle.ifBlank { "Shared Stream" }
        val artist = track?.artist ?: room.currentTrackArtist.ifBlank { "ASD MUSIC Room" }
        val url = overrideStreamUrl.trim().ifBlank { track?.uriString.orEmpty() }
        viewModelScope.launch {
            val result = repository.updateRoomPlayback(
                roomCode = room.roomCode,
                trackTitle = title,
                trackArtist = artist,
                trackUrl = url,
                playing = playing,
                positionMs = positionMs
            )
            result.onSuccess {
                _statusMessage.value = "Synced track with room ${room.roomCode}"
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Failed to sync track"
            }
        }
    }

    fun pushPlaybackState(
        title: String,
        artist: String,
        url: String,
        playing: Boolean,
        positionMs: Long
    ) {
        val room = _activeRoom.value ?: return
        if (room.hostUid != currentUserId) return
        viewModelScope.launch {
            val result = repository.updateRoomPlayback(
                roomCode = room.roomCode,
                trackTitle = title,
                trackArtist = artist,
                trackUrl = url,
                playing = playing,
                positionMs = positionMs
            )
            result.onFailure { err ->
                _statusMessage.value = err.message ?: "Failed to update room playback"
            }
        }
    }

    fun renameActiveRoom(newName: String) {
        val room = _activeRoom.value ?: return
        if (room.hostUid != currentUserId) return
        viewModelScope.launch {
            val result = repository.renameRoom(room.roomCode, newName)
            result.onSuccess {
                _statusMessage.value = "Room renamed"
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Could not rename room"
            }
        }
    }

    fun leaveOrCloseActiveRoom() {
        val room = _activeRoom.value ?: return
        if (_isBusy.value) return
        val isHost = room.hostUid == currentUserId
        viewModelScope.launch {
            _isBusy.value = true
            activeRoomJob?.cancel()
            activeRoomJob = null
            val result = repository.leaveOrCloseRoom(room)
            _isBusy.value = false
            result.onSuccess {
                _activeRoom.value = null
                _statusMessage.value = if (isHost) "Room closed" else "Left room ${room.roomCode}"
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Could not leave room"
                startObservingRoom(room.roomCode, seed = room)
            }
        }
    }

    private fun startObservingRoom(roomCode: String, seed: ListeningRoom? = null) {
        activeRoomJob?.cancel()
        if (seed != null) {
            _activeRoom.value = seed
        }
        activeRoomJob = viewModelScope.launch {
            repository.observeRoom(roomCode)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    _statusMessage.value = firestoreError?.message ?: error.message ?: "Room sync disconnected"
                }
                .collect { updated ->
                    if (updated == null) {
                        _activeRoom.value = null
                        _statusMessage.value = "This room was closed by the host"
                    } else {
                        _activeRoom.value = updated
                    }
                }
        }
    }

    override fun onCleared() {
        activeRoomJob?.cancel()
        super.onCleared()
    }
}
