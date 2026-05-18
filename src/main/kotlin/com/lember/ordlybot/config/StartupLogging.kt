package com.lember.ordlybot.config

import com.lember.ordlybot.practice.RuntimeProperties
import org.slf4j.LoggerFactory
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.ApplicationListener
import org.springframework.core.env.Environment
import org.springframework.stereotype.Component

@Component
class StartupLogging(
	private val environment: Environment,
	private val runtimeProperties: RuntimeProperties,
) : ApplicationListener<ApplicationReadyEvent> {
	private val logger = LoggerFactory.getLogger(javaClass)

	override fun onApplicationEvent(event: ApplicationReadyEvent) {
		logger.info(
			"OrdlyBot started: profiles={}, spreadsheetSyncEnabled={}, spreadsheetSyncCron={}",
			environment.activeProfiles.joinToString(",").ifBlank { "default" },
			runtimeProperties.scheduler.spreadsheetSyncEnabled,
			runtimeProperties.scheduler.spreadsheetSyncCron,
		)
	}
}
