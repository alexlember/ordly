package com.lember.ordlybot.practice

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant

class PracticeDebugServiceTests {
	private val statsRepository = InMemoryPracticeStatsRepository()
	private val debugService = PracticeDebugService(
		PracticeService(
			wordRepository = FixedWordRepository(words),
			statsRepository = statsRepository,
		),
	)

	@Test
	fun `debug flow changes category mode and next word order`() {
		val userId = 42L

		val categoryState = debugService.changeCategory(userId, WordCategory.VERBS)
		assertEquals(WordCategory.VERBS, categoryState.category)
		assertNull(categoryState.currentWordId)

		val newestState = debugService.setMode(userId, PracticeMode.NEWEST)
		assertEquals(PracticeMode.NEWEST, newestState.mode)

		val firstNewest = debugService.next(userId)
		val secondNewest = debugService.next(userId)
		assertEquals("newest verb", firstNewest.word?.swedish?.first())
		assertEquals("middle verb", secondNewest.word?.swedish?.first())

		val reviewState = debugService.switchMode(userId)
		assertEquals(PracticeMode.REVIEW, reviewState.mode)
		assertNull(reviewState.currentWordId)

		val firstReview = debugService.next(userId)
		assertEquals("old verb", firstReview.word?.swedish?.first())
		assertEquals(3, firstReview.stats.wordsViewed)
	}

	@Test
	fun `all category includes non verb words`() {
		val userId = 84L

		debugService.changeCategory(userId, null)
		debugService.setMode(userId, PracticeMode.NEWEST)

		val first = debugService.next(userId)

		assertEquals(WordCategory.NOUNS, first.word?.category)
		assertEquals("newest noun", first.word?.swedish?.first())
	}

	private class FixedWordRepository(
		private val words: List<WordCard>,
	) : WordRepository {
		override fun findAll(): List<WordCard> = words
	}

	private class InMemoryPracticeStatsRepository : PracticeStatsRepository {
		private val counts = mutableMapOf<Long, MutableMap<Long, UserWordStat>>()
		private var nextViewedAt = Instant.parse("2026-01-01T00:00:00Z")

		override fun touchUser(telegramId: Long, username: String?, firstName: String?) = Unit

		override fun viewCountsFor(telegramId: Long): Map<Long, UserWordStat> =
			counts[telegramId].orEmpty()

		override fun recordWordView(telegramId: Long, word: WordCard, viewedAt: Instant) {
			val userCounts = counts.getOrPut(telegramId) { mutableMapOf() }
			val existing = userCounts[word.id]
			userCounts[word.id] = UserWordStat(
				telegramUserId = telegramId,
				wordId = word.id,
				viewCount = (existing?.viewCount ?: 0) + 1,
				lastViewedAt = nextViewedAt,
			)
			nextViewedAt = nextViewedAt.plusSeconds(1)
		}
	}

	private companion object {
		private val baseTime = Instant.parse("2026-01-01T00:00:00Z")
		private val words = listOf(
			word(1, WordCategory.VERBS, "old verb", baseTime.minusSeconds(30)),
			word(2, WordCategory.VERBS, "middle verb", baseTime.minusSeconds(20)),
			word(3, WordCategory.VERBS, "newest verb", baseTime.minusSeconds(10)),
			word(4, WordCategory.NOUNS, "newest noun", baseTime),
		)

		private fun word(id: Long, category: WordCategory, swedish: String, createdAt: Instant): WordCard =
			WordCard(
				id = id,
				category = category,
				swedish = listOf(swedish),
				translation = "$swedish translation",
				example = "$swedish example",
				createdAt = createdAt,
			)
	}
}
