package com.lember.ordlybot.telegram

import com.lember.ordlybot.practice.PracticeMode
import com.lember.ordlybot.practice.WordCategory

object BotCallback {
	const val MAIN_MENU = "menu:main"
	const val START_PRACTICE = "practice:start"
	const val STATS = "stats:show"
	const val NEXT = "practice:next"
	const val SWITCH_MODE = "practice:switch-mode"
	const val CHANGE_CATEGORY = "category:change"
	const val CATEGORY_ALL = "category:ALL"

	fun category(category: WordCategory): String = "category:${category.name}"

	fun mode(mode: PracticeMode): String = "mode:${mode.name}"
}
