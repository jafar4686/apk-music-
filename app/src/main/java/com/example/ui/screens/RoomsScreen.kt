package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.GoogleSignInButton
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutFromGoogle
import com.example.data.RoomRepository
import com.example.model.ListeningRoom
import com.example.model.RoomCodeGenerator
import com.example.model.RoomsListUiState
import com.example.model.Track
import com.example.ui.RoomsViewModel
import com.example.ui.formatDuration
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.PlusBlue
import com.example.ui.theme.RoseAccent
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

@Composable
fun RoomsScreen(
    currentTrack: Track?,
    isPlaying: Boolean,
    currentPositionMs: Long,
    onBack: () -> Unit,
    onRoomMessage: (String) -> Unit,
    onActiveRoomChanged: (ListeningRoom?) -> Unit,
    onSyncRemotePlayback: (ListeningRoom, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var authError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    authError = null
                },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 700.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "rooms_auth_header") {
                    RoomsTopBar(onBack = onBack, activeRoomCode = null)
                }

                item(key = "rooms_auth_card") {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, PlusBlue.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(PlusBlue.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = PlusBlue,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Text(
                                text = "Listen Together Online",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Sign in with Google to create or join a live listening room across multiple devices over the internet using a 6-character code.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!authError.isNullOrBlank()) {
                                Text(
                                    text = authError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoseAccent
                                )
                            }
                            GoogleSignInButton(
                                onAuthSuccess = {
                                    currentUser = Firebase.auth.currentUser
                                    authError = null
                                },
                                onAuthError = { msg -> authError = msg }
                            )
                            Text(
                                text = "Your local music player and downloads stay available anytime without signing in.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    } else {
        val uid = user.uid
        key(uid) {
            val roomsViewModel: RoomsViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        RoomsViewModel(
                            currentUserId = uid,
                            repository = RoomRepository(context.applicationContext)
                        )
                    }
                }
            )
            RoomsSignedInContent(
                uid = uid,
                displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Listener",
                roomsViewModel = roomsViewModel,
                currentTrack = currentTrack,
                isPlaying = isPlaying,
                currentPositionMs = currentPositionMs,
                onBack = onBack,
                onSignOut = {
                    roomsViewModel.exitRoomView()
                    onActiveRoomChanged(null)
                    signOutFromGoogle(credentialManager, scope) {
                        currentUser = null
                    }
                },
                onRoomMessage = onRoomMessage,
                onActiveRoomChanged = onActiveRoomChanged,
                onSyncRemotePlayback = onSyncRemotePlayback,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun RoomsSignedInContent(
    uid: String,
    displayName: String,
    roomsViewModel: RoomsViewModel,
    currentTrack: Track?,
    isPlaying: Boolean,
    currentPositionMs: Long,
    onBack: () -> Unit,
    onSignOut: () -> Unit,
    onRoomMessage: (String) -> Unit,
    onActiveRoomChanged: (ListeningRoom?) -> Unit,
    onSyncRemotePlayback: (ListeningRoom, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val roomsState by roomsViewModel.myRoomsState.collectAsStateWithLifecycle()
    val activeRoom by roomsViewModel.activeRoom.collectAsStateWithLifecycle()
    val isBusy by roomsViewModel.isBusy.collectAsStateWithLifecycle()
    val statusMessage by roomsViewModel.statusMessage.collectAsStateWithLifecycle()
    val autoSyncAudio by roomsViewModel.autoSyncAudio.collectAsStateWithLifecycle()

    var roomNameDraft by remember { mutableStateOf("$displayName's Room".take(40)) }
    var joinCodeDraft by remember { mutableStateOf("") }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            onRoomMessage(msg)
            roomsViewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(activeRoom) {
        onActiveRoomChanged(activeRoom)
        activeRoom?.let { room ->
            if (room.hostUid != uid && autoSyncAudio) {
                onSyncRemotePlayback(room, false)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "rooms_top_bar") {
                RoomsTopBar(
                    onBack = {
                        if (activeRoom != null) {
                            roomsViewModel.exitRoomView()
                        } else {
                            onBack()
                        }
                    },
                    activeRoomCode = activeRoom?.roomCode
                )
            }

            val room = activeRoom
            if (room != null) {
                item(key = "active_room_detail_${room.roomCode}") {
                    ActiveRoomSection(
                        room = room,
                        isHost = room.hostUid == uid,
                        isBusy = isBusy,
                        autoSyncAudio = autoSyncAudio,
                        currentTrack = currentTrack,
                        localPlaying = isPlaying,
                        localPositionMs = currentPositionMs,
                        onCopyCode = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Room Code", room.roomCode))
                            onRoomMessage("Copied code ${room.roomCode}")
                        },
                        onShareCode = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Join my ASD MUSIC listening room \"${room.roomName}\"!\nRoom Code: ${room.roomCode}"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Room Code"))
                        },
                        onToggleAutoSync = { roomsViewModel.setAutoSyncAudio(it) },
                        onSyncCurrentTrack = { streamUrl ->
                            roomsViewModel.syncCurrentTrackToRoom(
                                track = currentTrack,
                                overrideStreamUrl = streamUrl,
                                playing = isPlaying,
                                positionMs = currentPositionMs
                            )
                        },
                        onHostTogglePlayPause = {
                            roomsViewModel.pushPlaybackState(
                                title = room.currentTrackTitle,
                                artist = room.currentTrackArtist,
                                url = room.currentTrackUrl,
                                playing = !room.playing,
                                positionMs = room.positionMs
                            )
                        },
                        onHostSeek = { targetMs ->
                            roomsViewModel.pushPlaybackState(
                                title = room.currentTrackTitle,
                                artist = room.currentTrackArtist,
                                url = room.currentTrackUrl,
                                playing = room.playing,
                                positionMs = targetMs
                            )
                        },
                        onApplyStreamNow = { onSyncRemotePlayback(room, true) },
                        onLeaveOrClose = { roomsViewModel.leaveOrCloseActiveRoom() }
                    )
                }
            } else {
                // Create Room Card
                item(key = "create_room_card") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, PlusBlue.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(PlusBlue.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = PlusBlue)
                                }
                                Column {
                                    Text(
                                        text = "Create Listening Room",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Generates a 6-character code for friends to join",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = roomNameDraft,
                                onValueChange = { roomNameDraft = it.take(40) },
                                label = { Text("Room Name") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rooms_name_input")
                            )
                            Button(
                                onClick = {
                                    roomsViewModel.createRoom(
                                        roomName = roomNameDraft,
                                        currentTrack = currentTrack,
                                        isPlaying = isPlaying,
                                        positionMs = currentPositionMs
                                    )
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PlusBlue),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("rooms_create_button")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Create Room", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Join Room Card
                item(key = "join_room_card") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CyanAccent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, tint = CyanAccent)
                                }
                                Column {
                                    Text(
                                        text = "Join by Room Code",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Enter the 6-character code from the host",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = joinCodeDraft,
                                    onValueChange = { joinCodeDraft = RoomCodeGenerator.normalize(it) },
                                    placeholder = { Text("ASD742") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("rooms_join_code_input")
                                )
                                Button(
                                    onClick = { roomsViewModel.joinRoomByCode(joinCodeDraft) },
                                    enabled = !isBusy && joinCodeDraft.length == 6,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
                                    modifier = Modifier
                                        .height(54.dp)
                                        .testTag("rooms_join_button")
                                ) {
                                    Text("Join", fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                }

                // My Joined Rooms Heading & List
                item(key = "my_rooms_heading") {
                    Text(
                        text = "Your Active Rooms",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                when (val state = roomsState) {
                    is RoomsListUiState.Loading -> {
                        item(key = "rooms_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = PlusBlue)
                            }
                        }
                    }
                    is RoomsListUiState.Error -> {
                        item(key = "rooms_error") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = RoseAccent.copy(alpha = 0.1f))
                            ) {
                                Text(
                                    text = state.message,
                                    color = RoseAccent,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                    is RoomsListUiState.Success -> {
                        if (state.rooms.isEmpty()) {
                            item(key = "rooms_empty") {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Text(
                                        text = "No active rooms yet. Create one above or join with a friend's 6-character code.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(
                                items = state.rooms,
                                key = { it.roomCode }
                            ) { itemRoom ->
                                RoomListRow(
                                    room = itemRoom,
                                    isHost = itemRoom.hostUid == uid,
                                    onClick = { roomsViewModel.openRoom(itemRoom) }
                                )
                            }
                        }
                    }
                }

                // Account Footer
                item(key = "rooms_account_footer") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Signed in as $displayName",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Cloud sync enabled via Google Sign-In",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("rooms_sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sign Out")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomsTopBar(
    onBack: () -> Unit,
    activeRoomCode: String?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("rooms_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back"
                )
            }
            Column {
                Text(
                    text = "Listening Rooms",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (activeRoomCode != null) "Connected • Code $activeRoomCode" else "Multi-device sync over internet",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (activeRoomCode != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = EmeraldAccent.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "LIVE",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = EmeraldAccent,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun RoomListRow(
    room: ListeningRoom,
    isHost: Boolean,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("room_item_${room.roomCode}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background((if (isHost) PlusBlue else CyanAccent).copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Groups,
                    contentDescription = null,
                    tint = if (isHost) PlusBlue else CyanAccent
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = room.roomName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isHost) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = PlusBlue.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "HOST",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PlusBlue,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "Code: ${room.roomCode} • ${room.memberCount}/25 listeners",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = if (room.playing) "Playing" else "Open",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (room.playing) EmeraldAccent else PlusBlue,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun ActiveRoomSection(
    room: ListeningRoom,
    isHost: Boolean,
    isBusy: Boolean,
    autoSyncAudio: Boolean,
    currentTrack: Track?,
    localPlaying: Boolean,
    localPositionMs: Long,
    onCopyCode: () -> Unit,
    onShareCode: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onSyncCurrentTrack: (String) -> Unit,
    onHostTogglePlayPause: () -> Unit,
    onHostSeek: (Long) -> Unit,
    onApplyStreamNow: () -> Unit,
    onLeaveOrClose: () -> Unit
) {
    var streamUrlInput by remember(room.roomCode) { mutableStateOf(room.currentTrackUrl) }
    var sliderMs by remember(room.positionMs) { mutableFloatStateOf(room.positionMs.toFloat()) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Room Code Banner Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, PlusBlue.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = room.roomName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Hosted by ${room.hostName} • ${room.memberCount}/25 devices",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PlusBlue.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, PlusBlue.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = room.roomCode,
                        fontSize = 28.sp,
                        letterSpacing = 5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = PlusBlue,
                        modifier = Modifier
                            .padding(horizontal = 24.dp, vertical = 10.dp)
                            .testTag("active_room_code_text")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onCopyCode,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("rooms_copy_code_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Code", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onShareCode,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PlusBlue),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("rooms_share_code_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Now Playing Synced Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background((if (room.playing) EmeraldAccent else PlusBlue).copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = if (room.playing) EmeraldAccent else PlusBlue
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = room.currentTrackTitle.ifBlank { "No song synced yet" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(room.currentTrackArtist.ifBlank { "Waiting for host..." })
                                append(" • ")
                                append(if (room.playing) "Playing" else "Paused")
                                append(" (${formatDuration(room.positionMs)})")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (isHost) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onHostTogglePlayPause,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PlusBlue),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("rooms_host_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (room.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (room.playing) "Pause All" else "Play All", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onSyncCurrentTrack(streamUrlInput) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("rooms_sync_current_song_button")
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync Song", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    Slider(
                        value = sliderMs.coerceIn(0f, 300000f),
                        onValueChange = { sliderMs = it },
                        onValueChangeFinished = { onHostSeek(sliderMs.toLong()) },
                        valueRange = 0f..300000f,
                        colors = SliderDefaults.colors(thumbColor = PlusBlue, activeTrackColor = PlusBlue)
                    )

                    OutlinedTextField(
                        value = streamUrlInput,
                        onValueChange = { streamUrlInput = it.take(1000) },
                        label = { Text("Direct Stream URL (optional https://...mp3)") },
                        leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rooms_stream_url_input")
                    )
                    Text(
                        text = if (currentTrack != null) {
                            "Tip: Current local track \"${currentTrack.title}\" is ${if (localPlaying) "playing" else "paused"} at ${formatDuration(localPositionMs)}. Add a direct https:// audio URL so other devices play it automatically."
                        } else {
                            "Add a direct https:// audio URL so every joined device streams and stays in sync."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-Sync Audio Playback",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Follow host play, pause, and seek automatically",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoSyncAudio,
                            onCheckedChange = onToggleAutoSync,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = EmeraldAccent
                            ),
                            modifier = Modifier.testTag("rooms_auto_sync_switch")
                        )
                    }

                    if (room.hasPlayableStream) {
                        Button(
                            onClick = onApplyStreamNow,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("rooms_play_synced_stream_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Listen to Synced Stream", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    } else {
                        Text(
                            text = "Host is currently sharing track status only (no public stream URL attached).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Leave or Close Room Button
        OutlinedButton(
            onClick = onLeaveOrClose,
            enabled = !isBusy,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, RoseAccent.copy(alpha = 0.55f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseAccent),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("rooms_leave_or_close_button")
        ) {
            Icon(
                imageVector = if (isHost) Icons.Rounded.Delete else Icons.AutoMirrored.Rounded.ExitToApp,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isHost) "Close Room for Everyone" else "Leave Room",
                fontWeight = FontWeight.Bold
            )
        }
    }
}
