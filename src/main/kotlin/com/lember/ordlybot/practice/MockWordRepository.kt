package com.lember.ordlybot.practice

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Repository
import java.time.Instant
import java.time.temporal.ChronoUnit

@Repository
@ConditionalOnProperty(prefix = "words", name = ["source"], havingValue = "mock", matchIfMissing = true)
class MockWordRepository : WordSource {
	private val words = listOf(
		WordCard(
			id = 1,
			category = WordCategory.VERBS,
			swedish = listOf("äta", "äter", "åt", "ätit"),
			translation = "eat",
			example = "Jag äter mat.",
			createdAt = Instant.now().minus(1, ChronoUnit.DAYS),
		),
		WordCard(
			id = 2,
			category = WordCategory.NOUNS,
			swedish = listOf("ett äpple", "äpplet", "äpplen", "äpplena"),
			translation = "apple",
			example = "Hon köper ett äpple.",
			createdAt = Instant.now().minus(2, ChronoUnit.DAYS),
		),
		WordCard(
			id = 3,
			category = WordCategory.ADJECTIVES,
			swedish = listOf("snabb", "snabbt", "snabba"),
			translation = "fast",
			example = "Bussen är snabb.",
			createdAt = Instant.now().minus(3, ChronoUnit.DAYS),
		),
		WordCard(
			id = 4,
			category = WordCategory.ADVERBS,
			swedish = listOf("ofta"),
			translation = "often",
			example = "Vi tränar ofta.",
			createdAt = Instant.now().minus(4, ChronoUnit.DAYS),
		),
		WordCard(
			id = 5,
			category = WordCategory.PRONOUNS,
			swedish = listOf("jag", "mig", "min"),
			translation = "I / me / my",
			example = "Jag heter Anna.",
			createdAt = Instant.now().minus(5, ChronoUnit.DAYS),
		),
		WordCard(
			id = 6,
			category = WordCategory.NUMERALS,
			swedish = listOf("tre"),
			translation = "three",
			example = "Jag har tre böcker.",
			createdAt = Instant.now().minus(6, ChronoUnit.DAYS),
		),
		WordCard(
			id = 7,
			category = WordCategory.CONJUNCTIONS,
			swedish = listOf("och"),
			translation = "and",
			example = "Kaffe och mjölk.",
			createdAt = Instant.now().minus(7, ChronoUnit.DAYS),
		),
		WordCard(
			id = 8,
			category = WordCategory.PREPOSITIONS,
			swedish = listOf("på"),
			translation = "on / at",
			example = "Boken ligger på bordet.",
			createdAt = Instant.now().minus(8, ChronoUnit.DAYS),
		),
		WordCard(
			id = 9,
			category = WordCategory.PARTICLES,
			swedish = listOf("ju"),
			translation = "as you know / indeed",
			example = "Det vet du ju.",
			createdAt = Instant.now().minus(9, ChronoUnit.DAYS),
		),
		WordCard(
			id = 10,
			category = WordCategory.VERBS,
			swedish = listOf("skriva", "skriver", "skrev", "skrivit"),
			translation = "write",
			example = "Han skriver ett brev.",
			createdAt = Instant.now().minus(10, ChronoUnit.HOURS),
		),
	)

	override fun fetchWords(): List<WordCard> = words
}
