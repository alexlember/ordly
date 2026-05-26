package com.lember.ordlybot.practice

import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap

@Service
class PracticeService(
	private val wordRepository: WordRepository,
	private val statsRepository: PracticeStatsRepository,
) {
	private val states = ConcurrentHashMap<Long, UserState>()
	private val queues = ConcurrentHashMap<Long, PracticeQueue>()

	fun stateFor(telegramUserId: Long): UserState =
		states.computeIfAbsent(telegramUserId) { UserState(telegramUserId = telegramUserId) }

	fun touchUser(telegramUserId: Long, username: String?, firstName: String?) {
		statsRepository.touchUser(telegramUserId, username, firstName)
	}

	fun resetQueues() {
		queues.clear()
		states.replaceAll { _, state -> state.copy(currentWordId = null) }
	}

	fun setMode(telegramUserId: Long, mode: PracticeMode): UserState {
		queues.remove(telegramUserId)
		return updateState(telegramUserId) { it.copy(mode = mode, currentWordId = null) }
	}

	fun setCategory(telegramUserId: Long, category: WordCategory?): UserState {
		queues.remove(telegramUserId)
		return updateState(telegramUserId) { it.copy(category = category, currentWordId = null) }
	}

	fun nextWord(telegramUserId: Long): WordCard? {
		val state = stateFor(telegramUserId)
		val queue = queueFor(telegramUserId, state)
		val selected = queue.next() ?: return null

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

	private fun queueFor(telegramUserId: Long, state: UserState): PracticeQueue =
		queues.compute(telegramUserId) { _, existing ->
			existing?.takeIf { it.matches(state) } ?: buildQueue(telegramUserId, state)
		}!!

	private fun buildQueue(telegramUserId: Long, state: UserState): PracticeQueue {
		val candidates = wordRepository.findAll()
			.filter { state.category == null || it.category == state.category }
		val sorted = when (state.mode) {
			PracticeMode.NEWEST -> candidates.sortedByDescending { it.createdAt }
			PracticeMode.REVIEW -> {
				val counts = statsRepository.viewCountsFor(telegramUserId)
				candidates.sortedWith(
					compareBy<WordCard> { counts[it.id]?.viewCount ?: 0 }
						.thenBy { counts[it.id]?.lastViewedAt ?: it.createdAt },
				)
			}
		}
		return PracticeQueue(
			mode = state.mode,
			category = state.category,
			words = sorted,
		)
	}

	private fun recordView(telegramUserId: Long, word: WordCard) {
		statsRepository.recordWordView(telegramUserId, word)
	}

	private fun updateState(telegramUserId: Long, transform: (UserState) -> UserState): UserState =
		states.compute(telegramUserId) { _, existing -> transform(existing ?: UserState(telegramUserId)) }!!

	private class PracticeQueue(
		private val mode: PracticeMode,
		private val category: WordCategory?,
		private val words: List<WordCard>,
	) {
		private var nextIndex = 0

		fun matches(state: UserState): Boolean =
			mode == state.mode && category == state.category

		fun next(): WordCard? {
			if (words.isEmpty()) {
				return null
			}
			val selected = words[nextIndex]
			nextIndex = (nextIndex + 1) % words.size
			return selected
		}
	}
}
