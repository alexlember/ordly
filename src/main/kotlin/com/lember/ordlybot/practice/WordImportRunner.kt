package com.lember.ordlybot.practice

import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component

@Component
@Order(0)
class WordImportRunner(
	private val wordSyncService: WordSyncService,
) : ApplicationRunner {
	override fun run(args: ApplicationArguments) {
		wordSyncService.syncNow()
	}
}
