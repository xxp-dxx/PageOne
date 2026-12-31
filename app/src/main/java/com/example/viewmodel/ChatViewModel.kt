package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreThrowable
import com.example.data.model.DecryptedMessage
import com.example.data.model.UserProfile
import com.example.data.repository.ChatRepository
import com.example.data.repository.UserAndSocialRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatViewModel(
    private val chatRepo: ChatRepository,
    private val userRepo: UserAndSocialRepository,
    private val chatId: String,
    private val currentUserId: String,
    private val peerUid: String
) : ViewModel() {

    private val _identityReady = MutableStateFlow(false)

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    val peerProfile: StateFlow<UserProfile?> = userRepo.observeMyProfile(peerUid)
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            Log.w(TAG, "Peer profile stream error", root)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val myProfile: StateFlow<UserProfile?> = userRepo.observeMyProfile(currentUserId)
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            Log.w(TAG, "My profile stream error", root)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val safetyNumber: StateFlow<String> = combine(
        peerProfile,
        _identityReady
    ) { peer, ready ->
        if (!ready) {
            "Syncing encryption keys..."
        } else {
            val identity = chatRepo.cryptoManager.getOrCreateIdentityKey(currentUserId)
            chatRepo.cryptoManager.computeConversationSafetyNumber(
                myPublicKeyBase64 = identity.publicKeyBase64,
                peerPublicKeyBase64 = peer?.publicKey.orEmpty()
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "Syncing encryption keys...")

    val messages: StateFlow<List<DecryptedMessage>> = combine(
        chatRepo.observeEncryptedMessages(chatId, currentUserId),
        peerProfile,
        _identityReady
    ) { encrypted, peer, ready ->
        if (!ready) {
            emptyList()
        } else {
            chatRepo.decryptConversationMessages(
                myUid = currentUserId,
                chatId = chatId,
                peerPublicKey = peer?.publicKey.orEmpty(),
                encryptedMessages = encrypted
            )
        }
    }
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            Log.w(TAG, "Messages stream error", root)
            _errorMessage.value = root.message ?: "Unable to load messages"
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            // Ensure account's synced E2EE keypair is restored from private settings before
            // decrypting or sending any message, preventing key-generation race conditions.
            userRepo.ensureUserBootstrap()
            _identityReady.value = true
        }
    }

    fun sendMessage(plaintext: String, onSent: () -> Unit) {
        val my = myProfile.value ?: return
        val peer = peerProfile.value ?: return
        if (plaintext.isBlank()) return

        viewModelScope.launch {
            _isSending.value = true
            if (!_identityReady.value) {
                userRepo.ensureUserBootstrap()
                _identityReady.value = true
            }
            chatRepo.sendEncryptedMessage(my, peer, chatId, plaintext)
                .onSuccess { onSent() }
                .onFailure { _errorMessage.value = it.message ?: "Failed to encrypt & send" }
            _isSending.value = false
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    private companion object {
        const val TAG = "ChatVM"
    }
}
