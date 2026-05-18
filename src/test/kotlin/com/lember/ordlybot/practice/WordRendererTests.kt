package com.lember.ordlybot.practice

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant

class WordRendererTests {
	private val renderer = CategoryWordRenderer()

	@Test
	fun `renders verb forms with labels including imperative`() {
		val rendered = renderer.render(
			word(
				category = WordCategory.VERBS,
				swedish = listOf("pruta", "prutar", "prutade", "prutat"),
				payload = mapOf(
					"infinitiv" to "pruta",
					"presens" to "prutar",
					"preteritum" to "prutade",
					"supinum" to "prutat",
					"imperativ" to "pruta",
				),
			),
		)

		assertTrue(rendered.contains("Infinitive: pruta"))
		assertTrue(rendered.contains("Present: prutar"))
		assertTrue(rendered.contains("Past: prutade"))
		assertTrue(rendered.contains("Supine: prutat"))
		assertTrue(rendered.contains("Imperative: pruta"))
	}

	@Test
	fun `renders noun singular and plural definite and indefinite forms`() {
		val rendered = renderer.render(
			word(
				category = WordCategory.NOUNS,
				swedish = listOf("vägen ut"),
				translation = "way out",
				payload = mapOf(
					"ord" to "vägen ut",
					"genus" to "en",
					"obestamdsingular" to "en väg ut",
					"bestamdsingular" to "vägen ut",
					"obestamdplural" to "vägar ut",
					"bestamdplural" to "vägarna ut",
				),
			),
		)

		assertTrue(rendered.contains("Genus: en"))
		assertTrue(rendered.contains("Singular indefinite: en väg ut"))
		assertTrue(rendered.contains("Singular definite: vägen ut"))
		assertTrue(rendered.contains("Plural indefinite: vägar ut"))
		assertTrue(rendered.contains("Plural definite: vägarna ut"))
	}

	@Test
	fun `renders adjective neutrum plural comparative and superlative forms`() {
		val rendered = renderer.render(
			word(
				category = WordCategory.ADJECTIVES,
				swedish = listOf("vispad"),
				translation = "whipped",
				payload = mapOf(
					"grundform" to "vispad",
					"neutrumt" to "vispat",
					"pluralbestamdform" to "vispade",
					"komparativ" to "mer vispad",
					"superlativ" to "mest vispad",
				),
			),
		)

		assertTrue(rendered.contains("Neutrum: vispat"))
		assertTrue(rendered.contains("Plural/definite: vispade"))
		assertTrue(rendered.contains("Comparative: mer vispad"))
		assertTrue(rendered.contains("Superlative: mest vispad"))
	}

	@Test
	fun `renders adverb details when present`() {
		val rendered = renderer.render(
			word(
				category = WordCategory.ADVERBS,
				swedish = listOf("ofta"),
				translation = "often",
				payload = mapOf(
					"ord" to "ofta",
					"komparativ" to "oftare",
					"superlativ" to "oftast",
					"typ" to "time",
				),
			),
		)

		assertTrue(rendered.contains("Base form: ofta"))
		assertTrue(rendered.contains("Comparative: oftare"))
		assertTrue(rendered.contains("Superlative: oftast"))
		assertTrue(rendered.contains("Type: time"))
	}

	@Test
	fun `uses compact English translation and example block`() {
		val rendered = renderer.render(
			word(
				category = WordCategory.PREPOSITIONS,
				swedish = listOf("på"),
				translation = "on",
				example = "Boken ligger på bordet.",
			),
		)

		assertEquals(
			"""
				🇸🇪 Preposition

				på

				🇬🇧 on

				💬 Boken ligger på bordet.
			""".trimIndent(),
			rendered,
		)
	}

	private fun word(
		category: WordCategory,
		swedish: List<String>,
		translation: String = "bargain",
		example: String = "Hon prutade på marknaden.",
		payload: Map<String, String> = emptyMap(),
	): WordCard =
		WordCard(
			id = 1,
			category = category,
			swedish = swedish,
			translation = translation,
			example = example,
			createdAt = Instant.parse("2026-05-18T10:30:00Z"),
			payload = payload,
		)
}
