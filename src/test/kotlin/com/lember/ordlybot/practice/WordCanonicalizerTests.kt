package com.lember.ordlybot.practice

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant

class WordCanonicalizerTests {
	private val canonicalizer = WordCanonicalizer()

	@Test
	fun `normalizes verb canonical form from infinitiv`() {
		val word = word(
			category = WordCategory.VERBS,
			swedish = listOf("äter"),
			payload = mapOf("infinitiv" to " Äta "),
		)

		assertEquals("äta", canonicalizer.canonicalForm(word))
	}

	@Test
	fun `uses noun ord as canonical form`() {
		val word = word(
			category = WordCategory.NOUNS,
			swedish = listOf("vägen ut"),
			payload = mapOf("ord" to " Vägen Ut "),
		)

		assertEquals("vägen ut", canonicalizer.canonicalForm(word))
	}

	@Test
	fun `uses normalized Swedish header aliases`() {
		val word = word(
			category = WordCategory.NUMERALS,
			swedish = listOf("tre"),
			payload = mapOf("rakneord" to " Tre "),
		)

		assertEquals("tre", canonicalizer.canonicalForm(word))
	}

	@Test
	fun `falls back to first Swedish form`() {
		val word = word(
			category = WordCategory.PARTICLES,
			swedish = listOf("ju"),
			payload = emptyMap(),
		)

		assertEquals("ju", canonicalizer.canonicalForm(word))
	}

	private fun word(
		category: WordCategory,
		swedish: List<String>,
		payload: Map<String, String>,
	): WordCard =
		WordCard(
			id = 1,
			category = category,
			swedish = swedish,
			translation = "test",
			example = "test",
			createdAt = Instant.parse("2026-05-18T10:30:00Z"),
			payload = payload,
		)
}
