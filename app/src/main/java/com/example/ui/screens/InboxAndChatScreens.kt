package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.crypto.E2eeCryptoManager
import com.example.data.firebase.UiState
import com.example.data.repository.ChatRepository
import com.example.data.repository.UserAndSocialRepository
import com.example.ui.components.AnimatedWavyRibbon
import com.example.ui.components.OrganicWaveCardOverlay
import com.example.ui.components.PageOneCard
import com.example.ui.components.PageOneInputField
import com.example.ui.components.WriterAvatar
import com.example.ui.components.dustyTileColorForSeed
import com.example.ui.theme.EmeraldStreak
import com.example.ui.theme.LocalAppTheme
import com.example.ui.theme.PaperChatIncoming
import com.example.ui.theme.PaperChatInk
import com.example.ui.theme.PaperChatMuted
import com.example.ui.theme.PaperChatOutgoing
import com.example.ui.theme.PaperChatSurface
import com.example.viewmodel.ChatViewModel
import com.example.viewmodel.DriftViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@Composable
fun InboxScreen(
    viewModel: DriftViewModel,
    bottomInsetPadding: Dp,
    onOpenChat: (chatId: String, peerUid: String) -> Unit
) {
    val activeTheme = LocalAppTheme.current
    val scope = rememberCoroutineScope()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val writers by viewModel.discoverableWriters.collectAsStateWithLifecycle()
    val settingsState by viewModel.mySettingsState.collectAsStateWithLifecycle()
    val blocked = (settingsState as? UiState.Success)?.data?.blockedUids.orEmpty().toSet()

    val visibleConversations = remember(conversations, blocked) {
        conversations.filter { conv ->
            conv.participantUids.none { it != viewModel.currentUserId && it in blocked }
        }
    }
    val suggestedWriters = remember(writers, blocked, viewModel.currentUserId) {
        writers.filter { it.uid != viewModel.currentUserId && it.uid !in blocked && it.publicKey.isNotBlank() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 660.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .padding(bottom = bottomInsetPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Encrypted Letters",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = "E2EE active",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            "P-256 E2EE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (suggestedWriters.isNotEmpty()) {
                Text(
                    text = "Writers Nearby",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(suggestedWriters, key = { it.uid }) { peer ->
                        val tileColor = remember(peer.uid, activeTheme.isDark) {
                            dustyTileColorForSeed(peer.uid, !activeTheme.isDark)
                        }
                        PageOneCard(
                            cornerRadius = 24.dp,
                            containerColor = tileColor,
                            borderColor = null,
                            onClick = {
                                scope.launch {
                                    viewModel.openOrCreateChat(peer)
                                        .onSuccess { chatId -> onOpenChat(chatId, peer.uid) }
                                        .onFailure { viewModel.showMessage(it.message ?: "Unable to start chat") }
                                }
                            },
                            modifier = Modifier.width(132.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OrganicWaveCardOverlay(
                                    lineColor = Color(0xFF141417),
                                    modifier = Modifier.matchParentSize()
                                )
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.Start,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    WriterAvatar(
                                        avatarUrl = peer.avatarUrl,
                                        displayName = peer.displayName,
                                        size = 46.dp,
                                        ringBackgroundColor = tileColor
                                    )
                                    Text(
                                        text = peer.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color(0xFF141417),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@${peer.username.ifBlank { "writer" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF141417).copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (visibleConversations.isEmpty()) {
                PageOneCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AnimatedWavyRibbon(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp),
                            ribbonCount = 3
                        )
                        Column(
                            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp, top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Zero-Knowledge Letters", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Every note is sealed on your device with ECDH P-256 and AES-256-GCM before touching the cloud. Pick a writer above to open a letter thread.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(visibleConversations, key = { it.id }) { conv ->
                        val peerUid = conv.participantUids.firstOrNull { it != viewModel.currentUserId }.orEmpty()
                        val peerName = conv.participantNames[peerUid] ?: "Page One Writer"
                        val peerHandle = conv.participantUsernames[peerUid].orEmpty()
                        val peerAvatar = conv.participantAvatars[peerUid].orEmpty()

                        PageOneCard(
                            cornerRadius = 24.dp,
                            onClick = { if (peerUid.isNotBlank()) onOpenChat(conv.id, peerUid) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("conversation_card_${conv.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                WriterAvatar(peerAvatar, peerName, size = 48.dp)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = peerName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (peerHandle.isNotBlank()) {
                                        Text(
                                            text = "@$peerHandle",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = if (conv.lastMessageCiphertext.isNotBlank()) "Encrypted letter" else "Thread opened",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Filled.Lock,
                                            contentDescription = "Encrypted",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reference Image 2 Left Phone Layout:
 * Dark near-black top shell header with rounded bottom corners framing a soft paper-light chat sheet,
 * crisp white incoming bubbles with tiny side avatars, dark outgoing bubbles, and pill composer dock.
 */
@Composable
fun ChatScreen(
    driftViewModel: DriftViewModel,
    chatId: String,
    peerUid: String,
    onBack: () -> Unit
) {
    val activeTheme = LocalAppTheme.current
    val context = LocalContext.current
    val chatViewModel: ChatViewModel = viewModel(
        key = "${driftViewModel.currentUserId}_$chatId",
        factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                val db = FirebaseFirestore.getInstance(appCtx.getString(R.string.firestore_database_id))
                val crypto = E2eeCryptoManager(appCtx)
                ChatViewModel(
                    chatRepo = ChatRepository(db, crypto),
                    userRepo = UserAndSocialRepository(db, crypto),
                    chatId = chatId,
                    currentUserId = driftViewModel.currentUserId,
                    peerUid = peerUid
                )
            }
        }
    )

    val messages by chatViewModel.messages.collectAsStateWithLifecycle()
    val peerProfile by chatViewModel.peerProfile.collectAsStateWithLifecycle()
    val myProfile by chatViewModel.myProfile.collectAsStateWithLifecycle()
    val safetyNumber by chatViewModel.safetyNumber.collectAsStateWithLifecycle()
    val errorMessage by chatViewModel.errorMessage.collectAsStateWithLifecycle()
    val isSending by chatViewModel.isSending.collectAsStateWithLifecycle()

    var draftText by remember { mutableStateOf("") }
    var showSafetyDialog by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    val darkShell = if (activeTheme.isDark) MaterialTheme.colorScheme.background else Color(0xFF1A1613)
    val darkShellButton = Color(0xFF222328)
    val paperPanelBg = if (activeTheme.isDark) PaperChatSurface else Color(0xFFFAF5EC)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(darkShell)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Dark Editorial Header Cap (Image 2 left phone)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = darkShellButton,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Text(
                    text = peerProfile?.displayName ?: "Encrypted Letter",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = { showSafetyDialog = true },
                        shape = CircleShape,
                        color = darkShellButton,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("verify_safety_number_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.VerifiedUser,
                                contentDescription = "Verify Safety Number",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Box {
                        Surface(
                            onClick = { menuExpanded = true },
                            shape = CircleShape,
                            color = darkShellButton,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.MoreVert,
                                    contentDescription = "Chat actions",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("Report user") },
                                onClick = {
                                    menuExpanded = false
                                    driftViewModel.submitReport(
                                        targetType = "MESSAGE",
                                        targetId = chatId,
                                        targetAuthorId = peerUid,
                                        reason = "Abuse in E2EE chat",
                                        details = "Reported from encrypted chat header"
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Block user") },
                                onClick = {
                                    menuExpanded = false
                                    driftViewModel.blockUser(peerUid)
                                    onBack()
                                }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WriterAvatar(
                        avatarUrl = peerProfile?.avatarUrl.orEmpty(),
                        displayName = peerProfile?.displayName ?: "Writer",
                        size = 36.dp,
                        ringBackgroundColor = darkShell
                    )
                    Text(
                        text = "@${peerProfile?.username.orEmpty().ifBlank { "writer" }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(EmeraldStreak)
                    )
                    Text(
                        text = "E2EE Sealed",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Soft Paper Light Gray Sheet (Image 2 left phone)
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = paperPanelBg,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val isMine = msg.senderId == driftViewModel.currentUserId
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                            verticalAlignment = Alignment.Top
                        ) {
                            if (!isMine) {
                                WriterAvatar(
                                    avatarUrl = peerProfile?.avatarUrl.orEmpty(),
                                    displayName = peerProfile?.displayName ?: "Writer",
                                    size = 28.dp,
                                    ringBackgroundColor = paperPanelBg
                                )
                                Spacer(Modifier.width(8.dp))
                            }

                            Surface(
                                shape = if (isMine) {
                                    RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
                                } else {
                                    RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
                                },
                                color = if (isMine) PaperChatOutgoing else PaperChatIncoming,
                                modifier = Modifier.widthIn(max = 290.dp)
                            ) {
                                Text(
                                    text = msg.plaintext,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isMine) Color.White else PaperChatInk,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }

                // Paper Sheet Pill Composer Dock
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        PageOneInputField(
                            value = draftText,
                            onValueChange = { draftText = it.take(2000) },
                            label = "",
                            placeholder = "Type your encrypted letter...",
                            containerColor = Color.White,
                            textColor = PaperChatInk,
                            modifier = Modifier.testTag("chat_message_input")
                        )
                    }
                    Surface(
                        onClick = {
                            chatViewModel.sendMessage(draftText) { draftText = "" }
                        },
                        enabled = draftText.isNotBlank() && !isSending,
                        shape = CircleShape,
                        color = if (draftText.isNotBlank()) PaperChatOutgoing else PaperChatMuted.copy(alpha = 0.35f),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("send_chat_message_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send encrypted message",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSafetyDialog) {
        AlertDialog(
            onDismissRequest = { showSafetyDialog = false },
            title = { Text("End-to-End Encryption Verification") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Compare this 60-digit Safety Number with ${peerProfile?.displayName ?: "your contact"} to verify your conversation is encrypted end-to-end:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = safetyNumber,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Your Fingerprint: ${myProfile?.keyFingerprint.orEmpty().ifBlank { "Pending" }}",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = "Peer Fingerprint: ${peerProfile?.keyFingerprint.orEmpty().ifBlank { "Pending" }}",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = "EU GDPR & Privacy Notice: Only encrypted ciphertext, 12-byte IV, and routing metadata are stored in Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showSafetyDialog = false }) {
                    Text("Done")
                }
            }
        )
    }
}
