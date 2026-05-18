package com.lember.ordlybot.practice

import org.springframework.stereotype.Component

interface WordRenderer {
	fun render(word: WordCard): String
}

@Component
class CategoryWordRenderer : WordRenderer {
	override fun render(word: WordCard): String =
		when (word.category) {
			WordCategory.VERBS -> renderVerb(word)
			WordCategory.NOUNS -> renderNoun(word)
			WordCategory.ADJECTIVES -> renderAdjective(word)
			WordCategory.ADVERBS -> renderAdverb(word)
			WordCategory.PRONOUNS -> renderSimple("Pronoun", word)
			WordCategory.NUMERALS -> renderSimple("Numeral", word)
			WordCategory.CONJUNCTIONS -> renderSimple("Conjunction", word)
			WordCategory.PREPOSITIONS -> renderSimple("Preposition", word)
			WordCategory.PARTICLES -> renderSimple("Particle", word)
		}

	private fun renderVerb(word: WordCard): String =
		buildCard(
			title = "🇸🇪 Verb",
			lines = listOfNotNull(
				(word.value("infinitiv", "infinitive") ?: word.swedish.getOrNull(0))?.let { "Infinitive: $it" },
				(word.value("presens", "present") ?: word.swedish.getOrNull(1))?.let { "Present: $it" },
				(word.value("preteritum", "past", "imperfekt") ?: word.swedish.getOrNull(2))?.let { "Past: $it" },
				(word.value("supinum", "supine") ?: word.swedish.getOrNull(3))?.let { "Supine: $it" },
				word.value("imperativ", "imperative")?.let { "Imperative: $it" },
				word.value("frasverb", "phrasalverb")?.let { "Phrasal verb: $it" },
			),
			word = word,
		)

	private fun renderNoun(word: WordCard): String =
		buildCard(
			title = "🇸🇪 Noun",
			lines = listOfNotNull(
				word.value("genus", "gender")?.let { "Genus: $it" },
				word.value("ord", "word", "substantiv", "noun") ?: word.swedish.getOrNull(0),
				word.value(
					"obestamdsingular",
					"obestämd singular",
					"obestamd",
					"obestämd",
					"indefinitesingular",
					"singular",
				)?.let { "Singular indefinite: $it" },
				word.value(
					"bestamdsingular",
					"bestämd singular",
					"bestamd",
					"bestämd",
					"definitesingular",
					"definite",
				)?.let { "Singular definite: $it" },
				word.value(
					"obestamdplural",
					"obestämd plural",
					"indefiniteplural",
					"plural",
				)?.let { "Plural indefinite: $it" },
				word.value(
					"bestamdplural",
					"bestämd plural",
					"pluralbestamd",
					"pluralbestämd",
					"definiteplural",
				)?.let { "Plural definite: $it" },
			),
			word = word,
		)

	private fun renderAdjective(word: WordCard): String =
		buildCard(
			title = "🇸🇪 Adjective",
			lines = listOfNotNull(
				word.value("grundform", "positiv") ?: word.swedish.getOrNull(0),
				word.value("neutrum", "neutrumt", "ettform")?.let { "Neutrum: $it" },
				word.value(
					"plural",
					"bestamd",
					"bestämd",
					"pluralbestamdform",
					"pluralbestämdform",
					"bestamdplural",
					"bestämd plural",
				)?.let { "Plural/definite: $it" },
				word.value("komparativ", "comparative")?.let { "Comparative: $it" },
				word.value("superlativ", "superlative")?.let { "Superlative: $it" },
			),
			word = word,
		)

	private fun renderAdverb(word: WordCard): String =
		buildCard(
			title = "🇸🇪 Adverb",
			lines = listOfNotNull(
				(word.value("ord", "word", "adverb", "grundform", "positiv") ?: word.swedish.getOrNull(0))
					?.let { "Base form: $it" },
				word.value("komparativ", "comparative")?.let { "Comparative: $it" },
				word.value("superlativ", "superlative")?.let { "Superlative: $it" },
				word.value("typ", "type", "sort", "kategori")?.let { "Type: $it" },
				word.value("fras", "phrase", "uttryck")?.let { "Phrase: $it" },
				word.value("kommentar", "comment", "note", "notes", "usage", "anvandning", "användning")
					?.let { "Note: $it" },
			),
			word = word,
		)

	private fun renderSimple(label: String, word: WordCard): String =
		buildCard(
			title = "🇸🇪 $label",
			lines = word.swedish.ifEmpty { listOfNotNull(word.value("ord", "word", "grundform")) },
			word = word,
		)

	private fun buildCard(title: String, lines: List<String>, word: WordCard): String =
		buildString {
			appendLine(title)
			appendLine()
			appendLine(lines.filter { it.isNotBlank() }.distinct().joinToString("\n"))
			appendLine()
			appendLine("🇬🇧 ${word.translation}")
			if (word.example.isNotBlank()) {
				appendLine()
				appendLine("💬 ${word.example}")
			}
		}.trim()

	private fun WordCard.value(vararg keys: String): String? =
		keys.firstNotNullOfOrNull { key -> payload[key.normalizeKey()]?.takeIf { it.isNotBlank() } }

	private fun String.normalizeKey(): String =
		lowercase()
			.replace("å", "a")
			.replace("ä", "a")
			.replace("ö", "o")
			.replace(Regex("[^a-z0-9]"), "")
}
