package com.lember.ordlybot.practice

import org.springframework.stereotype.Component
import java.text.Normalizer
import java.util.Locale

@Component
class WordCanonicalizer {
	fun canonicalForm(word: WordCard): String =
		when (word.category) {
			WordCategory.VERBS -> word.payload.firstValue("infinitiv", "infinitive") ?: word.swedish.firstOrNull()
			WordCategory.NOUNS -> word.payload.firstValue(
				"ord",
				"word",
				"substantiv",
				"noun",
				"obestamd",
				"obestämd",
				"singular",
			) ?: word.swedish.firstOrNull()
			WordCategory.ADJECTIVES -> word.payload.firstValue("grundform", "positiv", "adjective", "adjektiv") ?: word.swedish.firstOrNull()
			WordCategory.ADVERBS -> word.payload.firstValue("ord", "word", "adverb", "grundform") ?: word.swedish.firstOrNull()
			WordCategory.PREPOSITIONS -> word.payload.firstValue("preposition", "ord", "word") ?: word.swedish.firstOrNull()
			WordCategory.PRONOUNS -> word.payload.firstValue("pronomen", "ord", "word", "grundform") ?: word.swedish.firstOrNull()
			WordCategory.NUMERALS -> word.payload.firstValue("rakneord", "räkneord", "numeral", "ord", "word") ?: word.swedish.firstOrNull()
			WordCategory.CONJUNCTIONS -> word.payload.firstValue("konjunktion", "conjunction", "ord", "word") ?: word.swedish.firstOrNull()
			WordCategory.PARTICLES -> word.payload.firstValue("partikel", "particle", "ord", "word") ?: word.swedish.firstOrNull()
		}
			?.normalizeCanonical()
			.orEmpty()

	private fun Map<String, String>.firstValue(vararg keys: String): String? =
		keys.firstNotNullOfOrNull { key -> this[key.normalizeKey()]?.takeIf { it.isNotBlank() } }

	private fun String.normalizeCanonical(): String =
		Normalizer.normalize(trim().lowercase(Locale.getDefault()), Normalizer.Form.NFC)

	private fun String.normalizeKey(): String =
		lowercase(Locale.getDefault())
			.replace("å", "a")
			.replace("ä", "a")
			.replace("ö", "o")
			.replace(Regex("[^a-z0-9]"), "")
}
