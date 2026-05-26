package com.lember.ordlybot.telegram

import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer
import org.telegram.telegrambots.meta.api.objects.Update

@Component
@Order(100)
class TelegramBotRunner(
	private val properties: TelegramBotProperties,
	private val updateHandler: TelegramUpdateHandler,
) : ApplicationRunner, AutoCloseable {
	private val logger = LoggerFactory.getLogger(javaClass)
	private var pollingApplication: TelegramBotsLongPollingApplication? = null

	override fun run(args: ApplicationArguments) {
		if (properties.isTelegramOff) {
			logger.info("Telegram polling bot is disabled by telegram.bot.is-telegram-off")
			return
		}
		if (properties.token.isBlank()) {
			logger.info("Telegram bot token is not configured; polling bot is disabled")
			return
		}

		val telegramClient = OkHttpTelegramClient(properties.token)
		val consumer = LongPollingSingleThreadUpdateConsumer { update: Update ->
			updateHandler.handle(update, telegramClient)
		}

		pollingApplication = TelegramBotsLongPollingApplication().also {
			it.registerBot(properties.token, consumer)
		}
		logger.info("Telegram polling bot started for @{}", properties.username.ifBlank { "unknown" })
	}

	override fun close() {
		pollingApplication?.close()
	}
}
