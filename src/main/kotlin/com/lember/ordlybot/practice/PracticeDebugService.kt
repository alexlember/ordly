package com.lember.ordlybot.practice

class PracticeDebugService(
	private val practiceService: PracticeService,
) {
	fun state(telegramUserId: Long): PracticeDebugState =
		practiceService.stateFor(telegramUserId).toDebugState()

	fun changeCategory(telegramUserId: Long, category: WordCategory?): PracticeDebugState =
		practiceService.setCategory(telegramUserId, category).toDebugState()

	fun setMode(telegramUserId: Long, mode: PracticeMode): PracticeDebugState =
		practiceService.setMode(telegramUserId, mode).toDebugState()

	fun switchMode(telegramUserId: Long): PracticeDebugState {
		val current = practiceService.stateFor(telegramUserId).mode
		val next = if (current == PracticeMode.NEWEST) PracticeMode.REVIEW else PracticeMode.NEWEST
		return setMode(telegramUserId, next)
	}

	fun next(telegramUserId: Long): PracticeDebugWordResponse {
		val word = practiceService.nextWord(telegramUserId)
		return PracticeDebugWordResponse(
			state = practiceService.stateFor(telegramUserId).toDebugState(),
			word = word?.toDebugWord(),
			stats = practiceService.statsFor(telegramUserId).toDebugStats(),
		)
	}

	fun stats(telegramUserId: Long): PracticeDebugStats =
		practiceService.statsFor(telegramUserId).toDebugStats()

	private fun UserState.toDebugState(): PracticeDebugState =
		PracticeDebugState(
			telegramUserId = telegramUserId,
			mode = mode,
			category = category,
			currentWordId = currentWordId,
		)

	private fun WordCard.toDebugWord(): PracticeDebugWord =
		PracticeDebugWord(
			id = id,
			category = category,
			swedish = swedish,
			translation = translation,
			example = example,
			createdAt = createdAt.toString(),
			payload = payload,
		)

	private fun UserStats.toDebugStats(): PracticeDebugStats =
		PracticeDebugStats(
			wordsViewed = wordsViewed,
			lastPracticeAt = lastPracticeAt?.toString(),
			viewsByCategory = viewsByCategory,
		)
}

data class PracticeDebugState(
	val telegramUserId: Long,
	val mode: PracticeMode,
	val category: WordCategory?,
	val currentWordId: Long?,
)

data class PracticeDebugWordResponse(
	val state: PracticeDebugState,
	val word: PracticeDebugWord?,
	val stats: PracticeDebugStats,
)

data class PracticeDebugWord(
	val id: Long,
	val category: WordCategory,
	val swedish: List<String>,
	val translation: String,
	val example: String,
	val createdAt: String,
	val payload: Map<String, String>,
)

data class PracticeDebugStats(
	val wordsViewed: Int,
	val lastPracticeAt: String?,
	val viewsByCategory: Map<WordCategory, Int>,
)
