package com.lember.ordlybot.practice

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class WordSyncService(
	private val wordSource: WordSource,
	private val runtimeStore: JdbcRuntimeStore,
	private val practiceService: PracticeService,
) {
	private val logger = LoggerFactory.getLogger(javaClass)

	fun syncNow(): WordImportResult {
		logger.info("Spreadsheet word sync started")
		val sourceWords = wordSource.fetchWords()
		val result = runtimeStore.importWords(sourceWords)
		logger.info(
			"Spreadsheet word sync finished: fetched={}, imported={}, updated={}, duplicatesSkipped={}, invalidSkipped={}",
			result.fetched,
			result.imported,
			result.updated,
			result.duplicatesSkipped,
			result.invalidSkipped,
		)
		if (result.imported > 0 || result.updated > 0) {
			practiceService.resetQueues()
		}
		return result
	}
}
