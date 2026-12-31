package com.example

import com.example.data.model.DiaryEntry
import com.example.data.model.PrivateSettings
import com.example.ranking.FeedRankingEngine
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class ExampleUnitTest {

    @Test
    fun `affinity delta rewards deep dwell and completion`() {
        val quickSkip = FeedRankingEngine.computeAffinityDelta(
            dwellMs = 600L,
            completedRead = false,
            liked = false,
            commented = false,
            bookmarked = false
        )
        val deepEngaged = FeedRankingEngine.computeAffinityDelta(
            dwellMs = 22_000L,
            completedRead = true,
            liked = true,
            commented = true,
            bookmarked = false
        )
        assertTrue(quickSkip < 0.0)
        assertTrue(deepEngaged > 2.0)
    }

    @Test
    fun `for you ranking promotes matching affinity tags over unseen unrelated entries`() {
        val now = Timestamp(Date())
        val settings = PrivateSettings(
            userId = "u1",
            gdprPersonalizedFeed = true,
            tagAffinities = mapOf("rainy" to 6.0, "cafe" to 4.5),
            authorAffinities = mapOf("a1" to 3.0)
        )
        val affinityMatch = DiaryEntry(
            id = "e1",
            authorId = "a1",
            title = "Espresso & Rain",
            body = "Short note.",
            mood = "Rainy",
            tags = listOf("Rainy", "Cafe"),
            impressions = 10,
            deepReads = 8,
            totalDwellMs = 180_000,
            completedReads = 7,
            createdAt = now
        )
        val unrelated = DiaryEntry(
            id = "e2",
            authorId = "a2",
            title = "Gym Log",
            body = "Short note.",
            mood = "Energetic",
            tags = listOf("Fitness"),
            impressions = 10,
            deepReads = 1,
            totalDwellMs = 20_000,
            completedReads = 1,
            createdAt = now
        )
        val ranked = FeedRankingEngine.rankForYou(
            candidates = listOf(unrelated, affinityMatch),
            settings = settings
        )
        assertEquals("e1", ranked.first().entry.id)
    }

    @Test
    fun `gdpr non-personalized mode skips user affinity boosts`() {
        val now = Timestamp(Date())
        val settings = PrivateSettings(
            userId = "u1",
            gdprPersonalizedFeed = false,
            tagAffinities = mapOf("rainy" to 10.0)
        )
        val entries = listOf(
            DiaryEntry(id = "e1", authorId = "a1", mood = "Rainy", tags = listOf("Rainy"), createdAt = now)
        )
        val ranked = FeedRankingEngine.rankForYou(
            candidates = entries,
            settings = settings
        )
        assertEquals("Chronological & quality", ranked.first().reasonLabel)
    }
}
