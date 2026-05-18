package com.lember.ordlybot.practice

interface WordSource {
	fun fetchWords(): List<WordCard>
}
