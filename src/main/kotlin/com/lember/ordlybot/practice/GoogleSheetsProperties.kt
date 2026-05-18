package com.lember.ordlybot.practice

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "words.google")
data class GoogleSheetsProperties(
	val spreadsheetId: String = "",
	val credentialsPath: String = "",
	val range: String = "A:Z",
	val syncFrom: String = "",
)
