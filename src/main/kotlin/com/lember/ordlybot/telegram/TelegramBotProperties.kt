package com.lember.ordlybot.telegram

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "telegram.bot")
data class TelegramBotProperties(
	val token: String = "",
	val username: String = "",
	val isTelegramOff: Boolean = false,
)
