package com.lember.ordlybot.practice

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import jakarta.annotation.PostConstruct
import org.slf4j.LoggerFactory
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.sql.ResultSet
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap

@Repository
class JdbcRuntimeStore(
	private val jdbcTemplate: JdbcTemplate,
	private val canonicalizer: WordCanonicalizer,
) : WordRepository, PracticeStatsRepository {
	private val logger = LoggerFactory.getLogger(javaClass)
	private val objectMapper = ObjectMapper()
	private val wordsById = ConcurrentHashMap<Long, WordCard>()
	private val statsByUser = ConcurrentHashMap<Long, MutableMap<Long, UserWordStat>>()

	@PostConstruct
	fun initialize() {
		createSchema()
		reloadRuntimeState()
	}

	@Transactional
	fun importWords(words: List<WordCard>): WordImportResult {
		var imported = 0
		var updated = 0
		var duplicatesSkipped = 0
		var invalidSkipped = 0
		words.sortedBy { it.createdAt }.forEach { word ->
			val canonicalForm = canonicalizer.canonicalForm(word)
			if (canonicalForm.isBlank()) {
				invalidSkipped++
				return@forEach
			}
			val payloadJson = objectMapper.writeValueAsString(word.toPayload())
			val createdAt = word.createdAt.toString()
			val importedAt = Instant.now().toString()

			val inserted = jdbcTemplate.update(
				"""
					INSERT OR IGNORE INTO words (
					    type, canonical_form, payload_json, created_at, imported_at
					) VALUES (?, ?, ?, ?, ?)
				""".trimIndent(),
				word.category.name,
				canonicalForm,
				payloadJson,
				createdAt,
				importedAt,
			)
			if (inserted == 1) {
				imported++
			} else {
				val existing = jdbcTemplate.query(
					"SELECT payload_json, created_at FROM words WHERE type = ? AND canonical_form = ?",
					{ rs, _ -> rs.getString("payload_json") to rs.getString("created_at") },
					word.category.name,
					canonicalForm,
				).firstOrNull()
				if (existing != null && (existing.first != payloadJson || existing.second != createdAt)) {
					jdbcTemplate.update(
						"""
							UPDATE words
							SET payload_json = ?, created_at = ?, imported_at = ?
							WHERE type = ? AND canonical_form = ?
						""".trimIndent(),
						payloadJson,
						createdAt,
						importedAt,
						word.category.name,
						canonicalForm,
					)
					updated++
				} else {
					duplicatesSkipped++
				}
			}
		}
		reloadRuntimeState()
		return WordImportResult(
			fetched = words.size,
			imported = imported,
			updated = updated,
			duplicatesSkipped = duplicatesSkipped,
			invalidSkipped = invalidSkipped,
		)
	}

	override fun findAll(): List<WordCard> =
		wordsById.values.sortedBy { it.id }

	override fun findById(id: Long): WordCard? =
		wordsById[id]

	override fun touchUser(telegramId: Long, username: String?, firstName: String?) {
		val now = Instant.now()
		val existing = jdbcTemplate.query(
			"SELECT last_seen_at, streak_count FROM users WHERE telegram_id = ?",
			{ rs, _ -> rs.getString("last_seen_at") to rs.getInt("streak_count") },
			telegramId,
		).firstOrNull()

		if (existing == null) {
			jdbcTemplate.update(
				"""
					INSERT INTO users (
					    telegram_id, username, first_name, registered_at, last_seen_at, streak_count
					) VALUES (?, ?, ?, ?, ?, ?)
				""".trimIndent(),
				telegramId,
				username,
				firstName,
				now.toString(),
				now.toString(),
				1,
			)
			return
		}

		val nextStreak = nextStreak(existing.first, existing.second, now)
		jdbcTemplate.update(
			"""
				UPDATE users
				SET username = ?, first_name = ?, last_seen_at = ?, streak_count = ?
				WHERE telegram_id = ?
			""".trimIndent(),
			username,
			firstName,
			now.toString(),
			nextStreak,
			telegramId,
		)
	}

	override fun viewCountsFor(telegramId: Long): Map<Long, UserWordStat> =
		statsByUser[telegramId].orEmpty()

	override fun recordWordView(telegramId: Long, word: WordCard, viewedAt: Instant) {
		jdbcTemplate.update(
			"""
				INSERT INTO user_word_stats (
				    telegram_id, word_id, view_count, last_viewed_at
				) VALUES (?, ?, 1, ?)
				ON CONFLICT(telegram_id, word_id) DO UPDATE SET
				    view_count = view_count + 1,
				    last_viewed_at = excluded.last_viewed_at
			""".trimIndent(),
			telegramId,
			word.id,
			viewedAt.toString(),
		)
		jdbcTemplate.update(
			"""
				UPDATE users
				SET total_words_viewed = total_words_viewed + 1,
				    last_seen_at = ?
				WHERE telegram_id = ?
			""".trimIndent(),
			viewedAt.toString(),
			telegramId,
		)
		reloadUserStats(telegramId)
	}

	private fun createSchema() {
		jdbcTemplate.execute(
			"""
				CREATE TABLE IF NOT EXISTS app_config (
				    config_key TEXT PRIMARY KEY,
				    config_value TEXT NOT NULL,
				    updated_at TEXT NOT NULL
				)
			""".trimIndent(),
		)
		jdbcTemplate.execute(
			"""
				CREATE TABLE IF NOT EXISTS words (
				    id INTEGER PRIMARY KEY AUTOINCREMENT,
				    type TEXT NOT NULL,
				    canonical_form TEXT NOT NULL,
				    payload_json TEXT NOT NULL,
				    created_at TEXT NOT NULL,
				    imported_at TEXT NOT NULL,
				    UNIQUE(type, canonical_form)
				)
			""".trimIndent(),
		)
		jdbcTemplate.execute(
			"""
				CREATE TABLE IF NOT EXISTS users (
				    telegram_id INTEGER PRIMARY KEY,
				    username TEXT,
				    first_name TEXT,
				    registered_at TEXT NOT NULL,
				    last_seen_at TEXT NOT NULL,
				    total_words_viewed INTEGER NOT NULL DEFAULT 0,
				    streak_count INTEGER NOT NULL DEFAULT 0
				)
			""".trimIndent(),
		)
		jdbcTemplate.execute(
			"""
				CREATE TABLE IF NOT EXISTS user_word_stats (
				    telegram_id INTEGER NOT NULL,
				    word_id INTEGER NOT NULL,
				    view_count INTEGER NOT NULL DEFAULT 0,
				    last_viewed_at TEXT,
				    PRIMARY KEY (telegram_id, word_id)
				)
			""".trimIndent(),
		)
	}

	private fun reloadRuntimeState() {
		wordsById.clear()
		jdbcTemplate.query("SELECT * FROM words ORDER BY id") { rs ->
			val word = rs.toWordCard()
			wordsById[word.id] = word
		}

		statsByUser.clear()
		jdbcTemplate.query("SELECT * FROM user_word_stats") { rs ->
			val stat = rs.toUserWordStat()
			statsByUser.computeIfAbsent(stat.telegramUserId) { ConcurrentHashMap() }[stat.wordId] = stat
		}
		logger.info("RAM cache initialized: words={}, usersWithStats={}", wordsById.size, statsByUser.size)
	}

	private fun reloadUserStats(telegramId: Long) {
		val stats = ConcurrentHashMap<Long, UserWordStat>()
		jdbcTemplate.query(
			"SELECT * FROM user_word_stats WHERE telegram_id = ?",
			{ rs ->
				val stat = rs.toUserWordStat()
				stats[stat.wordId] = stat
			},
			telegramId,
		)
		statsByUser[telegramId] = stats
	}

	private fun ResultSet.toWordCard(): WordCard {
		val payload = objectMapper.readValue(getString("payload_json"), stringMapType)
		val category = WordCategory.valueOf(getString("type"))
		return WordCard(
			id = getLong("id"),
			category = category,
			swedish = payload["swedish"].orEmpty().split("\n").filter { it.isNotBlank() },
			translation = payload["translation"].orEmpty(),
			example = payload["example"].orEmpty(),
			createdAt = Instant.parse(getString("created_at")),
			payload = payload,
		)
	}

	private fun ResultSet.toUserWordStat(): UserWordStat =
		UserWordStat(
			telegramUserId = getLong("telegram_id"),
			wordId = getLong("word_id"),
			viewCount = getInt("view_count"),
			lastViewedAt = getString("last_viewed_at")?.let(Instant::parse),
		)

	private fun WordCard.toPayload(): Map<String, String> =
		payload + mapOf(
			"category" to category.name,
			"swedish" to swedish.joinToString("\n"),
			"translation" to translation,
			"example" to example,
			"created_at" to createdAt.toString(),
		)

	private fun nextStreak(lastSeenAt: String, currentStreak: Int, now: Instant): Int {
		val zone = ZoneId.systemDefault()
		val lastSeenDate = runCatching { Instant.parse(lastSeenAt).atZone(zone).toLocalDate() }
			.getOrDefault(LocalDate.MIN)
		val today = now.atZone(zone).toLocalDate()
		return when {
			lastSeenDate == today -> currentStreak
			lastSeenDate.plusDays(1) == today -> currentStreak + 1
			else -> 1
		}
	}

	private companion object {
		val stringMapType = object : TypeReference<Map<String, String>>() {}
	}
}
