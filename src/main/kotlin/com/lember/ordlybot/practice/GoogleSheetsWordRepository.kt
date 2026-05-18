package com.lember.ordlybot.practice

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.sheets.v4.Sheets
import com.google.api.services.sheets.v4.SheetsScopes
import com.google.auth.http.HttpCredentialsAdapter
import com.google.auth.oauth2.GoogleCredentials
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Repository
import java.io.FileInputStream
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@Repository
@ConditionalOnProperty(prefix = "words", name = ["source"], havingValue = "google")
class GoogleSheetsWordRepository(
	private val properties: GoogleSheetsProperties,
) : WordSource {
	private val logger = LoggerFactory.getLogger(javaClass)

	override fun fetchWords(): List<WordCard> {
		require(properties.spreadsheetId.isNotBlank()) { "words.google.spreadsheet-id must be configured" }
		require(properties.credentialsPath.isNotBlank()) { "words.google.credentials-path must be configured" }
		logger.info("Google Sheets sync started: spreadsheetId={}, range={}", properties.spreadsheetId, properties.range)

		val sheets = sheetsClient()
		val spreadsheet = sheets.spreadsheets()
			.get(properties.spreadsheetId)
			.setIncludeGridData(false)
			.execute()

		val syncFrom = properties.syncFrom.takeIf { it.isNotBlank() }?.let(Instant::parse)
		val words = spreadsheet.sheets.orEmpty()
			.flatMap { sheet ->
				val title = sheet.properties.title
				val range = "'${title.replace("'", "''")}'!${properties.range}"
				val rows = sheets.spreadsheets().values()
					.get(properties.spreadsheetId, range)
					.execute()
					.getValues()
					.orEmpty()

				parseSheet(title, rows)
			}
			.filter { word -> syncFrom == null || word.createdAt.isAfter(syncFrom) }
		logger.info("Google Sheets sync parsed {} words after syncFrom={}", words.size, syncFrom ?: "not-set")
		return words
	}

	private fun sheetsClient(): Sheets {
		val credentials = FileInputStream(properties.credentialsPath).use { input ->
			GoogleCredentials.fromStream(input)
				.createScoped(listOf(SheetsScopes.SPREADSHEETS_READONLY))
		}

		return Sheets.Builder(
			GoogleNetHttpTransport.newTrustedTransport(),
			GsonFactory.getDefaultInstance(),
			HttpCredentialsAdapter(credentials),
		)
			.setApplicationName("ordlybot")
			.build()
	}

	internal fun parseSheet(sheetTitle: String, rows: List<List<Any>>): List<WordCard> {
		if (rows.size < 2) {
			logger.info("Sheet '{}' skipped: no data rows", sheetTitle)
			return emptyList()
		}

		var skipped = 0
		val headers = rows.first().map { it.toString().normalizeHeader() }
		val words = rows.drop(1).mapIndexedNotNull { index, row ->
			val cells = headers.mapIndexedNotNull { columnIndex, header ->
				header.takeIf { it.isNotBlank() }?.let { it to row.cell(columnIndex) }
			}.toMap()

			val category = cells.firstValue("category", "type", "wordcategory", "partofspeech", "ordklass", "wordclass")
				?.toWordCategory()
				?: sheetTitle.toWordCategory()
				?: WordCategory.NOUNS

			val swedish = cells.swedishForms(category)
			val translation = cells.firstValue(
				"translation",
				"english",
				"en",
				"russian",
				"meaning",
				"ru",
				"ryska",
				"oversattning",
				"översättning",
				"betyder",
				"definition",
			)
			if (swedish.isEmpty() || translation.isNullOrBlank()) {
				skipped++
				return@mapIndexedNotNull null
			}

			val createdAt = parseCreatedAt(sheetTitle, index, cells)
			WordCard(
				id = 0,
				category = category,
				swedish = swedish,
				translation = translation,
				example = cells.firstValue("example", "sentence", "exempel", "phrase").orEmpty(),
				createdAt = createdAt,
				payload = cells,
			)
		}
		logger.info("Sheet '{}' parsed: words={}, skippedRows={}", sheetTitle, words.size, skipped)
		return words
	}

	private fun Map<String, String>.swedishForms(category: WordCategory): List<String> {
		val direct = firstValue(
			"swedish",
			"svenska",
			"word",
			"ord",
			"forms",
			"form",
			"lemma",
			"term",
			"grundform",
		)
			?.split("\n", ";", ",")
			?.map { it.trim() }
			?.filter { it.isNotBlank() }
			.orEmpty()

		if (direct.isNotEmpty()) {
			return direct
		}

		return when (category) {
			WordCategory.VERBS -> listOfNotNull(
				firstValue("infinitive", "infinitiv"),
				firstValue("present", "presens"),
				firstValue("past", "preteritum", "imperfekt"),
				firstValue("supine", "supinum"),
				firstValue("imperative", "imperativ"),
			)
			WordCategory.NOUNS -> listOfNotNull(
				firstValue("singular", "obestamd", "obestämd", "obestamdform", "obestämdform"),
				firstValue("bestamd", "bestämd", "bestamdform", "bestämdform"),
				firstValue("plural", "pluralobestamd", "pluralobestämd"),
				firstValue("pluralbestamd", "pluralbestämd", "bestamdplural", "bestämdplural"),
			)
			WordCategory.ADJECTIVES -> listOfNotNull(
				firstValue("grundform", "positiv", "utrum", "enform"),
				firstValue("neutrum", "ettform"),
				firstValue("plural", "bestamd", "bestämd"),
				firstValue("komparativ"),
				firstValue("superlativ"),
			)
			WordCategory.ADVERBS -> listOfNotNull(firstValue("adverb", "ord", "word", "grundform"))
			WordCategory.PRONOUNS -> listOfNotNull(firstValue("pronomen", "ord", "word", "grundform"))
			WordCategory.NUMERALS -> listOfNotNull(firstValue("rakneord", "räkneord", "numeral", "ord", "word"))
			WordCategory.CONJUNCTIONS -> listOfNotNull(firstValue("konjunktion", "conjunction", "ord", "word"))
			WordCategory.PREPOSITIONS -> listOfNotNull(firstValue("preposition", "ord", "word"))
			WordCategory.PARTICLES -> listOfNotNull(firstValue("partikel", "particle", "ord", "word"))
		}.filter { it.isNotBlank() }.distinct()
	}

	private fun List<Any>.cell(index: Int): String =
		getOrNull(index)?.toString()?.trim().orEmpty()

	private fun Map<String, String>.firstValue(vararg keys: String): String? =
		keys.firstNotNullOfOrNull { key -> this[key.normalizeHeader()]?.takeIf { it.isNotBlank() } }

	private fun String.toWordCategory(): WordCategory? {
		val normalized = normalizeHeaderValue(this)
		return categoryAliases[normalized]
	}

	private fun parseCreatedAt(sheetTitle: String, rowIndex: Int, cells: Map<String, String>): Instant {
		val raw = cells.firstValue("createdat", "created", "created_at", "addedat", "date")
		val parsed = raw?.toInstant()
		if (parsed != null) {
			return parsed
		}

		val fallback = Instant.EPOCH.plusSeconds(rowIndex.toLong())
		logger.warn(
			"Could not parse CreatedAt for sheet='{}', row={}. raw='{}'. Falling back to {}",
			sheetTitle,
			rowIndex + 2,
			raw,
			fallback,
		)
		return fallback
	}

	private fun String.toInstant(): Instant? {
		val raw = trim()
		return runCatching { Instant.parse(raw) }.getOrNull()
			?: runCatching { OffsetDateTime.parse(raw).toInstant() }.getOrNull()
			?: runCatching { LocalDateTime.parse(raw).atZone(ZoneOffset.UTC).toInstant() }.getOrNull()
			?: runCatching { LocalDate.parse(raw).atStartOfDay(ZoneId.systemDefault()).toInstant() }.getOrNull()
			?: parseLocalDateTime(raw, "yyyy-MM-dd HH:mm:ss")
			?: parseLocalDateTime(raw, "yyyy-MM-dd HH:mm")
			?: parseLocalDateTime(raw, "M/d/yyyy H:mm:ss")
			?: parseLocalDateTime(raw, "M/d/yyyy H:mm")
			?: parseGoogleSerialDate(raw)
	}

	private fun parseLocalDateTime(raw: String, pattern: String): Instant? =
		runCatching {
			LocalDateTime.parse(raw, DateTimeFormatter.ofPattern(pattern))
				.atZone(ZoneId.systemDefault())
				.toInstant()
		}.getOrNull()

	private fun parseGoogleSerialDate(raw: String): Instant? =
		raw.toDoubleOrNull()
			?.takeIf { it > 1_000 }
			?.let { serial ->
				Instant.parse("1899-12-30T00:00:00Z")
					.plusMillis((serial * 86_400_000).toLong())
			}

	private fun String.normalizeHeader(): String =
		normalizeHeaderValue(this)

	private companion object {
		private fun normalizeHeaderValue(value: String): String =
			value
				.lowercase(Locale.getDefault())
				.replace("å", "a")
				.replace("ä", "a")
				.replace("ö", "o")
				.replace(Regex("[^a-z0-9]"), "")

		private val categoryAliases = buildMap {
			fun WordCategory.aliases(vararg aliases: String) {
				aliases.forEach { put(normalizeHeaderValue(it), this@aliases) }
			}

			WordCategory.VERBS.aliases("verbs", "verb", "verber")
			WordCategory.NOUNS.aliases("nouns", "noun", "substantiv", "substantivs")
			WordCategory.ADJECTIVES.aliases("adjectives", "adjective", "adjektiv", "adjektivs")
			WordCategory.ADVERBS.aliases("adverbs", "adverb", "adverbials")
			WordCategory.PRONOUNS.aliases("pronouns", "pronoun", "pronomen")
			WordCategory.NUMERALS.aliases("numerals", "numeral", "rakneord", "talord", "nummer")
			WordCategory.CONJUNCTIONS.aliases("conjunctions", "conjunction", "konjunktion", "konjunktioner")
			WordCategory.PREPOSITIONS.aliases("prepositions", "preposition", "prepositioner")
			WordCategory.PARTICLES.aliases("particles", "particle", "partikel", "partiklar")
		}
	}
}
