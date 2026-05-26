package com.lember.ordlybot.practice

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PracticeServiceTests {
	private val words = MockWordRepository().fetchWords()
	private val statsRepository = InMemoryPracticeStatsRepository()
	private val service = PracticeService(
		wordRepository = object : WordRepository {
			override fun findAll(): List<WordCard> = words
		},
		statsRepository = statsRepository,
	)

	@Test
	fun `newest mode cycles through selected category newest first`() {
		val userId = 101L

		service.setCategory(userId, WordCategory.VERBS)
		service.setMode(userId, PracticeMode.NEWEST)

		val first = service.nextWord(userId)
		val second = service.nextWord(userId)
		val third = service.nextWord(userId)

		assertEquals("skriva", first?.swedish?.first())
		assertEquals("äta", second?.swedish?.first())
		assertEquals(first, third)
	}

	@Test
	fun `next does not repeat until selected category queue is exhausted`() {
		val userId = 111L

		service.setCategory(userId, WordCategory.VERBS)
		service.setMode(userId, PracticeMode.NEWEST)

		val firstCycle = List(2) { requireNotNull(service.nextWord(userId)) }
		val secondCycleFirst = service.nextWord(userId)

		assertEquals(2, firstCycle.map { it.id }.toSet().size)
		assertEquals(firstCycle.first().id, secondCycleFirst?.id)
	}

	@Test
	fun `review mode prefers least viewed words`() {
		val userId = 202L

		service.setCategory(userId, null)
		service.setMode(userId, PracticeMode.NEWEST)
		val viewedNewest = service.nextWord(userId)

		service.setMode(userId, PracticeMode.REVIEW)
		val reviewWord = service.nextWord(userId)

		assertNotEquals(viewedNewest?.id, reviewWord?.id)
		assertEquals(2, service.statsFor(userId).wordsViewed)
	}

	@Test
	fun `stats are grouped by viewed word category`() {
		val userId = 303L

		service.setCategory(userId, WordCategory.NOUNS)
		service.nextWord(userId)
		service.setCategory(userId, WordCategory.ADJECTIVES)
		service.nextWord(userId)

		val stats = service.statsFor(userId)

		assertEquals(2, stats.wordsViewed)
		assertEquals(1, stats.viewsByCategory[WordCategory.NOUNS])
		assertEquals(1, stats.viewsByCategory[WordCategory.ADJECTIVES])
	}

	@Test
	fun `reset queues restarts current user ordering`() {
		val userId = 404L

		service.setCategory(userId, WordCategory.VERBS)
		service.setMode(userId, PracticeMode.NEWEST)
		val first = service.nextWord(userId)
		service.nextWord(userId)

		service.resetQueues()
		val afterReset = service.nextWord(userId)

		assertEquals(first?.id, afterReset?.id)
		assertTrue(service.stateFor(userId).currentWordId != null)
	}

	private class InMemoryPracticeStatsRepository : PracticeStatsRepository {
		private val counts = mutableMapOf<Long, MutableMap<Long, UserWordStat>>()

		override fun touchUser(telegramId: Long, username: String?, firstName: String?) = Unit

		override fun viewCountsFor(telegramId: Long): Map<Long, UserWordStat> =
			counts[telegramId].orEmpty()

		override fun recordWordView(telegramId: Long, word: WordCard, viewedAt: java.time.Instant) {
			val userCounts = counts.getOrPut(telegramId) { mutableMapOf() }
			val existing = userCounts[word.id]
			userCounts[word.id] = UserWordStat(
				telegramUserId = telegramId,
				wordId = word.id,
				viewCount = (existing?.viewCount ?: 0) + 1,
				lastViewedAt = viewedAt,
			)
		}
	}
}
