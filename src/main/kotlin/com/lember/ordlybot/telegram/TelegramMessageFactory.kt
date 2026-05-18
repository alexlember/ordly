package com.lember.ordlybot.telegram

import com.lember.ordlybot.practice.PracticeMode
import com.lember.ordlybot.practice.UserState
import com.lember.ordlybot.practice.UserStats
import com.lember.ordlybot.practice.WordCard
import com.lember.ordlybot.practice.WordCategory
import com.lember.ordlybot.practice.WordRenderer
import org.springframework.stereotype.Component
import org.telegram.telegrambots.meta.api.methods.send.SendMessage
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Component
class TelegramMessageFactory(
	private val wordRenderer: WordRenderer,
) {
	private val statsTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault())

	fun mainMenu(chatId: Long): SendMessage =
		message(
			chatId = chatId,
			text = """
				Hej! Pick what you want to do.

				/practice starts practice
				/stats shows your progress
			""".trimIndent(),
			keyboard = keyboard(
				row(button("▶️ Start practicing", BotCallback.START_PRACTICE)),
				row(button("📊 My stats", BotCallback.STATS)),
			),
		)

	fun categoryMenu(chatId: Long): SendMessage =
		message(
			chatId = chatId,
			text = "Choose a word category.",
			keyboard = keyboard(
				row(button("All", BotCallback.CATEGORY_ALL)),
				*WordCategory.entries.chunked(2).map { chunk ->
					row(*chunk.map { button("${it.icon} ${it.label}", BotCallback.category(it)) }.toTypedArray())
				}.toTypedArray(),
				row(button("🏠 Main menu", BotCallback.MAIN_MENU)),
			),
		)

	fun modeMenu(chatId: Long): SendMessage =
		message(
			chatId = chatId,
			text = "Choose a practice mode.",
			keyboard = keyboard(
				row(
					button("Newest", BotCallback.mode(PracticeMode.NEWEST)),
					button("Review", BotCallback.mode(PracticeMode.REVIEW)),
				),
				row(button("📚 Change word category", BotCallback.CHANGE_CATEGORY)),
				row(button("🏠 Main menu", BotCallback.MAIN_MENU)),
			),
		)

	fun wordCard(chatId: Long, state: UserState, word: WordCard): SendMessage =
		message(
			chatId = chatId,
			text = renderWordCard(state, word),
			keyboard = keyboard(
				row(button("➡️ Next", BotCallback.NEXT)),
				row(button("🔁 Switch practice mode", BotCallback.SWITCH_MODE)),
				row(button("📚 Change word category", BotCallback.CHANGE_CATEGORY)),
				row(button("🏠 Main menu", BotCallback.MAIN_MENU)),
			),
		)

	fun emptyCategory(chatId: Long): SendMessage =
		message(
			chatId = chatId,
			text = "No mock words are available for that category yet.",
			keyboard = keyboard(
				row(button("📚 Change word category", BotCallback.CHANGE_CATEGORY)),
				row(button("🏠 Main menu", BotCallback.MAIN_MENU)),
			),
		)

	fun stats(chatId: Long, stats: UserStats): SendMessage {
		val categoryLines = if (stats.viewsByCategory.isEmpty()) {
			"By category: no practice yet"
		} else {
			stats.viewsByCategory.entries
				.sortedBy { it.key.ordinal }
				.joinToString(separator = "\n") { "${it.key.icon} ${it.key.label}: ${it.value}" }
		}
		val lastPractice = stats.lastPracticeAt?.let(statsTimeFormatter::format) ?: "never"

		return message(
			chatId = chatId,
			text = """
				📊 My stats

				Words viewed: ${stats.wordsViewed}
				Last practice: $lastPractice

				$categoryLines
			""".trimIndent(),
			keyboard = keyboard(
				row(button("▶️ Start practicing", BotCallback.START_PRACTICE)),
				row(button("🏠 Main menu", BotCallback.MAIN_MENU)),
			),
		)
	}

	fun unknownCommand(chatId: Long): SendMessage =
		message(
			chatId = chatId,
			text = "I can handle /start, /practice, /stats, /newest, /review, /category, and /next.",
			keyboard = keyboard(row(button("🏠 Main menu", BotCallback.MAIN_MENU))),
		)

	private fun renderWordCard(state: UserState, word: WordCard): String {
		val categoryScope = state.category?.label ?: "All"

		return """
			${wordRenderer.render(word)}

			Mode: ${state.mode.label}
			Category: $categoryScope
		""".trimIndent()
	}

	private fun message(chatId: Long, text: String, keyboard: InlineKeyboardMarkup): SendMessage =
		SendMessage.builder()
			.chatId(chatId)
			.text(text)
			.replyMarkup(keyboard)
			.build()

	private fun keyboard(vararg rows: InlineKeyboardRow): InlineKeyboardMarkup =
		InlineKeyboardMarkup.builder()
			.keyboard(rows.toList())
			.build()

	private fun row(vararg buttons: InlineKeyboardButton): InlineKeyboardRow =
		InlineKeyboardRow(*buttons)

	private fun button(text: String, callbackData: String): InlineKeyboardButton =
		InlineKeyboardButton.builder()
			.text(text)
			.callbackData(callbackData)
			.build()
}
