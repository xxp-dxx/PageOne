package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.firebase.unwrapFirestoreThrowable
import com.example.data.model.AnalyticsSnapshot
import com.example.data.model.DiaryEntry
import com.example.data.model.EntryComment
import com.example.data.model.PrivateSettings
import com.example.data.model.UserProfile
import com.example.data.model.UserReactionRef
import com.example.ranking.FeedRankingEngine
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import com.example.util.DateUtils
import java.util.Date
import java.util.UUID

class DiaryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google.")
    }

    fun observePublicEntries(): Flow<List<DiaryEntry>> {
        val path = "entries"
        return db.collection(path)
            .whereEqualTo("visibility", "PUBLIC")
            .limit(60)
            .snapshots()
            .map { snap ->
                snap.toObjects(DiaryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreThrowable(error)
                if (auth.currentUser != null) {
                    handleFirestoreError(unwrapped, OperationType.LIST, path)
                }
                throw unwrapped
            }
    }

    fun observeMyEntries(uid: String): Flow<List<DiaryEntry>> {
        val path = "entries"
        return db.collection(path)
            .whereEqualTo("authorId", uid)
            .limit(60)
            .snapshots()
            .map { snap ->
                snap.toObjects(DiaryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreThrowable(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapped, OperationType.LIST, path)
                }
                throw unwrapped
            }
    }

    fun observeLikedEntryIds(uid: String): Flow<Set<String>> {
        val path = "users/$uid/likes"
        return db.collection("users").document(uid).collection("likes")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserReactionRef::class.java).map { it.entryId.ifBlank { it.id } }.toSet()
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreThrowable(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapped, OperationType.LIST, path)
                }
                throw unwrapped
            }
    }

    fun observeBookmarkedEntryIds(uid: String): Flow<Set<String>> {
        val path = "users/$uid/bookmarks"
        return db.collection("users").document(uid).collection("bookmarks")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserReactionRef::class.java).map { it.entryId.ifBlank { it.id } }.toSet()
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreThrowable(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapped, OperationType.LIST, path)
                }
                throw unwrapped
            }
    }

    fun observeAnalyticsSnapshots(uid: String): Flow<List<AnalyticsSnapshot>> {
        val path = "users/$uid/analyticsSnapshots"
        return db.collection("users").document(uid).collection("analyticsSnapshots")
            .snapshots()
            .map { snap ->
                snap.toObjects(AnalyticsSnapshot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.dateKey }
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreThrowable(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapped, OperationType.LIST, path)
                }
                throw unwrapped
            }
    }

    fun observeComments(entry: DiaryEntry): Flow<List<EntryComment>> {
        val uid = auth.currentUser?.uid.orEmpty()
        val path = "entries/${entry.id}/comments"
        val query = if (entry.visibility == "PUBLIC") {
            db.collection("entries").document(entry.id).collection("comments")
                .whereEqualTo("entryVisibility", "PUBLIC")
        } else {
            db.collection("entries").document(entry.id).collection("comments")
                .whereEqualTo("entryAuthorId", entry.authorId.ifBlank { uid })
        }
        return query
            .snapshots()
            .map { snap ->
                snap.toObjects(EntryComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreThrowable(error)
                if (auth.currentUser != null) {
                    handleFirestoreError(unwrapped, OperationType.LIST, path)
                }
                throw unwrapped
            }
    }

    suspend fun publishEntry(
        authorProfile: UserProfile,
        title: String,
        body: String,
        mood: String,
        weather: String,
        tags: List<String>,
        mediaUrls: List<String>,
        videoUrl: String,
        glassPreset: String,
        visibility: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanTitle.isEmpty() || cleanTitle.length > 120) {
            return Result.failure(IllegalArgumentException("Title must be 1-120 characters."))
        }
        if (cleanBody.isEmpty() || cleanBody.length > 10000) {
            return Result.failure(IllegalArgumentException("Diary prose must be 1-10000 characters."))
        }

        val entryId = UUID.randomUUID().toString()
        val entryPath = "entries/$entryId"
        return try {
            val todayStr = DateUtils.todayIsoDate() // yyyy-MM-dd
            val daysBetween = DateUtils.daysBetweenIsoDates(authorProfile.lastEntryDate, todayStr)

            var newStreak = authorProfile.currentStreak
            var newFreezes = authorProfile.streakFreezes
            if (visibility != "PRIVATE") {
                if (daysBetween == null) {
                    newStreak = 1L
                } else {
                    when {
                        daysBetween == 0L -> if (newStreak == 0L) newStreak = 1L
                        daysBetween == 1L -> newStreak += 1L
                        daysBetween == 2L && newFreezes > 0L -> {
                            newFreezes -= 1L
                            newStreak += 1L
                        }
                        else -> newStreak = 1L
                    }
                }
                if (newStreak > 0L && newStreak % 7L == 0L && daysBetween != 0L) {
                    newFreezes += 1L
                }
            }
            val newLongest = maxOf(authorProfile.longestStreak, newStreak)
            val updatedBadges = buildSet {
                addAll(authorProfile.badges)
                if (visibility != "PRIVATE") add("first_page")
                if (newStreak >= 3L) add("streak_3")
                if (newStreak >= 7L) add("streak_7")
                if (newStreak >= 14L) add("streak_14")
                if (newStreak >= 30L) add("streak_30")
                if (cleanBody.length >= 600) add("longform_soul")
            }.toList().take(24)

            val cleanTags = tags.map { it.trim().take(24) }.filter { it.isNotEmpty() }.distinct().take(8)
            val payload = mapOf(
                "authorId" to uid,
                "authorUsername" to authorProfile.username.take(30),
                "authorDisplayName" to authorProfile.displayName.ifBlank { "Page One Writer" }.take(60),
                "authorAvatarUrl" to authorProfile.avatarUrl.take(240000),
                "title" to cleanTitle,
                "body" to cleanBody,
                "mood" to mood.trim().ifBlank { "Serene" }.take(40),
                "weather" to weather.trim().take(40),
                "tags" to cleanTags,
                "mediaUrls" to mediaUrls.take(6),
                "videoUrl" to videoUrl.take(1000),
                "glassPreset" to glassPreset,
                "visibility" to visibility,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "bookmarksCount" to 0L,
                "impressions" to 0L,
                "deepReads" to 0L,
                "totalDwellMs" to 0L,
                "completedReads" to 0L,
                "boostCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(db.document(entryPath), payload)
            if (visibility != "PRIVATE") {
                batch.update(
                    db.collection("users").document(uid),
                    mapOf(
                        "currentStreak" to newStreak,
                        "longestStreak" to newLongest,
                        "streakFreezes" to newFreezes,
                        "lastEntryDate" to todayStr,
                        "badges" to updatedBadges,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val snapRef = db.collection("users").document(uid)
                    .collection("analyticsSnapshots").document(todayStr)
                batch.set(
                    snapRef,
                    mapOf(
                        "userId" to uid,
                        "dateKey" to todayStr,
                        "followersCount" to authorProfile.followersCount,
                        "impressions" to 0L,
                        "deepReads" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )
            }
            batch.commit().await()
            Result.success(entryId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, entryPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(entry: DiaryEntry, currentlyLiked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val entryRef = db.collection("entries").document(entry.id)
        val likeRef = db.collection("users").document(uid).collection("likes").document(entry.id)
        return try {
            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.update(
                    entryRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "entryId" to entry.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    entryRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "entries/${entry.id}")
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(entry: DiaryEntry, currentlyBookmarked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val entryRef = db.collection("entries").document(entry.id)
        val bookmarkRef = db.collection("users").document(uid).collection("bookmarks").document(entry.id)
        return try {
            val batch = db.batch()
            if (currentlyBookmarked) {
                batch.delete(bookmarkRef)
                batch.update(
                    entryRef,
                    mapOf(
                        "bookmarksCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    bookmarkRef,
                    mapOf(
                        "entryId" to entry.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    entryRef,
                    mapOf(
                        "bookmarksCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "entries/${entry.id}")
            Result.failure(e)
        }
    }

    suspend fun addComment(
        myProfile: UserProfile,
        entry: DiaryEntry,
        body: String,
        parentCommentId: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanBody = body.trim()
        if (cleanBody.isEmpty() || cleanBody.length > 1000) {
            return Result.failure(IllegalArgumentException("Comment must be 1-1000 characters."))
        }
        val commentId = UUID.randomUUID().toString()
        val entryRef = db.collection("entries").document(entry.id)
        val commentRef = entryRef.collection("comments").document(commentId)
        return try {
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "entryId" to entry.id,
                    "entryAuthorId" to entry.authorId,
                    "entryVisibility" to entry.visibility,
                    "authorId" to uid,
                    "authorUsername" to myProfile.username.take(30),
                    "authorDisplayName" to myProfile.displayName.ifBlank { "Writer" }.take(60),
                    "authorAvatarUrl" to myProfile.avatarUrl.take(240000),
                    "parentCommentId" to parentCommentId.take(128),
                    "body" to cleanBody,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                entryRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "entries/${entry.id}/comments/$commentId")
            Result.failure(e)
        }
    }

    suspend fun recordDwellAndAffinity(
        entry: DiaryEntry,
        currentSettings: PrivateSettings?,
        dwellMs: Long,
        completedRead: Boolean,
        liked: Boolean,
        commented: Boolean,
        bookmarked: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (entry.id.isBlank()) return Result.success(Unit)

        return try {
            val entryRef = db.collection("entries").document(entry.id)
            val isDeep = dwellMs >= 15_000L || completedRead
            val batch = db.batch()
            batch.update(
                entryRef,
                mapOf(
                    "impressions" to FieldValue.increment(1L),
                    "deepReads" to FieldValue.increment(if (isDeep) 1L else 0L),
                    "totalDwellMs" to FieldValue.increment(dwellMs.coerceIn(0L, 600_000L)),
                    "completedReads" to FieldValue.increment(if (completedRead) 1L else 0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (currentSettings != null && currentSettings.gdprPersonalizedFeed) {
                val delta = FeedRankingEngine.computeAffinityDelta(
                    dwellMs = dwellMs,
                    completedRead = completedRead,
                    liked = liked,
                    commented = commented,
                    bookmarked = bookmarked
                )
                val updatedTags = currentSettings.tagAffinities.toMutableMap()
                (entry.tags + entry.mood).distinct().forEach { tag ->
                    val key = tag.lowercase()
                    updatedTags[key] = ((updatedTags[key] ?: 0.0) + delta).coerceIn(-3.0, 12.0)
                }
                val updatedAuthors = currentSettings.authorAffinities.toMutableMap()
                updatedAuthors[entry.authorId] = ((updatedAuthors[entry.authorId] ?: 0.0) + delta).coerceIn(-3.0, 12.0)
                val updatedSeen = (currentSettings.seenEntryIds + entry.id).distinct().takeLast(150)

                val settingsRef = db.collection("users").document(uid)
                    .collection("private").document("settings")
                batch.update(
                    settingsRef,
                    mapOf(
                        "tagAffinities" to updatedTags,
                        "authorAffinities" to updatedAuthors,
                        "seenEntryIds" to updatedSeen,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "entries/${entry.id}")
            Result.failure(e)
        }
    }

    suspend fun syncDailyAnalyticsSnapshot(
        uid: String,
        followersCount: Long,
        entries: List<DiaryEntry>
    ): Result<Unit> {
        if (auth.currentUser?.uid != uid) return Result.success(Unit)
        val todayKey = DateUtils.todayIsoDate()
        val path = "users/$uid/analyticsSnapshots/$todayKey"
        return try {
            val totalImp = entries.sumOf { it.impressions }
            val totalDeep = entries.sumOf { it.deepReads }
            db.document(path).set(
                mapOf(
                    "userId" to uid,
                    "dateKey" to todayKey,
                    "followersCount" to followersCount,
                    "impressions" to totalImp,
                    "deepReads" to totalDeep,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun boostEntry(
        entry: DiaryEntry,
        currentSettings: PrivateSettings?
    ): Result<Long> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (entry.authorId != uid) {
            return Result.failure(IllegalAccessException("You can only boost your own diary pages."))
        }
        if (entry.visibility != "PUBLIC") {
            return Result.failure(IllegalArgumentException("Only Public diary pages can receive an algorithm boost."))
        }
        if (entry.isBoostActive()) {
            return Result.failure(IllegalStateException("This page already has an active 24-hour boost."))
        }
        val remaining = (currentSettings?.freeBoostsRemaining ?: 5L)
        if (remaining <= 0L) {
            return Result.failure(IllegalStateException("You have used all 5 free algorithm boosts."))
        }

        val nextRemaining = remaining - 1L
        val nextUsed = (currentSettings?.totalBoostsUsed ?: 0L) + 1L
        val boostUntil = Timestamp(Date(System.currentTimeMillis() + 24L * 60L * 60L * 1000L))
        val settingsRef = db.collection("users").document(uid).collection("private").document("settings")
        val entryRef = db.collection("entries").document(entry.id)

        return try {
            val batch = db.batch()
            batch.update(
                settingsRef,
                mapOf(
                    "freeBoostsRemaining" to nextRemaining,
                    "totalBoostsUsed" to nextUsed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                entryRef,
                mapOf(
                    "boostedUntil" to boostUntil,
                    "boostCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(nextRemaining)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "entries/${entry.id}")
            Result.failure(e)
        }
    }
}
