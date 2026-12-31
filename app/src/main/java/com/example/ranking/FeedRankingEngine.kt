package com.example.ranking

import com.example.data.model.Book
import com.example.data.model.DiaryEntry
import com.example.data.model.PrivateSettings
import kotlin.math.exp
import kotlin.math.ln

data class RankedDiaryEntry(
    val entry: DiaryEntry,
    val score: Double,
    val reasonLabel: String,
    val isBoosted: Boolean = false
)

data class RankedBook(
    val book: Book,
    val score: Double,
    val isBoosted: Boolean = false
)

/**
 * Transparent Engagement, Dwell-Time & 24-Hour Boost Ranking Engine:
 * Combines active 24h algorithm boost priority, tag/author affinities, real dwell time +
 * completion quality, recency decay, seen penalty, author diversity cap, and new-writer exploration.
 */
object FeedRankingEngine {

    private const val ACTIVE_BOOST_PRIORITY_LIFT = 8.5

    fun rankForYou(
        candidates: List<DiaryEntry>,
        settings: PrivateSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): List<RankedDiaryEntry> {
        val filtered = candidates.filter { entry ->
            entry.authorId !in settings.blockedUids &&
                entry.authorId !in settings.mutedUids
        }
        if (filtered.isEmpty()) return emptyList()

        // If user opted out of GDPR algorithmic profiling, fall back to quality + recency + transparent boosts
        val usePersonalization = settings.gdprPersonalizedFeed

        val scored = filtered.map { entry ->
            val createdMs = entry.createdAt?.toDate()?.time ?: nowMillis
            val ageHours = ((nowMillis - createdMs).coerceAtLeast(0L)) / 3_600_000.0
            val recencyScore = exp(-ageHours / 48.0) * 3.2

            val avgDwellSec = entry.avgDwellSeconds
            val completionRate = if (entry.impressions > 0L) {
                entry.completedReads.toDouble() / entry.impressions.toDouble()
            } else 0.35
            val deepReadRatio = if (entry.impressions > 0L) {
                entry.deepReads.toDouble() / entry.impressions.toDouble()
            } else 0.30

            val engagementQuality =
                (ln(1.0 + avgDwellSec) * 0.9) +
                    (completionRate * 2.1) +
                    (deepReadRatio * 1.8) +
                    ln(1.0 + entry.likesCount * 0.6 + entry.commentsCount * 1.1 + entry.bookmarksCount * 1.4) * 0.55

            var tagMatch = 0.0
            var authorMatch = 0.0
            if (usePersonalization) {
                val tagHits = entry.tags.mapNotNull { settings.tagAffinities[it.lowercase()] }
                val moodHit = settings.tagAffinities[entry.mood.lowercase()] ?: 0.0
                tagMatch = (tagHits.sum() + moodHit * 0.8).coerceIn(-2.0, 5.0)
                authorMatch = (settings.authorAffinities[entry.authorId] ?: 0.0).coerceIn(-2.0, 4.5)
            }

            val seenPenalty = if (entry.id in settings.seenEntryIds) -1.35 else 0.85
            val explorationBoost = if (entry.impressions < 15L) 0.9 else 0.0
            val boostActive = entry.isBoostActive(nowMillis)
            val boostLift = if (boostActive) ACTIVE_BOOST_PRIORITY_LIFT else 0.0

            val totalScore = recencyScore + engagementQuality + tagMatch + authorMatch + seenPenalty + explorationBoost + boostLift

            val reason = when {
                boostActive -> "Boosted · ${entry.boostHoursRemaining(nowMillis)}h priority"
                !usePersonalization -> "Chronological & quality"
                authorMatch >= 1.2 -> "Writer you dwell on"
                tagMatch >= 1.0 -> "Matches your ${entry.mood.lowercase()} mood"
                explorationBoost > 0.0 -> "Rising voice"
                else -> "Deep read pick"
            }

            RankedDiaryEntry(
                entry = entry,
                score = totalScore,
                reasonLabel = reason,
                isBoosted = boostActive
            )
        }.sortedByDescending { it.score }

        // Author diversity cap: avoid back-to-back entries by the same author when alternatives exist
        val diversified = mutableListOf<RankedDiaryEntry>()
        val deferred = mutableListOf<RankedDiaryEntry>()
        for (item in scored) {
            val lastAuthor = diversified.lastOrNull()?.entry?.authorId
            if (lastAuthor != null && lastAuthor == item.entry.authorId) {
                deferred.add(item)
            } else {
                diversified.add(item)
                val nextDeferredIdx = deferred.indexOfFirst { it.entry.authorId != item.entry.authorId }
                if (nextDeferredIdx >= 0) {
                    diversified.add(deferred.removeAt(nextDeferredIdx))
                }
            }
        }
        diversified.addAll(deferred)
        return diversified
    }

    fun rankBooksForYou(
        candidates: List<Book>,
        settings: PrivateSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): List<RankedBook> {
        val filtered = candidates.filter { book ->
            book.authorId !in settings.blockedUids &&
                book.authorId !in settings.mutedUids
        }
        if (filtered.isEmpty()) return emptyList()

        return filtered.map { book ->
            val updatedMs = book.updatedAt?.toDate()?.time ?: book.createdAt?.toDate()?.time ?: nowMillis
            val ageHours = ((nowMillis - updatedMs).coerceAtLeast(0L)) / 3_600_000.0
            val recencyScore = exp(-ageHours / 96.0) * 2.8
            val qualityScore = ln(1.0 + book.readsCount * 0.8 + book.likesCount * 1.4 + book.chapterCount * 1.2)
            val boostActive = book.isBoostActive(nowMillis)
            val boostLift = if (boostActive) ACTIVE_BOOST_PRIORITY_LIFT else 0.0
            RankedBook(
                book = book,
                score = recencyScore + qualityScore + boostLift,
                isBoosted = boostActive
            )
        }.sortedByDescending { it.score }
    }

    fun rankFollowingChronological(
        candidates: List<DiaryEntry>,
        followedUids: Set<String>,
        blockedUids: Set<String>,
        mutedUids: Set<String>
    ): List<DiaryEntry> {
        return candidates
            .filter { entry ->
                entry.authorId in followedUids &&
                    entry.authorId !in blockedUids &&
                    entry.authorId !in mutedUids
            }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }

    fun computeAffinityDelta(
        dwellMs: Long,
        completedRead: Boolean,
        liked: Boolean,
        commented: Boolean,
        bookmarked: Boolean
    ): Double {
        var delta = 0.0
        if (dwellMs < 1500L && !liked && !commented && !bookmarked) {
            delta -= 0.15 // Rapid skip decay
        } else {
            if (dwellMs >= 15_000L) delta += 0.65 else if (dwellMs >= 5_000L) delta += 0.25
            if (completedRead) delta += 0.45
            if (liked) delta += 0.40
            if (commented) delta += 0.70
            if (bookmarked) delta += 0.60
        }
        return delta
    }
}
