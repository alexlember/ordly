package com.lember.ordlybot.practice

import jakarta.annotation.PostConstruct
import org.slf4j.LoggerFactory
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler
import org.springframework.scheduling.support.CronTrigger
import org.springframework.stereotype.Service
import java.util.concurrent.ScheduledFuture

@Service
class DynamicSchedulerService(
	private val runtimeProperties: RuntimeProperties,
	private val taskScheduler: ThreadPoolTaskScheduler,
	private val wordSyncService: WordSyncService,
) {
	private val logger = LoggerFactory.getLogger(javaClass)
	private var active: ScheduledJob? = null

	@PostConstruct
	fun start() {
		configureSpreadsheetSync()
	}

	private fun configureSpreadsheetSync() {
		val scheduler = runtimeProperties.scheduler
		if (!scheduler.spreadsheetSyncEnabled) {
			logger.info("Spreadsheet sync scheduler disabled")
			return
		}

		val future = taskScheduler.schedule(
			{ runSpreadsheetSync() },
			CronTrigger(scheduler.spreadsheetSyncCron),
		) ?: run {
			logger.error("Spreadsheet sync scheduler could not be created: cron={}", scheduler.spreadsheetSyncCron)
			return
		}
		active = ScheduledJob(scheduler.spreadsheetSyncCron, future)
		logger.info("Spreadsheet sync scheduler active: cron={}", scheduler.spreadsheetSyncCron)
	}

	private fun runSpreadsheetSync() {
		try {
			wordSyncService.syncNow()
		} catch (ex: Exception) {
			logger.error("Scheduled spreadsheet sync failed", ex)
		}
	}

	private data class ScheduledJob(
		val cronExpression: String,
		val future: ScheduledFuture<*>,
	)
}
