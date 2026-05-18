package com.lember.ordlybot.practice

interface WordRepository {
	fun findAll(): List<WordCard>

	fun findById(id: Long): WordCard? = findAll().firstOrNull { it.id == id }
}
