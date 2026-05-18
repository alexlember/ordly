package com.lember.ordlybot.practice

import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap

@Service
class PracticeService(
	private val wordRepository: WordRepository,
	private val statsRepository: PracticeStatsRepository,
) {
	private val states = ConcurrentHashMap<Long, UserState>()

	fun stateFor(telegramUserId: Long): UserState =
		states.computeIfAbsent(telegramUserId) { UserState(telegramUserId = telegramUserId) }

	fun touchUser(telegramUserId: Long, username: String?, firstName: String?) {
		statsRepository.touchUser(telegramUserId, username, firstName)
	}

	fun setMode(telegramUserId: Long, mode: PracticeMode): UserState =
		updateState(telegramUserId) { it.copy(mode = mode, currentWordId = null) }

	fun setCategory(telegramUserId: Long, category: WordCategory?): UserState =
		updateState(telegramUserId) { it.copy(category = category, currentWordId = null) }

	fun nextWord(telegramUserId: Long): WordCard? {
		val state = stateFor(telegramUserId)
		val candidates = wordRepository.findAll().filter { state.category == null || it.category == state.category }
		if (candidates.isEmpty()) {
			return null
		}

		val selected = when (state.mode) {
			PracticeMode.NEWEST -> newestWord(candidates, state.currentWordId)
			PracticeMode.REVIEW -> reviewWord(telegramUserId, candidates, state.currentWordId)
		}

		updateState(telegramUserId) { it.copy(currentWordId = selected.id) }
		recordView(telegramUserId, selected)
		return selected
	}

	fun statsFor(telegramUserId: Long): UserStats {
		val stats = statsRepository.viewCountsFor(telegramUserId)
		val byCategory = stats.values
			.mapNotNull { stat -> wordRepository.findById(stat.wordId)?.category?.let { it to stat.viewCount } }
			.groupBy({ it.first }, { it.second })
			.mapValues { (_, values) -> values.sum() }

		return UserStats(
			wordsViewed = stats.values.sumOf { it.viewCount },
			lastPracticeAt = stats.values.mapNotNull { it.lastViewedAt }.maxOrNull(),
			viewsByCategory = byCategory,
		)
	}

	private fun newestWord(candidates: List<WordCard>, currentWordId: Long?): WordCard =
		candidates
			.sortedByDescending { it.createdAt }
			.nextAfter(currentWordId)

	private fun reviewWord(telegramUserId: Long, candidates: List<WordCard>, currentWordId: Long?): WordCard {
		val counts = statsRepository.viewCountsFor(telegramUserId)
		return candidates
			.sortedWith(
				compareBy<WordCard> { counts[it.id]?.viewCount ?: 0 }
					.thenBy { counts[it.id]?.lastViewedAt ?: it.createdAt },
			)
			.nextAfter(currentWordId)
	}

	private fun recordView(telegramUserId: Long, word: WordCard) {
		statsRepository.recordWordView(telegramUserId, word)
	}

	private fun updateState(telegramUserId: Long, transform: (UserState) -> UserState): UserState =
		states.compute(telegramUserId) { _, existing -> transform(existing ?: UserState(telegramUserId)) }!!

	private fun List<WordCard>.nextAfter(currentWordId: Long?): WordCard {
		if (currentWordId == null) {
			return first()
		}
		val currentIndex = indexOfFirst { it.id == currentWordId }
		return if (currentIndex == -1 || currentIndex == lastIndex) first() else this[currentIndex + 1]
	}
}
