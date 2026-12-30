package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ListeningRoom
import com.example.model.RoomCodeGenerator
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class RoomRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google to use Online Listening Rooms.")
        }
        return uid
    }

    private fun currentDisplayName(): String {
        val raw = auth.currentUser?.displayName?.trim().orEmpty()
        return raw.take(40).ifBlank { "Listener" }
    }

    fun observeMyRooms(expectedUid: String): Flow<List<ListeningRoom>> = flow {
        val uid = requireUserId()
        require(uid == expectedUid) { "Session mismatch while observing rooms." }
        val path = "rooms"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ListeningRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRoom(roomCode: String): Flow<ListeningRoom?> = flow {
        val uid = requireUserId()
        val normalized = RoomCodeGenerator.normalize(roomCode)
        require(RoomCodeGenerator.isValid(normalized)) { "Invalid 6-character room code." }
        val path = "rooms/$normalized"
        emitAll(
            db.collection("rooms")
                .document(normalized)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        ListeningRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createRoom(
        roomName: String,
        initialTrackTitle: String,
        initialTrackArtist: String,
        initialTrackUrl: String,
        initialPlaying: Boolean,
        initialPositionMs: Long
    ): Result<ListeningRoom> {
        var docPath = "rooms"
        return try {
            val uid = requireUserId()
            val cleanName = roomName.trim().take(40).ifBlank { "ASD Music Room" }
            val safeName = if (cleanName.length < 2) "Room $cleanName" else cleanName
            val safeTitle = initialTrackTitle.trim().take(120)
            val safeArtist = initialTrackArtist.trim().take(80)
            val safeUrl = sanitizeStreamUrl(initialTrackUrl)
            val safePos = initialPositionMs.coerceIn(0L, 86400000L)
            val hostName = currentDisplayName()
            val nowMs = System.currentTimeMillis()

            var lastError: Exception? = null
            repeat(3) {
                val code = RoomCodeGenerator.generate()
                val docRef = db.collection("rooms").document(code)
                docPath = docRef.path
                try {
                    val existing = docRef.get().await()
                    if (existing.exists()) return@repeat

                    val payload = mapOf(
                        "roomCode" to code,
                        "roomName" to safeName,
                        "hostUid" to uid,
                        "hostName" to hostName,
                        "memberUids" to listOf(uid),
                        "currentTrackTitle" to safeTitle,
                        "currentTrackArtist" to safeArtist,
                        "currentTrackUrl" to safeUrl,
                        "playing" to initialPlaying,
                        "positionMs" to safePos,
                        "trackChangedAtMs" to nowMs,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(payload).await()
                    return Result.success(
                        ListeningRoom(
                            id = code,
                            roomCode = code,
                            roomName = safeName,
                            hostUid = uid,
                            hostName = hostName,
                            memberUids = listOf(uid),
                            currentTrackTitle = safeTitle,
                            currentTrackArtist = safeArtist,
                            currentTrackUrl = safeUrl,
                            playing = initialPlaying,
                            positionMs = safePos,
                            trackChangedAtMs = nowMs
                        )
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                }
            }

            val finalError = lastError ?: IllegalStateException("Could not allocate a unique room code.")
            handleFirestoreError(finalError, OperationType.CREATE, docPath)
            Result.failure(finalError)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(rawCode: String): Result<ListeningRoom> {
        val code = RoomCodeGenerator.normalize(rawCode)
        var docPath = "rooms/$code"
        return try {
            val uid = requireUserId()
            if (!RoomCodeGenerator.isValid(code)) {
                return Result.failure(IllegalArgumentException("Enter a valid 6-character room code."))
            }
            val docRef = db.collection("rooms").document(code)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                return Result.failure(NoSuchElementException("No room found with code $code."))
            }
            val room = snapshot.toObject(
                ListeningRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Could not read room details."))

            if (uid !in room.memberUids) {
                if (room.memberUids.size >= 25) {
                    return Result.failure(IllegalStateException("This room is full (25/25 listeners)."))
                }
                docRef.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(room.copy(memberUids = room.memberUids + uid))
            }
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRoomPlayback(
        roomCode: String,
        trackTitle: String,
        trackArtist: String,
        trackUrl: String,
        playing: Boolean,
        positionMs: Long
    ): Result<Unit> {
        val code = RoomCodeGenerator.normalize(roomCode)
        val docPath = "rooms/$code"
        return try {
            requireUserId()
            if (!RoomCodeGenerator.isValid(code)) {
                return Result.failure(IllegalArgumentException("Invalid room code."))
            }
            val payload = mapOf(
                "currentTrackTitle" to trackTitle.trim().take(120),
                "currentTrackArtist" to trackArtist.trim().take(80),
                "currentTrackUrl" to sanitizeStreamUrl(trackUrl),
                "playing" to playing,
                "positionMs" to positionMs.coerceIn(0L, 86400000L),
                "trackChangedAtMs" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("rooms").document(code).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun renameRoom(roomCode: String, newName: String): Result<Unit> {
        val code = RoomCodeGenerator.normalize(roomCode)
        val docPath = "rooms/$code"
        return try {
            requireUserId()
            val clean = newName.trim().take(40)
            if (clean.length < 2) {
                return Result.failure(IllegalArgumentException("Room name must be at least 2 characters."))
            }
            db.collection("rooms").document(code).update(
                mapOf(
                    "roomName" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun leaveOrCloseRoom(room: ListeningRoom): Result<Unit> {
        val code = RoomCodeGenerator.normalize(room.roomCode)
        val docPath = "rooms/$code"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("rooms").document(code)
            if (room.hostUid == uid) {
                docRef.delete().await()
            } else {
                docRef.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayRemove(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun sanitizeStreamUrl(raw: String): String {
        val trimmed = raw.trim().take(1000)
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            ""
        }
    }
}
