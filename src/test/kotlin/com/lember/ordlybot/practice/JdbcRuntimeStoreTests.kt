package com.lember.ordlybot.practice

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.datasource.SingleConnectionDataSource
import java.time.Instant

class JdbcRuntimeStoreTests {
	private lateinit var store: JdbcRuntimeStore

	@BeforeEach
	fun setUp() {
		val dataSource = SingleConnectionDataSource("jdbc:sqlite::memory:", true)
		dataSource.setDriverClassName("org.sqlite.JDBC")
		store = JdbcRuntimeStore(
			jdbcTemplate = JdbcTemplate(dataSource),
			canonicalizer = WordCanonicalizer(),
		)
		store.initialize()
	}

	@Test
	fun `imports words into RAM and updates changed duplicates by category and canonical form`() {
		val first = word(
			category = WordCategory.VERBS,
			swedish = listOf("äta", "äter", "åt", "ätit"),
			payload = mapOf("infinitiv" to "Äta"),
		)
		val duplicate = first.copy(
			swedish = listOf(" äta ", "äter"),
			payload = mapOf("infinitiv" to " äta "),
		)

		val result = store.importWords(listOf(first, duplicate))

		assertEquals(2, result.fetched)
		assertEquals(1, result.imported)
		assertEquals(1, result.updated)
		assertEquals(0, result.duplicatesSkipped)
		assertEquals(1, store.findAll().size)
		assertNotNull(store.findAll().single().id)
	}

	@Test
	fun `records and reloads user word view stats`() {
		store.importWords(
			listOf(
				word(
					category = WordCategory.NOUNS,
					swedish = listOf("äpple"),
					payload = mapOf("ord" to "äpple"),
				),
			),
		)
		val importedWord = store.findAll().single()

		store.touchUser(telegramId = 42, username = "tester", firstName = "Test")
		store.recordWordView(telegramId = 42, word = importedWord, viewedAt = Instant.parse("2026-05-18T10:30:00Z"))
		store.recordWordView(telegramId = 42, word = importedWord, viewedAt = Instant.parse("2026-05-18T10:31:00Z"))

		val stat = store.viewCountsFor(42).getValue(importedWord.id)

		assertEquals(2, stat.viewCount)
		assertEquals(Instant.parse("2026-05-18T10:31:00Z"), stat.lastViewedAt)
	}

	private fun word(
		category: WordCategory,
		swedish: List<String>,
		payload: Map<String, String>,
	): WordCard =
		WordCard(
			id = 0,
			category = category,
			swedish = swedish,
			translation = "test",
			example = "test",
			createdAt = Instant.parse("2026-05-18T10:30:00Z"),
			payload = payload,
		)
}
