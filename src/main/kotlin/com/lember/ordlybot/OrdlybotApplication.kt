package com.lember.ordlybot

import com.lember.ordlybot.practice.GoogleSheetsProperties
import com.lember.ordlybot.practice.RuntimeProperties
import com.lember.ordlybot.telegram.TelegramBotProperties
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

@SpringBootApplication
@EnableConfigurationProperties(TelegramBotProperties::class, GoogleSheetsProperties::class, RuntimeProperties::class)
class OrdlybotApplication

fun main(args: Array<String>) {
	runApplication<OrdlybotApplication>(*args)
}
