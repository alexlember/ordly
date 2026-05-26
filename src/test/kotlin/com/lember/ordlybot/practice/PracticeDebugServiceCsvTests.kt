package com.lember.ordlybot.practice

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant

class PracticeDebugServiceCsvTests {
	private val words = CsvWordCards.load()
	private val statsRepository = InMemoryPracticeStatsRepository()
	private val debugService = PracticeDebugService(
		PracticeService(
			wordRepository = object : WordRepository {
				override fun findAll(): List<WordCard> = words
			},
			statsRepository = statsRepository,
		),
	)

	@Test
	fun `loads real spreadsheet snapshot from csv`() {
		assertEquals(1099, words.size)
		assertTrue(words.any { it.category == WordCategory.VERBS })
		assertTrue(words.any { it.category == WordCategory.NOUNS })
		assertTrue(words.any { it.category == WordCategory.ADJECTIVES })
	}

	@Test
	fun `newest mode follows real csv ordering within latest timestamp group`() {
		val userId = 9001L

		debugService.changeCategory(userId, WordCategory.VERBS)
		debugService.setMode(userId, PracticeMode.NEWEST)

		val first = debugService.next(userId)
		val second = debugService.next(userId)
		val third = debugService.next(userId)

		assertEquals("gå", first.word?.swedish?.first())
		assertEquals("komma", second.word?.swedish?.first())
		assertEquals("bryta", third.word?.swedish?.first())
		assertEquals(3, third.stats.wordsViewed)
	}

	@Test
	fun `newest mode does not repeat during first page of real csv words`() {
		val userId = 9003L

		debugService.changeCategory(userId, WordCategory.VERBS)
		debugService.setMode(userId, PracticeMode.NEWEST)

		val firstTwentyIds = List(20) { requireNotNull(debugService.next(userId).word).id }

		assertEquals(20, firstTwentyIds.toSet().size)
	}

	@Test
	fun `review mode prefers unviewed older words after newest words were seen`() {
		val userId = 9002L

		debugService.changeCategory(userId, WordCategory.VERBS)
		debugService.setMode(userId, PracticeMode.NEWEST)
		val newest = debugService.next(userId)

		debugService.setMode(userId, PracticeMode.REVIEW)
		val review = debugService.next(userId)

		assertEquals("gå", newest.word?.swedish?.first())
		assertEquals("störa", review.word?.swedish?.first())
		assertNotEquals(newest.word?.id, review.word?.id)
		assertEquals(2, review.stats.wordsViewed)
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
}
