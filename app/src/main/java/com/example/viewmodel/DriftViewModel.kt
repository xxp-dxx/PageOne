package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.UiState
import com.example.data.firebase.unwrapFirestoreThrowable
import com.example.data.model.AnalyticsRange
import com.example.data.model.AnalyticsSnapshot
import com.example.data.model.AppTheme
import com.example.data.model.Book
import com.example.data.model.BookChapter
import com.example.data.model.Conversation
import com.example.data.model.CreatorAnalyticsSummary
import com.example.data.model.DayMetricPoint
import com.example.data.model.DiaryEntry
import com.example.data.model.EntryComment
import com.example.data.model.ExternalLink
import com.example.data.model.FeedMode
import com.example.data.model.FollowedWriterStripItem
import com.example.data.model.FollowingRelation
import com.example.data.model.PrivateSettings
import com.example.data.model.TagPerformance
import com.example.data.model.UserProfile
import com.example.data.repository.BookRepository
import com.example.data.repository.ChatRepository
import com.example.data.repository.DiaryRepository
import com.example.data.repository.MediaUploadRepository
import com.example.data.repository.UserAndSocialRepository
import com.example.data.theme.ThemePreferences
import com.example.notifications.StreakReminderWorker
import com.example.ranking.FeedRankingEngine
import com.example.ranking.RankedBook
import com.example.ranking.RankedDiaryEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import com.example.util.DateUtils
import kotlinx.coroutines.launch

class DriftViewModel(
    private val userRepo: UserAndSocialRepository,
    private val diaryRepo: DiaryRepository,
    private val bookRepo: BookRepository,
    private val mediaRepo: MediaUploadRepository,
    private val chatRepo: ChatRepository,
    val currentUserId: String
) : ViewModel() {

    private val _feedMode = MutableStateFlow(FeedMode.FOR_YOU)
    val feedMode: StateFlow<FeedMode> = _feedMode.asStateFlow()

    private val _analyticsRange = MutableStateFlow(AnalyticsRange.DAYS_30)
    val analyticsRange: StateFlow<AnalyticsRange> = _analyticsRange.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _uploadProgress = MutableStateFlow<Float?>(null)
    val uploadProgress: StateFlow<Float?> = _uploadProgress.asStateFlow()

    val myProfileState: StateFlow<UiState<UserProfile?>> = userRepo.observeMyProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            Log.w(TAG, "Profile stream error", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val mySettingsState: StateFlow<UiState<PrivateSettings?>> = userRepo.observeMySettings(currentUserId)
        .map<PrivateSettings?, UiState<PrivateSettings?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            Log.w(TAG, "Settings stream error", root)
            emit(UiState.Error(root.message ?: "Failed to load settings"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val publicEntriesState: StateFlow<UiState<List<DiaryEntry>>> = diaryRepo.observePublicEntries()
        .map<List<DiaryEntry>, UiState<List<DiaryEntry>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            Log.w(TAG, "Public entries error", root)
            emit(UiState.Error(root.message ?: "Failed to load diary feed"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myEntriesState: StateFlow<UiState<List<DiaryEntry>>> = diaryRepo.observeMyEntries(currentUserId)
        .map<List<DiaryEntry>, UiState<List<DiaryEntry>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            Log.w(TAG, "My entries error", root)
            emit(UiState.Error(root.message ?: "Failed to load your entries"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val followingList: StateFlow<List<FollowingRelation>> = userRepo.observeFollowing(currentUserId)
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            Log.w(TAG, "Following stream error", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val discoverableWriters: StateFlow<List<UserProfile>> = userRepo.observeDiscoverableWriters()
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            Log.w(TAG, "Writers stream error", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val likedEntryIds: StateFlow<Set<String>> = diaryRepo.observeLikedEntryIds(currentUserId)
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            Log.w(TAG, "Likes stream error", root)
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val bookmarkedEntryIds: StateFlow<Set<String>> = diaryRepo.observeBookmarkedEntryIds(currentUserId)
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            Log.w(TAG, "Bookmarks stream error", root)
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val conversations: StateFlow<List<Conversation>> = chatRepo.observeConversations(currentUserId)
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            Log.w(TAG, "Conversations stream error", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val analyticsSnapshots: StateFlow<List<AnalyticsSnapshot>> = diaryRepo.observeAnalyticsSnapshots(currentUserId)
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            Log.w(TAG, "Analytics snapshots error", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val publicBooksState: StateFlow<UiState<List<Book>>> = bookRepo.observePublicBooks()
        .map<List<Book>, UiState<List<Book>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            Log.w(TAG, "Public books error", root)
            emit(UiState.Error(friendlyMessage(root, "Failed to load books")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myBooksState: StateFlow<UiState<List<Book>>> = bookRepo.observeMyBooks(currentUserId)
        .map<List<Book>, UiState<List<Book>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            Log.w(TAG, "My books error", root)
            emit(UiState.Error(friendlyMessage(root, "Failed to load your books")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val likedBookIds: StateFlow<Set<String>> = bookRepo.observeLikedBookIds(currentUserId)
        .catch { error ->
            val root = unwrapFirestoreThrowable(error)
            Log.w(TAG, "Book likes stream error", root)
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val freeBoostsRemaining: StateFlow<Long> = mySettingsState
        .map { state -> (state as? UiState.Success)?.data?.freeBoostsRemaining ?: 5L }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 5L)

    val rankedForYouFeed: StateFlow<List<RankedDiaryEntry>> = combine(
        publicEntriesState,
        mySettingsState
    ) { entriesState, settingsState ->
        val entries = (entriesState as? UiState.Success)?.data ?: emptyList()
        val settings = (settingsState as? UiState.Success)?.data ?: PrivateSettings(userId = currentUserId)
        FeedRankingEngine.rankForYou(entries, settings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val rankedPublicBooks: StateFlow<List<RankedBook>> = combine(
        publicBooksState,
        mySettingsState
    ) { booksState, settingsState ->
        val books = (booksState as? UiState.Success)?.data ?: emptyList()
        val settings = (settingsState as? UiState.Success)?.data ?: PrivateSettings(userId = currentUserId)
        FeedRankingEngine.rankBooksForYou(books, settings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val followingFeed: StateFlow<List<DiaryEntry>> = combine(
        publicEntriesState,
        followingList,
        mySettingsState
    ) { entriesState, following, settingsState ->
        val entries = (entriesState as? UiState.Success)?.data ?: emptyList()
        val settings = (settingsState as? UiState.Success)?.data ?: PrivateSettings(userId = currentUserId)
        val followedUids = following.map { it.targetUid }.toSet()
        FeedRankingEngine.rankFollowingChronological(
            candidates = entries,
            followedUids = followedUids,
            blockedUids = settings.blockedUids.toSet(),
            mutedUids = settings.mutedUids.toSet()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val followedStripItems: StateFlow<List<FollowedWriterStripItem>> = combine(
        followingList,
        publicEntriesState,
        mySettingsState
    ) { following, entriesState, settingsState ->
        val entries = (entriesState as? UiState.Success)?.data ?: emptyList()
        val settings = (settingsState as? UiState.Success)?.data
        val blocked = settings?.blockedUids.orEmpty().toSet()

        following
            .filter { it.targetUid !in blocked }
            .map { rel ->
                val writerEntries = entries
                    .filter { it.authorId == rel.targetUid }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                val lastViewedMs = rel.lastViewedAt?.toDate()?.time ?: 0L
                val unread = writerEntries.count { (it.createdAt?.toDate()?.time ?: 0L) > lastViewedMs }
                FollowedWriterStripItem(
                    uid = rel.targetUid,
                    username = rel.targetUsername,
                    displayName = rel.targetDisplayName,
                    avatarUrl = rel.targetAvatarUrl,
                    unreadCount = unread,
                    newestEntryId = writerEntries.firstOrNull()?.id
                )
            }
            .sortedByDescending { it.unreadCount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val creatorAnalytics: StateFlow<CreatorAnalyticsSummary> = combine(
        myEntriesState,
        myProfileState,
        analyticsSnapshots,
        _analyticsRange
    ) { entriesState, profileState, snapshots, range ->
        val entries = (entriesState as? UiState.Success)?.data ?: emptyList()
        val profile = (profileState as? UiState.Success)?.data
        computeCreatorAnalytics(entries, profile, snapshots, range)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CreatorAnalyticsSummary())

    init {
        viewModelScope.launch {
            userRepo.ensureUserBootstrap().onFailure { err ->
                _actionMessage.value = err.message ?: "Unable to initialize account"
            }
        }
    }

    fun setFeedMode(mode: FeedMode) {
        _feedMode.value = mode
    }

    fun setAnalyticsRange(range: AnalyticsRange) {
        _analyticsRange.value = range
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun showMessage(msg: String) {
        _actionMessage.value = msg
    }

    fun acceptTermsAndGdpr(personalizedFeed: Boolean, appTheme: AppTheme = ThemePreferences.currentTheme.value) {
        viewModelScope.launch {
            _isBusy.value = true
            userRepo.acceptTermsAndGdpr(personalizedFeed, appTheme)
                .onFailure { _actionMessage.value = it.message ?: "Failed to save consent" }
            _isBusy.value = false
        }
    }

    fun updateAppTheme(context: Context, appTheme: AppTheme) {
        ThemePreferences.setTheme(context, appTheme)
        viewModelScope.launch {
            userRepo.updateAppTheme(appTheme)
                .onFailure { Log.w(TAG, "Theme sync skipped: ${it.message}") }
        }
    }

    fun markWriterViewed(targetUid: String) {
        viewModelScope.launch {
            userRepo.markFollowedWriterViewed(targetUid)
        }
    }

    fun toggleFollow(targetProfile: UserProfile) {
        val myProfile = (myProfileState.value as? UiState.Success)?.data ?: return
        val isFollowing = followingList.value.any { it.targetUid == targetProfile.uid }
        viewModelScope.launch {
            userRepo.toggleFollowWriter(myProfile, targetProfile, isFollowing)
                .onFailure { _actionMessage.value = it.message ?: "Could not update follow" }
        }
    }

    fun toggleLike(entry: DiaryEntry) {
        val isLiked = entry.id in likedEntryIds.value
        viewModelScope.launch {
            diaryRepo.toggleLike(entry, isLiked)
                .onFailure { _actionMessage.value = it.message ?: "Could not update like" }
        }
    }

    fun toggleBookmark(entry: DiaryEntry) {
        val isBookmarked = entry.id in bookmarkedEntryIds.value
        viewModelScope.launch {
            diaryRepo.toggleBookmark(entry, isBookmarked)
                .onFailure { _actionMessage.value = it.message ?: "Could not update bookmark" }
        }
    }

    fun observeComments(entry: DiaryEntry): Flow<List<EntryComment>> {
        return diaryRepo.observeComments(entry)
            .catch { error ->
                unwrapFirestoreThrowable(error)
                emit(emptyList())
            }
    }

    fun addComment(entry: DiaryEntry, body: String, parentCommentId: String = "") {
        val myProfile = (myProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            diaryRepo.addComment(myProfile, entry, body, parentCommentId)
                .onFailure { _actionMessage.value = it.message ?: "Failed to post comment" }
        }
    }

    fun recordDwellTelemetry(
        entry: DiaryEntry,
        dwellMs: Long,
        completedRead: Boolean,
        commentedInSession: Boolean
    ) {
        if (dwellMs < 350L) return
        val settings = (mySettingsState.value as? UiState.Success)?.data
        val liked = entry.id in likedEntryIds.value
        val bookmarked = entry.id in bookmarkedEntryIds.value
        viewModelScope.launch {
            diaryRepo.recordDwellAndAffinity(
                entry = entry,
                currentSettings = settings,
                dwellMs = dwellMs,
                completedRead = completedRead,
                liked = liked,
                commented = commentedInSession,
                bookmarked = bookmarked
            )
        }
    }

    suspend fun checkHandleAvailability(handle: String): Result<Boolean> {
        return userRepo.isHandleAvailable(handle)
    }

    fun saveProfile(
        desiredHandle: String,
        displayName: String,
        bio: String,
        currentAvatarUrl: String,
        newAvatarUri: Uri?,
        links: List<ExternalLink>,
        showSuccessBanner: Boolean = true,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            var resolvedAvatar = currentAvatarUrl
            if (newAvatarUri != null) {
                val upload = mediaRepo.uploadImage(currentUserId, newAvatarUri, folder = "avatars") { p ->
                    _uploadProgress.value = p
                }
                _uploadProgress.value = null
                upload.onSuccess { url -> resolvedAvatar = url }
                    .onFailure { err ->
                        _isBusy.value = false
                        _actionMessage.value = err.message ?: "Avatar upload failed"
                        return@launch
                    }
            }
            userRepo.updateProfileWithAtomicHandle(
                desiredHandleRaw = desiredHandle,
                displayName = displayName,
                bio = bio,
                avatarUrl = resolvedAvatar,
                links = links
            ).onSuccess {
                if (showSuccessBanner) {
                    _actionMessage.value = "Profile updated"
                }
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to update profile"
            }
            _isBusy.value = false
        }
    }

    fun publishDiaryEntry(
        title: String,
        body: String,
        mood: String,
        weather: String,
        tags: List<String>,
        photoUris: List<Uri>,
        videoUri: Uri?,
        glassPreset: String,
        visibility: String,
        onSuccess: () -> Unit
    ) {
        val profile = (myProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val uploadedPhotos = mutableListOf<String>()
            val totalAssets = photoUris.size + if (videoUri != null) 1 else 0
            var completedAssets = 0

            for (uri in photoUris) {
                val res = mediaRepo.uploadImage(currentUserId, uri, folder = "entries") { p ->
                    if (totalAssets > 0) {
                        _uploadProgress.value = (completedAssets + p) / totalAssets.toFloat()
                    }
                }
                res.onSuccess { url ->
                    uploadedPhotos.add(url)
                    completedAssets++
                }.onFailure { err ->
                    _uploadProgress.value = null
                    _isBusy.value = false
                    _actionMessage.value = err.message ?: "Photo upload failed"
                    return@launch
                }
            }

            var uploadedVideoUrl = ""
            if (videoUri != null) {
                val res = mediaRepo.uploadVideo(currentUserId, videoUri) { p ->
                    if (totalAssets > 0) {
                        _uploadProgress.value = (completedAssets + p) / totalAssets.toFloat()
                    }
                }
                res.onSuccess { url ->
                    uploadedVideoUrl = url
                }.onFailure { err ->
                    _uploadProgress.value = null
                    _isBusy.value = false
                    _actionMessage.value = err.message ?: "Video upload failed"
                    return@launch
                }
            }
            _uploadProgress.value = null

            diaryRepo.publishEntry(
                authorProfile = profile,
                title = title,
                body = body,
                mood = mood,
                weather = weather,
                tags = tags,
                mediaUrls = uploadedPhotos,
                videoUrl = uploadedVideoUrl,
                glassPreset = glassPreset,
                visibility = visibility
            ).onSuccess {
                _actionMessage.value = if (visibility == "PRIVATE") "Draft saved" else "Published to Page One"
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = friendlyMessage(err, "Publish failed")
            }
            _isBusy.value = false
        }
    }

    fun observeBook(bookId: String): Flow<Book?> = bookRepo.observeBook(bookId)
        .catch { error ->
            unwrapFirestoreThrowable(error)
            emit(null)
        }

    fun observeBookChapters(book: Book): Flow<List<BookChapter>> = bookRepo.observeBookChapters(book)
        .catch { error ->
            unwrapFirestoreThrowable(error)
            emit(emptyList())
        }

    fun publishBookWithFirstChapter(
        title: String,
        subtitle: String,
        blurb: String,
        coverUri: Uri?,
        genre: String,
        tags: List<String>,
        visibility: String,
        chapterTitle: String,
        chapterBody: String,
        onSuccess: (bookId: String) -> Unit
    ) {
        val profile = (myProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            var uploadedCoverUrl = ""
            if (coverUri != null) {
                val res = mediaRepo.uploadImage(currentUserId, coverUri, folder = "book_covers") { p ->
                    _uploadProgress.value = p
                }
                _uploadProgress.value = null
                res.onSuccess { url -> uploadedCoverUrl = url }
                    .onFailure { err ->
                        _isBusy.value = false
                        _actionMessage.value = friendlyMessage(err, "Cover upload failed")
                        return@launch
                    }
            }

            bookRepo.createBookWithFirstChapter(
                authorProfile = profile,
                title = title,
                subtitle = subtitle,
                blurb = blurb,
                coverUrl = uploadedCoverUrl,
                genre = genre,
                tags = tags,
                visibility = visibility,
                chapterTitle = chapterTitle,
                chapterBody = chapterBody
            ).onSuccess { bookId ->
                _actionMessage.value = "Book published to your shelf"
                onSuccess(bookId)
            }.onFailure { err ->
                _actionMessage.value = friendlyMessage(err, "Unable to publish book")
            }
            _isBusy.value = false
        }
    }

    fun addChapterToBook(
        book: Book,
        chapterTitle: String,
        chapterBody: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            bookRepo.addChapterToBook(book, chapterTitle, chapterBody)
                .onSuccess {
                    _actionMessage.value = "Chapter ${book.chapterCount + 1} published"
                    onSuccess()
                }
                .onFailure { err ->
                    _actionMessage.value = friendlyMessage(err, "Unable to add chapter")
                }
            _isBusy.value = false
        }
    }

    fun toggleBookLike(book: Book) {
        val isLiked = book.id in likedBookIds.value
        viewModelScope.launch {
            bookRepo.toggleBookLike(book, isLiked)
                .onFailure { _actionMessage.value = friendlyMessage(it, "Could not update like") }
        }
    }

    fun recordBookRead(bookId: String) {
        viewModelScope.launch {
            bookRepo.recordBookRead(bookId)
        }
    }

    fun boostEntry(entry: DiaryEntry, onBoosted: () -> Unit = {}) {
        val settings = (mySettingsState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _isBusy.value = true
            diaryRepo.boostEntry(entry, settings)
                .onSuccess { remaining ->
                    _actionMessage.value = "24h Boost live! $remaining free boost${if (remaining == 1L) "" else "s"} left."
                    onBoosted()
                }
                .onFailure { err ->
                    _actionMessage.value = friendlyMessage(err, "Unable to boost page")
                }
            _isBusy.value = false
        }
    }

    fun boostBook(book: Book, onBoosted: () -> Unit = {}) {
        val settings = (mySettingsState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _isBusy.value = true
            bookRepo.boostBook(book, settings)
                .onSuccess { remaining ->
                    _actionMessage.value = "Book boosted for 24h! $remaining free boost${if (remaining == 1L) "" else "s"} left."
                    onBoosted()
                }
                .onFailure { err ->
                    _actionMessage.value = friendlyMessage(err, "Unable to boost book")
                }
            _isBusy.value = false
        }
    }

    private fun friendlyMessage(error: Throwable, fallback: String): String {
        val raw = error.message.orEmpty()
        return when {
            raw.contains("PERMISSION_DENIED", ignoreCase = true) ->
                "Unable to complete action right now. Please refresh or try again."
            raw.contains("UNAVAILABLE", ignoreCase = true) ->
                "You appear offline. We'll sync once connection returns."
            raw.isNotBlank() -> raw
            else -> fallback
        }
    }

    fun updatePrivacyAndNotifications(
        context: Context,
        gdprPersonalizedFeed: Boolean,
        notificationsEnabled: Boolean,
        streakReminderHour: Int,
        reducedMotion: Boolean,
        highContrastGlass: Boolean
    ) {
        val currentStreak = (myProfileState.value as? UiState.Success)?.data?.currentStreak ?: 0L
        viewModelScope.launch {
            userRepo.updatePrivacyAndAccessibility(
                gdprPersonalizedFeed = gdprPersonalizedFeed,
                notificationsEnabled = notificationsEnabled,
                streakReminderHour = streakReminderHour,
                reducedMotion = reducedMotion,
                highContrastGlass = highContrastGlass
            ).onSuccess {
                if (notificationsEnabled) {
                    StreakReminderWorker.scheduleDailyReminder(context, currentStreak, streakReminderHour)
                } else {
                    StreakReminderWorker.cancelReminder(context)
                }
                _actionMessage.value = "Preferences saved"
            }.onFailure {
                _actionMessage.value = it.message ?: "Failed to save settings"
            }
        }
    }

    fun blockUser(targetUid: String) {
        viewModelScope.launch {
            userRepo.blockOrMuteUser(targetUid, block = true)
                .onSuccess { _actionMessage.value = "User blocked" }
                .onFailure { _actionMessage.value = it.message ?: "Block failed" }
        }
    }

    fun muteUser(targetUid: String) {
        viewModelScope.launch {
            userRepo.blockOrMuteUser(targetUid, block = false)
                .onSuccess { _actionMessage.value = "Writer muted" }
                .onFailure { _actionMessage.value = it.message ?: "Mute failed" }
        }
    }

    fun unblockUser(targetUid: String) {
        viewModelScope.launch {
            userRepo.unblockUser(targetUid)
                .onSuccess { _actionMessage.value = "User unblocked" }
                .onFailure { _actionMessage.value = it.message ?: "Unblock failed" }
        }
    }

    fun submitReport(
        targetType: String,
        targetId: String,
        targetAuthorId: String,
        reason: String,
        details: String
    ) {
        viewModelScope.launch {
            userRepo.submitReport(targetType, targetId, targetAuthorId, reason, details)
                .onSuccess { _actionMessage.value = "Report submitted for review" }
                .onFailure { _actionMessage.value = it.message ?: "Report failed" }
        }
    }

    suspend fun getUserProfile(uid: String): UserProfile? {
        return userRepo.getUserProfile(uid).getOrNull()
    }

    suspend fun openOrCreateChat(peerProfile: UserProfile): Result<String> {
        val myProfile = (myProfileState.value as? UiState.Success)?.data
            ?: return Result.failure(IllegalStateException("Profile not loaded yet"))
        return chatRepo.getOrCreateConversation(myProfile, peerProfile)
    }

    fun exportUserData(onReady: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            userRepo.exportUserDataJson(currentUserId)
                .onSuccess { json -> onReady(json) }
                .onFailure { _actionMessage.value = it.message ?: "Export failed" }
            _isBusy.value = false
        }
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            userRepo.deleteAccountCompletely()
                .onSuccess { onDeleted() }
                .onFailure { _actionMessage.value = it.message ?: "Account deletion failed. You may need to re-authenticate first." }
            _isBusy.value = false
        }
    }

    private fun computeCreatorAnalytics(
        entries: List<DiaryEntry>,
        profile: UserProfile?,
        snapshots: List<AnalyticsSnapshot>,
        range: AnalyticsRange
    ): CreatorAnalyticsSummary {
        val totalImpressions = entries.sumOf { it.impressions }
        val totalDeepReads = entries.sumOf { it.deepReads }
        val totalDwellMs = entries.sumOf { it.totalDwellMs }
        val totalCompleted = entries.sumOf { it.completedReads }
        val avgDwellSec = if (totalImpressions > 0L) (totalDwellMs / 1000.0) / totalImpressions else 0.0
        val completionPct = if (totalImpressions > 0L) (totalCompleted.toDouble() / totalImpressions) * 100.0 else 0.0
        val totalLikes = entries.sumOf { it.likesCount }
        val totalComments = entries.sumOf { it.commentsCount }
        val totalBookmarks = entries.sumOf { it.bookmarksCount }

        val topEntries = entries.sortedByDescending { entry ->
            val retention = if (entry.impressions > 0L) entry.deepReads.toDouble() / entry.impressions else 0.0
            retention * 50.0 + entry.avgDwellSeconds + entry.likesCount * 2.0 + entry.bookmarksCount * 3.0
        }

        val tagGroups = mutableMapOf<String, MutableList<DiaryEntry>>()
        entries.forEach { entry ->
            (entry.tags + entry.mood).distinct().forEach { t ->
                val clean = t.trim()
                if (clean.isNotEmpty()) {
                    tagGroups.getOrPut(clean) { mutableListOf() }.add(entry)
                }
            }
        }
        val topTags = tagGroups.map { (tag, list) ->
            val imp = list.sumOf { it.impressions }
            val dwell = list.sumOf { it.totalDwellMs }
            TagPerformance(
                tag = tag,
                entriesCount = list.size,
                avgDwellSec = if (imp > 0L) (dwell / 1000.0) / imp else 0.0,
                totalLikes = list.sumOf { it.likesCount }
            )
        }.sortedByDescending { it.avgDwellSec * 2 + it.totalLikes }.take(6)

        val snapByDate = snapshots.associateBy { it.dateKey }
        val latestFollowers = (profile?.followersCount ?: 0L).toFloat()
        val series = (range.days - 1 downTo 0).map { offset ->
            val (key, label) = DateUtils.todayMinusDays(offset)
            val snap = snapByDate[key]
            DayMetricPoint(
                label = label,
                followers = snap?.followersCount?.toFloat() ?: latestFollowers,
                impressions = snap?.impressions?.toFloat() ?: 0f,
                deepReads = snap?.deepReads?.toFloat() ?: 0f
            )
        }

        return CreatorAnalyticsSummary(
            totalImpressions = totalImpressions,
            totalDeepReads = totalDeepReads,
            avgDwellSeconds = avgDwellSec,
            completionRatePercent = completionPct,
            totalLikes = totalLikes,
            totalComments = totalComments,
            totalBookmarks = totalBookmarks,
            growthSeries = series,
            topEntries = topEntries,
            topTags = topTags
        )
    }

    private companion object {
        const val TAG = "DriftVM"
    }
}
