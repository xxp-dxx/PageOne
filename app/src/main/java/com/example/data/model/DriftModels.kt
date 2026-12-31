package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class ExternalLink(
    val label: String = "",
    val url: String = ""
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val externalLinks: List<ExternalLink> = emptyList(),
    val publicKey: String = "",
    val keyFingerprint: String = "",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val currentStreak: Long = 0L,
    val longestStreak: Long = 0L,
    val streakFreezes: Long = 0L,
    val lastEntryDate: String = "",
    val badges: List<String> = emptyList(),
    val discoverable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrivateSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val gdprPersonalizedFeed: Boolean = true,
    val termsAccepted: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val streakReminderHour: Long = 20L,
    val reducedMotion: Boolean = false,
    val highContrastGlass: Boolean = false,
    val appTheme: String = AppTheme.LIGHT_BLUE_BLACK.id,
    val blockedUids: List<String> = emptyList(),
    val mutedUids: List<String> = emptyList(),
    val tagAffinities: Map<String, Double> = emptyMap(),
    val authorAffinities: Map<String, Double> = emptyMap(),
    val seenEntryIds: List<String> = emptyList(),
    val freeBoostsRemaining: Long = 5L,
    val totalBoostsUsed: Long = 0L,
    val e2eePublicKey: String = "",
    val e2eeKeyBackup: String = "",
    val e2eeKeyBackupIv: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowingRelation(
    @DocumentId val id: String = "",
    val targetUid: String = "",
    val targetUsername: String = "",
    val targetDisplayName: String = "",
    val targetAvatarUrl: String = "",
    val lastViewedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowerRelation(
    @DocumentId val id: String = "",
    val followerUid: String = "",
    val followerUsername: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserReactionRef(
    @DocumentId val id: String = "",
    val entryId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AnalyticsSnapshot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val followersCount: Long = 0L,
    val impressions: Long = 0L,
    val deepReads: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DiaryEntry(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorAvatarUrl: String = "",
    val title: String = "",
    val body: String = "",
    val mood: String = "Serene",
    val weather: String = "",
    val tags: List<String> = emptyList(),
    val mediaUrls: List<String> = emptyList(),
    val videoUrl: String = "",
    val glassPreset: String = "AURORA",
    val visibility: String = "PUBLIC",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val bookmarksCount: Long = 0L,
    val impressions: Long = 0L,
    val deepReads: Long = 0L,
    val totalDwellMs: Long = 0L,
    val completedReads: Long = 0L,
    val boostedUntil: Timestamp? = null,
    val boostCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val avgDwellSeconds: Double
        get() = if (impressions > 0L) (totalDwellMs / 1000.0) / impressions.toDouble() else 0.0

    val completionRatePercent: Double
        get() = if (impressions > 0L) (completedReads.toDouble() / impressions.toDouble()) * 100.0 else 0.0

    fun isBoostActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val until = boostedUntil?.toDate()?.time ?: return false
        return until > nowMillis
    }

    fun boostHoursRemaining(nowMillis: Long = System.currentTimeMillis()): Int {
        val until = boostedUntil?.toDate()?.time ?: return 0
        val diff = until - nowMillis
        if (diff <= 0L) return 0
        return ((diff + 3_599_999L) / 3_600_000L).toInt().coerceAtLeast(1)
    }
}

@Keep
@IgnoreExtraProperties
data class Book(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorAvatarUrl: String = "",
    val title: String = "",
    val subtitle: String = "",
    val blurb: String = "",
    val coverUrl: String = "",
    val genre: String = "Fiction",
    val tags: List<String> = emptyList(),
    val visibility: String = "PUBLIC",
    val chapterCount: Long = 0L,
    val likesCount: Long = 0L,
    val readsCount: Long = 0L,
    val boostedUntil: Timestamp? = null,
    val boostCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isBoostActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val until = boostedUntil?.toDate()?.time ?: return false
        return until > nowMillis
    }

    fun boostHoursRemaining(nowMillis: Long = System.currentTimeMillis()): Int {
        val until = boostedUntil?.toDate()?.time ?: return 0
        val diff = until - nowMillis
        if (diff <= 0L) return 0
        return ((diff + 3_599_999L) / 3_600_000L).toInt().coerceAtLeast(1)
    }
}

@Keep
@IgnoreExtraProperties
data class BookChapter(
    @DocumentId val id: String = "",
    val bookId: String = "",
    val bookAuthorId: String = "",
    val bookVisibility: String = "PUBLIC",
    val chapterNumber: Long = 1L,
    val title: String = "",
    val body: String = "",
    val wordCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EntryComment(
    @DocumentId val id: String = "",
    val entryId: String = "",
    val entryAuthorId: String = "",
    val entryVisibility: String = "PUBLIC",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorAvatarUrl: String = "",
    val parentCommentId: String = "",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val participantUsernames: Map<String, String> = emptyMap(),
    val participantAvatars: Map<String, String> = emptyMap(),
    val participantPublicKeys: Map<String, String> = emptyMap(),
    val lastMessageCiphertext: String = "",
    val lastMessageIv: String = "",
    val lastSenderId: String = "",
    val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EncryptedMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val participantUids: List<String> = emptyList(),
    val ciphertext: String = "",
    val iv: String = "",
    val senderPublicKey: String = "",
    val recipientPublicKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "ENTRY",
    val targetId: String = "",
    val targetAuthorId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null
)

// Domain UI models
data class FollowedWriterStripItem(
    val uid: String,
    val username: String,
    val displayName: String,
    val avatarUrl: String,
    val unreadCount: Int,
    val newestEntryId: String?
)

data class DecryptedMessage(
    val id: String,
    val senderId: String,
    val plaintext: String,
    val isDecryptionVerified: Boolean,
    val createdAt: Timestamp?
)

data class DayMetricPoint(
    val label: String,
    val followers: Float,
    val impressions: Float,
    val deepReads: Float
)

data class TagPerformance(
    val tag: String,
    val entriesCount: Int,
    val avgDwellSec: Double,
    val totalLikes: Long
)

data class CreatorAnalyticsSummary(
    val totalImpressions: Long = 0L,
    val totalDeepReads: Long = 0L,
    val avgDwellSeconds: Double = 0.0,
    val completionRatePercent: Double = 0.0,
    val totalLikes: Long = 0L,
    val totalComments: Long = 0L,
    val totalBookmarks: Long = 0L,
    val growthSeries: List<DayMetricPoint> = emptyList(),
    val topEntries: List<DiaryEntry> = emptyList(),
    val topTags: List<TagPerformance> = emptyList()
)

enum class FeedMode { FOR_YOU, FOLLOWING, BOOKS }
enum class ComposerMode { DIARY, BOOK }

enum class AnalyticsRange(val days: Int, val label: String) {
    DAYS_7(7, "7d"),
    DAYS_30(30, "30d"),
    DAYS_90(90, "90d")
}

enum class AppTheme(
    val id: String,
    val label: String,
    val subtitle: String,
    val isDark: Boolean
) {
    LIGHT_BLUE_BLACK("LIGHT_BLUE_BLACK", "Light Blue & Black", "Default · Obsidian + Sky", true),
    YELLOW_BLACK("YELLOW_BLACK", "Yellow & Black", "High-contrast amber gold", true),
    BLACK_WHITE("BLACK_WHITE", "Black & White", "Pure monochrome ink", true),
    SEPIA("SEPIA", "Sepia", "Warm archival paper", false);

    companion object {
        fun fromId(id: String?): AppTheme {
            return entries.firstOrNull { it.id == id } ?: LIGHT_BLUE_BLACK
        }
    }
}

enum class GlassPreset(val id: String, val label: String) {
    AURORA("AURORA", "Sky"),
    AMBER("AMBER", "Warm"),
    MIDNIGHT("MIDNIGHT", "Noir"),
    FROST("FROST", "Slate")
}

enum class EntryVisibility(val id: String, val label: String) {
    PUBLIC("PUBLIC", "Public"),
    FOLLOWERS("FOLLOWERS", "Followers Only"),
    PRIVATE("PRIVATE", "Private Draft")
}
