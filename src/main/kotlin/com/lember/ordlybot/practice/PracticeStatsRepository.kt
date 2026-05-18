package com.lember.ordlybot.practice

import java.time.Instant

interface PracticeStatsRepository {
	fun touchUser(telegramId: Long, username: String?, firstName: String?)

	fun viewCountsFor(telegramId: Long): Map<Long, UserWordStat>

	fun recordWordView(telegramId: Long, word: WordCard, viewedAt: Instant = Instant.now())
}
