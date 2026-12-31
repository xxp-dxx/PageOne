package com.example.data.repository

import android.content.Context
import android.util.Patterns
import com.example.R
import com.example.crypto.E2eeCryptoManager
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.firebase.unwrapFirestoreThrowable
import com.example.data.model.AppTheme
import com.example.data.model.ExternalLink
import com.example.data.model.FollowingRelation
import com.example.data.model.PrivateSettings
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class UserAndSocialRepository(
    private val db: FirebaseFirestore,
    private val cryptoManager: E2eeCryptoManager,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        cryptoManager = E2eeCryptoManager(context.applicationContext)
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google.")
    }

    fun observeMyProfile(uid: String): Flow<UserProfile?> {
        val path = "users/$uid"
        return db.collection("users").document(uid)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreThrowable(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapped, OperationType.GET, path)
                }
                throw unwrapped
            }
    }

    fun observeMySettings(uid: String): Flow<PrivateSettings?> {
        val path = "users/$uid/private/settings"
        return db.collection("users").document(uid).collection("private").document("settings")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(PrivateSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreThrowable(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapped, OperationType.GET, path)
                }
                throw unwrapped
            }
    }

    fun observeFollowing(uid: String): Flow<List<FollowingRelation>> {
        val path = "users/$uid/following"
        return db.collection("users").document(uid).collection("following")
            .snapshots()
            .map { snap ->
                snap.toObjects(FollowingRelation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreThrowable(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapped, OperationType.LIST, path)
                }
                throw unwrapped
            }
    }

    fun observeDiscoverableWriters(): Flow<List<UserProfile>> {
        val path = "users"
        return db.collection("users")
            .whereEqualTo("discoverable", true)
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreThrowable(error)
                if (auth.currentUser != null) {
                    handleFirestoreError(unwrapped, OperationType.LIST, path)
                }
                throw unwrapped
            }
    }

    suspend fun getUserProfile(uid: String): Result<UserProfile?> {
        val path = "users/$uid"
        return try {
            requireUserId()
            val snap = db.collection("users").document(uid).get().await()
            Result.success(
                if (snap.exists()) snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                else null
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun ensureUserBootstrap(): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val user = auth.currentUser
        return try {
            val userRef = db.collection("users").document(uid)
            val settingsRef = userRef.collection("private").document("settings")

            // 1. Read owner-only private settings FIRST so a new device, reinstall, or fresh
            // emulator session restores the account's existing E2EE identity key instead of
            // generating a conflicting keypair.
            val settingsSnap = settingsRef.get().await()
            val remotePubKey = settingsSnap.getString("e2eePublicKey").orEmpty()
            val remoteKeyBackup = settingsSnap.getString("e2eeKeyBackup").orEmpty()
            val remoteKeyIv = settingsSnap.getString("e2eeKeyBackupIv").orEmpty()

            val identity = cryptoManager.restoreOrCreateIdentityKey(
                uid = uid,
                remotePublicKeyBase64 = remotePubKey,
                remoteKeyBackupBase64 = remoteKeyBackup,
                remoteKeyBackupIvBase64 = remoteKeyIv
            )

            // 2. Ensure private settings exists and stores the encrypted backup for this identity key
            if (!settingsSnap.exists()) {
                val backup = cryptoManager.exportEncryptedKeyBackup(uid, identity)
                val settingsPayload = mapOf(
                    "userId" to uid,
                    "email" to (user?.email ?: "").take(200),
                    "gdprPersonalizedFeed" to true,
                    "termsAccepted" to false,
                    "notificationsEnabled" to false,
                    "streakReminderHour" to 20L,
                    "reducedMotion" to false,
                    "highContrastGlass" to false,
                    "appTheme" to AppTheme.LIGHT_BLUE_BLACK.id,
                    "blockedUids" to emptyList<String>(),
                    "mutedUids" to emptyList<String>(),
                    "tagAffinities" to emptyMap<String, Double>(),
                    "authorAffinities" to emptyMap<String, Double>(),
                    "seenEntryIds" to emptyList<String>(),
                    "freeBoostsRemaining" to 5L,
                    "totalBoostsUsed" to 0L,
                    "e2eePublicKey" to backup.publicKeyBase64,
                    "e2eeKeyBackup" to backup.wrappedPrivateKeyBase64,
                    "e2eeKeyBackupIv" to backup.ivBase64,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                settingsRef.set(settingsPayload).await()
            } else if (remoteKeyBackup.isBlank() || remotePubKey != identity.publicKeyBase64) {
                val backup = cryptoManager.exportEncryptedKeyBackup(uid, identity)
                settingsRef.update(
                    mapOf(
                        "e2eePublicKey" to backup.publicKeyBase64,
                        "e2eeKeyBackup" to backup.wrappedPrivateKeyBase64,
                        "e2eeKeyBackupIv" to backup.ivBase64,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 3. Create or sync the public profile document with the restored/active public key
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val initialDisplayName = (user?.displayName?.takeIf { it.isNotBlank() } ?: "Page One Writer").take(50)
                val initialAvatar = (user?.photoUrl?.toString() ?: "").take(1000)
                val profilePayload = mapOf(
                    "uid" to uid,
                    "username" to "",
                    "displayName" to initialDisplayName,
                    "bio" to "Writing pages on Page One.",
                    "avatarUrl" to initialAvatar,
                    "externalLinks" to emptyList<Map<String, String>>(),
                    "publicKey" to identity.publicKeyBase64,
                    "keyFingerprint" to identity.fingerprint,
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "currentStreak" to 0L,
                    "longestStreak" to 0L,
                    "streakFreezes" to 0L,
                    "lastEntryDate" to "",
                    "badges" to emptyList<String>(),
                    "discoverable" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(profilePayload).await()
            } else {
                val existingPubKey = userSnap.getString("publicKey").orEmpty()
                if (existingPubKey != identity.publicKeyBase64) {
                    userRef.update(
                        mapOf(
                            "publicKey" to identity.publicKeyBase64,
                            "keyFingerprint" to identity.fingerprint,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun acceptTermsAndGdpr(
        personalizedFeed: Boolean,
        appTheme: AppTheme = AppTheme.LIGHT_BLUE_BLACK
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/private/settings"
        return try {
            db.document(path).update(
                mapOf(
                    "termsAccepted" to true,
                    "gdprPersonalizedFeed" to personalizedFeed,
                    "appTheme" to appTheme.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAppTheme(appTheme: AppTheme): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/private/settings"
        return try {
            db.document(path).update(
                mapOf(
                    "appTheme" to appTheme.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun isHandleAvailable(handleRaw: String): Result<Boolean> {
        val handle = handleRaw.trim().lowercase()
        if (!HANDLE_REGEX.matches(handle)) {
            return Result.success(false)
        }
        return try {
            requireUserId()
            val snap = db.collection("usernames").document(handle).get().await()
            val ownerUid = snap.getString("uid")
            Result.success(!snap.exists() || ownerUid == auth.currentUser?.uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "usernames/$handle")
            Result.failure(e)
        }
    }

    /**
     * Atomically claims or updates the user's unique @username in `usernames/{handle}`
     * and releases any previous handle in a single Firestore transaction.
     */
    suspend fun updateProfileWithAtomicHandle(
        desiredHandleRaw: String,
        displayName: String,
        bio: String,
        avatarUrl: String,
        links: List<ExternalLink>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val newHandle = desiredHandleRaw.trim().lowercase()
        val cleanDisplay = displayName.trim()
        val cleanBio = bio.trim()

        if (!HANDLE_REGEX.matches(newHandle)) {
            return Result.failure(IllegalArgumentException("Handle must be 3-20 chars: a-z, 0-9, _ or ."))
        }
        if (cleanDisplay.isEmpty() || cleanDisplay.length > 50) {
            return Result.failure(IllegalArgumentException("Display name must be 1-50 characters."))
        }
        if (cleanBio.length > 300) {
            return Result.failure(IllegalArgumentException("Bio cannot exceed 300 characters."))
        }

        val sanitizedLinks = links
            .filter { it.label.isNotBlank() && it.url.isNotBlank() }
            .take(5)
            .map { link ->
                val url = link.url.trim()
                if (!url.startsWith("https://") || !Patterns.WEB_URL.matcher(url).matches()) {
                    return Result.failure(IllegalArgumentException("External links must use a valid https:// URL: $url"))
                }
                mapOf(
                    "label" to link.label.trim().take(32),
                    "url" to url.take(200)
                )
            }

        return try {
            db.runTransaction { tx ->
                val userRef = db.collection("users").document(uid)
                val userSnap = tx.get(userRef)
                val oldHandle = userSnap.getString("username")?.trim()?.lowercase().orEmpty()

                val newHandleRef = db.collection("usernames").document(newHandle)
                val newHandleSnap = tx.get(newHandleRef)
                if (newHandleSnap.exists() && newHandleSnap.getString("uid") != uid) {
                    throw IllegalStateException("@$newHandle is already taken.")
                }

                if (oldHandle.isNotEmpty() && oldHandle != newHandle) {
                    val oldHandleRef = db.collection("usernames").document(oldHandle)
                    val oldSnap = tx.get(oldHandleRef)
                    if (oldSnap.exists() && oldSnap.getString("uid") == uid) {
                        tx.delete(oldHandleRef)
                    }
                }

                if (!newHandleSnap.exists()) {
                    tx.set(
                        newHandleRef,
                        mapOf(
                            "uid" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                tx.update(
                    userRef,
                    mapOf(
                        "username" to newHandle,
                        "displayName" to cleanDisplay,
                        "bio" to cleanBio,
                        "avatarUrl" to avatarUrl.take(240000),
                        "externalLinks" to sanitizedLinks,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun toggleFollowWriter(
        myProfile: UserProfile,
        targetProfile: UserProfile,
        currentlyFollowing: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid == targetProfile.uid) return Result.success(Unit)

        return try {
            val myRef = db.collection("users").document(uid)
            val targetRef = db.collection("users").document(targetProfile.uid)
            val followingRef = myRef.collection("following").document(targetProfile.uid)
            val followerRef = targetRef.collection("followers").document(uid)

            val batch = db.batch()
            if (currentlyFollowing) {
                batch.delete(followingRef)
                batch.delete(followerRef)
                batch.update(
                    myRef,
                    mapOf(
                        "followingCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    targetRef,
                    mapOf(
                        "followersCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    followingRef,
                    mapOf(
                        "targetUid" to targetProfile.uid,
                        "targetUsername" to targetProfile.username.take(30),
                        "targetDisplayName" to targetProfile.displayName.take(60),
                        "targetAvatarUrl" to targetProfile.avatarUrl.take(240000),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    followerRef,
                    mapOf(
                        "followerUid" to uid,
                        "followerUsername" to myProfile.username.take(30),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    myRef,
                    mapOf(
                        "followingCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    targetRef,
                    mapOf(
                        "followersCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/following/${targetProfile.uid}")
            Result.failure(e)
        }
    }

    suspend fun markFollowedWriterViewed(targetUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/following/$targetUid"
        return try {
            db.document(path).update("lastViewedAt", FieldValue.serverTimestamp()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePrivacyAndAccessibility(
        gdprPersonalizedFeed: Boolean,
        notificationsEnabled: Boolean,
        streakReminderHour: Int,
        reducedMotion: Boolean,
        highContrastGlass: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/private/settings"
        return try {
            db.document(path).update(
                mapOf(
                    "gdprPersonalizedFeed" to gdprPersonalizedFeed,
                    "notificationsEnabled" to notificationsEnabled,
                    "streakReminderHour" to streakReminderHour.coerceIn(0, 23).toLong(),
                    "reducedMotion" to reducedMotion,
                    "highContrastGlass" to highContrastGlass,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun blockOrMuteUser(targetUid: String, block: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid == targetUid) return Result.success(Unit)
        val path = "users/$uid/private/settings"
        return try {
            val field = if (block) "blockedUids" else "mutedUids"
            db.document(path).update(
                mapOf(
                    field to FieldValue.arrayUnion(targetUid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(targetUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/private/settings"
        return try {
            db.document(path).update(
                mapOf(
                    "blockedUids" to FieldValue.arrayRemove(targetUid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        targetAuthorId: String,
        reason: String,
        details: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val reportId = UUID.randomUUID().toString()
        val path = "reports/$reportId"
        return try {
            db.document(path).set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId.take(200),
                    "targetAuthorId" to targetAuthorId.take(128),
                    "reason" to reason.trim().take(100),
                    "details" to details.trim().take(1000),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun exportUserDataJson(uid: String): Result<String> {
        return try {
            requireUserId()
            val userSnap = db.collection("users").document(uid).get().await()
            val settingsSnap = db.collection("users").document(uid).collection("private").document("settings").get().await()
            val entriesSnap = db.collection("entries").whereEqualTo("authorId", uid).get().await()

            val exportJson = JSONObject().apply {
                put("exportedAt", System.currentTimeMillis())
                put("profile", JSONObject(userSnap.data ?: emptyMap<String, Any>()))
                put("settings", JSONObject(settingsSnap.data ?: emptyMap<String, Any>()))
                put("entries", JSONArray(entriesSnap.documents.map { JSONObject(it.data ?: emptyMap<String, Any>()) }))
            }
            Result.success(exportJson.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun deleteAccountCompletely(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        return try {
            withContext(NonCancellable) {
                val userRef = db.collection("users").document(uid)
                val userSnap = userRef.get().await()
                val handle = userSnap.getString("username")?.trim()?.lowercase().orEmpty()

                // Delete own diary entries and books
                val myEntries = db.collection("entries").whereEqualTo("authorId", uid).get().await()
                val myBooks = db.collection("books").whereEqualTo("authorId", uid).get().await()
                val batch = db.batch()
                myEntries.documents.forEach { batch.delete(it.reference) }
                myBooks.documents.forEach { batch.delete(it.reference) }
                if (handle.isNotEmpty()) {
                    batch.delete(db.collection("usernames").document(handle))
                }
                batch.delete(userRef.collection("private").document("settings"))
                batch.delete(userRef)
                batch.commit().await()

                cryptoManager.clearLocalKeys(uid)
                user.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    companion object {
        val HANDLE_REGEX = Regex("^[a-z0-9_.]{3,20}$")
    }
}
