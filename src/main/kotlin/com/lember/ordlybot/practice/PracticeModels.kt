package com.lember.ordlybot.practice

import java.time.Instant

enum class PracticeMode(val label: String) {
	NEWEST("Newest"),
	REVIEW("Review"),
}

enum class WordCategory(val label: String, val icon: String) {
	VERBS("Verbs", "🇸🇪"),
	NOUNS("Nouns", "📘"),
	ADJECTIVES("Adjectives", "🎨"),
	ADVERBS("Adverbs", "⏱"),
	PRONOUNS("Pronouns", "👤"),
	NUMERALS("Numerals", "🔢"),
	CONJUNCTIONS("Conjunctions", "🔗"),
	PREPOSITIONS("Prepositions", "📍"),
	PARTICLES("Particles", "✨"),
}

data class WordCard(
	val id: Long,
	val category: WordCategory,
	val swedish: List<String>,
	val translation: String,
	val example: String,
	val createdAt: Instant,
	val payload: Map<String, String> = emptyMap(),
)

data class UserState(
	val telegramUserId: Long,
	val mode: PracticeMode = PracticeMode.NEWEST,
	val category: WordCategory? = null,
	val currentWordId: Long? = null,
)

data class UserStats(
	val wordsViewed: Int,
	val lastPracticeAt: Instant?,
	val viewsByCategory: Map<WordCategory, Int>,
)

data class UserWordStat(
	val telegramUserId: Long,
	val wordId: Long,
	val viewCount: Int,
	val lastViewedAt: Instant?,
)
