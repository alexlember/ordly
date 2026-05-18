package com.lember.ordlybot.practice

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "words")
data class RuntimeProperties(
	val scheduler: SchedulerProperties = SchedulerProperties(),
)

data class SchedulerProperties(
	val spreadsheetSyncEnabled: Boolean = false,
	val spreadsheetSyncCron: String = "0 0 8,20 * * *",
)
