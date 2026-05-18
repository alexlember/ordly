package com.lember.ordlybot.practice

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GoogleSheetsWordRepositoryTests {
	private val repository = GoogleSheetsWordRepository(GoogleSheetsProperties())

	@Test
	fun `parses Swedish category sheet names and category specific forms`() {
		val nounRows = listOf(
			listOf("Ord", "Genus", "Bestämd", "Plural", "English", "Exempel", "CreatedAt"),
			listOf("äpple", "ett", "äpplet", "äpplen", "apple", "Jag äter ett äpple.", "2026-05-18T10:30:00Z"),
		)
		val adjectiveRows = listOf(
			listOf("Grundform", "Neutrum", "Plural", "Komparativ", "Superlativ", "English", "CreatedAt"),
			listOf("snabb", "snabbt", "snabba", "snabbare", "snabbast", "fast", "2026-05-19T10:30:00Z"),
		)

		val noun = repository.parseSheet("Substantiv", nounRows).single()
		val adjective = repository.parseSheet("Adjektiv", adjectiveRows).single()

		assertEquals(WordCategory.NOUNS, noun.category)
		assertEquals(listOf("äpple"), noun.swedish)
		assertEquals("apple", noun.translation)
		assertEquals(WordCategory.ADJECTIVES, adjective.category)
		assertEquals(listOf("snabb"), adjective.swedish)
	}

	@Test
	fun `parses remaining simple Swedish category sheet names`() {
		val rows = listOf(
			listOf("Ord", "English", "CreatedAt"),
			listOf("ofta", "often", "2026-05-20T10:30:00Z"),
		)

		assertEquals(WordCategory.ADVERBS, repository.parseSheet("Adverb", rows).single().category)
		assertEquals(WordCategory.PRONOUNS, repository.parseSheet("Pronomen", rows).single().category)
		assertEquals(WordCategory.NUMERALS, repository.parseSheet("Räkneord", rows).single().category)
		assertEquals(WordCategory.CONJUNCTIONS, repository.parseSheet("Konjunktioner", rows).single().category)
		assertEquals(WordCategory.PREPOSITIONS, repository.parseSheet("Prepositioner", rows).single().category)
		assertEquals(WordCategory.PARTICLES, repository.parseSheet("Partiklar", rows).single().category)
	}
}
