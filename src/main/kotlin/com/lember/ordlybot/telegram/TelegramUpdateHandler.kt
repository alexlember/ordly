package com.lember.ordlybot.telegram

import com.lember.ordlybot.practice.PracticeMode
import com.lember.ordlybot.practice.PracticeService
import com.lember.ordlybot.practice.WordCategory
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery
import org.telegram.telegrambots.meta.api.methods.send.SendMessage
import org.telegram.telegrambots.meta.api.objects.Update
import org.telegram.telegrambots.meta.api.objects.message.Message
import org.telegram.telegrambots.meta.generics.TelegramClient

@Component
class TelegramUpdateHandler(
	private val practiceService: PracticeService,
	private val messageFactory: TelegramMessageFactory,
) {
	private val logger = LoggerFactory.getLogger(javaClass)

	fun handle(update: Update, telegramClient: TelegramClient) {
		when {
			update.hasMessage() && update.message.hasText() -> handleMessage(update.message, telegramClient)
			update.hasCallbackQuery() -> handleCallback(update, telegramClient)
		}
	}

	private fun handleMessage(message: Message, telegramClient: TelegramClient) {
		val chatId = message.chatId
		val userId = message.from?.id ?: chatId
		practiceService.touchUser(userId, message.from?.userName, message.from?.firstName)
		val command = message.text.substringBefore(" ").substringBefore("@").lowercase()
		logger.info("Telegram command received: userId={}, command={}", userId, command)

		val response = when (command) {
			"/start" -> messageFactory.mainMenu(chatId)
			"/practice" -> messageFactory.categoryMenu(chatId)
			"/stats" -> messageFactory.stats(chatId, practiceService.statsFor(userId))
			"/newest" -> startWithMode(chatId, userId, PracticeMode.NEWEST)
			"/review" -> startWithMode(chatId, userId, PracticeMode.REVIEW)
			"/category" -> messageFactory.categoryMenu(chatId)
			"/next" -> nextWord(chatId, userId)
			else -> messageFactory.unknownCommand(chatId)
		}

		execute(telegramClient, response)
	}

	private fun handleCallback(update: Update, telegramClient: TelegramClient) {
		val callback = update.callbackQuery
		val userId = callback.from.id
		practiceService.touchUser(userId, callback.from.userName, callback.from.firstName)
		val chatId = callback.message?.chatId ?: userId
		val data = callback.data.orEmpty()
		logger.info("Telegram callback received: userId={}, data={}", userId, data)

		execute(
			telegramClient,
			AnswerCallbackQuery.builder()
				.callbackQueryId(callback.id)
				.build(),
		)

		val response = when {
			data == BotCallback.MAIN_MENU -> messageFactory.mainMenu(chatId)
			data == BotCallback.START_PRACTICE -> messageFactory.categoryMenu(chatId)
			data == BotCallback.STATS -> messageFactory.stats(chatId, practiceService.statsFor(userId))
			data == BotCallback.NEXT -> nextWord(chatId, userId)
			data == BotCallback.SWITCH_MODE -> switchMode(chatId, userId)
			data == BotCallback.CHANGE_CATEGORY -> messageFactory.categoryMenu(chatId)
			data == BotCallback.CATEGORY_ALL -> {
				practiceService.setCategory(userId, null)
				messageFactory.modeMenu(chatId)
			}
			data.startsWith("category:") -> {
				val category = data.removePrefix("category:").toWordCategory()
				if (category == null) messageFactory.categoryMenu(chatId) else {
					practiceService.setCategory(userId, category)
					messageFactory.modeMenu(chatId)
				}
			}
			data.startsWith("mode:") -> {
				val mode = data.removePrefix("mode:").toPracticeMode()
				if (mode == null) messageFactory.modeMenu(chatId) else startWithMode(chatId, userId, mode)
			}
			else -> messageFactory.mainMenu(chatId)
		}

		execute(telegramClient, response)
	}

	private fun startWithMode(chatId: Long, userId: Long, mode: PracticeMode): SendMessage {
		practiceService.setMode(userId, mode)
		logger.info("Practice mode changed: userId={}, mode={}", userId, mode)
		return nextWord(chatId, userId)
	}

	private fun switchMode(chatId: Long, userId: Long): SendMessage {
		val currentMode = practiceService.stateFor(userId).mode
		val nextMode = if (currentMode == PracticeMode.NEWEST) PracticeMode.REVIEW else PracticeMode.NEWEST
		return startWithMode(chatId, userId, nextMode)
	}

	private fun nextWord(chatId: Long, userId: Long): SendMessage {
		val word = practiceService.nextWord(userId) ?: return messageFactory.emptyCategory(chatId)
		logger.info("Word viewed: userId={}, wordId={}, category={}", userId, word.id, word.category)
		return messageFactory.wordCard(chatId, practiceService.stateFor(userId), word)
	}

	private fun execute(telegramClient: TelegramClient, method: SendMessage) {
		try {
			telegramClient.execute(method)
		} catch (ex: Exception) {
			logger.warn("Failed to send Telegram message", ex)
		}
	}

	private fun execute(telegramClient: TelegramClient, method: AnswerCallbackQuery) {
		try {
			telegramClient.execute(method)
		} catch (ex: Exception) {
			logger.warn("Failed to answer Telegram callback", ex)
		}
	}

	private fun String.toWordCategory(): WordCategory? =
		runCatching { WordCategory.valueOf(this) }.getOrNull()

	private fun String.toPracticeMode(): PracticeMode? =
		runCatching { PracticeMode.valueOf(this) }.getOrNull()
}
