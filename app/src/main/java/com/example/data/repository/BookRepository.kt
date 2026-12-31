package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.firebase.unwrapFirestoreThrowable
import com.example.data.model.Book
import com.example.data.model.BookChapter
import com.example.data.model.PrivateSettings
import com.example.data.model.UserProfile
import com.example.data.model.UserReactionRef
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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
import com.example.util.DateUtils
import java.util.Date
import java.util.UUID

class BookRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    fun observePublicBooks(): Flow<List<Book>> {
        val path = "books"
        return db.collection(path)
            .whereEqualTo("visibility", "PUBLIC")
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.toObjects(Book::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreThrowable(error)
                if (auth.currentUser != null) {
                    handleFirestoreError(unwrapped, OperationType.LIST, path)
                }
                throw unwrapped
            }
    }

    fun observeMyBooks(uid: String): Flow<List<Book>> {
        val path = "books"
        return db.collection(path)
            .whereEqualTo("authorId", uid)
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.toObjects(Book::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreThrowable(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapped, OperationType.LIST, path)
                }
                throw unwrapped
            }
    }

    fun observeBook(bookId: String): Flow<Book?> {
        val path = "books/$bookId"
        return db.collection("books").document(bookId)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(Book::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreThrowable(error)
                if (auth.currentUser != null) {
                    handleFirestoreError(unwrapped, OperationType.GET, path)
                }
                throw unwrapped
            }
    }

    fun observeBookChapters(book: Book): Flow<List<BookChapter>> {
        val uid = auth.currentUser?.uid.orEmpty()
        val path = "books/${book.id}/chapters"
        val query = if (book.visibility == "PUBLIC") {
            db.collection("books").document(book.id).collection("chapters")
                .whereEqualTo("bookVisibility", "PUBLIC")
        } else {
            db.collection("books").document(book.id).collection("chapters")
                .whereEqualTo("bookAuthorId", book.authorId.ifBlank { uid })
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(BookChapter::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.chapterNumber }
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreThrowable(error)
                if (auth.currentUser != null) {
                    handleFirestoreError(unwrapped, OperationType.LIST, path)
                }
                throw unwrapped
            }
    }

    fun observeLikedBookIds(uid: String): Flow<Set<String>> {
        val path = "users/$uid/bookLikes"
        return db.collection("users").document(uid).collection("bookLikes")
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

    suspend fun createBookWithFirstChapter(
        authorProfile: UserProfile,
        title: String,
        subtitle: String,
        blurb: String,
        coverUrl: String,
        genre: String,
        tags: List<String>,
        visibility: String,
        chapterTitle: String,
        chapterBody: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanTitle = title.trim()
        val cleanBlurb = blurb.trim()
        val cleanChTitle = chapterTitle.trim()
        val cleanChBody = chapterBody.trim()

        if (cleanTitle.isEmpty() || cleanTitle.length > 120) {
            return Result.failure(IllegalArgumentException("Book title must be 1–120 characters."))
        }
        if (cleanBlurb.length > 1500) {
            return Result.failure(IllegalArgumentException("Book blurb must be at most 1,500 characters."))
        }
        if (cleanChTitle.isEmpty() || cleanChTitle.length > 120) {
            return Result.failure(IllegalArgumentException("Chapter 1 title must be 1–120 characters."))
        }
        if (cleanChBody.isEmpty() || cleanChBody.length > 30000) {
            return Result.failure(IllegalArgumentException("Chapter text must be 1–30,000 characters."))
        }

        val bookId = UUID.randomUUID().toString()
        val chapterId = UUID.randomUUID().toString()
        val bookRef = db.collection("books").document(bookId)
        val chapterRef = bookRef.collection("chapters").document(chapterId)
        val cleanTags = tags.map { it.trim().take(24) }.filter { it.isNotEmpty() }.distinct().take(8)
        val wordCount = cleanChBody.split(Regex("\\s+")).filter { it.isNotEmpty() }.size.toLong()

        return try {
            val todayStr = DateUtils.todayIsoDate()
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
            }
            val newLongest = maxOf(authorProfile.longestStreak, newStreak)
            val updatedBadges = (authorProfile.badges + listOf("first_page", "book_author")).distinct().take(24)

            val bookPayload = mapOf(
                "authorId" to uid,
                "authorUsername" to authorProfile.username.take(30),
                "authorDisplayName" to authorProfile.displayName.ifBlank { "Page One Writer" }.take(60),
                "authorAvatarUrl" to authorProfile.avatarUrl.take(240000),
                "title" to cleanTitle,
                "subtitle" to subtitle.trim().take(160),
                "blurb" to cleanBlurb,
                "coverUrl" to coverUrl.take(280000),
                "genre" to genre.trim().ifBlank { "Fiction" }.take(40),
                "tags" to cleanTags,
                "visibility" to visibility,
                "chapterCount" to 1L,
                "likesCount" to 0L,
                "readsCount" to 0L,
                "boostCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            // Create book first so chapter rule's exists(/books/{bookId}) succeeds cleanly
            bookRef.set(bookPayload).await()

            val batch = db.batch()
            batch.set(
                chapterRef,
                mapOf(
                    "bookId" to bookId,
                    "bookAuthorId" to uid,
                    "bookVisibility" to visibility,
                    "chapterNumber" to 1L,
                    "title" to cleanChTitle,
                    "body" to cleanChBody,
                    "wordCount" to wordCount,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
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
            }
            batch.commit().await()
            Result.success(bookId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "books/$bookId")
            Result.failure(e)
        }
    }

    suspend fun addChapterToBook(
        book: Book,
        chapterTitle: String,
        chapterBody: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (book.authorId != uid) {
            return Result.failure(IllegalAccessException("Only the author can add chapters."))
        }
        val cleanTitle = chapterTitle.trim()
        val cleanBody = chapterBody.trim()
        if (cleanTitle.isEmpty() || cleanTitle.length > 120) {
            return Result.failure(IllegalArgumentException("Chapter title must be 1–120 characters."))
        }
        if (cleanBody.isEmpty() || cleanBody.length > 30000) {
            return Result.failure(IllegalArgumentException("Chapter text must be 1–30,000 characters."))
        }

        val chapterId = UUID.randomUUID().toString()
        val nextNum = (book.chapterCount + 1L).coerceAtLeast(1L)
        val wordCount = cleanBody.split(Regex("\\s+")).filter { it.isNotEmpty() }.size.toLong()
        val bookRef = db.collection("books").document(book.id)
        val chapterRef = bookRef.collection("chapters").document(chapterId)

        return try {
            val batch = db.batch()
            batch.set(
                chapterRef,
                mapOf(
                    "bookId" to book.id,
                    "bookAuthorId" to uid,
                    "bookVisibility" to book.visibility,
                    "chapterNumber" to nextNum,
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "wordCount" to wordCount,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                bookRef,
                mapOf(
                    "chapterCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(chapterId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "books/${book.id}/chapters/$chapterId")
            Result.failure(e)
        }
    }

    suspend fun toggleBookLike(book: Book, currentlyLiked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val bookRef = db.collection("books").document(book.id)
        val likeRef = db.collection("users").document(uid).collection("bookLikes").document(book.id)
        return try {
            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.update(
                    bookRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "entryId" to book.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    bookRef,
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
            handleFirestoreError(e, OperationType.UPDATE, "books/${book.id}")
            Result.failure(e)
        }
    }

    suspend fun recordBookRead(bookId: String): Result<Unit> {
        if (auth.currentUser == null || bookId.isBlank()) return Result.success(Unit)
        return try {
            db.collection("books").document(bookId).update(
                mapOf(
                    "readsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "books/$bookId")
            Result.failure(e)
        }
    }

    suspend fun boostBook(
        book: Book,
        currentSettings: PrivateSettings?
    ): Result<Long> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (book.authorId != uid) {
            return Result.failure(IllegalAccessException("You can only boost your own books."))
        }
        if (book.visibility != "PUBLIC") {
            return Result.failure(IllegalArgumentException("Only Public books can receive an algorithm boost."))
        }
        if (book.isBoostActive()) {
            return Result.failure(IllegalStateException("This book already has an active 24-hour boost."))
        }
        val remaining = (currentSettings?.freeBoostsRemaining ?: 5L)
        if (remaining <= 0L) {
            return Result.failure(IllegalStateException("You have used all 5 free algorithm boosts."))
        }

        val nextRemaining = remaining - 1L
        val nextUsed = (currentSettings?.totalBoostsUsed ?: 0L) + 1L
        val boostUntil = Timestamp(Date(System.currentTimeMillis() + 24L * 60L * 60L * 1000L))
        val settingsRef = db.collection("users").document(uid).collection("private").document("settings")
        val bookRef = db.collection("books").document(book.id)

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
                bookRef,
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
            handleFirestoreError(e, OperationType.UPDATE, "books/${book.id}")
            Result.failure(e)
        }
    }
}
