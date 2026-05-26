package com.lember.ordlybot.practice

data class WordImportResult(
	val fetched: Int,
	val imported: Int,
	val duplicatesSkipped: Int,
	val invalidSkipped: Int,
	val updated: Int = 0,
)
