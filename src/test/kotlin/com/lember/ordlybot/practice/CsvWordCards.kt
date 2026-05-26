package com.lember.ordlybot.practice

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import java.time.Instant

object CsvWordCards {
	private val objectMapper = ObjectMapper()
	private val stringMapType = object : TypeReference<Map<String, String>>() {}

	fun load(resourceName: String = "/words.csv"): List<WordCard> {
		val input = requireNotNull(javaClass.getResourceAsStream(resourceName)) { "Missing test resource: $resourceName" }
		return input.bufferedReader(Charsets.UTF_8).useLines { lines ->
			lines.drop(1)
				.filter { it.isNotBlank() }
				.map(::toWordCard)
				.toList()
		}
	}

	private fun toWordCard(line: String): WordCard {
		val columns = parseCsvLine(line)
		require(columns.size >= 6) { "Expected 6 CSV columns but found ${columns.size}: $line" }

		val payload = objectMapper.readValue(columns[3], stringMapType)
		return WordCard(
			id = columns[0].toLong(),
			category = WordCategory.valueOf(columns[1]),
			swedish = payload["swedish"].orEmpty().split("\n").filter { it.isNotBlank() },
			translation = payload["translation"].orEmpty(),
			example = payload["example"].orEmpty(),
			createdAt = Instant.parse(columns[4]),
			payload = payload,
		)
	}

	private fun parseCsvLine(line: String): List<String> {
		val values = mutableListOf<String>()
		val current = StringBuilder()
		var inQuotes = false
		var index = 0

		while (index < line.length) {
			val char = line[index]
			when {
				char == '"' && inQuotes && line.getOrNull(index + 1) == '"' -> {
					current.append('"')
					index++
				}
				char == '"' -> inQuotes = !inQuotes
				char == ',' && !inQuotes -> {
					values += current.toString()
					current.clear()
				}
				else -> current.append(char)
			}
			index++
		}
		values += current.toString()
		return values
	}
}
