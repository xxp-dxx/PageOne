package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.crypto.E2eeCryptoManager
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.firebase.unwrapFirestoreThrowable
import com.example.data.model.Conversation
import com.example.data.model.DecryptedMessage
import com.example.data.model.EncryptedMessage
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ChatRepository(
    private val db: FirebaseFirestore,
    val cryptoManager: E2eeCryptoManager,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        cryptoManager = E2eeCryptoManager(context.applicationContext)
    )

    fun observeConversations(uid: String): Flow<List<Conversation>> {
        val path = "conversations"
        return db.collection(path)
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.lastMessageAt?.toDate()?.time ?: it.updatedAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreThrowable(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapped, OperationType.LIST, path)
                }
                throw unwrapped
            }
    }

    fun observeEncryptedMessages(chatId: String, uid: String): Flow<List<EncryptedMessage>> {
        val path = "conversations/$chatId/messages"
        return db.collection("conversations").document(chatId).collection("messages")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(EncryptedMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreThrowable(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapped, OperationType.LIST, path)
                }
                throw unwrapped
            }
    }

    suspend fun getOrCreateConversation(
        myProfile: UserProfile,
        peerProfile: UserProfile
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val participants = listOf(uid, peerProfile.uid).sorted()
        val chatId = participants.joinToString("_")
        val chatRef = db.collection("conversations").document(chatId)
        return try {
            val myIdentity = cryptoManager.getOrCreateIdentityKey(uid)
            val snap = chatRef.get().await()
            val namesMap = mapOf(
                uid to myProfile.displayName.ifBlank { "Writer" },
                peerProfile.uid to peerProfile.displayName.ifBlank { "Writer" }
            )
            val usernamesMap = mapOf(
                uid to myProfile.username,
                peerProfile.uid to peerProfile.username
            )
            val avatarsMap = mapOf(
                uid to myProfile.avatarUrl,
                peerProfile.uid to peerProfile.avatarUrl
            )
            val keysMap = buildMap {
                put(uid, myIdentity.publicKeyBase64)
                if (peerProfile.publicKey.isNotBlank()) {
                    put(peerProfile.uid, peerProfile.publicKey)
                }
            }

            if (!snap.exists()) {
                chatRef.set(
                    mapOf(
                        "participantUids" to participants,
                        "participantNames" to namesMap,
                        "participantUsernames" to usernamesMap,
                        "participantAvatars" to avatarsMap,
                        "participantPublicKeys" to keysMap,
                        "lastMessageCiphertext" to "",
                        "lastMessageIv" to "",
                        "lastSenderId" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                chatRef.update(
                    mapOf(
                        "participantNames" to namesMap,
                        "participantUsernames" to usernamesMap,
                        "participantAvatars" to avatarsMap,
                        "participantPublicKeys" to keysMap,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "conversations/$chatId")
            Result.failure(e)
        }
    }

    suspend fun sendEncryptedMessage(
        myProfile: UserProfile,
        peerProfile: UserProfile,
        chatId: String,
        plaintext: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanText = plaintext.trim()
        if (cleanText.isEmpty()) return Result.success(Unit)

        val peerPubKey = peerProfile.publicKey
        if (peerPubKey.isBlank()) {
            return Result.failure(IllegalStateException("Recipient has not published an E2EE identity key yet."))
        }

        val messageId = UUID.randomUUID().toString()
        val msgRef = db.collection("conversations").document(chatId).collection("messages").document(messageId)
        val chatRef = db.collection("conversations").document(chatId)
        val participants = listOf(uid, peerProfile.uid).sorted()

        return try {
            val encrypted = cryptoManager.encryptMessage(
                myUid = uid,
                chatId = chatId,
                peerPublicKeyBase64 = peerPubKey,
                plaintext = cleanText
            )

            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "senderId" to uid,
                    "participantUids" to participants,
                    "ciphertext" to encrypted.ciphertextBase64,
                    "iv" to encrypted.ivBase64,
                    "senderPublicKey" to encrypted.senderPublicKeyBase64,
                    "recipientPublicKey" to peerPubKey,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                chatRef,
                mapOf(
                    "lastMessageCiphertext" to encrypted.ciphertextBase64.take(4000),
                    "lastMessageIv" to encrypted.ivBase64,
                    "lastSenderId" to uid,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "participantPublicKeys" to mapOf(
                        uid to encrypted.senderPublicKeyBase64,
                        peerProfile.uid to peerPubKey
                    ),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations/$chatId/messages/$messageId")
            Result.failure(e)
        }
    }

    suspend fun decryptConversationMessages(
        myUid: String,
        chatId: String,
        peerPublicKey: String,
        encryptedMessages: List<EncryptedMessage>
    ): List<DecryptedMessage> {
        return encryptedMessages.map { msg ->
            // For messages sent by me, try the exact recipientPublicKey recorded at send time first,
            // falling back to the peer's live publicKey. For incoming messages, try senderPublicKey first.
            val candidateKeys = if (msg.senderId == myUid) {
                listOf(msg.recipientPublicKey, peerPublicKey)
            } else {
                listOf(msg.senderPublicKey, peerPublicKey)
            }.map { it.trim() }.filter { it.isNotBlank() }.distinct()

            var decryptedResult: Result<String> = Result.failure(IllegalStateException("Missing public key"))
            for (remotePubKey in candidateKeys) {
                val attempt = cryptoManager.decryptMessage(
                    myUid = myUid,
                    chatId = chatId,
                    peerPublicKeyBase64 = remotePubKey,
                    ciphertextBase64 = msg.ciphertext,
                    ivBase64 = msg.iv
                )
                if (attempt.isSuccess) {
                    decryptedResult = attempt
                    break
                } else {
                    decryptedResult = attempt
                }
            }

            DecryptedMessage(
                id = msg.id,
                senderId = msg.senderId,
                plaintext = decryptedResult.getOrElse { "[Encrypted with an older device key]" },
                isDecryptionVerified = decryptedResult.isSuccess,
                createdAt = msg.createdAt
            )
        }
    }
}
